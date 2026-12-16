package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Stable public entry point for the shared offline calculator.
 * All six grade applications should call this class rather than reimplement math.
 * The facade deliberately labels numerical calculus as approximate.
 */
public final class CalculatorWorkbench {
    private CalculatorWorkbench() {}

    public static String evaluate(String expression, ExpressionEngine.AngleUnit angleUnit,
                                  Map<String, BigDecimal> variables) {
        return new ExpressionEngine(angleUnit).evaluate(expression, variables).toPlainString();
    }

    public static RationalNumber evaluateExactFraction(String expression) {
        return new FractionExpressionEngine().evaluate(expression);
    }
    public static BigDecimal nthRoot(BigDecimal value, int degree) {
        return RadicalCalculator.nthRoot(value, degree, ExpressionEngine.MC);
    }
    public static BigDecimal rationalPower(BigDecimal base, java.math.BigInteger numerator,
                                           java.math.BigInteger denominator) {
        return RadicalCalculator.rationalPower(base, numerator, denominator, ExpressionEngine.MC);
    }

    public static Matrix addMatrices(Matrix left, Matrix right) { return left.add(right); }
    public static Matrix subtractMatrices(Matrix left, Matrix right) { return left.subtract(right); }
    public static Matrix multiplyMatrices(Matrix left, Matrix right) { return left.multiply(right); }
    public static Matrix transpose(Matrix value) { return value.transpose(); }
    public static BigDecimal determinant(Matrix value) { return value.determinant(); }
    public static Matrix inverse(Matrix value) { return value.inverse(); }
    public static Matrix scaleMatrix(Matrix value, BigDecimal factor) { return value.scale(factor); }
    public static Matrix identityMatrix(int size) { return Matrix.identity(size); }
    public static BigDecimal matrixTrace(Matrix value) { return value.trace(); }

    public static ComplexNumber addComplex(ComplexNumber a, ComplexNumber b) { return a.add(b); }
    public static ComplexNumber subtractComplex(ComplexNumber a, ComplexNumber b) { return a.subtract(b); }
    public static ComplexNumber multiplyComplex(ComplexNumber a, ComplexNumber b) { return a.multiply(b); }
    public static ComplexNumber divideComplex(ComplexNumber a, ComplexNumber b) { return a.divide(b); }
    public static ComplexNumber conjugateComplex(ComplexNumber value) { return value.conjugate(); }
    public static BigDecimal complexMagnitude(ComplexNumber value) { return value.magnitude(); }

    public static Polynomial subtractPolynomials(Polynomial a, Polynomial b) { return a.subtract(b); }
    public static Polynomial derivative(Polynomial polynomial) { return polynomial.derivative(); }
    public static Polynomial antiderivative(Polynomial polynomial) {
        return polynomial.antiderivative(BigDecimal.ZERO);
    }
    public static List<BigDecimal> solveRealPolynomial(Polynomial polynomial) {
        return Collections.unmodifiableList(polynomial.realRoots());
    }
    public static List<InequalitySolver.Interval> solvePolynomialInequality(
            Polynomial polynomial, InequalitySolver.Relation relation) {
        return InequalitySolver.solve(polynomial, relation);
    }

    public static double numericalDerivative(final ExpressionEngine engine,
                                             final String expression, double x, double step) {
        if (engine == null || expression == null) throw new IllegalArgumentException("تابع الزامی است");
        return NumericalCalculus.derivative(new GraphSampler.Function() {
            @Override public double apply(double value) {
                return engine.evaluate(expression, singletonVariable(value)).getValue().doubleValue();
            }
        }, x, step);
    }

    public static double numericalIntegral(final ExpressionEngine engine,
                                           final String expression, double from, double to, int intervals) {
        if (engine == null || expression == null) throw new IllegalArgumentException("تابع الزامی است");
        return NumericalCalculus.integrateSimpson(new GraphSampler.Function() {
            @Override public double apply(double value) {
                return engine.evaluate(expression, singletonVariable(value)).getValue().doubleValue();
            }
        }, from, to, intervals);
    }

    public static List<GraphSampler.Point> graph(final ExpressionEngine engine,
                                                  final String expression,
                                                  double minX, double maxX, int samples) {
        if (engine == null || expression == null) throw new IllegalArgumentException("تابع الزامی است");
        return GraphSampler.sample(new GraphSampler.Function() {
            @Override public double apply(double value) {
                return engine.evaluate(expression, singletonVariable(value)).getValue().doubleValue();
            }
        }, minX, maxX, samples);
    }

    public static Statistics statistics(List<BigDecimal> values) { return new Statistics(values); }

    // Shared geometry API for all six offline grade applications.
    public static BigDecimal circleArea(BigDecimal radius) { return GeometryCalculator.circleArea(radius); }
    public static BigDecimal circleCircumference(BigDecimal radius) { return GeometryCalculator.circleCircumference(radius); }
    public static BigDecimal rectangleArea(BigDecimal length, BigDecimal width) { return GeometryCalculator.rectangleArea(length, width); }
    public static BigDecimal rectanglePerimeter(BigDecimal length, BigDecimal width) { return GeometryCalculator.rectanglePerimeter(length, width); }
    public static BigDecimal triangleAreaHeron(BigDecimal a, BigDecimal b, BigDecimal c) { return GeometryCalculator.triangleAreaHeron(a, b, c); }
    public static BigDecimal pythagoreanHypotenuse(BigDecimal a, BigDecimal b) { return GeometryCalculator.pythagoreanHypotenuse(a, b); }
    public static BigDecimal cuboidVolume(BigDecimal l, BigDecimal w, BigDecimal h) { return GeometryCalculator.cuboidVolume(l, w, h); }
    public static BigDecimal cuboidSurfaceArea(BigDecimal l, BigDecimal w, BigDecimal h) { return GeometryCalculator.cuboidSurfaceArea(l, w, h); }
    public static BigDecimal cylinderVolume(BigDecimal r, BigDecimal h) { return GeometryCalculator.cylinderVolume(r, h); }
    public static BigDecimal cylinderSurfaceArea(BigDecimal r, BigDecimal h) { return GeometryCalculator.cylinderSurfaceArea(r, h); }
    public static BigDecimal sphereVolume(BigDecimal r) { return GeometryCalculator.sphereVolume(r); }
    public static BigDecimal sphereSurfaceArea(BigDecimal r) { return GeometryCalculator.sphereSurfaceArea(r); }
    public static BigDecimal coneVolume(BigDecimal r, BigDecimal h) { return GeometryCalculator.coneVolume(r, h); }
    public static BigDecimal coneSurfaceArea(BigDecimal r, BigDecimal h) { return GeometryCalculator.coneSurfaceArea(r, h); }
    public static BigDecimal trapezoidArea(BigDecimal a, BigDecimal b, BigDecimal h) { return GeometryCalculator.trapezoidArea(a, b, h); }
    public static BigDecimal regularPolygonInteriorAngleSum(int sides) { return GeometryCalculator.regularPolygonInteriorAngleSum(sides); }

    private static Map<String, BigDecimal> singletonVariable(double x) {
        java.util.HashMap<String, BigDecimal> variables = new java.util.HashMap<String, BigDecimal>();
        variables.put("x", BigDecimal.valueOf(x));
        return variables;
    }
}
