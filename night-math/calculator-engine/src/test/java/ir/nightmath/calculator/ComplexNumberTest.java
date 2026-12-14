package ir.nightmath.calculator;
import org.junit.Test;
import static org.junit.Assert.*;
public class ComplexNumberTest {
 @Test public void basicOperations(){
  ComplexNumber a=ComplexNumber.of(1,2), b=ComplexNumber.of(3,4);
  assertEquals("4 + 6i",a.add(b).toString());
  assertEquals("-5 + 10i",a.multiply(b).toString());
  assertEquals("0.44 + 0.08i",a.divide(b).toString());
 }
 @Test public void conjugateAndMagnitude(){
  ComplexNumber z=ComplexNumber.of(3,4);
  assertEquals("3 - 4i",z.conjugate().toString());
  assertEquals("5",z.magnitude().stripTrailingZeros().toPlainString());
 }
 @Test(expected=ArithmeticException.class) public void rejectsDivisionByZero(){
  ComplexNumber.of(1,1).divide(ComplexNumber.of(0,0));
 }
}
