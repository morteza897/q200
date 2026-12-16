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
        throw new UnsupportedOperationException("ریشه‌یابی دقیق فعلاً فقط برای چندجمله‌ای درجه یک و دو پیاده‌سازی شده است");
    }
}
