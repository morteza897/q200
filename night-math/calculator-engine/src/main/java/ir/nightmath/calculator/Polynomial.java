package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;

/** Univariate polynomial; coefficients are stored from constant term upward. */
public final class Polynomial {
    private final BigDecimal[] coefficients;
    public Polynomial(BigDecimal... values) {
        if(values==null || values.length==0) throw new IllegalArgumentException("حداقل یک ضریب لازم است");
        for(BigDecimal value:values)
            if(value==null) throw new IllegalArgumentException("ضریب نمی‌تواند تهی باشد");
        int last=values.length-1;
        while(last>0 && values[last].compareTo(BigDecimal.ZERO)==0) last--;
        coefficients=new BigDecimal[last+1];
        for(int i=0;i<=last;i++) coefficients[i]=values[i];
    }
    public static Polynomial of(long... values) {
        BigDecimal[] c=new BigDecimal[values.length];
        for(int i=0;i<values.length;i++) c[i]=BigDecimal.valueOf(values[i]);
        return new Polynomial(c);
    }
    public int degree(){return coefficients.length-1;}
    public BigDecimal coefficient(int power) {
        if(power<0) throw new IllegalArgumentException("توان نامعتبر است");
        return power<coefficients.length?coefficients[power]:BigDecimal.ZERO;
    }
    public BigDecimal evaluate(BigDecimal x) {
        BigDecimal result=BigDecimal.ZERO;
        for(int i=degree();i>=0;i--) result=result.multiply(x,ExpressionEngine.MC).add(coefficients[i],ExpressionEngine.MC);
        return result;
    }
    public Polynomial add(Polynomial other) {
        int n=Math.max(coefficients.length,other.coefficients.length);
        BigDecimal[] out=new BigDecimal[n];
        for(int i=0;i<n;i++) out[i]=coefficient(i).add(other.coefficient(i),ExpressionEngine.MC);
        return new Polynomial(out);
    }
    public Polynomial subtract(Polynomial other) {
        int n = Math.max(coefficients.length, other.coefficients.length);
        BigDecimal[] out = new BigDecimal[n];
        for (int i=0;i<n;i++) out[i] = coefficient(i).subtract(other.coefficient(i), ExpressionEngine.MC);
        return new Polynomial(out);
    }
    public Polynomial multiply(Polynomial other) {
        BigDecimal[] out=new BigDecimal[degree()+other.degree()+1];
        for(int i=0;i<out.length;i++) out[i]=BigDecimal.ZERO;
        for(int i=0;i<coefficients.length;i++) for(int j=0;j<other.coefficients.length;j++)
            out[i+j]=out[i+j].add(coefficients[i].multiply(other.coefficients[j],ExpressionEngine.MC),ExpressionEngine.MC);
        return new Polynomial(out);
    }
    public Polynomial derivative() {
        if(degree()==0) return new Polynomial(BigDecimal.ZERO);
        BigDecimal[] out=new BigDecimal[degree()];
        for(int i=1;i<coefficients.length;i++) out[i-1]=coefficients[i].multiply(BigDecimal.valueOf(i),ExpressionEngine.MC);
        return new Polynomial(out);
    }
    /** Returns an antiderivative with the requested constant term. */
    public Polynomial antiderivative(BigDecimal integrationConstant) {
        BigDecimal[] out=new BigDecimal[coefficients.length+1];
        out[0]=integrationConstant;
        for(int i=0;i<coefficients.length;i++)
            out[i+1]=coefficients[i].divide(BigDecimal.valueOf(i+1),ExpressionEngine.MC);
        return new Polynomial(out);
    }
    private static BigDecimal sqrtDecimal(BigDecimal value) {
        if (value.signum() < 0) throw new ArithmeticException("جذر منفی");
        if (value.signum() == 0) return BigDecimal.ZERO;
        int exponent = value.precision() - value.scale() - 1;
        BigDecimal guess = BigDecimal.ONE.scaleByPowerOfTen(Math.floorDiv(exponent, 2));
        for (int i = 0; i < 200; i++) {
            BigDecimal next = guess.add(value.divide(guess, ExpressionEngine.MC), ExpressionEngine.MC)
                    .divide(BigDecimal.valueOf(2), ExpressionEngine.MC);
            if (next.compareTo(guess) == 0) return next;
            guess = next;
        }
        return guess;
    }

    public List<BigDecimal> realRoots() {
        List<BigDecimal> roots=new ArrayList<BigDecimal>();
        if(degree()==0) return roots;
        if(degree()==1) {
            roots.add(coefficients[0].negate().divide(coefficients[1],ExpressionEngine.MC));
            return roots;
        }
        if(degree()==2) {
            BigDecimal a=coefficients[2], b=coefficients[1], c=coefficients[0];
            BigDecimal discriminant=b.multiply(b,ExpressionEngine.MC)
                    .subtract(BigDecimal.valueOf(4).multiply(a,ExpressionEngine.MC).multiply(c,ExpressionEngine.MC),ExpressionEngine.MC);
            if(discriminant.signum()<0) return roots;
            BigDecimal sqrt=sqrtDecimal(discriminant);
            BigDecimal denominator=BigDecimal.valueOf(2).multiply(a,ExpressionEngine.MC);
            BigDecimal r1=b.negate().subtract(sqrt,ExpressionEngine.MC).divide(denominator,ExpressionEngine.MC);
            BigDecimal r2=b.negate().add(sqrt,ExpressionEngine.MC).divide(denominator,ExpressionEngine.MC);
            roots.add(r1);
            if(r1.compareTo(r2)!=0) roots.add(r2);
            return roots;
        }
        if(degree()>4)
            throw new UnsupportedOperationException("ریشه‌یابی چندجمله‌ای تا درجهٔ چهار پشتیبانی می‌شود");
        return approximateRoots();
    }
    /**
     * Numerical real-root isolation for cubics and quartics.
     * Results are approximations (double precision), unlike the exact quadratic path.
     * Derivative roots split the Cauchy-bounded domain into monotone intervals;
     * checking critical points also retains even-multiplicity roots.
     */
    private List<BigDecimal> approximateRoots() {
        double[] c=new double[coefficients.length];
        double scale=0.0;
        for(int i=0;i<c.length;i++) { c[i]=coefficients[i].doubleValue(); scale=Math.max(scale,Math.abs(c[i])); }
        if(!Double.isFinite(scale)) throw new ArithmeticException("ضرایب خارج از محدودهٔ محاسبات عددی هستند");
        List<Double> found=realRootsOf(c);
        List<BigDecimal> result=new ArrayList<BigDecimal>();
        for(Double root:found) result.add(BigDecimal.valueOf(root));
        return result;
    }

    private static List<Double> realRootsOf(double[] c) {
        List<Double> roots=new ArrayList<Double>();
        int degree=c.length-1;
        while(degree>0 && c[degree]==0.0) degree--;
        if(degree==0) return roots;
        if(degree==1) {
            roots.add(-c[0]/c[1]);
            return roots;
        }
        double lead=Math.abs(c[degree]), bound=1.0;
        for(int i=0;i<degree;i++) bound=Math.max(bound,1.0+Math.abs(c[i])/lead);
        double[] derivative=new double[degree];
        for(int i=1;i<=degree;i++) derivative[i-1]=i*c[i];
        List<Double> critical=realRootsOf(derivative);
        List<Double> cuts=new ArrayList<Double>();
        cuts.add(-bound);
        for(double x:critical) if(x>-bound && x<bound) cuts.add(x);
        cuts.add(bound);
        java.util.Collections.sort(cuts);
        double norm=0.0;
        for(double v:c) norm+=Math.abs(v)*Math.pow(Math.max(1.0,bound),degree);
        double valueTolerance=1e-10*Math.max(1.0,norm);
        for(double x:critical) {
            if(x>=-bound && x<=bound && Math.abs(evaluateDouble(c,degree,x))<=valueTolerance)
                addUnique(roots,x);
        }
        for(int i=0;i<cuts.size()-1;i++) {
            double left=cuts.get(i), right=cuts.get(i+1);
            double fl=evaluateDouble(c,degree,left), fr=evaluateDouble(c,degree,right);
            if(Math.abs(fl)<=valueTolerance) addUnique(roots,left);
            if(Math.abs(fr)<=valueTolerance) addUnique(roots,right);
            if(!Double.isFinite(fl)||!Double.isFinite(fr)||fl==0.0||fr==0.0||Math.signum(fl)==Math.signum(fr)) continue;
            for(int iteration=0;iteration<160;iteration++) {
                double mid=left+(right-left)/2.0;
                double fm=evaluateDouble(c,degree,mid);
                if(fm==0.0 || Math.abs(right-left)<=1e-12*Math.max(1.0,Math.abs(mid))) { left=right=mid; break; }
                if(Math.signum(fl)==Math.signum(fm)) { left=mid; fl=fm; } else { right=mid; fr=fm; }
            }
            addUnique(roots,left+(right-left)/2.0);
        }
        java.util.Collections.sort(roots);
        return roots;
    }

    private static double evaluateDouble(double[] c,int degree,double x) {
        double value=c[degree];
        for(int i=degree-1;i>=0;i--) value=value*x+c[i];
        return value;
    }
    private static void addUnique(List<Double> roots,double value) {
        if(!Double.isFinite(value)) return;
        for(double root:roots) if(Math.abs(root-value)<=1e-8*Math.max(1.0,Math.abs(value))) return;
        roots.add(value);
    }

}
