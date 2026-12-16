package ir.nightmath.calculator;
import org.junit.Test;
import java.math.BigDecimal;
import java.util.Arrays;
import static org.junit.Assert.*;
public class StatisticsTest {
 private Statistics stats(String... values) {
  BigDecimal[] a=new BigDecimal[values.length];
  for(int i=0;i<values.length;i++) a[i]=new BigDecimal(values[i]);
  return new Statistics(Arrays.asList(a));
 }
 @Test public void centralTendencyAndRange() {
  Statistics s=stats("1","2","2","5");
  assertEquals("2.5",s.mean().stripTrailingZeros().toPlainString());
  assertEquals("2",s.median().stripTrailingZeros().toPlainString());
  assertEquals("2",s.modes().get(0).stripTrailingZeros().toPlainString());
  assertEquals("4",s.range().stripTrailingZeros().toPlainString());
 }
 @Test public void populationVarianceAndStandardDeviation() {
  Statistics s=stats("1","2","3","4");
  assertEquals("1.25",s.variancePopulation().stripTrailingZeros().toPlainString());
  assertEquals("1.118033988749894848204586834365638",s.standardDeviationPopulation().toPlainString());
 }
}
