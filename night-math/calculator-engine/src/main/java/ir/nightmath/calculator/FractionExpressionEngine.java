package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.BigInteger;

/** Exact rational parser for arithmetic, implicit multiplication, integer powers and perfect rational roots. */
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
                if (!value.isInteger() || !divisor.isInteger())
                    fail("باقی‌مانده فقط برای اعداد صحیح تعریف شده است");
                if (divisor.getNumerator().signum() == 0) fail("باقی‌مانده بر صفر تعریف نشده است");
                value = RationalNumber.of(value.getNumerator().remainder(divisor.getNumerator()));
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
            if (!take('!')) return value;
            if (!value.isInteger()) fail("فاکتوریل فقط برای عدد صحیح تعریف شده است");
            int n;
            try { n = value.getNumerator().intValueExact(); }
            catch (ArithmeticException ex) { fail("عدد فاکتوریل خارج از محدوده است"); return value; }
            if (n < 0 || n > 500) fail("فاکتوریل باید بین 0 و 500 باشد");
            BigInteger result = BigInteger.ONE;
            for (int i = 2; i <= n; i++) result = result.multiply(BigInteger.valueOf(i));
            value = RationalNumber.of(result);
        }
    }

    private RationalNumber parsePrimary() {
        spaces();
        if (take('√')) {
            RationalNumber value;
            if (take('(')) {
                value = parseExpression();
                if (!take(')')) fail("پرانتز رادیکال بسته نشده است");
            } else value = parsePrimary();
            return exactSquareRoot(value);
        }
        if (take('(')) {
            RationalNumber value = parseExpression();
            if (!take(')')) fail("پرانتز بسته نشده است");
            return value;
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
        BigInteger n = integerSqrt(value.getNumerator());
        BigInteger d = integerSqrt(value.getDenominator());
        if (!n.multiply(n).equals(value.getNumerator()) || !d.multiply(d).equals(value.getDenominator()))
            fail("این رادیکال جواب کسری دقیق ندارد؛ حالت کسر دقیق را خاموش کن");
        return new RationalNumber(n, d);
    }

    private BigInteger integerSqrt(BigInteger value) {
        if (value.signum() == 0) return BigInteger.ZERO;
        BigInteger x = BigInteger.ONE.shiftLeft((value.bitLength() + 1) / 2);
        while (true) {
            BigInteger y = x.add(value.divide(x)).shiftRight(1);
            if (y.compareTo(x) >= 0) return x;
            x = y;
        }
    }

    private boolean startsPrimary() {
        spaces();
        if (pos >= input.length()) return false;
        char c = input.charAt(pos);
        return c == '(' || c == '√' || Character.isDigit(c) || c == '.';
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
            out.append(c);
        }
        return out.toString();
    }

    private boolean take(char c) {
        spaces();
        if (pos < input.length() && input.charAt(pos) == c) { pos++; return true; }
        return false;
    }
    private void spaces() { while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) pos++; }
    private void fail(String message) { throw new CalculatorException(message + " (موقعیت " + (pos + 1) + ")"); }
}
