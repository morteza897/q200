package ir.nightmath.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

import ir.nightmath.calculator.ComplexNumber;
import ir.nightmath.calculator.EquationSolver;
import ir.nightmath.calculator.InequalitySolver;
import ir.nightmath.calculator.Matrix;
import ir.nightmath.calculator.Polynomial;
import ir.nightmath.calculator.PolynomialExpressionParser;
import ir.nightmath.calculator.Statistics;
import ir.nightmath.calculator.GraphSampler;
import ir.nightmath.calculator.NumericalCalculus;
import ir.nightmath.calculator.NumericalRootSolver;

import ir.nightmath.calculator.CalculationResult;
import ir.nightmath.calculator.ExpressionEngine;
import ir.nightmath.calculator.FractionExpressionEngine;
import ir.nightmath.calculator.RationalNumber;

/** Shared offline scientific calculator shell used by all six grade variants. */
public final class MainActivity extends Activity {
    private EditText expression;
    private TextView answer;
    private ExpressionEngine engine;
    private boolean degrees = false;
    private boolean exactFractionMode = false;
    private Button angleButton;
    private Button fractionButton;
    private SharedPreferences localStore;
    private BigDecimal lastAnswer;
    private String lastAnswerExact;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        localStore = getSharedPreferences("night_math_local", MODE_PRIVATE);
        degrees = localStore.getBoolean("degrees", false);
        exactFractionMode = localStore.getBoolean("exact_fraction", false);
        String savedAnswer = localStore.getString("last_answer", null);
        lastAnswerExact = localStore.getString("last_answer_exact", savedAnswer);
        if (savedAnswer != null) {
            try { lastAnswer = new BigDecimal(savedAnswer); }
            catch (NumberFormatException ignored) { lastAnswer = null; }
        }
        engine = new ExpressionEngine(degrees
                ? ExpressionEngine.AngleUnit.DEG : ExpressionEngine.AngleUnit.RAD);
        buildScreen();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(28), dp(18), dp(18));
        root.setBackgroundColor(Color.rgb(12, 12, 18));
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(root);

        TextView heading = new TextView(this);
        heading.setText(getString(ir.nightmath.app.R.string.app_name));
        heading.setTextSize(25);
        heading.setTextColor(Color.WHITE);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        root.addView(heading, matchWrap());

        expression = new EditText(this);
        expression.setSingleLine(false);
        expression.setMinLines(2);
        expression.setTextSize(22);
        expression.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        expression.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        expression.setImeOptions(EditorInfo.IME_ACTION_DONE);
        expression.setHint("عبارت ریاضی را وارد کن");
        expression.setTextDirection(View.TEXT_DIRECTION_LTR);
        expression.setTextColor(Color.WHITE);
        expression.setHintTextColor(Color.rgb(155, 150, 170));
        expression.setBackgroundTintList(ColorStateList.valueOf(Color.rgb(151, 91, 255)));
        root.addView(expression, matchWrap());

        answer = new TextView(this);
        answer.setText("پاسخ");
        answer.setTextSize(26);
        answer.setTextColor(Color.rgb(197, 165, 255));
        answer.setGravity(Gravity.CENTER);
        answer.setPadding(0, dp(18), 0, dp(18));
        root.addView(answer, matchWrap());

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        angleButton = new Button(this);
        updateAngleButton();
        angleButton.setOnClickListener(v -> toggleAngleMode());
        fractionButton = new Button(this);
        updateFractionButton();
        fractionButton.setOnClickListener(v -> toggleFractionMode());
        Button history = new Button(this);
        history.setText("تاریخچه");
        styleButton(angleButton, Color.rgb(43, 35, 61));
        styleButton(fractionButton, Color.rgb(43, 35, 61));
        styleButton(history, Color.rgb(43, 35, 61));
        history.setOnClickListener(v -> showHistory());
        tools.addView(angleButton, new LinearLayout.LayoutParams(0, dp(52), 1f));
        tools.addView(fractionButton, new LinearLayout.LayoutParams(0, dp(52), 1f));
        tools.addView(history, new LinearLayout.LayoutParams(0, dp(52), 1f));
        root.addView(tools, matchWrap());
        Button advanced = new Button(this);
        advanced.setText("ابزارهای پیشرفته: معادله، نامعادله، ماتریس، آمار، مشتق و انتگرال");
        styleButton(advanced, Color.rgb(67, 42, 103));
        advanced.setOnClickListener(v -> showAdvancedTools());
        root.addView(advanced, matchWrap());

        String[][] keys = {
            {"7","8","9","÷"},
            {"4","5","6","×"},
            {"1","2","3","−"},
            {"0",".","(",")"},
            {"□/□","مخرج","√(","!"},
            {"+","−","^","%"},
            {"π","e","Ans","√("},
            {"sin(","cos(","tan(","ln("},
            {"asin(","acos(","atan(","log("},
            {"abs(","floor(","ceil(","round("},
            {"exp(","sqrt(","⌫","پاک"}
        };
        for (String[] row : keys) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (final String key : row) {
                Button b = new Button(this);
                b.setText(key);
                b.setTextSize(15);
                styleButton(b, ("÷".equals(key) || "×".equals(key) || "−".equals(key)
                        || "+".equals(key) || "^".equals(key) || "%".equals(key))
                        ? Color.rgb(83, 49, 130) : Color.rgb(32, 29, 43));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(52), 1f);
                lp.setMargins(dp(2), dp(2), dp(2), dp(2));
                line.addView(b, lp);
                b.setOnClickListener(v -> pressKey(key));
            }
            root.addView(line, matchWrap());
        }
        Button equals = new Button(this);
        equals.setText("=");
        equals.setTextSize(24);
        styleButton(equals, Color.rgb(119, 65, 194));
        equals.setOnClickListener(v -> calculate());
        root.addView(equals, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58)));
        setContentView(scroll);
    }

    private void toggleAngleMode() {
        degrees = !degrees;
        engine = new ExpressionEngine(degrees
                ? ExpressionEngine.AngleUnit.DEG : ExpressionEngine.AngleUnit.RAD);
        localStore.edit().putBoolean("degrees", degrees).apply();
        updateAngleButton();
    }
    private void updateAngleButton() { angleButton.setText(degrees ? "DEG" : "RAD"); }
    private void toggleFractionMode() {
        exactFractionMode = !exactFractionMode;
        localStore.edit().putBoolean("exact_fraction", exactFractionMode).apply();
        updateFractionButton();
    }
    private void updateFractionButton() {
        fractionButton.setText(exactFractionMode ? "کسر دقیق: روشن" : "کسر دقیق");
    }

    private void pressKey(String key) {
        if ("پاک".equals(key)) {
            expression.setText("");
            answer.setText("پاسخ");
            return;
        }
        if ("Ans".equals(key) && lastAnswer == null) {
            Toast.makeText(this, "هنوز پاسخی برای استفاده وجود ندارد", Toast.LENGTH_SHORT).show();
            return;
        }
        int start = Math.max(expression.getSelectionStart(), 0);
        int end = Math.max(expression.getSelectionEnd(), 0);
        if ("□/□".equals(key)) {
            String template = "()/()";
            expression.getText().replace(Math.min(start,end), Math.max(start,end), template);
            expression.setSelection(Math.min(expression.getText().length(), Math.min(start,end) + 1));
            return;
        }
        if ("مخرج".equals(key)) {
            expression.setSelection(Math.min(expression.getText().length(), Math.min(start,end) + 2));
            return;
        }
        if ("⌫".equals(key)) {
            if (start == end && start > 0) {
                String before = expression.getText().subSequence(0,start).toString();
                String[] tokens = {"asin(","acos(","atan(","sqrt(","floor(","ceil(","round(","sin(","cos(","tan(","abs(","exp(","log(","ln(","Ans","pi"};
                for (String token : tokens) if (before.endsWith(token)) { start -= token.length(); break; }
                if (start == Math.max(expression.getSelectionStart(),0)) start--;
            }
            expression.getText().replace(Math.min(start,end), Math.max(start,end), "");
            expression.setSelection(Math.min(start,expression.getText().length()));
            return;
        }
        String insertion = "Ans".equals(key)
                ? (exactFractionMode && lastAnswerExact != null ? lastAnswerExact : lastAnswer.toPlainString())
                : key;
        expression.getText().replace(Math.min(start,end), Math.max(start,end), insertion);
        expression.setSelection(Math.min(expression.getText().length(), Math.max(start,end) + insertion.length()));
    }

    private void calculate() {
        String entered = expression.getText().toString().trim();
        try {
            if (exactFractionMode) {
                RationalNumber result = new FractionExpressionEngine().evaluate(entered);
                answer.setText(result.toString());
                lastAnswer = result.toBigDecimal(ExpressionEngine.MC);
                lastAnswerExact = result.toString();
                localStore.edit().putString("last_answer", lastAnswer.toPlainString())
                        .putString("last_answer_exact", lastAnswerExact).apply();
                saveHistory(entered, result.toString());
            } else {
                Map<String, BigDecimal> variables = new HashMap<>();
                if (lastAnswer != null) variables.put("ans", lastAnswer);
                CalculationResult result = engine.evaluate(entered, variables);
                answer.setText(result.toPlainString());
                lastAnswer = result.getValue();
                lastAnswerExact = lastAnswer.toPlainString();
                localStore.edit().putString("last_answer", lastAnswer.toPlainString())
                        .putString("last_answer_exact", lastAnswerExact).apply();
                saveHistory(entered, result.toPlainString());
            }
        } catch (RuntimeException error) {
            Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void saveHistory(String entered, String result) {
        try {
            JSONArray old = new JSONArray(localStore.getString("history", "[]"));
            JSONArray next = new JSONArray();
            JSONObject item = new JSONObject();
            item.put("expression", entered);
            item.put("result", result);
            next.put(item);
            for (int i=0; i<old.length() && i<29; i++) next.put(old.getJSONObject(i));
            localStore.edit().putString("history", next.toString()).apply();
        } catch (Exception ignored) { }
    }

    private void showHistory() {
        try {
            JSONArray items = new JSONArray(localStore.getString("history", "[]"));
            if (items.length()==0) {
                new AlertDialog.Builder(this).setMessage("هنوز محاسبه‌ای ذخیره نشده است")
                        .setPositiveButton("باشه", null).show();
                return;
            }
            StringBuilder text = new StringBuilder();
            for(int i=0;i<items.length();i++) {
                JSONObject item=items.getJSONObject(i);
                text.append(item.optString("expression")).append(" = ")
                        .append(item.optString("result")).append("\n");
            }
            new AlertDialog.Builder(this).setTitle("تاریخچه محاسبات")
                    .setMessage(text.toString())
                    .setPositiveButton("باشه", null)
                    .setNegativeButton("پاک کردن تاریخچه", (dialog,which) -> {
                        localStore.edit().remove("history").apply();
                    }).show();
        } catch (Exception error) {
            Toast.makeText(this, "خواندن تاریخچه ممکن نشد", Toast.LENGTH_SHORT).show();
        }
    }


    private interface InputAction { void run(String[] values); }

    private void showAdvancedTools() {
        final String[] items = {"حل معادله چندجمله‌ای تا درجه ۱۲", "حل نامعادله چندجمله‌ای تا درجه ۱۲",
                "آمار داده‌ها", "عملیات ماتریس", "مشتق، انتگرال و ریشه‌یابی عددی", "رسم نمودار تابع", "محاسبات اعداد مختلط",
                "ساده‌سازی و مشتق/انتگرال نمادین"};
        new AlertDialog.Builder(this).setTitle("ابزارهای پیشرفته")
                .setItems(items, (dialog, which) -> {
                    if (which == 0) equationTool();
                    else if (which == 1) inequalityTool();
                    else if (which == 2) statisticsTool();
                    else if (which == 3) matrixTool();
                    else if (which == 4) calculusTool();
                    else if (which == 5) graphTool();
                    else if (which == 6) complexTool();
                    else symbolicTool();
                }).show();
    }

    private void askInputs(String title, String[] hints, InputAction action) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(8), dp(18), dp(4));
        EditText[] fields = new EditText[hints.length];
        for (int i=0;i<hints.length;i++) {
            EditText field = new EditText(this);
            field.setSingleLine(true);
            field.setTextSize(16);
            field.setHint(hints[i]);
            field.setTextDirection(View.TEXT_DIRECTION_LTR);
            field.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            form.addView(field, matchWrap());
            fields[i] = field;
        }
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(title).setView(form)
                .setNegativeButton("انصراف", null)
                .setPositiveButton("محاسبه", null).create();
        dialog.setOnShowListener(v -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String[] values = new String[fields.length];
                    for (int i=0;i<fields.length;i++) values[i]=fields[i].getText().toString().trim();
                    try { action.run(values); dialog.dismiss(); }
                    catch (RuntimeException error) {
                        Toast.makeText(this, error.getMessage()==null?"ورودی نامعتبر است":error.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                }));
        dialog.show();
    }

    private BigDecimal number(String text) {
        if (text==null || text.trim().isEmpty()) throw new IllegalArgumentException("همه ورودی‌ها را کامل کن");
        return engine.evaluate(text, Collections.<String,BigDecimal>emptyMap()).getValue();
    }

    private void showToolResult(String title, String result) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(result)
                .setPositiveButton("باشه", null).show();
    }


    private void equationTool() {
        askInputs("حل معادله چندجمله‌ای", new String[]{"معادله را وارد کن؛ نمونه: x^3-6x^2+11x-6=0"}, v -> {
            Polynomial p = new PolynomialExpressionParser().parseEquation(v[0]);
            if (p.isZero()) {
                showToolResult("جواب معادله", "این تساوی برای همهٔ اعداد حقیقی برقرار است.");
                return;
            }
            if (p.degree() == 0) {
                showToolResult("جواب معادله", "معادله جواب ندارد.");
                return;
            }
            List<BigDecimal> roots = p.realRoots();
            StringBuilder out = new StringBuilder("درجه: ").append(p.degree()).append("\\n");
            if (roots.isEmpty()) out.append("ریشهٔ حقیقی ندارد.");
            else for (int i=0;i<roots.size();i++)
                out.append("x").append(i+1).append(" = ").append(roots.get(i).stripTrailingZeros().toPlainString()).append("\\n");
            out.append("\\nتوجه: ریشه‌های درجهٔ ۳ به بالا به‌صورت عددی محاسبه می‌شوند.");
            showToolResult("جواب‌های حقیقی", out.toString());
        });
    }

    private void symbolicTool() {
        askInputs("جبر نمادین بر حسب x", new String[]{"عبارت چندجمله‌ای؛ نمونه: (x+1)^3-2x"}, v -> {
            Polynomial p = new PolynomialExpressionParser().parse(v[0]);
            String result = "ساده‌شده: " + p.toExpression()
                    + "\\n\\nمشتق: " + p.derivative().toExpression()
                    + "\\n\\nانتگرال نامعین: " + p.antiderivative(BigDecimal.ZERO).toExpression() + " + C"
                    + "\\n\\nحداکثر درجهٔ پشتیبانی‌شده: ۱۲";
            showToolResult("نتیجهٔ نمادین", result);
        });
    }


    private void inequalityTool() {
        askInputs("حل نامعادله چندجمله‌ای", new String[]{"عبارت بر حسب x؛ نمونه: (x-1)(x-2)(x-3)", "رابطه: < یا <= یا > یا >="}, v -> {
            Polynomial p = new PolynomialExpressionParser().parse(v[0]);
            InequalitySolver.Relation relation;
            if ("<".equals(v[1])) relation=InequalitySolver.Relation.LT;
            else if ("<=".equals(v[1]) || "≤".equals(v[1])) relation=InequalitySolver.Relation.LE;
            else if (">".equals(v[1])) relation=InequalitySolver.Relation.GT;
            else if (">=".equals(v[1]) || "≥".equals(v[1])) relation=InequalitySolver.Relation.GE;
            else throw new IllegalArgumentException("رابطه را فقط از میان <، <=، > یا >= انتخاب کن");
            List<InequalitySolver.Interval> result=InequalitySolver.solve(p,relation);
            showToolResult("مجموعه جواب",result.isEmpty()?"مجموعه جواب تهی است":result.toString());
        });
    }

    private void statisticsTool() {
        askInputs("آمار توصیفی",new String[]{"اعداد را با ویرگول جدا کن؛ نمونه: 2, 4, 4, 7"},v -> {
            String[] parts=v[0].split(",");
            List<BigDecimal> values=new ArrayList<BigDecimal>();
            for(String part:parts) values.add(number(part.trim()));
            Statistics stats=new Statistics(values);
            String result="تعداد: "+stats.count()+"\nمجموع: "+stats.sum().toPlainString()
                    +"\nمیانگین: "+stats.mean().toPlainString()+"\nمیانه: "+stats.median().toPlainString()
                    +"\nنما: "+stats.modes()+"\nکمینه: "+stats.min().toPlainString()
                    +"\nبیشینه: "+stats.max().toPlainString()+"\nدامنه: "+stats.range().toPlainString()
                    +"\nواریانس جامعه: "+stats.variancePopulation().toPlainString()
                    +"\nانحراف معیار جامعه: "+stats.standardDeviationPopulation().toPlainString()
                    +(stats.count()>1?"\nواریانس نمونه: "+stats.varianceSample().toPlainString()
                    +"\nانحراف معیار نمونه: "+stats.standardDeviationSample().toPlainString():"");
            showToolResult("نتایج آماری",result);
        });
    }

    private Matrix parseMatrix(String source) {
        String[] rows=source.split(";");
        BigDecimal[][] data=new BigDecimal[rows.length][];
        for(int r=0;r<rows.length;r++) {
            String[] cells=rows[r].trim().split(",");
            data[r]=new BigDecimal[cells.length];
            for(int c=0;c<cells.length;c++) data[r][c]=number(cells[c].trim());
        }
        return new Matrix(data);
    }

    private String matrixText(Matrix matrix) {
        StringBuilder out=new StringBuilder();
        for(int r=0;r<matrix.getRowCount();r++) {
            if(r>0) out.append("\n");
            for(int c=0;c<matrix.getColumnCount();c++) {
                if(c>0) out.append("   ");
                out.append(matrix.get(r,c).stripTrailingZeros().toPlainString());
            }
        }
        return out.toString();
    }

    private void matrixTool() {
        final String[] operations={"جمع A+B","تفریق A−B","ضرب A×B","ترانهاده A","دترمینان A","معکوس A"};
        new AlertDialog.Builder(this).setTitle("عملیات ماتریس").setItems(operations,(d,which)->{
            String[] hints=which<=2?new String[]{"ماتریس A؛ سطرها با ; و درایه‌ها با , جدا شوند","ماتریس B؛ مانند 1,2;3,4"}
                    :new String[]{"ماتریس A؛ مانند 1,2;3,4"};
            askInputs(operations[which],hints,v->{
                Matrix a=parseMatrix(v[0]);
                String result;
                if(which==0) result=matrixText(a.add(parseMatrix(v[1])));
                else if(which==1) result=matrixText(a.subtract(parseMatrix(v[1])));
                else if(which==2) result=matrixText(a.multiply(parseMatrix(v[1])));
                else if(which==3) result=matrixText(a.transpose());
                else if(which==4) result=a.determinant().stripTrailingZeros().toPlainString();
                else result=matrixText(a.inverse());
                showToolResult(operations[which],result);
            });
        }).show();
    }

    private GraphSampler.Function expressionFunction(final String expressionText) {
        return x -> {
            Map<String,BigDecimal> vars=new HashMap<String,BigDecimal>();
            vars.put("x",BigDecimal.valueOf(x));
            return engine.evaluate(expressionText,vars).getValue().doubleValue();
        };
    }

    private void calculusTool() {
        final String[] items={"مشتق عددی در یک نقطه","انتگرال معین (سیمپسون)","ریشه‌یابی در یک بازه"};
        new AlertDialog.Builder(this).setTitle("حسابان عددی").setItems(items,(d,which)->{
            if(which==0) askInputs("مشتق تابع f(x)",new String[]{"تابع بر حسب x؛ نمونه: x^2+sin(x)","نقطه x","گام h (مثلاً 0.0001)"},v->{
                double result=NumericalCalculus.derivative(expressionFunction(v[0]),number(v[1]).doubleValue(),number(v[2]).doubleValue());
                showToolResult("مشتق تقریبی",Double.toString(result));
            });
            else if(which==1) askInputs("انتگرال معین",new String[]{"تابع بر حسب x","کران پایین a","کران بالا b"},v->{
                double result=NumericalCalculus.integrateSimpson(expressionFunction(v[0]),number(v[1]).doubleValue(),number(v[2]).doubleValue(),1000);
                showToolResult("انتگرال تقریبی",Double.toString(result));
            });
            else askInputs("ریشه‌یابی به روش دونیم‌سازی",new String[]{"تابع بر حسب x","ابتدای بازه","انتهای بازه"},v->{
                double result=NumericalRootSolver.bisection(expressionFunction(v[0]),number(v[1]).doubleValue(),number(v[2]).doubleValue(),1e-10,200);
                showToolResult("ریشه تقریبی",Double.toString(result));
            });
        }).show();
    }


    private void complexTool() {
        final String[] operations={"جمع z₁ + z₂","تفریق z₁ − z₂","ضرب z₁ × z₂","تقسیم z₁ ÷ z₂","مزدوج z₁","قدر مطلق z₁"};
        new AlertDialog.Builder(this).setTitle("اعداد مختلط").setItems(operations,(d,which)->{
            askInputs(operations[which],which<4
                    ?new String[]{"قسمت حقیقی z₁","قسمت موهومی z₁","قسمت حقیقی z₂","قسمت موهومی z₂"}
                    :new String[]{"قسمت حقیقی z₁","قسمت موهومی z₁"},v->{
                ComplexNumber a=new ComplexNumber(number(v[0]),number(v[1]));
                ComplexNumber result;
                if(which==4) result=a.conjugate();
                else if(which==5) {
                    showToolResult("قدر مطلق",a.magnitude().stripTrailingZeros().toPlainString());
                    return;
                } else {
                    ComplexNumber b=new ComplexNumber(number(v[2]),number(v[3]));
                    if(which==0) result=a.add(b);
                    else if(which==1) result=a.subtract(b);
                    else if(which==2) result=a.multiply(b);
                    else result=a.divide(b);
                }
                showToolResult("نتیجه",result.toString());
            });
        }).show();
    }

    private void graphTool() {
        askInputs("رسم نمودار y = f(x)",new String[]{"تابع بر حسب x؛ نمونه: x^2-4","حد پایین محور x (مثلاً -10)","حد بالای محور x (مثلاً 10)"},v->{
            double min=number(v[1]).doubleValue(), max=number(v[2]).doubleValue();
            List<GraphSampler.Point> points=GraphSampler.sample(expressionFunction(v[0]),min,max,501);
            GraphView chart=new GraphView(points);
            new AlertDialog.Builder(this).setTitle("نمودار y = "+v[0]).setView(chart)
                    .setPositiveButton("بستن",null).show();
        });
    }

    private final class GraphView extends View {
        private final List<GraphSampler.Point> points;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        GraphView(List<GraphSampler.Point> points) {
            super(MainActivity.this);
            this.points=points;
            setBackgroundColor(Color.WHITE);
            setMinimumHeight(dp(300));
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float left=dp(42), right=getWidth()-dp(14), top=dp(18), bottom=getHeight()-dp(32);
            if(right<=left || bottom<=top) return;
            double minX=points.get(0).getX(), maxX=points.get(points.size()-1).getX();
            double minY=Double.POSITIVE_INFINITY,maxY=Double.NEGATIVE_INFINITY;
            for(GraphSampler.Point p:points) if(p.isFinite()) {
                minY=Math.min(minY,p.getY()); maxY=Math.max(maxY,p.getY());
            }
            if(!Double.isFinite(minY)||!Double.isFinite(maxY)) return;
            if(minY==maxY){minY-=1;maxY+=1;}
            double pad=(maxY-minY)*0.08; minY-=pad; maxY+=pad;
            paint.setColor(Color.LTGRAY); paint.setStrokeWidth(dp(1));
            float zeroX=(float)(left+(0-minX)/(maxX-minX)*(right-left));
            float zeroY=(float)(bottom-(0-minY)/(maxY-minY)*(bottom-top));
            if(zeroX>=left&&zeroX<=right) canvas.drawLine(zeroX,top,zeroX,bottom,paint);
            if(zeroY>=top&&zeroY<=bottom) canvas.drawLine(left,zeroY,right,zeroY,paint);
            paint.setColor(Color.rgb(25,90,170)); paint.setStrokeWidth(dp(2));
            paint.setStyle(Paint.Style.STROKE);
            Path path=new Path(); boolean started=false;
            for(GraphSampler.Point p:points) {
                if(!p.isFinite()){started=false;continue;}
                float x=(float)(left+(p.getX()-minX)/(maxX-minX)*(right-left));
                float y=(float)(bottom-(p.getY()-minY)/(maxY-minY)*(bottom-top));
                if(!started){path.moveTo(x,y);started=true;}else path.lineTo(x,y);
            }
            canvas.drawPath(path,paint);
            paint.setStyle(Paint.Style.FILL); paint.setColor(Color.DKGRAY); paint.setTextSize(dp(11));
            canvas.drawText(String.format(java.util.Locale.US,"%.3g",minX),left,bottom+dp(18),paint);
            canvas.drawText(String.format(java.util.Locale.US,"%.3g",maxX),right-dp(35),bottom+dp(18),paint);
            canvas.drawText(String.format(java.util.Locale.US,"%.3g",maxY),dp(3),top+dp(8),paint);
            canvas.drawText(String.format(java.util.Locale.US,"%.3g",minY),dp(3),bottom,paint);
        }
    }

    private void styleButton(Button button, int backgroundColor) {
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(ColorStateList.valueOf(backgroundColor));
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }
    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
