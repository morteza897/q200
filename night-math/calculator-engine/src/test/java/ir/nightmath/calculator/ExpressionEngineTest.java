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
    }
    @Test public void functionsAndConstants() {
        eq("sqrt(81)", "9");
        eq("abs(-7)", "7");
        eq("log(100)", "2");
        eq("sin(0)", "0");
    }
    @Test public void factorialAndRemainder() {
        eq("5!", "120");
        eq("17%5", "2");
    }
    @Test(expected = CalculatorException.class)
    public void divisionByZeroIsRejected() { engine.evaluate("8/0"); }
    @Test(expected = CalculatorException.class)
    public void negativeSquareRootIsRejectedInRealMode() { engine.evaluate("sqrt(-9)"); }
}
