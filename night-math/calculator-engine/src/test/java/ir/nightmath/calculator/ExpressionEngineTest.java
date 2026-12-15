package ir.nightmath.calculator;

import org.junit.Test;
import static org.junit.Assert.*;

public class ExpressionEngineTest {
    private final ExpressionEngine engine = new ExpressionEngine();
    private void eq(String expression, String expected) {
        assertEquals(expected, engine.evaluate(expression).toPlainString());
    }
    @Test public void arithmeticAndPrecedence() {
        eq("2+3*4", "14");
        eq("(2+3)*4", "20");
        eq("-5+8", "3");
        eq("2^3", "8");
        eq("-2^2", "-4");
        eq("2^-2", "0.25");
        eq("2^3^2", "512");
    }
    @Test public void implicitMultiplication() {
        eq("3(4+1)", "15");
        eq("2pi", "6.283185307179586476925286766559006");
        eq("2(3)(4)", "24");
    }
    @Test public void functionsAndConstants() {
        eq("sqrt(81)", "9");
        eq("√81", "9");
        eq("abs(-7)", "7");
        eq("log(100)", "2");
        eq("sin(0)", "0");
    }
    @Test public void squareRootRetainsBigDecimalPrecision() {
        eq("sqrt(2)", "1.414213562373095048801688724209698");
        eq("√100000000000000000000000000000000000000", "10000000000000000000");
        eq("sqrt(0.0000000000000000000000000000000000000004)", "0.00000000000000000002");
    }
    @Test public void localizedDigits() {
        eq("۱۲+٣", "15");
    }
    @Test public void degreeMode() {
        ExpressionEngine degrees = new ExpressionEngine(ExpressionEngine.AngleUnit.DEG);
        assertEquals("1", degrees.evaluate("sin(90)").toPlainString());
        assertEquals("90", degrees.evaluate("asin(1)").toPlainString());
    }
    @Test public void factorialAndRemainder() {
        eq("5!", "120");
        eq("17%5", "2");
    }
    @Test public void integerPowersKeepDecimalPrecision() {
        eq("1.2^3", "1.728");
        eq("2^-3", "0.125");
    }
    @Test(expected = CalculatorException.class)
    public void divisionByZeroIsRejected() { engine.evaluate("8/0"); }
    @Test(expected = CalculatorException.class)
    public void negativeSquareRootIsRejectedInRealMode() { engine.evaluate("sqrt(-9)"); }
}
