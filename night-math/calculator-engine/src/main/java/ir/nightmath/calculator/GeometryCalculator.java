package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** Offline plane and solid geometry formulas using BigDecimal arithmetic. */
public final class GeometryCalculator {
    public static final MathContext MC = new MathContext(34, RoundingMode.HALF_EVEN);
    public static final BigDecimal PI = new BigDecimal("3.141592653589793238462643383279503");
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final BigDecimal THREE = BigDecimal.valueOf(3);
    private static final BigDecimal FOUR = BigDecimal.valueOf(4);

    private GeometryCalculator() {}

    public static BigDecimal circleArea(BigDecimal radius) {
        nonNegative(radius, "شعاع");
        return PI.multiply(radius, MC).multiply(radius, MC);
    }
    public static BigDecimal circleCircumference(BigDecimal radius) {
        nonNegative(radius, "شعاع");
        return TWO.multiply(PI, MC).multiply(radius, MC);
    }
    public static BigDecimal rectangleArea(BigDecimal length, BigDecimal width) {
        nonNegative(length, "طول"); nonNegative(width, "عرض");
        return length.multiply(width, MC);
    }
    public static BigDecimal rectanglePerimeter(BigDecimal length, BigDecimal width) {
        nonNegative(length, "طول"); nonNegative(width, "عرض");
        return TWO.multiply(length.add(width, MC), MC);
    }
    public static BigDecimal triangleAreaHeron(BigDecimal a, BigDecimal b, BigDecimal c) {
        positive(a, "ضلع اول"); positive(b, "ضلع دوم"); positive(c, "ضلع سوم");
        if (a.add(b).compareTo(c) <= 0 || a.add(c).compareTo(b) <= 0
                || b.add(c).compareTo(a) <= 0)
            throw new IllegalArgumentException("این سه طول نمی‌توانند یک مثلث بسازند");
        BigDecimal s = a.add(b, MC).add(c, MC).divide(TWO, MC);
        BigDecimal product = s.multiply(s.subtract(a, MC), MC)
                .multiply(s.subtract(b, MC), MC).multiply(s.subtract(c, MC), MC);
        return sqrt(product);
    }
    public static BigDecimal pythagoreanHypotenuse(BigDecimal a, BigDecimal b) {
        nonNegative(a, "ضلع"); nonNegative(b, "ضلع");
        return sqrt(a.multiply(a, MC).add(b.multiply(b, MC), MC));
    }
    public static BigDecimal cuboidVolume(BigDecimal length, BigDecimal width, BigDecimal height) {
        nonNegative(length, "طول"); nonNegative(width, "عرض"); nonNegative(height, "ارتفاع");
        return length.multiply(width, MC).multiply(height, MC);
    }
    public static BigDecimal cuboidSurfaceArea(BigDecimal length, BigDecimal width, BigDecimal height) {
        nonNegative(length, "طول"); nonNegative(width, "عرض"); nonNegative(height, "ارتفاع");
        BigDecimal sum = length.multiply(width, MC).add(length.multiply(height, MC), MC)
                .add(width.multiply(height, MC), MC);
        return TWO.multiply(sum, MC);
    }
    public static BigDecimal cylinderVolume(BigDecimal radius, BigDecimal height) {
        nonNegative(height, "ارتفاع");
        return circleArea(radius).multiply(height, MC);
    }
    public static BigDecimal cylinderSurfaceArea(BigDecimal radius, BigDecimal height) {
        nonNegative(height, "ارتفاع");
        return TWO.multiply(PI, MC).multiply(radius, MC)
                .multiply(radius.add(height, MC), MC);
    }
    public static BigDecimal sphereVolume(BigDecimal radius) {
        nonNegative(radius, "شعاع");
        return FOUR.multiply(PI, MC).multiply(radius.pow(3, MC), MC).divide(THREE, MC);
    }
    public static BigDecimal sphereSurfaceArea(BigDecimal radius) {
        nonNegative(radius, "شعاع");
        return FOUR.multiply(PI, MC).multiply(radius.multiply(radius, MC), MC);
    }
    public static BigDecimal coneVolume(BigDecimal radius, BigDecimal height) {
        nonNegative(height, "ارتفاع");
        return circleArea(radius).multiply(height, MC).divide(THREE, MC);
    }
    public static BigDecimal coneSurfaceArea(BigDecimal radius, BigDecimal height) {
        nonNegative(height, "ارتفاع");
        BigDecimal slant = pythagoreanHypotenuse(radius, height);
        return PI.multiply(radius, MC).multiply(radius.add(slant, MC), MC);
    }
    public static BigDecimal trapezoidArea(BigDecimal baseA, BigDecimal baseB, BigDecimal height) {
        nonNegative(baseA, "قاعده اول"); nonNegative(baseB, "قاعده دوم");
        nonNegative(height, "ارتفاع");
        return baseA.add(baseB, MC).multiply(height, MC).divide(TWO, MC);
    }
    public static BigDecimal regularPolygonInteriorAngleSum(int sides) {
        if (sides < 3 || sides > 1000000)
            throw new IllegalArgumentException("تعداد ضلع باید حداقل ۳ باشد");
        return BigDecimal.valueOf((long) sides - 2).multiply(new BigDecimal("180"));
    }

    private static void positive(BigDecimal value, String name) {
        if (value == null || value.signum() <= 0)
            throw new IllegalArgumentException(name + " باید مثبت باشد");
    }
    private static void nonNegative(BigDecimal value, String name) {
        if (value == null || value.signum() < 0)
            throw new IllegalArgumentException(name + " نمی‌تواند منفی باشد");
    }
    private static BigDecimal sqrt(BigDecimal value) {
        if (value.signum() < 0) throw new ArithmeticException("جذر عدد منفی");
        if (value.signum() == 0) return BigDecimal.ZERO;
        int exponent = value.precision() - value.scale() - 1;
        BigDecimal guess = BigDecimal.ONE.scaleByPowerOfTen(Math.floorDiv(exponent, 2));
        for (int i = 0; i < 200; i++) {
            BigDecimal next = guess.add(value.divide(guess, MC), MC).divide(TWO, MC);
            if (next.compareTo(guess) == 0) return next;
            guess = next;
        }
        return guess;
    }
}
