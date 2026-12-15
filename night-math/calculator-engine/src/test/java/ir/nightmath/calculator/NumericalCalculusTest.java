package ir.nightmath.calculator;
import org.junit.Test;
import static org.junit.Assert.*;
public class NumericalCalculusTest {
 @Test public void centralDifferenceDerivative() {
  double d=NumericalCalculus.derivative(x->x*x,3,0.0001);
  assertEquals(6,d,1e-6);
 }
 @Test public void simpsonIntegration() {
  assertEquals(1.0/3.0,NumericalCalculus.integrateSimpson(x->x*x,0,1,100),1e-10);
 }
 @Test(expected=IllegalArgumentException.class) public void simpsonRequiresEvenIntervals() {
  NumericalCalculus.integrateSimpson(x->x,0,1,9);
 }
}
