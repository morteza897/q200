package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.BigInteger;

/**
 * Exact rational-expression parser for integers, decimals, parentheses,
 * implicit multiplication, square roots of perfect rational squares,
 * factorials and + - * / ^.
 */
public final class FractionExpressionEngine {
    private String input;
    private int pos;

    public RationalNumber evaluate(String expression) {
        if (expression == null || expression.trim().isEmpty())
            throw new CalculatorException("عبارت کسر خالی است");
        input = normalize(expression);
        pos = 0;
        RationalNumber result = parseExpression();
        spaces();
        if (pos != input.length()) fail("عبارت کسری نامعتبر است");
        return result;
    }

    private RationalNumber parseExpression() {
        RationalNumber value = parseTerm();
        while (true) {
            spaces();
            if (take('+')) value = value.add(parseTerm());
            else if (take('-')) value = value.subtract(parseTerm());
            else return value;
        }
    }

    private RationalNumber parseTerm() {
        RationalNumber value = parseUnary();
        while (true) {
            spaces();
            if (take('*')) value = value.multiply(parseUnary());
            else if (take('/')) value = value.divide(parseUnary());
            else if (take('%')) {
                RationalNumber divisor = parseUnary();
                if (divisor.getNumerator().signum() == 0) fail("باقی‌مانده بر صفر تعریف نشده است");
                BigInteger quotientNumerator = value.getNumerator().multiply(divisor.getDenominator());
                BigInteger quotientDenominator = value.getDenominator().multiply(divisor.getNumerator());
                BigInteger quotient = quotientNumerator.divide(quotientDenominator);
                value = value.subtract(divisor.multiply(RationalNumber.of(quotient)));
            }
            else if (startsPrimary()) value = value.multiply(parseUnary());
            else return value;
        }
    }

    private RationalNumber parseUnary() {
        spaces();
        if (take('+')) return parseUnary();
        if (take('-')) return parseUnary().negate();
        return parsePower();
    }

    private RationalNumber parsePower() {
        RationalNumber base = parsePostfix();
        spaces();
        if (take('^')) {
            RationalNumber exponent = parseUnary();
            BigInteger degreeValue = exponent.getDenominator();
            BigInteger powerValue = exponent.getNumerator();
            int degree;
            int power;
            try {
                degree = degreeValue.intValueExact();
                power = powerValue.intValueExact();
            } catch (ArithmeticException ex) {
                fail("توان خارج از محدوده است"); return base;
            }
            if (degree < 1 || degree > 1000 || Math.abs((long) power) > 1000)
                fail("درجه یا توان خارج از محدوده مجاز است");
            RationalNumber rooted = degree == 1 ? base : exactNthRoot(base, degree);
            if (power < 0) {
                if (rooted.getNumerator().signum() == 0) fail("صفر به توان منفی تعریف نشده است");
                return new RationalNumber(rooted.getDenominator().pow(-power),
                        rooted.getNumerator().pow(-power));
            }
            return new RationalNumber(rooted.getNumerator().pow(power),
                    rooted.getDenominator().pow(power));
        }
        return base;
    }

    private RationalNumber parsePostfix() {
        RationalNumber value = parsePrimary();
        while (true) {
            spaces();
            if (take('!')) {
                if (!value.isInteger() || value.getNumerator().signum() < 0)
                    fail("فاکتوریل فقط برای عدد صحیح نامنفی تعریف شده است");
                int n;
                try { n = value.getNumerator().intValueExact(); }
                catch (ArithmeticException ex) { fail("عدد فاکتوریل خارج از محدوده است"); return value; }
                if (n > 1000) fail("فاکتوریل باید حداکثر 1000 باشد");
                BigInteger result = BigInteger.ONE;
                for (int i = 2; i <= n; i++) result = result.multiply(BigInteger.valueOf(i));
                value = RationalNumber.of(result);
            } else {
                spaces();
                if (pos < input.length() && input.charAt(pos) == '%') {
                    int percentPosition = pos;
                    pos++;
                    if (startsPrimary()) {
                        pos = percentPosition;
                        return value;
                    }
                    value = value.divide(RationalNumber.of(100, 1));
                } else return value;
            }
        }
    }

    private RationalNumber parsePrimary() {
        spaces();
        if (take('√')) return exactNthRoot(parseUnary(), 2);
        if (take('∛')) return exactNthRoot(parseUnary(), 3);
        if (take('∜')) return exactNthRoot(parseUnary(), 4);
        if (take('(')) {
            RationalNumber v = parseExpression();
            if (!take(')')) fail("پرانتز بسته نشده است");
            return v;
        }
        if (peekName("nroot") || peekName("root")) {
            int nameLength = peekName("nroot") ? 5 : 4;
            readName(nameLength);
            if (!take('(')) fail("بعد از root پرانتز باز لازم است");
            RationalNumber degreeValue = parseExpression();
            if (!take(';')) fail("درجه و عبارت جذر را با ; جدا کن");
            RationalNumber radicand = parseExpression();
            if (!take(')')) fail("پرانتز جذر بسته نشده است");
            if (!degreeValue.isInteger()) fail("درجه جذر باید عدد صحیح باشد");
            int degree;
            try { degree = degreeValue.getNumerator().intValueExact(); }
            catch (ArithmeticException ex) { fail("درجه جذر خارج از محدوده است"); return radicand; }
            return exactNthRoot(radicand, degree);
        }
        if (peekName("sqrt") || peekName("cbrt") || peekName("fourthroot")) {
            int degree;
            if (peekName("fourthroot")) { readName(10); degree = 4; }
            else if (peekName("cbrt")) { readName(4); degree = 3; }
            else { readName(4); degree = 2; }
            if (!take('(')) fail("بعد از نام جذر پرانتز باز لازم است");
            RationalNumber v = parseExpression();
            if (!take(')')) fail("پرانتز جذر بسته نشده است");
            return exactNthRoot(v, degree);
        }
        int start = pos;
        boolean dot = false;
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (Character.isDigit(c)) pos++;
            else if (c == '.' && !dot) { dot = true; pos++; }
            else break;
        }
        if (start == pos) { fail("عدد یا پرانتز مورد انتظار بود"); return RationalNumber.of(0, 1); }
        BigDecimal decimal;
        try { decimal = new BigDecimal(input.substring(start, pos)); }
        catch (NumberFormatException ex) { fail("عدد نامعتبر است"); return RationalNumber.of(0, 1); }
        BigInteger n = decimal.unscaledValue();
        int scale = decimal.scale();
        return scale >= 0
                ? new RationalNumber(n, BigInteger.TEN.pow(scale))
                : RationalNumber.of(n.multiply(BigInteger.TEN.pow(-scale)));
    }

    private RationalNumber exactNthRoot(RationalNumber value, int degree) {
        BigInteger numerator = value.getNumerator();
        boolean negative = numerator.signum() < 0;
        if (negative && (degree & 1) == 0)
            fail("جذر زوج عدد منفی در اعداد حقیقی تعریف نشده است");
        BigInteger n = integerNthRoot(numerator.abs(), degree);
        BigInteger d = integerNthRoot(value.getDenominator(), degree);
        if (!n.pow(degree).equals(numerator.abs()) || !d.pow(degree).equals(value.getDenominator()))
            fail("این جذر کسر دقیق ندارد؛ حالت کسر دقیق فقط ریشه کامل را می‌پذیرد");
        return new RationalNumber(negative ? n.negate() : n, d);
    }

    private BigInteger integerNthRoot(BigInteger value, int degree) {
        if (value.signum() == 0 || value.equals(BigInteger.ONE)) return value;
        BigInteger low = BigInteger.ZERO;
        BigInteger high = BigInteger.ONE.shiftLeft((value.bitLength() + degree - 1) / degree + 1);
        while (high.subtract(low).compareTo(BigInteger.ONE) > 0) {
            BigInteger mid = low.add(high).shiftRight(1);
            int comparison = mid.pow(degree).compareTo(value);
            if (comparison <= 0) low = mid;
            else high = mid;
        }
        return low;
    }

    private boolean startsPrimary() {
        spaces();
        if (pos >= input.length()) return false;
        char c = input.charAt(pos);
        return c == '(' || c == '√' || c == '∛' || c == '∜' || Character.isDigit(c) || c == '.'
                || (pos + 4 <= input.length() && (input.regionMatches(true, pos, "sqrt", 0, 4)
                || input.regionMatches(true, pos, "cbrt", 0, 4)))
                || (pos + 10 <= input.length() && input.regionMatches(true, pos, "fourthroot", 0, 10))
                || (pos + 5 <= input.length() && input.regionMatches(true, pos, "nroot", 0, 5))
                || (pos + 4 <= input.length() && input.regionMatches(true, pos, "root", 0, 4));
    }

    private boolean peekName(String name) {
        return pos + name.length() <= input.length()
                && input.regionMatches(true, pos, name, 0, name.length());
    }

    private void readName(int length) { pos += length; }

    private String normalize(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '۰' && c <= '۹') c = (char)('0' + c - '۰');
            else if (c >= '٠' && c <= '٩') c = (char)('0' + c - '٠');
            if (c == '٫' || c == '،' || c == ',') c = '.';
            if (c == '×' || c == '·') c = '*';
            if (c == '÷') c = '/';
            if (c == '−') c = '-';
            out.append(c);
        }
        return out.toString();
    }

    private boolean take(char c) {
        spaces();
        if (pos < input.length() && input.charAt(pos) == c) { pos++; return true; }
        return false;
    }

    private void spaces() {
        while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) pos++;
    }

    private void fail(String message) {
        throw new CalculatorException(message + " (موقعیت " + (pos + 1) + ")");
    }
}
