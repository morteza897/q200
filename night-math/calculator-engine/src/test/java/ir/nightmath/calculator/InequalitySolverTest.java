package ir.nightmath.calculator;

import org.junit.Test;
import java.util.List;
import java.math.BigDecimal;
import static org.junit.Assert.*;

public class InequalitySolverTest {
    @Test public void solvesLinearInequalities() {
        List<InequalitySolver.Interval> r=InequalitySolver.solve(Polynomial.of(-4,2),InequalitySolver.Relation.GE);
        assertEquals(1,r.size());
        assertEquals("2",r.get(0).lower.toPlainString());
        assertNull(r.get(0).upper);
        assertTrue(r.get(0).lowerInclusive);
    }
    @Test public void solvesQuadraticOutsideAndInsideIntervals() {
        Polynomial p=Polynomial.of(-1,0,1);
        List<InequalitySolver.Interval> outside=InequalitySolver.solve(p,InequalitySolver.Relation.GE);
        assertEquals(2,outside.size());
        assertNull(outside.get(0).lower);
        assertEquals("-1",outside.get(0).upper.stripTrailingZeros().toPlainString());
        assertEquals("1",outside.get(1).lower.stripTrailingZeros().toPlainString());
        List<InequalitySolver.Interval> inside=InequalitySolver.solve(p,InequalitySolver.Relation.LE);
        assertEquals(1,inside.size());
        assertEquals("-1",inside.get(0).lower.stripTrailingZeros().toPlainString());
        assertEquals("1",inside.get(0).upper.stripTrailingZeros().toPlainString());
    }
    @Test public void solvesCubicSignRegions() {
        Polynomial p=new PolynomialExpressionParser().parse("(x-1)(x-2)(x-3)");
        List<InequalitySolver.Interval> r=InequalitySolver.solve(p,InequalitySolver.Relation.GT);
        assertEquals(2,r.size());
        assertTrue(r.get(0).lower.subtract(BigDecimal.ONE).abs().compareTo(new BigDecimal("1e-20"))<0);
        assertTrue(r.get(0).upper.subtract(BigDecimal.valueOf(2)).abs().compareTo(new BigDecimal("1e-20"))<0);
        assertTrue(r.get(1).lower.subtract(BigDecimal.valueOf(3)).abs().compareTo(new BigDecimal("1e-20"))<0);
        assertNull(r.get(1).upper);
    }
    @Test public void includesRepeatedRootAsSinglePoint() {
        List<InequalitySolver.Interval> r=InequalitySolver.solve(Polynomial.of(1,-2,1),InequalitySolver.Relation.LE);
        assertEquals(1,r.size());
        assertTrue(r.get(0).singleton);
        assertEquals("1",r.get(0).lower.toPlainString());
    }
}
