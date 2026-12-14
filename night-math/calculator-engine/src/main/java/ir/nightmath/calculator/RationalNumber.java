package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;

/** Immutable exact rational value for fraction-aware input and symbolic operations. */
public final class RationalNumber implements Comparable<RationalNumber> {
    private final BigInteger numerator;
    private final BigInteger denominator;
    public RationalNumber(BigInteger numerator, BigInteger denominator) {
        if (numerator == null || denominator == null) throw new IllegalArgumentException("null fraction part");
        if (denominator.signum() == 0) throw new ArithmeticException("مخرج کسر نمی‌تواند صفر باشد");
        BigInteger n = numerator, d = denominator;
        if (d.signum() < 0) { n = n.negate(); d = d.negate(); }
        BigInteger gcd = n.gcd(d);
        this.numerator = n.divide(gcd); this.denominator = d.divide(gcd);
    }
    public static RationalNumber of(long n, long d) { return new RationalNumber(BigInteger.valueOf(n), BigInteger.valueOf(d)); }
    public static RationalNumber of(BigInteger n) { return new RationalNumber(n, BigInteger.ONE); }
    public BigInteger getNumerator() { return numerator; }
    public BigInteger getDenominator() { return denominator; }
    public RationalNumber add(RationalNumber x) { return new RationalNumber(numerator.multiply(x.denominator).add(x.numerator.multiply(denominator)), denominator.multiply(x.denominator)); }
    public RationalNumber subtract(RationalNumber x) { return new RationalNumber(numerator.multiply(x.denominator).subtract(x.numerator.multiply(denominator)), denominator.multiply(x.denominator)); }
    public RationalNumber multiply(RationalNumber x) { return new RationalNumber(numerator.multiply(x.numerator), denominator.multiply(x.denominator)); }
    public RationalNumber divide(RationalNumber x) {
        if (x.numerator.signum() == 0) throw new ArithmeticException("تقسیم بر صفر مجاز نیست");
        return new RationalNumber(numerator.multiply(x.denominator), denominator.multiply(x.numerator));
    }
    public RationalNumber negate() { return new RationalNumber(numerator.negate(), denominator); }
    public RationalNumber abs() { return new RationalNumber(numerator.abs(), denominator); }
    public BigDecimal toBigDecimal(MathContext context) { return new BigDecimal(numerator).divide(new BigDecimal(denominator), context); }
    public boolean isInteger() { return denominator.equals(BigInteger.ONE); }
    @Override public int compareTo(RationalNumber x) { return numerator.multiply(x.denominator).compareTo(x.numerator.multiply(denominator)); }
    @Override public boolean equals(Object x) {
        if (!(x instanceof RationalNumber)) return false;
        RationalNumber r = (RationalNumber) x;
        return numerator.equals(r.numerator) && denominator.equals(r.denominator);
    }
    @Override public int hashCode() { return 31 * numerator.hashCode() + denominator.hashCode(); }
    @Override public String toString() { return isInteger() ? numerator.toString() : numerator + "/" + denominator; }
}
