package ir.nightmath.calculator;

import org.junit.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.Assert.*;

public class PolynomialExpressionParserTest {
    private final PolynomialExpressionParser p = new PolynomialExpressionParser();

    @Test public void expands() {
        assertEquals("x^2 - 1", p.parse("(x+1)(x-1)").toExpression());
        assertEquals("2*x^3 + 3*x^2 - 5*x + 7", p.parse("2x^3+3x^2-5x+7").toExpression());
    }

    @Test public void calculus() {
        Polynomial q = p.parse("3x^3-2x+5");
        assertEquals("9*x^2 - 2", q.derivative().toExpression());
        assertEquals("0.75*x^4 - x^2 + 5*x", q.antiderivative(BigDecimal.ZERO).toExpression());
    }

    @Test public void cubicRoots() {
        List<BigDecimal> a = p.parseEquation("x^3-6x^2+11x-6=0").realRoots();
        assertEquals("cubic roots=" + a, 3, a.size());
        assertNear("1", a.get(0));
        assertNear("2", a.get(1));
        assertNear("3", a.get(2));
    }

    @Test public void quarticRoots() {
        List<BigDecimal> a = p.parseEquation("x^4-5x^2+4=0").realRoots();
        assertEquals("quartic roots=" + a, 4, a.size());
        assertNear("-2", a.get(0));
        assertNear("-1", a.get(1));
        assertNear("1", a.get(2));
        assertNear("2", a.get(3));
    }

    @Test public void repeatedRoots() {
        List<BigDecimal> r = p.parse("(x-2)^2*(x+1)").realRoots();
        assertEquals(2, r.size());
        assertNear("-1", r.get(0));
        assertNear("2", r.get(1));
    }

    @Test public void precedenceAndUnarySigns() {
        assertEquals("-x^2 + 4*x - 4", p.parse("-(x-2)^2").toExpression());
        assertEquals("x^2 + 2*x + 1", p.parse("(x+1)^2").toExpression());
        assertEquals("2*x", p.parse("2(x)").toExpression());
    }

    @Test public void localizedInputAndEquation() {
        assertEquals("2*x + 1", p.parse("۲x+۱").toExpression());
        assertEquals("x - 3", p.parseEquation("x+2=5").toExpression());
    }

    @Test public void constantPolynomial() {
        assertEquals("7", p.parse("3+4").toExpression());
        assertEquals("0", p.parse("x-x").toExpression());
    }

    @Test(expected = CalculatorException.class) public void rejectsFunctions() { p.parse("sin(x)"); }
    @Test(expected = CalculatorException.class) public void rejectsDivisionByX() { p.parse("1/x"); }
    @Test(expected = CalculatorException.class) public void rejectsNegativePower() { p.parse("x^-1"); }
    @Test(expected = CalculatorException.class) public void rejectsPowerAboveTwelve() { p.parse("x^13"); }
    @Test(expected = CalculatorException.class) public void rejectsMalformedParentheses() { p.parse("(x+1"); }
    @Test(expected = CalculatorException.class) public void rejectsMultipleEquals() { p.parseEquation("x=1=2"); }

    private void assertNear(String expected, BigDecimal actual) {
        assertTrue("expected " + expected + " but was " + actual,
                actual.subtract(new BigDecimal(expected)).abs().compareTo(new BigDecimal("1e-20")) < 0);
    }
}