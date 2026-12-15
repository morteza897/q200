package ir.nightmath.calculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Samples a user-supplied local function for an offline graph renderer. */
public final class GraphSampler {
    public interface Function { double apply(double x); }
    public static final class Point {
        private final double x,y;
        Point(double x,double y){this.x=x;this.y=y;}
        public double getX(){return x;}
        public double getY(){return y;}
        public boolean isFinite(){return !Double.isNaN(y)&&!Double.isInfinite(y);}
    }
    private GraphSampler() {}
    public static List<Point> sample(Function function,double minX,double maxX,int sampleCount) {
        if(function==null) throw new IllegalArgumentException("تابع لازم است");
        if(Double.isNaN(minX)||Double.isNaN(maxX)||Double.isInfinite(minX)||Double.isInfinite(maxX)||minX>=maxX)
            throw new IllegalArgumentException("بازه نمودار نامعتبر است");
        if(sampleCount<2||sampleCount>10000) throw new IllegalArgumentException("تعداد نمونه باید بین 2 و 10000 باشد");
        List<Point> points=new ArrayList<Point>(sampleCount);
        double step=(maxX-minX)/(sampleCount-1);
        for(int i=0;i<sampleCount;i++) {
            double x=(i==sampleCount-1)?maxX:minX+i*step;
            double y;
            try { y=function.apply(x); }
            catch(RuntimeException ex) { y=Double.NaN; }
            if(Double.isInfinite(y)) y=Double.NaN;
            points.add(new Point(x,y));
        }
        return Collections.unmodifiableList(points);
    }
}
