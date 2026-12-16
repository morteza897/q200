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
            if (!exponent.isInteger()) fail("توان کسر باید عدد صحیح باشد");
            int n;
            try { n = exponent.getNumerator().intValueExact(); }
            catch (ArithmeticException ex) { fail("توان خارج از محدوده است"); return base; }
            if (Math.abs((long)n) > 1000) fail("قدر مطلق توان نباید بیشتر از 1000 باشد");
            if (n < 0) {
                if (base.getNumerator().signum() == 0) fail("صفر به توان منفی تعریف نشده است");
                return new RationalNumber(base.getDenominator().pow(-n), base.getNumerator().pow(-n));
            }
            return new RationalNumber(base.getNumerator().pow(n), base.getDenominator().pow(n));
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
        if (take('√')) return exactSquareRoot(parseUnary());
        if (take('(')) {
            RationalNumber v = parseExpression();
            if (!take(')')) fail("پرانتز بسته نشده است");
            return v;
        }
        if (peekName("sqrt")) {
            readName();
            if (!take('(')) fail("بعد از sqrt پرانتز باز لازم است");
            RationalNumber v = parseExpression();
            if (!take(')')) fail("پرانتز جذر بسته نشده است");
            return exactSquareRoot(v);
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

    private RationalNumber exactSquareRoot(RationalNumber value) {
        if (value.getNumerator().signum() < 0) fail("جذر عدد منفی در حالت حقیقی تعریف نشده است");
        BigInteger n = integerSquareRoot(value.getNumerator());
        BigInteger d = integerSquareRoot(value.getDenominator());
        if (!n.multiply(n).equals(value.getNumerator())
                || !d.multiply(d).equals(value.getDenominator()))
            fail("این جذر کسر دقیق ندارد؛ حالت کسر دقیق فقط جذر کامل را می‌پذیرد");
        return new RationalNumber(n, d);
    }

    private BigInteger integerSquareRoot(BigInteger value) {
        if (value.signum() == 0) return BigInteger.ZERO;
        BigInteger x = BigInteger.ONE.shiftLeft((value.bitLength() + 1) / 2);
        while (true) {
            BigInteger next = x.add(value.divide(x)).shiftRight(1);
            if (next.compareTo(x) >= 0) return x;
            x = next;
        }
    }

    private boolean startsPrimary() {
        spaces();
        if (pos >= input.length()) return false;
        char c = input.charAt(pos);
        return c == '(' || c == '√' || Character.isDigit(c) || c == '.'
                || (pos + 4 <= input.length() && input.regionMatches(true, pos, "sqrt", 0, 4));
    }

    private boolean peekName(String name) {
        return pos + name.length() <= input.length()
                && input.regionMatches(true, pos, name, 0, name.length());
    }

    private void readName() { pos += 4; }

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
