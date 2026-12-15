package ir.nightmath.calculator;
import org.junit.Test;
import java.math.BigDecimal;
import static org.junit.Assert.*;
public class PolynomialTest {
 @Test public void evaluatesAndCombines() {
  Polynomial p=Polynomial.of(1,2,1);
  assertEquals("9",p.evaluate(BigDecimal.valueOf(2)).stripTrailingZeros().toPlainString());
  assertEquals("2",p.add(Polynomial.of(1,0)).coefficient(1).toPlainString());
  assertEquals("1",Polynomial.of(1,1).multiply(Polynomial.of(1,1)).coefficient(2).toPlainString());
 }
 @Test public void derivativeAndAntiderivative() {
  Polynomial p=Polynomial.of(3,2,1);
  assertEquals("6",p.derivative().evaluate(BigDecimal.valueOf(2)).stripTrailingZeros().toPlainString());
  assertEquals("3",p.antiderivative(BigDecimal.ZERO).derivative().coefficient(0).toPlainString());
 }
 @Test public void rootsLinearAndQuadratic() {
  assertEquals(1,Polynomial.of(-4,2).realRoots().size());
  assertEquals("-2",Polynomial.of(-2, 1, 1).realRoots().get(0).stripTrailingZeros().toPlainString());
  assertEquals("1",Polynomial.of(-2, 1, 1).realRoots().get(1).stripTrailingZeros().toPlainString());
 }
 @Test public void quadraticIrrationalRootsKeepEnginePrecision() {
  java.util.List<BigDecimal> roots=Polynomial.of(-2,0,1).realRoots();
  assertEquals("-1.414213562373095048801688724209698",roots.get(0).toPlainString());
  assertEquals("1.414213562373095048801688724209698",roots.get(1).toPlainString());
 }
}

