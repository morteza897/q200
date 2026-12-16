package ir.nightmath.calculator;
import java.math.BigDecimal;
/** Offline symbolic polynomial parser for x: + - * /constant, parentheses, implicit multiplication and integer powers 0..12. */
public final class PolynomialExpressionParser {
 private String s; private int p;
 public Polynomial parse(String source){if(source==null||source.trim().isEmpty())throw new CalculatorException("عبارت چندجمله‌ای خالی است");s=norm(source);p=0;Polynomial v=expr();ws();if(p!=s.length())fail("بخش اضافی یا عملگر نامعتبر");return v;}
 public Polynomial parseEquation(String eq){if(eq==null)throw new CalculatorException("معادله خالی است");int i=eq.indexOf('=');if(i<0||i!=eq.lastIndexOf('='))throw new CalculatorException("معادله باید دقیقاً یک علامت = داشته باشد");return parse(eq.substring(0,i)).subtract(parse(eq.substring(i+1)));}
 private Polynomial expr(){Polynomial v=term();while(true){ws();if(take('+'))v=v.add(term());else if(take('-'))v=v.subtract(term());else return v;}}
 private Polynomial term(){Polynomial v=unary();while(true){ws();if(take('*'))v=v.multiply(unary());else if(take('/')){Polynomial d=unary();if(d.degree()!=0)fail("تقسیم بر عبارت دارای x مجاز نیست");v=v.divideByConstant(d.coefficient(0));}else if(starts())v=v.multiply(unary());else return v;}}
 private Polynomial unary(){ws();if(take('+'))return unary();if(take('-'))return unary().multiply(Polynomial.of(-1));return power();}
 private Polynomial power(){Polynomial b=primary();ws();if(take('^')){Polynomial e=unary();if(e.degree()!=0)fail("توان باید عدد صحیح ثابت باشد");int n;try{n=e.coefficient(0).intValueExact();}catch(Exception ex){fail("توان باید عدد صحیح باشد");return b;}if(n<0||n>12)fail("توان باید بین صفر تا ۱۲ باشد");Polynomial r=Polynomial.of(1);for(int i=0;i<n;i++)r=r.multiply(b);return r;}return b;}
 private Polynomial primary(){ws();if(take('(')){Polynomial v=expr();if(!take(')'))fail("پرانتز بسته نشده است");return v;}if(p<s.length()&&(Character.isDigit(s.charAt(p))||s.charAt(p)=='.'))return new Polynomial(number());if(p<s.length()&&(s.charAt(p)=='x'||s.charAt(p)=='X')){p++;return new Polynomial(BigDecimal.ZERO,BigDecimal.ONE);}fail("فقط عدد، متغیر x و پرانتز در چندجمله‌ای مجاز است");return Polynomial.of(0);}
 private BigDecimal number(){int a=p;boolean dot=false;while(p<s.length()){char c=s.charAt(p);if(Character.isDigit(c))p++;else if(c=='.'&&!dot){dot=true;p++;}else break;}try{return new BigDecimal(s.substring(a,p));}catch(Exception e){fail("عدد نامعتبر است");return BigDecimal.ZERO;}}
 private boolean starts(){ws();return p<s.length()&&(s.charAt(p)=='('||s.charAt(p)=='x'||s.charAt(p)=='X'||Character.isDigit(s.charAt(p))||s.charAt(p)=='.');}
 private String norm(String x){StringBuilder b=new StringBuilder();for(int i=0;i<x.length();i++){char c=x.charAt(i);if(c>='۰'&&c<='۹')c=(char)('0'+c-'۰');else if(c>='٠'&&c<='٩')c=(char)('0'+c-'٠');if(c=='٫'||c=='،'||c==',')c='.';if(c=='×'||c=='·')c='*';if(c=='÷')c='/';if(c=='−')c='-';b.append(c);}return b.toString();}
 private boolean take(char c){ws();if(p<s.length()&&s.charAt(p)==c){p++;return true;}return false;}
 private void ws(){while(p<s.length()&&Character.isWhitespace(s.charAt(p)))p++;}
 private void fail(String m){throw new CalculatorException(m+" (موقعیت "+(p+1)+")");}
}