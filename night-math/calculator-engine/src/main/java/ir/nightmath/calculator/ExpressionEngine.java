package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Shared expression evaluator for all NIGHT MATH grade apps.
 * Grammar: expressions, unary signs, + - * / %, ^, parentheses,
 * constants pi/e, and common one-argument functions.
 * Trigonometric functions use radians. This engine intentionally returns
 * only the final value; educational solution steps belong to another layer.
 */
public final class ExpressionEngine {
    public static final MathContext MC = new MathContext(24, RoundingMode.HALF_EVEN);
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal ONE = BigDecimal.ONE;
    private String input;
    private int pos;

    public CalculationResult evaluate(String expression) {
        if (expression == null || expression.trim().isEmpty())
            throw new CalculatorException("عبارت خالی است");
        input = normalize(expression);
        pos = 0;
        BigDecimal value = parseExpression();
        skipSpaces();
        if (pos != input.length()) fail("عبارت اضافی یا عملگر نامعتبر");
        return new CalculationResult(value.round(MC));
    }

    private String normalize(String s) {
        return s.replace('×', '*').replace('÷', '/').replace('−', '-')
                .replace('π', 'p').replace('٪', '%').replace(',', '.');
    }

    private BigDecimal parseExpression() {
        BigDecimal v = parseTerm();
        while (true) {
            skipSpaces();
            if (take('+')) v = v.add(parseTerm(), MC);
            else if (take('-')) v = v.subtract(parseTerm(), MC);
            else return v;
        }
    }

    private BigDecimal parseTerm() {
        BigDecimal v = parseUnary();
        while (true) {
            skipSpaces();
            if (take('*')) v = v.multiply(parseUnary(), MC);
            else if (take('/')) {
                BigDecimal d = parseUnary();
                if (d.compareTo(ZERO) == 0) fail("تقسیم بر صفر مجاز نیست");
                v = v.divide(d, MC);
            } else if (take('%')) {
                BigDecimal d = parseUnary();
                if (d.compareTo(ZERO) == 0) fail("باقی‌مانده بر صفر تعریف نشده است");
                v = v.remainder(d, MC);
            } else return v;
        }
    }

    private BigDecimal parseUnary() {
        skipSpaces();
        if (take('+')) return parseUnary();
        if (take('-')) return parseUnary().negate(MC);
        return parsePower();
    }

    private BigDecimal parsePower() {
        BigDecimal base = parsePostfix();
        skipSpaces();
        if (take('^')) {
            BigDecimal exponent = parseUnary();
            double result = Math.pow(base.doubleValue(), exponent.doubleValue());
            if (Double.isNaN(result) || Double.isInfinite(result))
                fail("توان در اعداد حقیقی تعریف نشده یا خارج از محدوده است");
            return BigDecimal.valueOf(result).round(MC);
        }
        return base;
    }

    private BigDecimal parsePostfix() {
        BigDecimal v = parsePrimary();
        while (true) {
            skipSpaces();
            if (take('!')) {
                int n;
                try { n = v.intValueExact(); }
                catch (ArithmeticException ex) { fail("فاکتوریل فقط برای عدد صحیح نامنفی تعریف شده است"); return ZERO; }
                if (n < 0 || n > 500) fail("فاکتوریل باید بین 0 و 500 باشد");
                BigDecimal f = ONE;
                for (int i = 2; i <= n; i++) f = f.multiply(BigDecimal.valueOf(i), MC);
                v = f;
            } else return v;
        }
    }

    private BigDecimal parsePrimary() {
        skipSpaces();
        if (take('(')) {
            BigDecimal v = parseExpression();
            skipSpaces();
            if (!take(')')) fail("پرانتز بسته نشده است");
            return v;
        }
        if (pos < input.length() && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '.'))
            return parseNumber();

        String name = parseName();
        if (name.length() == 0) { fail("عدد، تابع یا پرانتز مورد انتظار بود"); return ZERO; }
        name = name.toLowerCase(Locale.ROOT);
        if (name.equals("pi") || name.equals("p")) return BigDecimal.valueOf(Math.PI);
        if (name.equals("e")) return BigDecimal.valueOf(Math.E);

        skipSpaces();
        if (!take('(')) fail("بعد از نام تابع باید پرانتز باز بیاید");
        BigDecimal x = parseExpression();
        skipSpaces();
        if (!take(')')) fail("پرانتز تابع بسته نشده است");
        double d = x.doubleValue();
        double r;
        switch (name) {
            case "sqrt": case "√":
                if (d < 0) fail("جذر عدد منفی در حالت حقیقی تعریف نشده است");
                r = Math.sqrt(d); break;
            case "sin": r = Math.sin(d); break;
            case "cos": r = Math.cos(d); break;
            case "tan":
                if (Math.abs(Math.cos(d)) < 1e-14) fail("تانژانت در این مقدار تعریف نشده است");
                r = Math.tan(d); break;
            case "asin": r = Math.asin(d); break;
            case "acos": r = Math.acos(d); break;
            case "atan": r = Math.atan(d); break;
            case "ln":
                if (d <= 0) fail("لگاریتم طبیعی فقط برای ورودی مثبت تعریف شده است");
                r = Math.log(d); break;
            case "log":
                if (d <= 0) fail("لگاریتم فقط برای ورودی مثبت تعریف شده است");
                r = Math.log10(d); break;
            case "abs": return x.abs(MC);
            case "floor": r = Math.floor(d); break;
            case "ceil": r = Math.ceil(d); break;
            case "round": r = Math.rint(d); break;
            case "exp": r = Math.exp(d); break;
            default: fail("تابع ناشناخته: " + name); return ZERO;
        }
        if (Double.isNaN(r) || Double.isInfinite(r)) fail("نتیجه خارج از محدوده است");
        return BigDecimal.valueOf(r).round(MC);
    }

    private BigDecimal parseNumber() {
        int start = pos;
        boolean dot = false;
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (Character.isDigit(c)) pos++;
            else if (c == '.' && !dot) { dot = true; pos++; }
            else break;
        }
        try { return new BigDecimal(input.substring(start, pos), MC); }
        catch (NumberFormatException ex) { fail("عدد نامعتبر است"); return ZERO; }
    }

    private String parseName() {
        skipSpaces();
        int start = pos;
        while (pos < input.length() && Character.isLetter(input.charAt(pos))) pos++;
        return input.substring(start, pos);
    }

    private boolean take(char c) {
        skipSpaces();
        if (pos < input.length() && input.charAt(pos) == c) { pos++; return true; }
        return false;
    }

    private void skipSpaces() {
        while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) pos++;
    }

    private void fail(String message) {
        throw new CalculatorException(message + " (موقعیت " + (pos + 1) + ")");
    }
}
