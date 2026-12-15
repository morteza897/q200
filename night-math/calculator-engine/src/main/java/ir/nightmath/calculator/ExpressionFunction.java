package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.util.Collections;

/** Adapts the shared expression parser to the offline graph sampler using x as variable. */
public final class ExpressionFunction implements GraphSampler.Function {
    private final String expression;
    private final ExpressionEngine.AngleUnit angleUnit;
    public ExpressionFunction(String expression) {
        this(expression, ExpressionEngine.AngleUnit.RAD);
    }
    public ExpressionFunction(String expression, ExpressionEngine.AngleUnit angleUnit) {
        if(expression==null || expression.trim().isEmpty()) throw new IllegalArgumentException("عبارت تابع لازم است");
        if(angleUnit==null) throw new IllegalArgumentException("angleUnit");
        this.expression=expression;
        this.angleUnit=angleUnit;
    }
    @Override public double apply(double x) {
        ExpressionEngine engine=new ExpressionEngine(angleUnit);
        BigDecimal value=engine.evaluate(expression,
                Collections.singletonMap("x",BigDecimal.valueOf(x))).getValue();
        return value.doubleValue();
    }
}
