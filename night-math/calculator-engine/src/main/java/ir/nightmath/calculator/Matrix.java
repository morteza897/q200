package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.MathContext;

/** Immutable rectangular matrix with local BigDecimal arithmetic. */
public final class Matrix {
    private final BigDecimal[][] values;
    private final int rows;
    private final int columns;

    public Matrix(BigDecimal[][] source) {
        if (source == null || source.length == 0 || source[0] == null || source[0].length == 0)
            throw new IllegalArgumentException("ماتریس نباید خالی باشد");
        rows = source.length;
        columns = source[0].length;
        values = new BigDecimal[rows][columns];
        for (int r = 0; r < rows; r++) {
            if (source[r] == null || source[r].length != columns)
                throw new IllegalArgumentException("همه سطرهای ماتریس باید هم‌اندازه باشند");
            for (int c = 0; c < columns; c++) {
                if (source[r][c] == null) throw new IllegalArgumentException("درایه ماتریس نمی‌تواند تهی باشد");
                values[r][c] = source[r][c];
            }
        }
    }
    public static Matrix of(long[][] source) {
        BigDecimal[][] data = new BigDecimal[source.length][];
        for (int r=0;r<source.length;r++) {
            data[r] = new BigDecimal[source[r].length];
            for (int c=0;c<source[r].length;c++) data[r][c]=BigDecimal.valueOf(source[r][c]);
        }
        return new Matrix(data);
    }
    public int getRowCount() { return rows; }
    public int getColumnCount() { return columns; }
    public BigDecimal get(int row, int column) { return values[row][column]; }

    public Matrix add(Matrix other) { return combine(other, false); }
    public Matrix subtract(Matrix other) { return combine(other, true); }
    private Matrix combine(Matrix other, boolean subtract) {
        requireSameSize(other);
        BigDecimal[][] out = new BigDecimal[rows][columns];
        for(int r=0;r<rows;r++) for(int c=0;c<columns;c++)
            out[r][c] = subtract ? values[r][c].subtract(other.values[r][c], ExpressionEngine.MC)
                    : values[r][c].add(other.values[r][c], ExpressionEngine.MC);
        return new Matrix(out);
    }
    public Matrix multiply(Matrix other) {
        if (columns != other.rows) throw new IllegalArgumentException("تعداد ستون‌های ماتریس اول باید با تعداد سطرهای ماتریس دوم برابر باشد");
        BigDecimal[][] out = new BigDecimal[rows][other.columns];
        for(int r=0;r<rows;r++) for(int c=0;c<other.columns;c++) {
            BigDecimal sum = BigDecimal.ZERO;
            for(int k=0;k<columns;k++) sum = sum.add(values[r][k].multiply(other.values[k][c], ExpressionEngine.MC), ExpressionEngine.MC);
            out[r][c] = sum;
        }
        return new Matrix(out);
    }
    public Matrix transpose() {
        BigDecimal[][] out = new BigDecimal[columns][rows];
        for(int r=0;r<rows;r++) for(int c=0;c<columns;c++) out[c][r]=values[r][c];
        return new Matrix(out);
    }
    public Matrix scale(BigDecimal factor) {
        if (factor == null) throw new IllegalArgumentException("ضریب اسکالر الزامی است");
        BigDecimal[][] out = new BigDecimal[rows][columns];
        for (int r=0;r<rows;r++) for (int c=0;c<columns;c++)
            out[r][c] = values[r][c].multiply(factor, ExpressionEngine.MC);
        return new Matrix(out);
    }
    public BigDecimal trace() {
        requireSquare();
        BigDecimal sum = BigDecimal.ZERO;
        for (int i=0;i<rows;i++) sum = sum.add(values[i][i], ExpressionEngine.MC);
        return sum;
    }
    public static Matrix identity(int size) {
        if (size < 1 || size > 100) throw new IllegalArgumentException("اندازه ماتریس همانی باید بین 1 و 100 باشد");
        BigDecimal[][] out = new BigDecimal[size][size];
        for (int r=0;r<size;r++) for (int c=0;c<size;c++)
            out[r][c] = r == c ? BigDecimal.ONE : BigDecimal.ZERO;
        return new Matrix(out);
    }
    /**
     * Fraction-free Bareiss elimination avoids the rounding drift that ordinary
     * Gaussian elimination introduces when multiplying decimal pivots.
     */
    public BigDecimal determinant() {
        requireSquare();
        if (rows == 1) return values[0][0];
        BigDecimal[][] a = copy();
        BigDecimal previousPivot = BigDecimal.ONE;
        int sign = 1;
        for (int p = 0; p < rows - 1; p++) {
            int pivotRow = p;
            for (int r = p + 1; r < rows; r++)
                if (a[r][p].abs().compareTo(a[pivotRow][p].abs()) > 0) pivotRow = r;
            if (a[pivotRow][p].signum() == 0) return BigDecimal.ZERO;
            if (pivotRow != p) {
                BigDecimal[] swap = a[p];
                a[p] = a[pivotRow];
                a[pivotRow] = swap;
                sign = -sign;
            }
            BigDecimal pivot = a[p][p];
            for (int r = p + 1; r < rows; r++) {
                for (int col = p + 1; col < columns; col++) {
                    BigDecimal numerator = a[r][col].multiply(pivot)
                            .subtract(a[r][p].multiply(a[p][col]));
                    try {
                        a[r][col] = numerator.divide(previousPivot);
                    } catch (ArithmeticException nonTerminating) {
                        a[r][col] = numerator.divide(previousPivot, ExpressionEngine.MC);
                    }
                }
                a[r][p] = BigDecimal.ZERO;
            }
            previousPivot = pivot;
        }
        BigDecimal result = a[rows - 1][columns - 1];
        return sign < 0 ? result.negate() : result;
    }
    public Matrix inverse() {
        requireSquare();
        BigDecimal[][] a = new BigDecimal[rows][columns*2];
        for(int r=0;r<rows;r++) {
            for(int c=0;c<columns;c++) a[r][c]=values[r][c];
            for(int c=0;c<columns;c++) a[r][columns+c]=(r==c?BigDecimal.ONE:BigDecimal.ZERO);
        }
        for(int p=0;p<rows;p++) {
            int pivot=p;
            for(int r=p+1;r<rows;r++) if(a[r][p].abs().compareTo(a[pivot][p].abs())>0) pivot=r;
            if(a[pivot][p].compareTo(BigDecimal.ZERO)==0) throw new ArithmeticException("ماتریس وارون‌پذیر نیست");
            if(pivot!=p) { BigDecimal[] t=a[p]; a[p]=a[pivot]; a[pivot]=t; }
            BigDecimal divisor=a[p][p];
            for(int c=0;c<columns*2;c++) a[p][c]=a[p][c].divide(divisor,ExpressionEngine.MC);
            for(int r=0;r<rows;r++) if(r!=p) {
                BigDecimal factor=a[r][p];
                for(int c=0;c<columns*2;c++) a[r][c]=a[r][c].subtract(factor.multiply(a[p][c],ExpressionEngine.MC),ExpressionEngine.MC);
            }
        }
        BigDecimal[][] out=new BigDecimal[rows][columns];
        for(int r=0;r<rows;r++) for(int c=0;c<columns;c++) out[r][c]=a[r][columns+c];
        return new Matrix(out);
    }
    private BigDecimal[][] copy() {
        BigDecimal[][] out=new BigDecimal[rows][columns];
        for(int r=0;r<rows;r++) System.arraycopy(values[r],0,out[r],0,columns);
        return out;
    }
    private void requireSquare() { if(rows!=columns) throw new IllegalArgumentException("این عملیات فقط برای ماتریس مربعی تعریف شده است"); }
    private void requireSameSize(Matrix x) {
        if(rows!=x.rows || columns!=x.columns) throw new IllegalArgumentException("ابعاد دو ماتریس باید برابر باشد");
    }
}
