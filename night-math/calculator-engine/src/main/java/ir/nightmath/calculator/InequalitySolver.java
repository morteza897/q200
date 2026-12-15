package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Solves real polynomial inequalities of degree at most two by a sign chart. */
public final class InequalitySolver {
    public enum Relation { LT, LE, GT, GE }

    public static final class Interval {
        public final BigDecimal lower;
        public final BigDecimal upper;
        public final boolean lowerInclusive;
        public final boolean upperInclusive;
        public final boolean singleton;

        private Interval(BigDecimal lower, BigDecimal upper, boolean li, boolean ui, boolean singleton) {
            this.lower=lower; this.upper=upper;
            this.lowerInclusive=li; this.upperInclusive=ui; this.singleton=singleton;
        }
        public String toString() {
            if (singleton) return "{" + lower.toPlainString() + "}";
            return (lower==null?"(-∞":(lowerInclusive?"[":"(")+lower.toPlainString())
                    + ", " + (upper==null?"∞)":upper.toPlainString()+(upperInclusive?"]":")"));
        }
    }

    private InequalitySolver() {}

    public static List<Interval> solve(Polynomial polynomial, Relation relation) {
        if (polynomial==null || relation==null) throw new IllegalArgumentException("چندجمله‌ای و رابطه الزامی است");
        if (polynomial.degree()>2) throw new UnsupportedOperationException("نامعادله فعلاً تا درجه دو پشتیبانی می‌شود");
        List<BigDecimal> roots=polynomial.realRoots();
        Collections.sort(roots);
        List<Interval> result=new ArrayList<Interval>();
        boolean inclusive=relation==Relation.LE || relation==Relation.GE;
        if (polynomial.degree()==0) {
            int sign=polynomial.coefficient(0).signum();
            if (matches(sign, relation)) result.add(new Interval(null,null,false,false,false));
            return result;
        }

        List<BigDecimal> unique=new ArrayList<BigDecimal>();
        for (BigDecimal root:roots)
            if (unique.isEmpty() || unique.get(unique.size()-1).compareTo(root)!=0) unique.add(root);

        for (int i=0;i<=unique.size();i++) {
            BigDecimal left=i==0?null:unique.get(i-1);
            BigDecimal right=i==unique.size()?null:unique.get(i);
            BigDecimal sample;
            if (left==null) sample=right.subtract(BigDecimal.ONE);
            else if (right==null) sample=left.add(BigDecimal.ONE);
            else sample=left.add(right).divide(BigDecimal.valueOf(2),ExpressionEngine.MC);
            if (matches(polynomial.evaluate(sample).signum(),relation)) {
                result.add(new Interval(left,right,left!=null&&inclusive,right!=null&&inclusive,false));
            }
        }
        if (inclusive) {
            for (BigDecimal root:unique) {
                boolean covered=false;
                for (Interval interval:result) {
                    if ((interval.lower!=null&&interval.lower.compareTo(root)==0&&interval.lowerInclusive)
                            || (interval.upper!=null&&interval.upper.compareTo(root)==0&&interval.upperInclusive)) {
                        covered=true; break;
                    }
                }
                if (!covered) result.add(new Interval(root,root,true,true,true));
            }
        }
        Collections.sort(result,(a,b)->{
            if(a.lower==null) return b.lower==null?0:-1;
            if(b.lower==null) return 1;
            return a.lower.compareTo(b.lower);
        });
        return result;
    }

    private static boolean matches(int sign, Relation relation) {
        switch(relation) {
            case LT: return sign<0;
            case LE: return sign<=0;
            case GT: return sign>0;
            case GE: return sign>=0;
            default: throw new AssertionError(relation);
        }
    }
}
