package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Descriptive statistics for a finite non-empty data set. */
public final class Statistics {
    private final List<BigDecimal> data;
    public Statistics(List<BigDecimal> values) {
        if(values==null || values.isEmpty()) throw new IllegalArgumentException("داده‌ها نباید خالی باشند");
        data=new ArrayList<BigDecimal>(values.size());
        for(BigDecimal v:values) {
            if(v==null) throw new IllegalArgumentException("داده نمی‌تواند تهی باشد");
            data.add(v);
        }
    }
    public int count(){return data.size();}
    public BigDecimal sum(){
        BigDecimal s=BigDecimal.ZERO;
        for(BigDecimal x:data) s=s.add(x,ExpressionEngine.MC);
        return s;
    }
    public BigDecimal mean(){return sum().divide(BigDecimal.valueOf(count()),ExpressionEngine.MC);}
    public BigDecimal median(){
        List<BigDecimal> sorted=new ArrayList<BigDecimal>(data);
        Collections.sort(sorted);
        int n=sorted.size();
        if(n%2==1) return sorted.get(n/2);
        return sorted.get(n/2-1).add(sorted.get(n/2),ExpressionEngine.MC).divide(BigDecimal.valueOf(2),ExpressionEngine.MC);
    }
    public BigDecimal min(){return Collections.min(data);}
    public BigDecimal max(){return Collections.max(data);}
    public BigDecimal range(){return max().subtract(min(),ExpressionEngine.MC);}
    public BigDecimal variancePopulation(){
        BigDecimal avg=mean(), total=BigDecimal.ZERO;
        for(BigDecimal x:data) {
            BigDecimal d=x.subtract(avg,ExpressionEngine.MC);
            total=total.add(d.multiply(d,ExpressionEngine.MC),ExpressionEngine.MC);
        }
        return total.divide(BigDecimal.valueOf(count()),ExpressionEngine.MC);
    }
    public BigDecimal varianceSample(){
        if(count()<2) throw new IllegalStateException("واریانس نمونه حداقل به دو داده نیاز دارد");
        BigDecimal avg=mean(), total=BigDecimal.ZERO;
        for(BigDecimal x:data) {
            BigDecimal d=x.subtract(avg,ExpressionEngine.MC);
            total=total.add(d.multiply(d,ExpressionEngine.MC),ExpressionEngine.MC);
        }
        return total.divide(BigDecimal.valueOf(count()-1),ExpressionEngine.MC);
    }
    public BigDecimal standardDeviationPopulation() {
        return sqrt(variancePopulation());
    }
    public BigDecimal standardDeviationSample() {
        return sqrt(varianceSample());
    }
    public BigDecimal firstQuartile() {
        return quartile(true);
    }
    public BigDecimal thirdQuartile() {
        return quartile(false);
    }
    private BigDecimal quartile(boolean lowerHalf) {
        if (count() < 2) throw new IllegalStateException("چارک‌ها حداقل به دو داده نیاز دارند");
        List<BigDecimal> sorted = new ArrayList<BigDecimal>(data);
        Collections.sort(sorted);
        int middle = sorted.size() / 2;
        List<BigDecimal> half = lowerHalf
                ? sorted.subList(0, middle)
                : sorted.subList((sorted.size() + 1) / 2, sorted.size());
        int n = half.size();
        if (n == 0) throw new IllegalStateException("محاسبه چارک ممکن نیست");
        if (n % 2 == 1) return half.get(n / 2);
        return half.get(n / 2 - 1).add(half.get(n / 2), ExpressionEngine.MC)
                .divide(BigDecimal.valueOf(2), ExpressionEngine.MC);
    }
    private BigDecimal sqrt(BigDecimal value) {
        if (value.signum() == 0) return BigDecimal.ZERO;
        BigDecimal guess = BigDecimal.ONE.scaleByPowerOfTen(
                Math.floorDiv(value.precision() - value.scale() - 1, 2));
        for (int i=0;i<200;i++) {
            BigDecimal next = guess.add(value.divide(guess, ExpressionEngine.MC), ExpressionEngine.MC)
                    .divide(BigDecimal.valueOf(2), ExpressionEngine.MC);
            if (next.compareTo(guess) == 0) return next;
            guess = next;
        }
        return guess;
    }
    public List<BigDecimal> modes(){
        Map<BigDecimal,Integer> frequencies=new LinkedHashMap<BigDecimal,Integer>();
        int maxFrequency=0;
        for(BigDecimal x:data) {
            BigDecimal key=x.stripTrailingZeros();
            int f=frequencies.containsKey(key)?frequencies.get(key)+1:1;
            frequencies.put(key,f);
            if(f>maxFrequency) maxFrequency=f;
        }
        List<BigDecimal> result=new ArrayList<BigDecimal>();
        if(maxFrequency==1) return result;
        for(Map.Entry<BigDecimal,Integer> e:frequencies.entrySet())
            if(e.getValue()==maxFrequency) result.add(e.getKey());
        return result;
    }
}
