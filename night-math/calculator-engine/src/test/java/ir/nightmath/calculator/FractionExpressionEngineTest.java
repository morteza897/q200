package ir.nightmath.calculator;

import org.junit.Test;
import static org.junit.Assert.*;

public class FractionExpressionEngineTest {
    private final FractionExpressionEngine engine = new FractionExpressionEngine();

    @Test public void exactFractionArithmetic() {
        assertEquals("5/6", engine.evaluate("1/2+1/3").toString());
        assertEquals("1/6", engine.evaluate("1/2-1/3").toString());
        assertEquals("1/6", engine.evaluate("1/2*1/3").toString());
        assertEquals("3/2", engine.evaluate("(1/2)/(1/3)").toString());
    }
    @Test public void parenthesesAndPowers() {
        assertEquals("9/4", engine.evaluate("(1+1/2)^2").toString());
        assertEquals("1/8", engine.evaluate("(1/2)^3").toString());
        assertEquals("2", engine.evaluate("(1/2)^-1").toString());
    }
    @Test public void decimalsConvertToExactFractions() {
        assertEquals("1/4", engine.evaluate("0.25").toString());
        assertEquals("5/4", engine.evaluate("1.25").toString());
    }
    @Test public void localizedDigits() {
        assertEquals("5/6", engine.evaluate("۱/۲+١/٣").toString());
    }
    @Test public void implicitMultiplication() {
        assertEquals("6", engine.evaluate("2(1+2)").toString());
        assertEquals("12", engine.evaluate("3(2+2)").toString());
    }
    @Test public void exactSquareRoots() {
        assertEquals("3/4", engine.evaluate("√(9/16)").toString());
        assertEquals("5", engine.evaluate("√25").toString());
    }
    @Test public void factorial() {
        assertEquals("120", engine.evaluate("5!").toString());
    }
    @Test public void integerRemainder() {
        assertEquals("1", engine.evaluate("7%3").toString());
    }
    @Test(expected = ArithmeticException.class) public void rejectsDivisionByZero() {
        engine.evaluate("1/0");
    }
    @Test(expected = CalculatorException.class) public void rejectsIrrationalExactRoot() {
        engine.evaluate("√2");
    }
}
