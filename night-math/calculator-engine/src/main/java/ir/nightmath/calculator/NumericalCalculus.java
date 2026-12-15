package ir.nightmath.calculator;

/** Numerical calculus utilities for functions that can be evaluated locally. */
public final class NumericalCalculus {
    private NumericalCalculus() {}

    /** Central-difference derivative approximation. */
    public static double derivative(GraphSampler.Function f,double x,double h) {
        requireFunction(f);
        if(!finite(x)||!finite(h)||h<=0) throw new IllegalArgumentException("گام مشتق باید مثبت و محدود باشد");
        double left=f.apply(x-h), right=f.apply(x+h);
        requireFinite(left); requireFinite(right);
        return (right-left)/(2*h);
    }

    /** Composite Simpson integration; interval count must be positive and even. */
    public static double integrateSimpson(GraphSampler.Function f,double a,double b,int intervals) {
        requireFunction(f);
        if(!finite(a)||!finite(b)||a>=b) throw new IllegalArgumentException("بازه انتگرال نامعتبر است");
        if(intervals<2||intervals>100000||intervals%2!=0)
            throw new IllegalArgumentException("تعداد بازه‌های سیمپسون باید زوج و بین 2 تا 100000 باشد");
        double h=(b-a)/intervals;
        double sum=f.apply(a)+f.apply(b);
        requireFinite(sum);
        for(int i=1;i<intervals;i++) {
            double y=f.apply(a+i*h);
            requireFinite(y);
            sum+=(i%2==0?2:4)*y;
        }
        double result=sum*h/3.0;
        requireFinite(result);
        return result;
    }

    private static void requireFunction(GraphSampler.Function f) {
        if(f==null) throw new IllegalArgumentException("تابع لازم است");
    }
    private static boolean finite(double x) { return !Double.isNaN(x)&&!Double.isInfinite(x); }
    private static void requireFinite(double x) {
        if(!finite(x)) throw new ArithmeticException("تابع در این نقطه مقدار حقیقی متناهی ندارد");
    }
}
