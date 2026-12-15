package ir.nightmath.calculator;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;
public class GraphSamplerTest {
 @Test public void samplesFunctionAcrossRange() {
  List<GraphSampler.Point> p=GraphSampler.sample(new GraphSampler.Function(){public double apply(double x){return x*x;}},-1,1,3);
  assertEquals(3,p.size()); assertEquals(0,p.get(1).getX(),1e-12); assertEquals(0,p.get(1).getY(),1e-12);
 }
 @Test public void marksUndefinedPointsAsGaps() {
  List<GraphSampler.Point> p=GraphSampler.sample(new GraphSampler.Function(){public double apply(double x){return 1/x;}},-1,1,3);
  assertFalse(p.get(1).isFinite());
 }
 @Test(expected=IllegalArgumentException.class) public void rejectsInvalidRange() {
  GraphSampler.sample(x->x,1,-1,10);
 }
}
