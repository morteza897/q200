package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.util.List;

/** Real solutions for linear and quadratic equations represented as ax^2+bx+c=0. */
public final class EquationSolver {
    private EquationSolver() {}
    public static List<BigDecimal> solve(Polynomial leftMinusRight) {
        if(leftMinusRight==null) throw new IllegalArgumentException("معادله لازم است");
        return leftMinusRight.realRoots();
    }
    public static List<BigDecimal> solveLinear(BigDecimal a, BigDecimal b) {
        return new Polynomial(b,a).realRoots();
    }
    public static List<BigDecimal> solveQuadratic(BigDecimal a, BigDecimal b, BigDecimal c) {
        if(a.compareTo(BigDecimal.ZERO)==0) return solveLinear(b,c);
        return new Polynomial(c,b,a).realRoots();
    }
}
