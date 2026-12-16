package ir.nightmath.calculator;

import org.junit.Test;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

public class CalculatorWorkbenchTest {
    @Test public void sharedFacadeEvaluatesVariablesAndExactFractions() {
        assertEquals("24", CalculatorWorkbench.evaluate("x^2+2x", ExpressionEngine.AngleUnit.RAD,
                Collections.singletonMap("x", new BigDecimal("4"))));
        assertEquals("3/2", CalculatorWorkbench.evaluateExactFraction("(1/2)+(1/1)").toString());
    }

    @Test public void sharedFacadeSupportsMatrixAndComplexOperations() {
        Matrix a = Matrix.of(new long[][]{{1,2},{3,4}});
        Matrix b = Matrix.of(new long[][]{{2,0},{1,2}});
        assertEquals("determinant was " + CalculatorWorkbench.determinant(a), 0, CalculatorWorkbench.determinant(a).compareTo(new BigDecimal("-2")));
        assertEquals(0, CalculatorWorkbench.multiplyMatrices(a,b).get(0,0).compareTo(new BigDecimal("4")));
        String complexSum = CalculatorWorkbench.addComplex(
                ComplexNumber.of(1,2), ComplexNumber.of(3,4)).toString();
        assertEquals("complex sum was " + complexSum, "4 + 6i", complexSum);
    }

    @Test public void symbolicPolynomialAndInequalityToolsAreExposed() {
        Polynomial p = Polynomial.of(-1,0,1);
        assertEquals(new BigDecimal("2"), CalculatorWorkbench.derivative(p).coefficient(1));
        assertEquals(2, CalculatorWorkbench.solveRealPolynomial(p).size());
        assertEquals(1, CalculatorWorkbench.solvePolynomialInequality(
                p, InequalitySolver.Relation.LE).size());
    }

    @Test public void numericCalculusAndGraphUseTheSameExpressionParser() {
        ExpressionEngine engine = new ExpressionEngine();
        assertEquals(6.0, CalculatorWorkbench.numericalDerivative(engine, "x^2", 3, 0.0001), 0.001);
        assertEquals(2.0, CalculatorWorkbench.numericalIntegral(engine, "x", 0, 2, 100), 0.000001);
        List<GraphSampler.Point> points = CalculatorWorkbench.graph(engine, "x^2", -1, 1, 3);
        assertEquals(3, points.size());
        assertEquals(0.0, points.get(1).getY(), 0.000001);
    }

    @Test public void parserHandlesPersianDigitsImplicitMultiplicationAndRadicals() {
        ExpressionEngine engine = new ExpressionEngine();
        assertEquals("14", engine.evaluate("۲(۳+۴)").toPlainString());
        assertEquals("5", engine.evaluate("√(۲۵)").toPlainString());
        assertEquals(6.0, new ExpressionEngine(ExpressionEngine.AngleUnit.DEG).evaluate("2sin(30)+5").getValue().doubleValue(), 1e-12);
    }

    @Test public void exactFractionEngineKeepsResultsReduced() {
        assertEquals("1/3", CalculatorWorkbench.evaluateExactFraction("(1/6)+(1/6)").toString());
        assertEquals("9/4", CalculatorWorkbench.evaluateExactFraction("(3/2)^2").toString());
    }

    @Test(expected = CalculatorException.class)
    public void divisionByZeroIsRejected() {
        new ExpressionEngine().evaluate("5/(2-2)");
    }

    @Test public void statisticsAreAvailableOffline() {
        Statistics s = CalculatorWorkbench.statistics(Arrays.asList(
                new BigDecimal("1"), new BigDecimal("2"), new BigDecimal("2"), new BigDecimal("3")));
        assertEquals(new BigDecimal("2"), s.median());
        assertEquals(new BigDecimal("2"), s.modes().get(0));
    }
}
