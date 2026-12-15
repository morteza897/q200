package ir.nightmath.app;

import android.app.Activity;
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
import ir.nightmath.calculator.CalculationResult;
import ir.nightmath.calculator.ExpressionEngine;

/** Minimal native offline calculator shell. Final artwork/theme will be applied later. */
public final class MainActivity extends Activity {
    private EditText expression;
    private TextView answer;
    private ExpressionEngine engine;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        engine = new ExpressionEngine(ExpressionEngine.AngleUnit.RAD);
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
        root.addView(expression, matchWrap());

        answer = new TextView(this);
        answer.setText("پاسخ");
        answer.setTextSize(26);
        answer.setGravity(Gravity.CENTER);
        answer.setPadding(0, dp(18), 0, dp(18));
        root.addView(answer, matchWrap());

        String[][] keys = {
            {"7","8","9","÷"}, {"4","5","6","×"}, {"1","2","3","−"},
            {"0",".","(",")"}, {"+","^","√","!"}, {"π","sin(","cos(","tan("},
            {"ln(","log(","⌫","پاک"}
        };
        for (String[] row : keys) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (final String key : row) {
                Button b = new Button(this);
                b.setText(key);
                b.setTextSize(16);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(54), 1f);
                lp.setMargins(dp(2), dp(2), dp(2), dp(2));
                line.addView(b, lp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { pressKey(key); }
                });
            }
            root.addView(line, matchWrap());
        }
        Button equals = new Button(this);
        equals.setText("=");
        equals.setTextSize(24);
        equals.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { calculate(); }
        });
        root.addView(equals, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58)));
        setContentView(scroll);
    }
    private void pressKey(String key) {
        if ("پاک".equals(key)) {
            expression.setText("");
            answer.setText("پاسخ");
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
        try {
            CalculationResult result = engine.evaluate(expression.getText().toString());
            answer.setText(result.toPlainString());
        } catch (RuntimeException error) {
            Toast.makeText(this, error.getMessage(), Toast.LENGTH_SHORT).show();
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
