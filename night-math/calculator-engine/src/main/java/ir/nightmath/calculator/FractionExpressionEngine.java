package ir.nightmath.calculator;

import java.math.BigDecimal;
import java.math.BigInteger;

/** Exact rational-expression parser for integers, decimals, parentheses and + - * / ^. */
public final class FractionExpressionEngine {
    private String input;
    private int pos;

    public RationalNumber evaluate(String expression) {
        if(expression==null || expression.trim().isEmpty()) throw new CalculatorException("عبارت کسر خالی است");
        input=normalize(expression);
        pos=0;
        RationalNumber result=parseExpression();
        spaces();
        if(pos!=input.length()) fail("عبارت کسری نامعتبر است");
        return result;
    }
    private RationalNumber parseExpression() {
        RationalNumber value=parseTerm();
        while(true) {
            spaces();
            if(take('+')) value=value.add(parseTerm());
            else if(take('-')) value=value.subtract(parseTerm());
            else return value;
        }
    }
    private RationalNumber parseTerm() {
        RationalNumber value=parseUnary();
        while(true) {
            spaces();
            if(take('*')) value=value.multiply(parseUnary());
            else if(take('/')) value=value.divide(parseUnary());
            else return value;
        }
    }
    private RationalNumber parseUnary() {
        spaces();
        if(take('+')) return parseUnary();
        if(take('-')) return parseUnary().negate();
        return parsePower();
    }
    private RationalNumber parsePower() {
        RationalNumber base=parsePrimary();
        spaces();
        if(take('^')) {
            RationalNumber exponent=parseUnary();
            if(!exponent.isInteger()) fail("توان کسر باید عدد صحیح باشد");
            int n;
            try { n=exponent.getNumerator().intValueExact(); }
            catch(ArithmeticException ex) { fail("توان خارج از محدوده است"); return base; }
            if(Math.abs((long)n)>1000) fail("قدر مطلق توان نباید بیشتر از 1000 باشد");
            if(n<0) {
                if(base.getNumerator().signum()==0) fail("صفر به توان منفی تعریف نشده است");
                return new RationalNumber(base.getDenominator().pow(-n),base.getNumerator().pow(-n));
            }
            return new RationalNumber(base.getNumerator().pow(n),base.getDenominator().pow(n));
        }
        return base;
    }
    private RationalNumber parsePrimary() {
        spaces();
        if(take('(')) {
            RationalNumber v=parseExpression();
            if(!take(')')) fail("پرانتز بسته نشده است");
            return v;
        }
        int start=pos;
        boolean dot=false;
        while(pos<input.length()) {
            char c=input.charAt(pos);
            if(Character.isDigit(c)) pos++;
            else if(c=='.'&&!dot) { dot=true; pos++; }
            else break;
        }
        if(start==pos) { fail("عدد یا پرانتز مورد انتظار بود"); return RationalNumber.of(0,1); }
        BigDecimal decimal;
        try { decimal=new BigDecimal(input.substring(start,pos)); }
        catch(NumberFormatException ex) { fail("عدد نامعتبر است"); return RationalNumber.of(0,1); }
        BigInteger n=decimal.unscaledValue();
        int scale=decimal.scale();
        return scale>=0
                ? new RationalNumber(n,BigInteger.TEN.pow(scale))
                : RationalNumber.of(n.multiply(BigInteger.TEN.pow(-scale)));
    }
    private String normalize(String s) {
        StringBuilder out=new StringBuilder();
        for(int i=0;i<s.length();i++) {
            char c=s.charAt(i);
            if(c>='۰'&&c<='۹') c=(char)('0'+c-'۰');
            else if(c>='٠'&&c<='٩') c=(char)('0'+c-'٠');
            if(c=='٫'||c=='،'||c==',') c='.';
            if(c=='×'||c=='·') c='*';
            if(c=='÷') c='/';
            if(c=='−') c='-';
            out.append(c);
        }
        return out.toString();
    }
    private boolean take(char c) {
        spaces();
        if(pos<input.length()&&input.charAt(pos)==c) { pos++; return true; }
        return false;
    }
    private void spaces() { while(pos<input.length()&&Character.isWhitespace(input.charAt(pos))) pos++; }
    private void fail(String message) { throw new CalculatorException(message+" (موقعیت "+(pos+1)+")"); }
}
