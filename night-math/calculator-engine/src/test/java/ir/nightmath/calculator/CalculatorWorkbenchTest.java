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
        assertEquals("matrix product was " + CalculatorWorkbench.multiplyMatrices(a,b).get(0,0), 0, CalculatorWorkbench.multiplyMatrices(a,b).get(0,0).compareTo(new BigDecimal("4")));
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

    @Test public void exactFractionParserSupportsImplicitMultiplicationRootsAndFactorials() {
        FractionExpressionEngine fractions = new FractionExpressionEngine();
        assertEquals("3/2", fractions.evaluate("2(3/4)").toString());
        assertEquals("3/4", fractions.evaluate("√(9/16)").toString());
        assertEquals("9/10", fractions.evaluate("sqrt(81/100)").toString());
        assertEquals("6", fractions.evaluate("3!").toString());
        assertEquals("64", fractions.evaluate("2^3!").toString());
        assertEquals("1/2", fractions.evaluate("۲(۱/۴)").toString());
    }

    @Test(expected = CalculatorException.class)
    public void exactFractionParserRejectsNonPerfectSquareRoot() {
        new FractionExpressionEngine().evaluate("√(2)");
    }

    @Test public void expandedMatrixPolynomialAndStatisticsOperationsWork() {
        Matrix identity = CalculatorWorkbench.identityMatrix(2);
        assertEquals(0, CalculatorWorkbench.matrixTrace(identity).compareTo(new BigDecimal("2")));
        Matrix scaled = CalculatorWorkbench.scaleMatrix(identity, new BigDecimal("3"));
        assertEquals(0, scaled.get(1,1).compareTo(new BigDecimal("3")));
        Polynomial difference = CalculatorWorkbench.subtractPolynomials(
                Polynomial.of(5,4,3), Polynomial.of(2,1,1));
        assertEquals(new BigDecimal("3"), difference.coefficient(0));
        assertEquals(new BigDecimal("3"), difference.coefficient(1));
        assertEquals(new BigDecimal("2"), difference.coefficient(2));
    }

    @Test public void statisticsExposeQuartilesAndStandardDeviation() {
        Statistics s = CalculatorWorkbench.statistics(Arrays.asList(
                new BigDecimal("1"), new BigDecimal("2"),
                new BigDecimal("3"), new BigDecimal("4")));
        assertEquals(0, s.firstQuartile().compareTo(new BigDecimal("1.5")));
        assertEquals(0, s.thirdQuartile().compareTo(new BigDecimal("3.5")));
        assertEquals(0, s.standardDeviationPopulation().compareTo(
                new BigDecimal("1.118033988749894848204586834365638")));
        BigDecimal sampleDeviation = s.standardDeviationSample();
        BigDecimal expectedSampleDeviation = new BigDecimal("1.290994448735805628393088466594133");
        assertTrue("sample standard deviation was " + sampleDeviation,
                sampleDeviation.subtract(expectedSampleDeviation).abs()
                        .compareTo(new BigDecimal("1e-30")) < 0);
    }

    @Test public void percentageUsesStandardPostfixSemantics() {
        ExpressionEngine engine = new ExpressionEngine();
        assertEquals("0.5", engine.evaluate("50%").toPlainString());
        assertEquals("20", engine.evaluate("200*10%").toPlainString());
        assertEquals("1.5", engine.evaluate("50%+1").toPlainString());
        assertEquals("1/2", new FractionExpressionEngine().evaluate("50%").toString());
        assertEquals("1/4", new FractionExpressionEngine().evaluate("25%").toString());
        assertEquals("2", new FractionExpressionEngine().evaluate("17%5").toString());
    }

    @Test public void scientificFunctionsAndStoredVariablesEvaluate() {
        ExpressionEngine engine = new ExpressionEngine(ExpressionEngine.AngleUnit.DEG);
        assertEquals("90", engine.evaluate("asin(1)").toPlainString());
        assertEquals("5", engine.evaluate("abs(-5)").toPlainString());
        assertEquals("8", engine.evaluate("x^2", Collections.singletonMap("x", new BigDecimal("2.8284271247461903")))
                .getValue().setScale(0, java.math.RoundingMode.HALF_UP).toPlainString());
        assertEquals("2", engine.evaluate("floor(2.9)").toPlainString());
        assertEquals("3", engine.evaluate("ceil(2.1)").toPlainString());
    }

    @Test public void floorCeilAndRoundUseDecimalRoundingRules() {
        ExpressionEngine engine = new ExpressionEngine();
        assertEquals("-3", engine.evaluate("floor(-2.1)").toPlainString());
        assertEquals("-2", engine.evaluate("ceil(-2.1)").toPlainString());
        assertEquals("3", engine.evaluate("round(2.5)").toPlainString());
    }

    @Test(expected = CalculatorException.class)
    public void inverseSineRejectsValuesOutsideItsDomain() {
        new ExpressionEngine().evaluate("asin(2)");
    }

    @Test public void planeAndSolidGeometryFormulasAreAvailableOffline() {
        assertEquals(0, CalculatorWorkbench.circleArea(new BigDecimal("2"))
                .compareTo(new BigDecimal("12.56637061435917295385057353311801")));
        assertEquals(0, CalculatorWorkbench.rectangleArea(new BigDecimal("3"), new BigDecimal("4"))
                .compareTo(new BigDecimal("12")));
        assertEquals(0, CalculatorWorkbench.triangleAreaHeron(new BigDecimal("3"),
                new BigDecimal("4"), new BigDecimal("5")).compareTo(new BigDecimal("6")));
        assertEquals(0, CalculatorWorkbench.pythagoreanHypotenuse(new BigDecimal("3"),
                new BigDecimal("4")).compareTo(new BigDecimal("5")));
        assertEquals(0, CalculatorWorkbench.cuboidVolume(new BigDecimal("2"),
                new BigDecimal("3"), new BigDecimal("4")).compareTo(new BigDecimal("24")));
        assertEquals(0, CalculatorWorkbench.cylinderVolume(new BigDecimal("2"),
                new BigDecimal("3")).compareTo(new BigDecimal("37.69911184307751886155172059935403")));
        assertEquals(0, CalculatorWorkbench.regularPolygonInteriorAngleSum(5)
                .compareTo(new BigDecimal("540")));
    }

    @Test(expected = IllegalArgumentException.class)
    public void geometryRejectsImpossibleTriangle() {
        CalculatorWorkbench.triangleAreaHeron(new BigDecimal("1"),
                new BigDecimal("2"), new BigDecimal("9"));
    }

    @Test public void structuredEditorExpressionsEvaluateCorrectly() {
        ExpressionEngine engine = new ExpressionEngine();
        assertEquals("0.75", engine.evaluate("((3)/(4))").toPlainString());
        assertEquals("32", engine.evaluate("((2)^(5))").toPlainString());
        assertEquals("7", engine.evaluate("√(49)").toPlainString());
        assertEquals("2", engine.evaluate("((1+3)/(2))").toPlainString());
    }
    @Test public void cubicAndQuarticRealRootsAreSolvedNumerically() {
        List<BigDecimal> cubic = EquationSolver.solve(Polynomial.of(-6, 11, -6, 1));
        assertEquals(3, cubic.size());
        assertEquals(0, cubic.get(0).subtract(BigDecimal.ONE).abs().compareTo(new BigDecimal("1e-8")) < 0 ? 0 : 1);
        assertEquals(0, cubic.get(1).subtract(new BigDecimal("2")).abs().compareTo(new BigDecimal("1e-8")) < 0 ? 0 : 1);
        assertEquals(0, cubic.get(2).subtract(new BigDecimal("3")).abs().compareTo(new BigDecimal("1e-8")) < 0 ? 0 : 1);

        List<BigDecimal> quartic = EquationSolver.solve(Polynomial.of(4, 0, -5, 0, 1));
        assertEquals(4, quartic.size());
        assertEquals(-2.0, quartic.get(0).doubleValue(), 1e-8);
        assertEquals(-1.0, quartic.get(1).doubleValue(), 1e-8);
        assertEquals(1.0, quartic.get(2).doubleValue(), 1e-8);
        assertEquals(2.0, quartic.get(3).doubleValue(), 1e-8);
    }

    @Test public void cubicSolverKeepsRepeatedRealRootsAndRejectsHigherDegrees() {
        List<BigDecimal> roots = EquationSolver.solve(Polynomial.of(2, -3, 0, 1));
        assertEquals(2, roots.size());
        assertEquals(-2.0, roots.get(0).doubleValue(), 1e-8);
        assertEquals(1.0, roots.get(1).doubleValue(), 1e-8);
        try {
            EquationSolver.solve(Polynomial.of(1, 0, 0, 0, 0, 1));
            fail("degree five must be rejected explicitly");
        } catch (UnsupportedOperationException expected) {
            assertTrue(expected.getMessage().contains("چهار"));
        }
    }

}
