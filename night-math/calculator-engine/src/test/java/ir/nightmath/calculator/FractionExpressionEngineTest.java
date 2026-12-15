package ir.nightmath.calculator;
import org.junit.Test;
import static org.junit.Assert.*;
public class FractionExpressionEngineTest {
 private final FractionExpressionEngine engine=new FractionExpressionEngine();
 @Test public void exactFractionArithmetic() {
  assertEquals("5/6",engine.evaluate("1/2+1/3").toString());
  assertEquals("1/6",engine.evaluate("1/2-1/3").toString());
  assertEquals("1/6",engine.evaluate("1/2*1/3").toString());
  assertEquals("3/2",engine.evaluate("(1/2)/(1/3)").toString());
 }
 @Test public void parenthesesAndPowers() {
  assertEquals("9/4",engine.evaluate("(1+1/2)^2").toString());
  assertEquals("1/8",engine.evaluate("(1/2)^3").toString());
  assertEquals("2",engine.evaluate("(1/2)^-1").toString());
 }
 @Test public void decimalsConvertToExactFractions() {
  assertEquals("1/4",engine.evaluate("0.25").toString());
  assertEquals("5/4",engine.evaluate("1.25").toString());
 }
 @Test public void localizedDigits() {
  assertEquals("5/6",engine.evaluate("۱/۲+١/٣").toString());
 }
 @Test(expected=ArithmeticException.class) public void rejectsDivisionByZero() {
  engine.evaluate("1/0");
 }
}
