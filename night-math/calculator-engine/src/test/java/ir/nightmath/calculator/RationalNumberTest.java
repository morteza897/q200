package ir.nightmath.calculator;
import org.junit.Test;
import static org.junit.Assert.*;
public class RationalNumberTest {
 @Test public void normalizesSignAndFactors() { assertEquals("-2/3", RationalNumber.of(4,-6).toString()); }
 @Test public void exactArithmetic() {
  assertEquals("5/6", RationalNumber.of(1,2).add(RationalNumber.of(1,3)).toString());
  assertEquals("1/6", RationalNumber.of(1,2).subtract(RationalNumber.of(1,3)).toString());
  assertEquals("1/6", RationalNumber.of(2,3).multiply(RationalNumber.of(1,4)).toString());
  assertEquals("2", RationalNumber.of(2,3).divide(RationalNumber.of(1,3)).toString());
 }
 @Test(expected=ArithmeticException.class) public void rejectsZeroDenominator() { RationalNumber.of(1,0); }
 @Test public void integerHasNoDenominator() { assertEquals("7", RationalNumber.of(21,3).toString()); }
}
