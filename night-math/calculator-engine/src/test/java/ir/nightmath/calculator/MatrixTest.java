package ir.nightmath.calculator;
import org.junit.Test;
import java.math.BigDecimal;
import static org.junit.Assert.*;
public class MatrixTest {
 @Test public void additionAndMultiplication() {
  Matrix a=Matrix.of(new long[][]{{1,2},{3,4}});
  Matrix b=Matrix.of(new long[][]{{5,6},{7,8}});
  assertEquals("6",a.add(b).get(0,0).stripTrailingZeros().toPlainString());
  assertEquals("19",a.multiply(b).get(0,0).stripTrailingZeros().toPlainString());
 }
 @Test public void determinantAndInverse() {
  Matrix a=Matrix.of(new long[][]{{4,7},{2,6}});
  assertEquals("10",a.determinant().stripTrailingZeros().toPlainString());
  Matrix identity=a.multiply(a.inverse());
  assertEquals("1",identity.get(0,0).stripTrailingZeros().toPlainString());
  assertEquals("0",identity.get(0,1).stripTrailingZeros().toPlainString());
  assertEquals("1",identity.get(1,1).stripTrailingZeros().toPlainString());
 }
 @Test public void transpose() {
  Matrix t=Matrix.of(new long[][]{{1,2,3},{4,5,6}}).transpose();
  assertEquals(3,t.getRowCount()); assertEquals("4",t.get(0,1).toPlainString());
 }
 @Test(expected=ArithmeticException.class) public void singularMatrixHasNoInverse() {
  Matrix.of(new long[][]{{1,2},{2,4}}).inverse();
 }
}
