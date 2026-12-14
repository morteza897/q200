package ir.nightmath.calculator;

/** A user-correctable expression or calculation error. */
public class CalculatorException extends RuntimeException {
    public CalculatorException(String message) { super(message); }
}
