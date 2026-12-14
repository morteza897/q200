package ir.nightmath.calculator;

import java.math.BigDecimal;

/** Immutable numeric result; UI layers decide how to format it. */
public final class CalculationResult {
    private final BigDecimal value;
    CalculationResult(BigDecimal value) { this.value = value.stripTrailingZeros(); }
    public BigDecimal getValue() { return value; }
    public String toPlainString() { return value.toPlainString(); }
    @Override public String toString() { return toPlainString(); }
}
