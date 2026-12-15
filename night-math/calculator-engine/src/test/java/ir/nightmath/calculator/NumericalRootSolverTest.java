package ir.nightmath.calculator;
import org.junit.Test;
import static org.junit.Assert.*;
public class NumericalRootSolverTest {
 @Test public void bisectionFindsSquareRootTwo() {
  double root=NumericalRootSolver.bisection(x->x*x-2,0,2,1e-10,200);
  assertEquals(Math.sqrt(2),root,1e-9);
 }
 @Test(expected=IllegalArgumentException.class) public void requiresSignChange() {
  NumericalRootSolver.bisection(x->x*x+1,-1,1,1e-8,100);
 }
}
