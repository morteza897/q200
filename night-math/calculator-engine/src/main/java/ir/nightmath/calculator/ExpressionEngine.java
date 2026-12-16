package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.math.BigInteger;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.Collections;

/**
 * Shared offline expression evaluator used by every NIGHT MATH grade app.
 * Supports arithmetic, implicit multiplication, powers, factorials,
 * constants, common functions and RAD/DEG angle modes.
 * This layer returns only the final numeric answer; worked solutions are separate.
 */
public final class ExpressionEngine {
    public static final MathContext MC = new MathContext(34, RoundingMode.HALF_EVEN);
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal ONE = BigDecimal.ONE;
    private static final BigDecimal PI = new BigDecimal("3.141592653589793238462643383279503");
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    public enum AngleUnit { RAD, DEG }

    private final AngleUnit angleUnit;
    private String input;
    private int pos;
    private Map<String, BigDecimal> variables = Collections.emptyMap();

    public ExpressionEngine() { this(AngleUnit.RAD); }
    public ExpressionEngine(AngleUnit angleUnit) {
        if (angleUnit == null) throw new IllegalArgumentException("angleUnit");
        this.angleUnit = angleUnit;
    }
    public AngleUnit getAngleUnit() { return angleUnit; }

    public CalculationResult evaluate(String expression) {
        return evaluate(expression, Collections.<String, BigDecimal>emptyMap());
    }

    /** Evaluates an expression with named variables, e.g. x^2+2x for x=3. */
    public CalculationResult evaluate(String expression, Map<String, BigDecimal> values) {
        if (expression == null || expression.trim().isEmpty())
            throw new CalculatorException("عبارت خالی است");
        if (values == null) throw new IllegalArgumentException("variables");
        Map<String, BigDecimal> copy = new HashMap<String, BigDecimal>();
        for (Map.Entry<String, BigDecimal> entry : values.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null)
                throw new IllegalArgumentException("نام و مقدار متغیر الزامی است");
            copy.put(entry.getKey().toLowerCase(Locale.ROOT), entry.getValue());
        }
        variables = copy;
        input = normalize(expression);
        pos = 0;
        BigDecimal value = parseExpression();
        skipSpaces();
        if (pos != input.length()) fail("عبارت اضافی یا عملگر نامعتبر");
        return new CalculationResult(value.round(MC));
    }

    private String normalize(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '۰' && c <= '۹') c = (char) ('0' + c - '۰');
            else if (c >= '٠' && c <= '٩') c = (char) ('0' + c - '٠');
            if (c == '٫' || c == '،' || c == ',') c = '.';
            if (c == '×' || c == '·') c = '*';
            if (c == '÷') c = '/';
            if (c == '−') c = '-';
            if (c == 'π') { out.append("pi"); continue; }
            if (c == '٪') c = '%';
            out.append(c);
        }
        return out.toString();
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
            } else if (startsPrimary()) {
                // Standard calculator convention: 2pi, 3(4+1), and 2sin(30).
                v = v.multiply(parseUnary(), MC);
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
            try {
                int n = exponent.intValueExact();
                if (Math.abs((long) n) <= 10000) {
                    if (n >= 0) return base.pow(n, MC);
                    if (base.compareTo(ZERO) == 0) fail("صفر به توان منفی تعریف نشده است");
                    return ONE.divide(base.pow(-n, MC), MC);
                }
            } catch (ArithmeticException ignored) {
                // Non-integer powers use the real-number approximation below.
            }
            BigInteger[] rational = rationalExponent(exponent);
            if (rational != null)
                return RadicalCalculator.rationalPower(base, rational[0], rational[1], MC);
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
                for (int i = 2; i <= n; i++) f = f.multiply(BigDecimal.valueOf(i));
                v = f;
            } else {
                skipSpaces();
                if (pos < input.length() && input.charAt(pos) == '%') {
                    int percentPosition = pos;
                    pos++;
                    if (startsPrimary()) {
                        pos = percentPosition;
                        return v;
                    }
                    v = v.divide(BigDecimal.valueOf(100), MC);
                } else return v;
            }
        }
    }

    private BigDecimal parsePrimary() {
        skipSpaces();
        if (take('√')) return RadicalCalculator.nthRoot(parseUnary(), 2, MC);
        if (take('∛')) return RadicalCalculator.nthRoot(parseUnary(), 3, MC);
        if (take('∜')) return RadicalCalculator.nthRoot(parseUnary(), 4, MC);
        if (take('(')) {
            BigDecimal v = parseExpression();
            skipSpaces();
            if (!take(')')) fail("پرانتز بسته نشده است");
            return v;
        }
        if (pos < input.length() && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '.'))
            return parseNumber();

        String name = parseName().toLowerCase(Locale.ROOT);
        if (name.length() == 0) { fail("عدد، تابع یا پرانتز مورد انتظار بود"); return ZERO; }
        if (name.equals("pi") || name.equals("p")) return PI;
        if (name.equals("e")) return new BigDecimal("2.718281828459045235360287471352662");
        BigDecimal variable = variables.get(name);
        if (variable != null) return variable;

        skipSpaces();
        if (!take('(')) fail("بعد از نام تابع باید پرانتز باز بیاید");
        if (name.equals("root") || name.equals("nroot")) {
            BigDecimal degreeValue = parseExpression();
            if (!take(';')) fail("درجه و عبارت جذر را با ; جدا کن");
            BigDecimal radicand = parseExpression();
            if (!take(')')) fail("پرانتز جذر بسته نشده است");
            int degree;
            try { degree = degreeValue.intValueExact(); }
            catch (ArithmeticException ex) { fail("درجه جذر باید عدد صحیح باشد"); return ZERO; }
            return RadicalCalculator.nthRoot(radicand, degree, MC);
        }
        BigDecimal x = parseExpression();
        skipSpaces();
        if (!take(')')) fail("پرانتز تابع بسته نشده است");
        double d = x.doubleValue();
        double angle = angleUnit == AngleUnit.DEG ? Math.toRadians(d) : d;
        double r;
        switch (name) {
            case "sqrt": return RadicalCalculator.nthRoot(x, 2, MC);
            case "cbrt": return RadicalCalculator.nthRoot(x, 3, MC);
            case "fourthroot": return RadicalCalculator.nthRoot(x, 4, MC);
            case "sin": r = Math.sin(angle); break;
            case "cos": r = Math.cos(angle); break;
            case "tan":
                if (Math.abs(Math.cos(angle)) < 1e-14) fail("تانژانت در این مقدار تعریف نشده است");
                r = Math.tan(angle); break;
            case "asin":
                if (d < -1 || d > 1) fail("دامنه آرک‌سینوس بین 1- و 1 است");
                r = Math.asin(d); return angleResult(r);
            case "acos":
                if (d < -1 || d > 1) fail("دامنه آرک‌کسینوس بین 1- و 1 است");
                r = Math.acos(d); return angleResult(r);
            case "atan": r = Math.atan(d); return angleResult(r);
            case "ln":
                if (d <= 0) fail("لگاریتم طبیعی فقط برای ورودی مثبت تعریف شده است");
                r = Math.log(d); break;
            case "log":
                if (d <= 0) fail("لگاریتم فقط برای ورودی مثبت تعریف شده است");
                r = Math.log10(d); break;
            case "abs": return x.abs(MC);
            case "floor": return x.setScale(0, RoundingMode.FLOOR);
            case "ceil": return x.setScale(0, RoundingMode.CEILING);
            case "round": return x.setScale(0, RoundingMode.HALF_UP);
            case "exp": r = Math.exp(d); break;
            default: fail("تابع ناشناخته: " + name); return ZERO;
        }
        if (Double.isNaN(r) || Double.isInfinite(r)) fail("نتیجه خارج از محدوده است");
        return BigDecimal.valueOf(r).round(MC);
    }

    /**
     * Newton square root using BigDecimal throughout. The double-based Math.sqrt
     * loses most of the engine precision for large/small values and ordinary inputs.
     */
    private BigInteger[] rationalExponent(BigDecimal exponent) {
        BigDecimal normalized = exponent.stripTrailingZeros();
        if (normalized.scale() <= 3) {
            BigInteger numerator = normalized.unscaledValue();
            BigInteger denominator = normalized.scale() > 0
                    ? BigInteger.TEN.pow(normalized.scale()) : BigInteger.ONE;
            if (normalized.scale() < 0)
                numerator = numerator.multiply(BigInteger.TEN.pow(-normalized.scale()));
            BigInteger gcd = numerator.abs().gcd(denominator);
            return new BigInteger[]{numerator.divide(gcd), denominator.divide(gcd)};
        }
        // Recognize common exact rational exponents such as 1/3 produced by division.
        for (int denominator = 2; denominator <= 1000; denominator++) {
            BigDecimal scaled = exponent.multiply(BigDecimal.valueOf(denominator));
            BigDecimal nearest = scaled.setScale(0, RoundingMode.HALF_EVEN);
            if (scaled.subtract(nearest).abs().compareTo(new BigDecimal("1e-30")) <= 0) {
                BigInteger numerator = nearest.toBigIntegerExact();
                BigInteger divisor = BigInteger.valueOf(denominator);
                BigInteger gcd = numerator.abs().gcd(divisor);
                return new BigInteger[]{numerator.divide(gcd), divisor.divide(gcd)};
            }
        }
        return null;
    }

    private BigDecimal sqrtDecimal(BigDecimal value) {
        return RadicalCalculator.nthRoot(value, 2, MC);
    }

    private BigDecimal angleResult(double radians) {
        double result = angleUnit == AngleUnit.DEG ? Math.toDegrees(radians) : radians;
        return BigDecimal.valueOf(result).round(MC);
    }

    private boolean startsPrimary() {
        skipSpaces();
        if (pos >= input.length()) return false;
        char c = input.charAt(pos);
        return c == '(' || c == '√' || c == '∛' || c == '∜' || c == '.' || Character.isDigit(c) || Character.isLetter(c);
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
