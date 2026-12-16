package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;

/** High precision real nth-roots and rational powers for the offline calculator. */
public final class RadicalCalculator {
    private RadicalCalculator() {}

    public static BigDecimal nthRoot(BigDecimal value, int degree, MathContext context) {
        if (value == null || context == null) throw new IllegalArgumentException("ورودی جذر الزامی است");
        if (degree < 2 || degree > 1000) throw new IllegalArgumentException("درجه جذر باید بین 2 و 1000 باشد");
        if (value.signum() < 0) {
            if ((degree & 1) == 0) throw new CalculatorException("جذر زوج عدد منفی در اعداد حقیقی تعریف نشده است");
            return nthRoot(value.negate(), degree, context).negate();
        }
        if (value.signum() == 0) return BigDecimal.ZERO;
        if (degree == 2) return value.sqrt(context);
        int decimalExponent = value.precision() - value.scale() - 1;
        BigDecimal guess = BigDecimal.ONE.scaleByPowerOfTen(Math.floorDiv(decimalExponent, degree));
        BigDecimal n = BigDecimal.valueOf(degree);
        BigDecimal nMinusOne = BigDecimal.valueOf(degree - 1L);
        for (int i = 0; i < context.getPrecision() * 4 + 32; i++) {
            BigDecimal divisor = guess.pow(degree - 1, context);
            if (divisor.signum() == 0) throw new CalculatorException("محاسبه جذر خارج از محدوده است");
            BigDecimal next = guess.multiply(nMinusOne, context)
                    .add(value.divide(divisor, context), context).divide(n, context);
            if (next.compareTo(guess) == 0) return next.round(context);
            guess = next;
        }
        return guess.round(context);
    }

    public static BigDecimal rationalPower(BigDecimal base, BigInteger numerator,
                                           BigInteger denominator, MathContext context) {
        if (base == null || numerator == null || denominator == null || denominator.signum() <= 0)
            throw new IllegalArgumentException("توان گویا نامعتبر است");
        BigInteger gcd = numerator.abs().gcd(denominator);
        numerator = numerator.divide(gcd);
        denominator = denominator.divide(gcd);
        int degree;
        int power;
        try {
            degree = denominator.intValueExact();
            power = numerator.intValueExact();
        } catch (ArithmeticException ex) {
            throw new CalculatorException("توان گویا خارج از محدوده است");
        }
        if (degree < 1 || degree > 1000 || Math.abs((long) power) > 10000)
            throw new CalculatorException("درجه یا توان خارج از محدوده مجاز است");
        if (degree == 1) return integerPower(base, power, context);
        BigDecimal root = nthRoot(base, degree, context);
        return integerPower(root, power, context);
    }

    public static BigDecimal integerPower(BigDecimal base, int exponent, MathContext context) {
        if (exponent >= 0) return base.pow(exponent, context);
        if (base.signum() == 0) throw new CalculatorException("صفر به توان منفی تعریف نشده است");
        return BigDecimal.ONE.divide(base.pow(-exponent, context), context);
    }
}
