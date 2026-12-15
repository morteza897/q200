package ir.nightmath.calculator;
import org.junit.Test;
import java.math.BigDecimal;
import java.util.Collections;
import static org.junit.Assert.*;
public class ExpressionVariableTest {
 @Test public void evaluatesNamedVariablesAndImplicitProducts() {
  ExpressionEngine e=new ExpressionEngine();
  assertEquals("16",e.evaluate("x^2+2x+1",Collections.singletonMap("x",BigDecimal.valueOf(3))).toPlainString());
 }
 @Test public void supportsMoreThanOneVariable() {
  java.util.Map<String,BigDecimal> v=new java.util.HashMap<String,BigDecimal>();
  v.put("x",BigDecimal.valueOf(4)); v.put("y",BigDecimal.valueOf(5));
  assertEquals("20",new ExpressionEngine().evaluate("x*y",v).toPlainString());
 }
 @Test public void graphFunctionUsesSharedParser() {
  ExpressionFunction f=new ExpressionFunction("x^2+1");
  assertEquals(10,f.apply(3),1e-12);
 }
 @Test(expected=CalculatorException.class) public void rejectsUnknownVariable() {
  new ExpressionEngine().evaluate("x+1");
 }
}
