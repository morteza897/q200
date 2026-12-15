package ir.nightmath.calculator;
import org.junit.Test;
import java.math.BigDecimal;
import static org.junit.Assert.*;
public class EquationSolverTest {
 @Test public void solvesLinearEquation() {
  assertEquals("-2",EquationSolver.solveLinear(BigDecimal.valueOf(3),BigDecimal.valueOf(6)).get(0).stripTrailingZeros().toPlainString());
 }
 @Test public void solvesQuadraticEquation() {
  assertEquals(2,EquationSolver.solveQuadratic(BigDecimal.ONE,BigDecimal.ZERO,BigDecimal.valueOf(-4)).size());
 }
 @Test public void fallsBackToLinearWhenLeadingCoefficientIsZero() {
  assertEquals("2",EquationSolver.solveQuadratic(BigDecimal.ZERO,BigDecimal.ONE,BigDecimal.valueOf(-2)).get(0).stripTrailingZeros().toPlainString());
 }
}
