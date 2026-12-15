package ir.nightmath.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Typeface;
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
import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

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

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        localStore = getSharedPreferences("night_math_local", MODE_PRIVATE);
        degrees = localStore.getBoolean("degrees", false);
        exactFractionMode = localStore.getBoolean("exact_fraction", false);
        String savedAnswer = localStore.getString("last_answer", null);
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
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(root);

        TextView heading = new TextView(this);
        heading.setText(getString(ir.nightmath.app.R.string.app_name));
        heading.setTextSize(25);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        root.addView(heading, matchWrap());

        expression = new EditText(this);
        expression.setSingleLine(false);
        expression.setMinLines(2);
        expression.setTextSize(22);
        expression.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        expression.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        expression.setImeOptions(EditorInfo.IME_ACTION_DONE);
        expression.setHint("عبارت ریاضی را وارد کن");
        expression.setTextDirection(View.TEXT_DIRECTION_LTR);
        root.addView(expression, matchWrap());

        answer = new TextView(this);
        answer.setText("پاسخ");
        answer.setTextSize(26);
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
        history.setOnClickListener(v -> showHistory());
        tools.addView(angleButton, new LinearLayout.LayoutParams(0, dp(52), 1f));
        tools.addView(fractionButton, new LinearLayout.LayoutParams(0, dp(52), 1f));
        tools.addView(history, new LinearLayout.LayoutParams(0, dp(52), 1f));
        root.addView(tools, matchWrap());

        String[][] keys = {
            {"7","8","9","÷"},
            {"4","5","6","×"},
            {"1","2","3","−"},
            {"0",".","(",")"},
            {"+","−","^","!"},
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
        if ("Ans".equals(key) && exactFractionMode) {
            Toast.makeText(this, "حافظه پاسخ در حالت کسر دقیق در دسترس نیست", Toast.LENGTH_SHORT).show();
            return;
        }
        int start = Math.max(expression.getSelectionStart(), 0);
        int end = Math.max(expression.getSelectionEnd(), 0);
        if ("⌫".equals(key)) {
            if (start == end && start > 0) start--;
            expression.getText().replace(Math.min(start,end), Math.max(start,end), "");
            return;
        }
        expression.getText().replace(Math.min(start,end), Math.max(start,end), key);
        expression.setSelection(Math.min(expression.getText().length(), Math.max(start,end) + key.length()));
    }

    private void calculate() {
        String entered = expression.getText().toString().trim();
        try {
            if (exactFractionMode) {
                RationalNumber result = new FractionExpressionEngine().evaluate(entered);
                answer.setText(result.toString());
                lastAnswer = result.toBigDecimal(ExpressionEngine.MC);
                localStore.edit().putString("last_answer", lastAnswer.toPlainString()).apply();
                saveHistory(entered, result.toString());
            } else {
                Map<String, BigDecimal> variables = new HashMap<>();
                if (lastAnswer != null) variables.put("ans", lastAnswer);
                CalculationResult result = engine.evaluate(entered, variables);
                answer.setText(result.toPlainString());
                lastAnswer = result.getValue();
                localStore.edit().putString("last_answer", lastAnswer.toPlainString()).apply();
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

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }
    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
