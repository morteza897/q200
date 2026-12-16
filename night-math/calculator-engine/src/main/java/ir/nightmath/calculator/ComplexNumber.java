package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.MathContext;

/** Immutable complex number using BigDecimal components. */
public final class ComplexNumber {
    private final BigDecimal real;
    private final BigDecimal imaginary;
    public ComplexNumber(BigDecimal real, BigDecimal imaginary) {
        if(real==null || imaginary==null) throw new IllegalArgumentException("اجزای عدد مختلط الزامی هستند");
        this.real=real; this.imaginary=imaginary;
    }
    public static ComplexNumber of(long real,long imaginary) {
        return new ComplexNumber(BigDecimal.valueOf(real),BigDecimal.valueOf(imaginary));
    }
    public BigDecimal getReal(){return real;}
    public BigDecimal getImaginary(){return imaginary;}
    public ComplexNumber add(ComplexNumber z){
        return new ComplexNumber(real.add(z.real,ExpressionEngine.MC),imaginary.add(z.imaginary,ExpressionEngine.MC));
    }
    public ComplexNumber subtract(ComplexNumber z){
        return new ComplexNumber(real.subtract(z.real,ExpressionEngine.MC),imaginary.subtract(z.imaginary,ExpressionEngine.MC));
    }
    public ComplexNumber multiply(ComplexNumber z){
        BigDecimal r=real.multiply(z.real,ExpressionEngine.MC).subtract(imaginary.multiply(z.imaginary,ExpressionEngine.MC),ExpressionEngine.MC);
        BigDecimal i=real.multiply(z.imaginary,ExpressionEngine.MC).add(imaginary.multiply(z.real,ExpressionEngine.MC),ExpressionEngine.MC);
        return new ComplexNumber(r,i);
    }
    public ComplexNumber divide(ComplexNumber z){
        BigDecimal denominator=z.real.multiply(z.real,ExpressionEngine.MC).add(z.imaginary.multiply(z.imaginary,ExpressionEngine.MC),ExpressionEngine.MC);
        if(denominator.signum()==0) throw new ArithmeticException("تقسیم بر صفر مختلط مجاز نیست");
        BigDecimal r=real.multiply(z.real,ExpressionEngine.MC).add(imaginary.multiply(z.imaginary,ExpressionEngine.MC),ExpressionEngine.MC).divide(denominator,ExpressionEngine.MC);
        BigDecimal i=imaginary.multiply(z.real,ExpressionEngine.MC).subtract(real.multiply(z.imaginary,ExpressionEngine.MC),ExpressionEngine.MC).divide(denominator,ExpressionEngine.MC);
        return new ComplexNumber(r,i);
    }
    public ComplexNumber conjugate(){return new ComplexNumber(real,imaginary.negate());}
    public BigDecimal normSquared(){
        return real.multiply(real,ExpressionEngine.MC).add(imaginary.multiply(imaginary,ExpressionEngine.MC),ExpressionEngine.MC);
    }
    public BigDecimal magnitude(){
        BigDecimal value=normSquared();
        if(value.signum()==0) return BigDecimal.ZERO;
        int exponent=value.precision()-value.scale()-1;
        BigDecimal guess=BigDecimal.ONE.scaleByPowerOfTen(Math.floorDiv(exponent,2));
        for(int i=0;i<200;i++) {
            BigDecimal next=guess.add(value.divide(guess,ExpressionEngine.MC),ExpressionEngine.MC)
                    .divide(BigDecimal.valueOf(2),ExpressionEngine.MC);
            if(next.compareTo(guess)==0) return next.round(ExpressionEngine.MC);
            guess=next;
        }
        return guess.round(ExpressionEngine.MC);
    }
    @Override public String toString(){
        if(imaginary.signum()==0) return real.stripTrailingZeros().toPlainString();
        if(real.signum()==0) return imaginary.stripTrailingZeros().toPlainString()+"i";
        String sign=imaginary.signum()<0?" - ":" + ";
        return real.stripTrailingZeros().toPlainString()+sign+imaginary.abs().stripTrailingZeros().toPlainString()+"i";
    }
}
