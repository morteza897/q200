package ir.nightmath.calculator;

/** Bracketing root solver for continuous real functions. */
public final class NumericalRootSolver {
    private NumericalRootSolver() {}

    /** Bisection method; the function values at the endpoints must have opposite signs. */
    public static double bisection(GraphSampler.Function f,double left,double right,
                                   double tolerance,int maxIterations) {
        if(f==null) throw new IllegalArgumentException("تابع لازم است");
        if(!finite(left)||!finite(right)||left>=right) throw new IllegalArgumentException("بازه ریشه‌یابی نامعتبر است");
        if(!finite(tolerance)||tolerance<=0) throw new IllegalArgumentException("دقت باید مثبت باشد");
        if(maxIterations<1||maxIterations>100000) throw new IllegalArgumentException("تعداد تکرار نامعتبر است");
        double fl=f.apply(left), fr=f.apply(right);
        requireFinite(fl); requireFinite(fr);
        if(fl==0) return left;
        if(fr==0) return right;
        if((fl>0)==(fr>0)) throw new IllegalArgumentException("مقادیر تابع در دو سر بازه باید علامت مخالف داشته باشند");
        for(int i=0;i<maxIterations;i++) {
            double mid=left+(right-left)/2.0;
            double fm=f.apply(mid);
            requireFinite(fm);
            if(fm==0 || Math.abs(right-left)/2.0<=tolerance) return mid;
            if((fl>0)==(fm>0)) { left=mid; fl=fm; }
            else { right=mid; fr=fm; }
        }
        throw new ArithmeticException("روش دونیم‌سازی در تعداد تکرار تعیین‌شده همگرا نشد");
    }
    private static boolean finite(double x){return !Double.isNaN(x)&&!Double.isInfinite(x);}
    private static void requireFinite(double x){
        if(!finite(x)) throw new ArithmeticException("تابع در بازه ریشه‌یابی مقدار متناهی ندارد");
    }
}
