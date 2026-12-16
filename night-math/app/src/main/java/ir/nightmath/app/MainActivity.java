package ir.nightmath.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Bitmap;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;

import ir.nightmath.calculator.*;

/** Native offline calculator shell with local-only settings and history. */
public final class MainActivity extends Activity {
    private EditText expression;
    private MathExpressionPreviewView mathPreview;
    private TextView answer;
    private ExpressionEngine engine;
    private boolean degrees = false;
    private boolean exactFractionMode = false;
    private BigDecimal lastAnswer;
    private RationalNumber lastExactAnswer;
    private BigDecimal memoryValue = BigDecimal.ZERO;
    private BigDecimal variableX = BigDecimal.ZERO;
    private Button angleButton;
    private Button fractionButton;
    private SharedPreferences localStore;
    private int selectedGrade = 7;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        localStore = getSharedPreferences("night_math_local", MODE_PRIVATE);
        degrees = localStore.getBoolean("degrees", false);
        selectedGrade = localStore.getInt("selected_grade", 7);
        exactFractionMode = localStore.getBoolean("exact_fraction", false);
        try { memoryValue = new BigDecimal(localStore.getString("memory", "0")); }
        catch (NumberFormatException ignored) { memoryValue = BigDecimal.ZERO; }
        try { variableX = new BigDecimal(localStore.getString("variable_x", "0")); }
        catch (NumberFormatException ignored) { variableX = BigDecimal.ZERO; }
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
        root.setBackgroundColor(Color.TRANSPARENT);
        scroll.setBackgroundColor(Color.TRANSPARENT);
        scroll.setFillViewport(true);
        scroll.addView(root);

        TextView heading = new TextView(this);
        heading.setText(getString(ir.nightmath.app.R.string.app_name));
        heading.setTextSize(25);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        heading.setTextColor(Color.rgb(205, 170, 255));
        root.addView(heading, matchWrap());

        Button gradePicker = new Button(this);
        updateGradePicker(gradePicker);
        styleButton(gradePicker, false);
        gradePicker.setOnClickListener(v -> chooseGrade(gradePicker));
        root.addView(gradePicker, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));

        expression = new EditText(this);
        expression.setSingleLine(false);
        expression.setMinLines(2);
        expression.setTextSize(22);
        expression.setTextColor(Color.WHITE);
        expression.setHintTextColor(Color.rgb(145, 139, 158));
        expression.setBackgroundTintList(ColorStateList.valueOf(Color.rgb(145, 90, 210)));
        expression.setPadding(dp(12), dp(10), dp(12), dp(10));
        expression.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        // Native keyboard is numeric; symbols and functions use the math keypad.
        expression.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        expression.setImeOptions(EditorInfo.IME_ACTION_DONE);
        expression.setHint("عبارت ریاضی را وارد کن");
        root.addView(expression, matchWrap());

        TextView previewLabel = new TextView(this);
        previewLabel.setText("نمایش ریاضی");
        previewLabel.setTextColor(Color.rgb(190, 160, 225));
        previewLabel.setTextSize(12);
        previewLabel.setPadding(dp(2), dp(8), dp(2), dp(2));
        root.addView(previewLabel, matchWrap());

        mathPreview = new MathExpressionPreviewView(this);
        mathPreview.setBackgroundColor(Color.argb(178, 15, 17, 30));
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(112));
        previewParams.bottomMargin = dp(8);
        root.addView(mathPreview, previewParams);
        mathPreview.setExpression("");

        expression.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                mathPreview.setExpression(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(android.text.Editable editable) { }
        });

        mathPreview.setOnPartTapListener((start, end, kind) -> {
            int safeStart = Math.max(0, Math.min(start, expression.length()));
            int safeEnd = Math.max(safeStart, Math.min(end, expression.length()));
            expression.requestFocus();
            expression.setSelection(safeStart, safeEnd);
            Toast.makeText(this, kind + " انتخاب شد؛ حالا می‌توانی آن را ویرایش یا جایگزین کنی",
                    Toast.LENGTH_SHORT).show();
        });

        answer = new TextView(this);
        answer.setText("پاسخ");
        answer.setTextSize(26);
        answer.setTextColor(Color.rgb(220, 190, 255));
        answer.setBackgroundColor(Color.argb(178, 28, 27, 48));
        answer.setElevation(dp(5));
        answer.setGravity(Gravity.CENTER);
        answer.setPadding(dp(8), dp(18), dp(8), dp(18));
        root.addView(answer, matchWrap());

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        angleButton = new Button(this);
        updateAngleButton();
        angleButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleAngleMode(); }
        });
        fractionButton = new Button(this);
        updateFractionButton();
        fractionButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleFractionMode(); }
        });
        Button history = new Button(this);
        history.setText("تاریخچه");
        styleButton(history, false);
        Button copyAnswer = new Button(this);
        copyAnswer.setText("کپی پاسخ");
        styleButton(copyAnswer, true);
        copyAnswer.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String value = answer.getText().toString();
                if ("پاسخ".equals(value)) {
                    Toast.makeText(MainActivity.this, "هنوز پاسخی برای کپی وجود ندارد", Toast.LENGTH_SHORT).show();
                    return;
                }
                ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("NIGHT MATH answer", value));
                Toast.makeText(MainActivity.this, "پاسخ کپی شد", Toast.LENGTH_SHORT).show();
            }
        });
        history.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showHistory(); }
        });
        styleButton(angleButton, false);
        styleButton(fractionButton, false);
        tools.addView(angleButton, new LinearLayout.LayoutParams(0, dp(52), 1f));
        tools.addView(fractionButton, new LinearLayout.LayoutParams(0, dp(52), 1f));
        tools.addView(history, new LinearLayout.LayoutParams(0, dp(52), 1f));
        tools.addView(copyAnswer, new LinearLayout.LayoutParams(0, dp(52), 1f));
        root.addView(tools, matchWrap());

        LinearLayout memoryTools = new LinearLayout(this);
        memoryTools.setOrientation(LinearLayout.HORIZONTAL);
        String[] memoryKeys = {"M+","M−","MR","MC"};
        for (final String memoryKey : memoryKeys) {
            Button memoryButton = new Button(this);
            memoryButton.setText(memoryKey);
            styleButton(memoryButton, "MR".equals(memoryKey));
            memoryButton.setOnClickListener(v -> handleMemoryKey(memoryKey));
            memoryTools.addView(memoryButton, new LinearLayout.LayoutParams(0, dp(44), 1f));
        }
        root.addView(memoryTools, matchWrap());
        Button variableButton = new Button(this);
        updateVariableButton(variableButton);
        styleButton(variableButton, false);
        variableButton.setOnClickListener(v -> promptVariableX(variableButton));
        root.addView(variableButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));

        Button photoSolve = new Button(this);
        photoSolve.setText("عکس بگیر و سؤال را حل کن");
        styleButton(photoSolve, true);
        photoSolve.setOnClickListener(v -> captureQuestionPhoto());
        root.addView(photoSolve, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56)));

        Button learning = new Button(this);
        learning.setText("آموزش و کتابخانهٔ ریاضی");
        styleButton(learning, true);
        learning.setOnClickListener(v -> showLearningGrades());
        root.addView(learning, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54)));

        Button advanced = new Button(this);
        advanced.setText("ابزارهای پیشرفته ریاضی");
        styleButton(advanced, true);
        advanced.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showAdvancedTools(); }
        });
        root.addView(advanced, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54)));

        String[][] keys = {
            {"7","8","9","÷"}, {"4","5","6","×"}, {"1","2","3","−"},
            {"0",".","(",")"}, {"+","−","^","!"},
            {"√","∛","∜","%"},
            {"sin(","cos(","tan(","log("},
            {"asin(","acos(","atan(","ln("},
            {"abs(","exp(","floor(","ceil("},
            {"round(","root(",";","پاک"},
            {"π","e","x","⌫"},
            {"کسر","توان","رادیکال","ANS"}
        };
        for (String[] row : keys) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (final String key : row) {
                Button b = new Button(this);
                b.setText(key);
                b.setTextSize(16);
                styleButton(b, "پاک".equals(key));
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
        styleButton(equals, true);
        equals.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { calculate(); }
        });
        root.addView(equals, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(58)));
        FrameLayout stage = new FrameLayout(this);
        ImageView castleBackground = new ImageView(this);
        castleBackground.setImageResource(R.drawable.night_castle_bg);
        castleBackground.setScaleType(ImageView.ScaleType.CENTER_CROP);
        castleBackground.setContentDescription(null);
        stage.addView(castleBackground, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        View readabilityScrim = new View(this);
        readabilityScrim.setBackgroundColor(Color.argb(112, 3, 7, 18));
        stage.addView(readabilityScrim, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        stage.addView(scroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(stage);
    }


    private void showLearningGrades() {
        final String[] grades = {"اول", "دوم", "سوم", "چهارم", "پنجم", "ششم", "هفتم", "هشتم", "نهم", "دهم", "یازدهم", "دوازدهم"};
        new AlertDialog.Builder(this).setTitle("پایهٔ تحصیلی را انتخاب کن")
                .setItems(grades, (dialog, which) -> showLearningResources(which)).show();
    }

    private void showLearningResources(int gradeIndex) {
        int gradeNumber = gradeIndex + 1;
        if (gradeNumber < 7) {
            new AlertDialog.Builder(this)
                    .setTitle("ریاضی پایهٔ " + new String[]{"اول","دوم","سوم","چهارم","پنجم","ششم"}[gradeIndex])
                    .setMessage("منابع این پایه هنوز به کتابخانهٔ آفلاین اضافه نشده‌اند. نسخهٔ یکپارچهٔ NIGHT MATH پایه‌های ۱ تا ۱۲ را پشتیبانی می‌کند.")
                    .setPositiveButton("کتاب‌های رسمی", (dialog, which) ->
                            openLearningUrl("https://chap.sch.ir/"))
                    .setNegativeButton("بستن", null).show();
            return;
        }
        int index = gradeNumber - 7;
        final String grade = new String[]{"هفتم","هشتم","نهم","دهم","یازدهم","دوازدهم"}[index];
        final String hamyar = new String[]{
                "https://hamyar.me/gam-riaiz7/",
                "https://hamyar.me/gambegam-8-riazi/",
                "https://hamyar.me/gambegam-9-riazi/",
                "https://hamyar.me/gam-riazi10/",
                "https://hamyar.me/topics/paye11/",
                "https://hamyar.me/topics/پایه-دوازدهم/"
        }[index];
        final String[] videoUrls;
        final String[] videoTitles;
        if (index == 0) {
            videoTitles = new String[]{"الگوهای عددی – دکتر طاهره شهرکی","حل نمونه سؤال – قسمت ۱","حل نمونه سؤال – قسمت ۲","حل نمونه سؤال – قسمت ۳"};
            videoUrls = new String[]{"https://aparat.com/v/pvy4br8","https://aparat.com/v/mitv6iq","https://aparat.com/v/lsvu7e4","https://aparat.com/v/hmk1u8l"};
        } else if (index == 1) {
            videoTitles = new String[]{"حل نمونه سؤال – سری ۳، قسمت ۱","حل نمونه سؤال – سری ۳، قسمت ۲","حل نمونه سؤال – سری ۳، قسمت ۳","حل نمونه سؤال – سری ۲، قسمت ۱"};
            videoUrls = new String[]{"https://aparat.com/v/zgr0310","https://aparat.com/v/znnmn1b","https://aparat.com/v/jbnu291","https://aparat.com/v/qutm61e"};
        } else if (index == 2) {
            videoTitles = new String[]{"نماد علمی","جذر و رادیکال","ریشه‌گیری","توان"};
            videoUrls = new String[]{"https://aparat.com/v/ipfblcv","https://aparat.com/v/jcx4873","https://aparat.com/v/mxm1tal","https://aparat.com/v/baiyc19"};
        } else {
            videoTitles = new String[]{"جستجوی آموزش‌های ریاضی " + grade + " در آپارات"};
            videoUrls = new String[]{"https://www.aparat.com/result/" + Uri.encode("طاهره شهرکی ریاضی " + grade)};
        }
        final String[] choices = new String[videoTitles.length + 1];
        choices[0] = "گام‌به‌گام و پاسخ تمرین‌ها در همیار";
        System.arraycopy(videoTitles, 0, choices, 1, videoTitles.length);
        new AlertDialog.Builder(this).setTitle("ریاضی پایهٔ " + grade)
                .setItems(choices, (dialog, which) -> {
                    if (which == 0) openLearningUrl(hamyar);
                    else openLearningUrl(videoUrls[which - 1]);
                }).setNegativeButton("بازگشت", null).show();
    }

    private void openLearningUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception error) {
            Toast.makeText(this, "مرورگر یا برنامهٔ بازکنندهٔ لینک در دسترس نیست",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void updateGradePicker(Button button) {
        String[] names = {"اول","دوم","سوم","چهارم","پنجم","ششم",
                "هفتم","هشتم","نهم","دهم","یازدهم","دوازدهم"};
        button.setText("پایهٔ من: " + names[Math.max(1, Math.min(12, selectedGrade)) - 1] + "  ✎");
    }

    private void chooseGrade(Button button) {
        String[] names = {"اول","دوم","سوم","چهارم","پنجم","ششم",
                "هفتم","هشتم","نهم","دهم","یازدهم","دوازدهم"};
        new AlertDialog.Builder(this).setTitle("پایهٔ تحصیلی")
                .setSingleChoiceItems(names, selectedGrade - 1, (dialog, which) -> {
                    selectedGrade = which + 1;
                    localStore.edit().putInt("selected_grade", selectedGrade).apply();
                    updateGradePicker(button);
                    dialog.dismiss();
                }).setNegativeButton("بستن", null).show();
    }

    private static final int REQUEST_QUESTION_PHOTO = 7312;

    private void captureQuestionPhoto() {
        Intent camera = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
        if (camera.resolveActivity(getPackageManager()) == null) {
            Toast.makeText(this, "برنامهٔ دوربین در دسترس نیست", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            startActivityForResult(camera, REQUEST_QUESTION_PHOTO);
        } catch (Exception error) {
            Toast.makeText(this, "بازکردن دوربین ممکن نشد", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_QUESTION_PHOTO || resultCode != RESULT_OK || data == null) return;
        Object extra = data.getExtras() == null ? null : data.getExtras().get("data");
        if (!(extra instanceof Bitmap)) {
            Toast.makeText(this, "عکس قابل خواندن نبود؛ دوباره عکس بگیر", Toast.LENGTH_LONG).show();
            return;
        }
        recognizeQuestion((Bitmap) extra);
    }

    private void recognizeQuestion(Bitmap bitmap) {
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        recognizer.process(image)
                .addOnSuccessListener(result -> {
                    recognizer.close();
                    String extracted = normalizeMathText(result.getText());
                    showRecognizedQuestion(extracted);
                })
                .addOnFailureListener(error -> {
                    recognizer.close();
                    Toast.makeText(this, "تشخیص متن عکس ناموفق بود؛ عکس واضح‌تری بگیر", Toast.LENGTH_LONG).show();
                });
    }

    private String normalizeMathText(String text) {
        if (text == null) return "";
        return text.replace('۰','0').replace('۱','1').replace('۲','2')
                .replace('۳','3').replace('۴','4').replace('۵','5')
                .replace('۶','6').replace('۷','7').replace('۸','8')
                .replace('۹','9').replace('٠','0').replace('١','1')
                .replace('٢','2').replace('٣','3').replace('٤','4')
                .replace('٥','5').replace('٦','6').replace('٧','7')
                .replace('٨','8').replace('٩','9')
                .replace('×','*').replace('÷','/').replace('−','-')
                .replace('٫','.').trim();
    }

    private void showRecognizedQuestion(String recognized) {
        final EditText editable = new EditText(this);
        editable.setText(recognized);
        editable.setMinLines(3);
        editable.setTextSize(17);
        editable.setHint("عبارت یا معادلهٔ ریاضی تشخیص‌داده‌شده");
        new AlertDialog.Builder(this)
                .setTitle("متن تشخیص‌داده‌شده — قبل از حل بررسی کن")
                .setMessage("پایهٔ انتخاب‌شده: " + selectedGrade + " | در این نسخه تشخیص آفلاین متن و محاسبهٔ عبارت‌های ریاضی فعال است؛ حل مسئله‌های متنی و هندسه از روی عکس هنوز در حال توسعه است. اگر OCR اشتباه خوانده، متن را اصلاح کن.")
                .setView(editable)
                .setPositiveButton("حل سؤال", (dialog, which) -> {
                    String question = editable.getText().toString().trim();
                    expression.setText(question);
                    expression.setSelection(expression.length());
                    calculate();
                })
                .setNegativeButton("لغو", null)
                .show();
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
        int start = Math.max(expression.getSelectionStart(), 0);
        int end = Math.max(expression.getSelectionEnd(), 0);
        if ("⌫".equals(key)) {
            if (start == end && start > 0) start--;
            expression.getText().replace(Math.min(start,end), Math.max(start,end), "");
            return;
        }
        if ("کسر".equals(key) || "توان".equals(key) || "رادیکال".equals(key)) {
            showStructuredComposer(key);
            return;
        }
        String insertion = key;
        int cursorOffset = key.length();
        if ("ANS".equals(key)) {
            if (exactFractionMode && lastExactAnswer != null) {
                insertion = lastExactAnswer.getNumerator() + "/" + lastExactAnswer.getDenominator();
            } else if (lastAnswer != null) {
                insertion = lastAnswer.stripTrailingZeros().toPlainString();
            } else {
                Toast.makeText(this, "هنوز پاسخ قبلی وجود ندارد", Toast.LENGTH_SHORT).show();
                return;
            }
            cursorOffset = insertion.length();
        } else if ("x".equals(key)) {
            insertion = "x";
            cursorOffset = 1;
        }
        expression.getText().replace(Math.min(start,end), Math.max(start,end), insertion);
        expression.setSelection(Math.min(expression.getText().length(), Math.min(start,end) + cursorOffset));
    }

    private void showStructuredComposer(String kind) {
        final boolean fraction = "کسر".equals(kind);
        final boolean power = "توان".equals(kind);
        final LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(4), dp(12), dp(4));
        final EditText first = new EditText(this);
        first.setSingleLine(true);
        first.setTextSize(18);
        first.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        final EditText second = new EditText(this);
        second.setSingleLine(true);
        second.setTextSize(18);
        second.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        if (fraction) {
            first.setHint("صورت کسر");
            second.setHint("مخرج کسر");
            panel.addView(first, matchWrap());
            TextView bar = new TextView(this);
            bar.setText("────────────");
            bar.setTextColor(Color.rgb(205,170,255));
            bar.setGravity(Gravity.CENTER);
            panel.addView(bar, matchWrap());
            panel.addView(second, matchWrap());
        } else if (power) {
            first.setHint("پایه");
            second.setHint("توان");
            panel.addView(first, matchWrap());
            panel.addView(second, matchWrap());
        } else {
            first.setHint("عبارت زیر رادیکال");
            panel.addView(first, matchWrap());
        }
        addComposerKeypad(panel, first, second, fraction || power);
        String title = fraction ? "ساخت کسر" : power ? "ساخت توان" : "ساخت رادیکال";
        final AlertDialog composer = new AlertDialog.Builder(this)
                .setTitle(title).setView(panel)
                .setPositiveButton("درج در عبارت", null)
                .setNegativeButton("لغو", null).create();
        composer.setOnShowListener(ignored -> composer.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    String a = first.getText().toString().trim();
                    String b = second.getText().toString().trim();
                    if (a.isEmpty() || (fraction && b.isEmpty()) || (power && b.isEmpty())) {
                        Toast.makeText(this, "همه قسمت‌های لازم را پر کن", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String template = fraction
                            ? "((" + a + ")/(" + b + "))"
                            : power ? "((" + a + ")^(" + b + "))" : "√(" + a + ")";
                    try {
                        if (exactFractionMode) new FractionExpressionEngine().evaluate(template);
                        else {
                            java.util.HashMap<String, BigDecimal> variables = new java.util.HashMap<String, BigDecimal>();
                            variables.put("x", variableX);
                            if (lastAnswer != null) variables.put("ans", lastAnswer);
                            engine.evaluate(template, variables);
                        }
                    } catch (RuntimeException invalid) {
                        Toast.makeText(this, "عبارت واردشده معتبر نیست: " + invalid.getMessage(),
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    int start = Math.max(expression.getSelectionStart(), 0);
                    int end = Math.max(expression.getSelectionEnd(), 0);
                    int from = Math.min(start, end);
                    expression.getText().replace(from, Math.max(start, end), template);
                    expression.setSelection(Math.min(expression.length(), from + template.length()));
                    composer.dismiss();
                }));
        composer.show();
    }

    private void addComposerKeypad(LinearLayout panel, EditText first, EditText second,
                                   boolean hasSecondField) {
        String[][] rows = {
            {"7", "8", "9", "÷"},
            {"4", "5", "6", "×"},
            {"1", "2", "3", "−"},
            {"0", ".", "(", ")"},
            {"+", "^", "√", "⌫"}
        };
        TextView hint = new TextView(this);
        hint.setText("برای واردکردن عملگرها از کلیدهای زیر استفاده کن");
        hint.setTextColor(Color.rgb(190, 180, 205));
        hint.setTextSize(12);
        hint.setPadding(0, dp(8), 0, dp(4));
        panel.addView(hint, matchWrap());
        for (String[] row : rows) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (String key : row) {
                Button button = new Button(this);
                button.setText(key);
                button.setTextSize(14);
                styleButton(button, "⌫".equals(key));
                line.addView(button, new LinearLayout.LayoutParams(0, dp(42), 1f));
                button.setOnClickListener(v -> {
                    EditText target = hasSecondField && second.hasFocus() ? second : first;
                    int start = Math.max(0, target.getSelectionStart());
                    int end = Math.max(0, target.getSelectionEnd());
                    if ("⌫".equals(key)) {
                        if (start == end && start > 0) start--;
                        target.getText().replace(Math.min(start, end), Math.max(start, end), "");
                    } else {
                        String insertion = "×".equals(key) ? "*" : "÷".equals(key) ? "/" : "−".equals(key) ? "-" : key;
                        target.getText().replace(Math.min(start, end), Math.max(start, end), insertion);
                        target.setSelection(Math.min(target.length(), Math.min(start, end) + insertion.length()));
                    }
                    target.requestFocus();
                });
            }
            panel.addView(line, matchWrap());
        }
    }

    private void updateVariableButton(Button button) {
        button.setText("مقدار متغیر x: " + variableX.stripTrailingZeros().toPlainString());
    }

    private void promptVariableX(Button button) {
        final EditText field = new EditText(this);
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        field.setText(variableX.stripTrailingZeros().toPlainString());
        final AlertDialog variableDialog = new AlertDialog.Builder(this)
                .setTitle("تنظیم مقدار x").setView(field)
                .setPositiveButton("ذخیره", null)
                .setNegativeButton("لغو", null).create();
        variableDialog.setOnShowListener(ignored ->
                variableDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    try {
                        BigDecimal parsed = parseDecimal(field.getText().toString());
                        variableX = parsed;
                        localStore.edit().putString("variable_x", variableX.toPlainString()).apply();
                        updateVariableButton(button);
                        variableDialog.dismiss();
                    } catch (RuntimeException error) {
                        Toast.makeText(this, "مقدار x نامعتبر است", Toast.LENGTH_SHORT).show();
                    }
                }));
        variableDialog.show();
    }

    private BigDecimal parseDecimal(String input) {
        StringBuilder normalized = new StringBuilder();
        for (int i=0;i<input.length();i++) {
            char ch = input.charAt(i);
            if (ch >= '۰' && ch <= '۹') ch = (char)('0' + ch - '۰');
            else if (ch >= '٠' && ch <= '٩') ch = (char)('0' + ch - '٠');
            if (ch == '٫' || ch == '،') ch = '.';
            normalized.append(ch);
        }
        return new BigDecimal(normalized.toString().trim());
    }

    private void handleMemoryKey(String key) {
        if ("MC".equals(key)) {
            memoryValue = BigDecimal.ZERO;
            localStore.edit().putString("memory", "0").apply();
            Toast.makeText(this, "حافظه پاک شد", Toast.LENGTH_SHORT).show();
            return;
        }
        if ("MR".equals(key)) {
            String value = memoryValue.stripTrailingZeros().toPlainString();
            int start = Math.max(expression.getSelectionStart(), 0);
            int end = Math.max(expression.getSelectionEnd(), 0);
            expression.getText().replace(Math.min(start,end), Math.max(start,end), value);
            expression.setSelection(Math.min(expression.getText().length(), Math.min(start,end)+value.length()));
            return;
        }
        if (lastAnswer == null) {
            Toast.makeText(this, "ابتدا یک محاسبه انجام بده", Toast.LENGTH_SHORT).show();
            return;
        }
        memoryValue = "M+".equals(key)
                ? memoryValue.add(lastAnswer, ExpressionEngine.MC)
                : memoryValue.subtract(lastAnswer, ExpressionEngine.MC);
        localStore.edit().putString("memory", memoryValue.toPlainString()).apply();
        Toast.makeText(this, "حافظه به‌روزرسانی شد", Toast.LENGTH_SHORT).show();
    }

    private void calculate() {
        String entered = expression.getText().toString().trim();
        try {
            if (exactFractionMode) {
                RationalNumber result = new FractionExpressionEngine().evaluate(entered);
                lastExactAnswer = result;
                lastAnswer = result.toBigDecimal(ExpressionEngine.MC);
                answer.setText(result.toString());
                saveHistory(entered, result.toString());
            } else {
                java.util.HashMap<String, BigDecimal> variables = new java.util.HashMap<String, BigDecimal>();
                variables.put("x", variableX);
                if (lastAnswer != null) variables.put("ans", lastAnswer);
                CalculationResult result = engine.evaluate(entered, variables);
                lastAnswer = result.getValue();
                lastExactAnswer = null;
                answer.setText(result.toPlainString());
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
            if (items.length() == 0) {
                new AlertDialog.Builder(this).setMessage("هنوز محاسبه‌ای ذخیره نشده است")
                        .setPositiveButton("باشه", null).show();
                return;
            }
            final String[] entries = new String[items.length()];
            final String[] expressions = new String[items.length()];
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.getJSONObject(i);
                expressions[i] = item.optString("expression");
                entries[i] = expressions[i] + " = " + item.optString("result");
            }
            new AlertDialog.Builder(this).setTitle("تاریخچه محاسبات")
                    .setItems(entries, (dialog, which) -> {
                        expression.setText(expressions[which]);
                        expression.setSelection(expression.getText().length());
                    })
                    .setNegativeButton("بستن", null)
                    .setNeutralButton("پاک کردن تاریخچه", (dialog, which) -> {
                        localStore.edit().remove("history").apply();
                        Toast.makeText(this, "تاریخچه پاک شد", Toast.LENGTH_SHORT).show();
                    }).show();
        } catch (Exception error) {
            Toast.makeText(this, "خواندن تاریخچه ممکن نشد", Toast.LENGTH_SHORT).show();
        }
    }


    private interface ToolAction { String run(String input) throws Exception; }

    private void showAdvancedTools() {
        final String[] tools = {
            "حل معادله چندجمله‌ای تا درجه چهار",
            "مشتق و انتگرال نمادین چندجمله‌ای",
            "حل نامعادله چندجمله‌ای تا درجه دو",
            "ابزار ماتریس",
            "ابزار اعداد مختلط",
            "مشتق و انتگرال عددی",
            "نمونه‌های نمودار تابع",
            "آمار توصیفی",
            "جمع، تفریق و ضرب دو ماتریس",
            "ضرب ماتریس در عدد و رد ماتریس",
            "جمع و ضرب چندجمله‌ای‌ها",
            "محاسبات هندسه"
        };
        new AlertDialog.Builder(this).setTitle("ابزارهای تخصصی آفلاین")
                .setItems(tools, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            promptTool("ضرایب معادله", "از c تا ضریب بالاترین درجه؛ مثال درجه سه: -6,11,-6,1 | درجه چهار: 4,0,-5,0,1",
                                input -> {
                                    Polynomial p = parsePolynomial(input);
                                    return "ریشه‌های حقیقی (درجه سه و چهار تقریبی): " + p.realRoots();
                                });
                            break;
                        case 1:
                            promptTool("ضرایب چندجمله‌ای", "از درجه صفر به بالا؛ مثال: 2,3,1",
                                input -> {
                                    Polynomial p = parsePolynomial(input);
                                    return "مشتق: " + polynomialText(p.derivative())
                                        + "\nانتگرال با ثابت صفر: " + polynomialText(p.antiderivative(BigDecimal.ZERO));
                                });
                            break;
                        case 2:
                            promptTool("نامعادله", "c,b,a;GE یا LE یا GT یا LT",
                                input -> {
                                    String[] parts = input.split(";");
                                    if (parts.length != 2) throw new IllegalArgumentException("قالب: c,b,a;GE");
                                    Polynomial p = parsePolynomial(parts[0]);
                                    InequalitySolver.Relation relation = InequalitySolver.Relation.valueOf(parts[1].trim().toUpperCase());
                                    return "مجموعه جواب: " + InequalitySolver.solve(p, relation);
                                });
                            break;
                        case 3:
                            showMatrixTools();
                            break;
                        case 4:
                            showComplexTools();
                            break;
                        case 5:
                            promptTool("تابع و بازه", "عبارت;xشروع;xپایان;تعداد بازه زوج؛ مثال: x^2;0;2;100",
                                input -> {
                                    String[] p = input.split(";");
                                    if (p.length!=4) throw new IllegalArgumentException("چهار بخش با ; جدا کن");
                                    String expressionText=p[0].trim();
                                    double from=parseDecimal(p[1].trim()).doubleValue();
                                    double to=parseDecimal(p[2].trim()).doubleValue();
                                    int intervals=parseDecimal(p[3].trim()).intValueExact();
                                    double midpoint=(from+to)/2.0;
                                    double derivative=CalculatorWorkbench.numericalDerivative(engine, expressionText, midpoint, 0.0001);
                                    double integral=CalculatorWorkbench.numericalIntegral(engine, expressionText, from, to, intervals);
                                    return "مشتق تقریبی در x="+midpoint+": "+derivative
                                        +"\nانتگرال معین تقریبی: "+integral;
                                });
                            break;
                        case 6:
                            promptGraphTool();
                            break;
                        case 7:
                            promptTool("داده‌های آماری", "اعداد را با , جدا کن؛ مثال: 2,4,4,6,8",
                                input -> {
                                    String[] parts=input.split(",");
                                    List<BigDecimal> values=new ArrayList<BigDecimal>();
                                    for(String part:parts) values.add(parseDecimal(part.trim()));
                                    Statistics st=CalculatorWorkbench.statistics(values);
                                    StringBuilder out = new StringBuilder("تعداد: ").append(st.count())
                                        .append("\nمجموع: ").append(st.sum())
                                        .append("\nمیانگین: ").append(st.mean())
                                        .append("\nمیانه: ").append(st.median())
                                        .append("\nنما: ").append(st.modes())
                                        .append("\nکمینه: ").append(st.min())
                                        .append("\nبیشینه: ").append(st.max())
                                        .append("\nدامنه: ").append(st.range())
                                        .append("\nواریانس جامعه: ").append(st.variancePopulation())
                                        .append("\nانحراف معیار جامعه: ").append(st.standardDeviationPopulation());
                                    if (st.count() >= 2) {
                                        out.append("\nچارک اول: ").append(st.firstQuartile())
                                            .append("\nچارک سوم: ").append(st.thirdQuartile())
                                            .append("\nواریانس نمونه: ").append(st.varianceSample())
                                            .append("\nانحراف معیار نمونه: ").append(st.standardDeviationSample());
                                    }
                                    return out.toString();
                                });
                            break;
                        case 8:
                            promptTool("عملیات دو ماتریس", "A و B را با || جدا کن؛ هر ماتریس: سطرها با ; و درایه‌ها با ,؛ مثال: 1,2;3,4 || 2,0;1,2",
                                input -> {
                                    int separator = input.indexOf("||");
                                    if (separator < 0) throw new IllegalArgumentException("دو ماتریس را با || جدا کن");
                                    Matrix a = parseMatrix(input.substring(0, separator));
                                    Matrix b = parseMatrix(input.substring(separator + 2));
                                    return "جمع:\n" + matrixText(a.add(b))
                                        + "\nتفریق:\n" + matrixText(a.subtract(b))
                                        + "\nضرب:\n" + matrixText(a.multiply(b));
                                });
                            break;
                        case 9:
                            promptTool("ضرب اسکالر و رد ماتریس", "ماتریس || عدد؛ مثال: 1,2;3,4 || 3",
                                input -> {
                                    int separator = input.indexOf("||");
                                    if (separator < 0) throw new IllegalArgumentException("ماتریس و عدد را با || جدا کن");
                                    Matrix matrix = parseMatrix(input.substring(0, separator));
                                    BigDecimal scalar = parseDecimal(input.substring(separator + 2).trim());
                                    StringBuilder out = new StringBuilder("ضرب در عدد:\n")
                                        .append(matrixText(matrix.scale(scalar)));
                                    if (matrix.getRowCount() == matrix.getColumnCount())
                                        out.append("\nرد ماتریس: ").append(matrix.trace());
                                    else out.append("\nرد فقط برای ماتریس مربعی تعریف می‌شود.");
                                    return out.toString();
                                });
                            break;
                        case 10:
                            promptTool("چندجمله‌ای‌ها", "ضرایب هر کدام از درجه صفر به بالا؛ دو چندجمله‌ای را با || جدا کن؛ مثال: 1,2,1 || 3,1",
                                input -> {
                                    int separator = input.indexOf("||");
                                    if (separator < 0) throw new IllegalArgumentException("دو مجموعه ضریب را با || جدا کن");
                                    Polynomial a = parsePolynomial(input.substring(0, separator).trim());
                                    Polynomial b = parsePolynomial(input.substring(separator + 2).trim());
                                    return "جمع: " + polynomialText(a.add(b))
                                        + "\nتفریق: " + polynomialText(a.subtract(b))
                                        + "\nضرب: " + polynomialText(a.multiply(b));
                                });
                            break;
                        case 11:
                            showGeometryTools();
                            break;
                    }
                }).setNegativeButton("بستن", null).show();
    }


    /** Dedicated matrix menu: every operation has a clear input format and validation. */
    private void showMatrixTools() {
        final String[] actions = {
            "ویژگی‌های یک ماتریس (ترانهاده، رد، دترمینان، وارون)",
            "جمع، تفریق و ضرب دو ماتریس",
            "ضرب ماتریس در عدد (اسکالر)"
        };
        new AlertDialog.Builder(this).setTitle("ماشین حساب ماتریس")
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        promptTool("ورود ماتریس", "سطرها با ; و درایه‌ها با , جدا شوند؛ مثال: 1,2;3,4",
                                input -> {
                                    Matrix m = parseMatrix(input);
                                    StringBuilder out = new StringBuilder("ماتریس:\n")
                                            .append(matrixText(m))
                                            .append("\nترانهاده:\n").append(matrixText(m.transpose()));
                                    if (m.getRowCount() == m.getColumnCount()) {
                                        out.append("\nرد: ").append(m.trace())
                                           .append("\nدترمینان: ").append(m.determinant());
                                        try { out.append("\nوارون:\n").append(matrixText(m.inverse())); }
                                        catch (ArithmeticException ex) { out.append("\nماتریس وارون‌پذیر نیست."); }
                                    } else out.append("\nرد، دترمینان و وارون فقط برای ماتریس مربعی تعریف می‌شوند.");
                                    return out.toString();
                                });
                    } else if (which == 1) {
                        promptTool("عملیات دو ماتریس", "A و B را با || جدا کن؛ مثال: 1,2;3,4 || 2,0;1,2",
                                input -> {
                                    int separator = input.indexOf("||");
                                    if (separator < 0) throw new IllegalArgumentException("دو ماتریس را با || جدا کن");
                                    Matrix a = parseMatrix(input.substring(0, separator));
                                    Matrix b = parseMatrix(input.substring(separator + 2));
                                    return "جمع:\n" + matrixText(a.add(b))
                                            + "\nتفریق:\n" + matrixText(a.subtract(b))
                                            + "\nضرب:\n" + matrixText(a.multiply(b));
                                });
                    } else {
                        promptTool("ضرب اسکالر ماتریس", "ماتریس || عدد؛ مثال: 1,2;3,4 || 3",
                                input -> {
                                    int separator = input.indexOf("||");
                                    if (separator < 0) throw new IllegalArgumentException("ماتریس و عدد را با || جدا کن");
                                    Matrix m = parseMatrix(input.substring(0, separator));
                                    BigDecimal scalar = parseDecimal(input.substring(separator + 2).trim());
                                    return "نتیجه:\n" + matrixText(m.scale(scalar));
                                });
                    }
                }).setNegativeButton("بازگشت", null).show();
    }

    /** Separate real/imaginary fields avoid the ambiguous compact complex-number syntax. */
    private void showComplexTools() {
        final LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(4), dp(12), dp(4));
        final EditText ar = numericField("قسمت حقیقی عدد اول (a)");
        final EditText ai = numericField("قسمت موهومی عدد اول (b)");
        final EditText br = numericField("قسمت حقیقی عدد دوم (c)");
        final EditText bi = numericField("قسمت موهومی عدد دوم (d)");
        panel.addView(ar, matchWrap()); panel.addView(ai, matchWrap());
        panel.addView(br, matchWrap()); panel.addView(bi, matchWrap());
        final AlertDialog complexDialog = new AlertDialog.Builder(this)
                .setTitle("ماشین حساب اعداد مختلط")
                .setView(panel).setPositiveButton("محاسبه", null)
                .setNegativeButton("انصراف", null).create();
        complexDialog.setOnShowListener(ignored ->
                complexDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    try {
                        ComplexNumber a = new ComplexNumber(parseDecimal(ar.getText().toString()),
                                parseDecimal(ai.getText().toString()));
                        ComplexNumber b = new ComplexNumber(parseDecimal(br.getText().toString()),
                                parseDecimal(bi.getText().toString()));
                        String result = "عدد اول: " + a + "\nعدد دوم: " + b
                                + "\nجمع: " + a.add(b) + "\nتفریق: " + a.subtract(b)
                                + "\nضرب: " + a.multiply(b) + "\nتقسیم: " + a.divide(b)
                                + "\nمزدوج عدد اول: " + a.conjugate()
                                + "\nاندازه عدد اول: " + a.magnitude()
                                + "\nاندازه عدد دوم: " + b.magnitude();
                        complexDialog.dismiss();
                        showToolResult(result);
                    } catch (Exception error) {
                        Toast.makeText(this, error.getMessage() == null ? "ورودی نامعتبر است" : error.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                }));
        complexDialog.show();
    }

    private EditText numericField(String hint) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setTextSize(17);
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        field.setHint(hint);
        return field;
    }

    private void showGeometryTools() {
        final String[] shapes = {
            "دایره: مساحت و محیط",
            "مستطیل: مساحت و محیط",
            "مثلث: مساحت با سه ضلع",
            "قضیه فیثاغورس",
            "مکعب‌مستطیل: حجم و مساحت کل",
            "استوانه: حجم و مساحت کل",
            "کره: حجم و مساحت",
            "مخروط: حجم و مساحت کل",
            "ذوزنقه: مساحت",
            "مجموع زاویه‌های داخلی چندضلعی"
        };
        new AlertDialog.Builder(this).setTitle("هندسه آفلاین")
                .setItems(shapes, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            promptTool("دایره", "شعاع را وارد کن", input -> {
                                BigDecimal r = parseDecimal(input);
                                return "مساحت: " + GeometryCalculator.circleArea(r)
                                        + "\nمحیط: " + GeometryCalculator.circleCircumference(r);
                            });
                            break;
                        case 1:
                            promptTool("مستطیل", "طول,عرض؛ مثال: 5,3", input -> {
                                BigDecimal[] v = geometryValues(input, 2);
                                return "مساحت: " + GeometryCalculator.rectangleArea(v[0],v[1])
                                        + "\nمحیط: " + GeometryCalculator.rectanglePerimeter(v[0],v[1]);
                            });
                            break;
                        case 2:
                            promptTool("مساحت مثلث", "سه ضلع را وارد کن: a,b,c؛ مثال: 3,4,5", input -> {
                                BigDecimal[] v = geometryValues(input, 3);
                                return "مساحت با فرمول هرون: " + GeometryCalculator.triangleAreaHeron(v[0],v[1],v[2]);
                            });
                            break;
                        case 3:
                            promptTool("قضیه فیثاغورس", "دو ضلع قائم را وارد کن: a,b؛ مثال: 3,4", input -> {
                                BigDecimal[] v = geometryValues(input, 2);
                                return "وتر: " + GeometryCalculator.pythagoreanHypotenuse(v[0],v[1]);
                            });
                            break;
                        case 4:
                            promptTool("مکعب‌مستطیل", "طول,عرض,ارتفاع؛ مثال: 2,3,4", input -> {
                                BigDecimal[] v = geometryValues(input, 3);
                                return "حجم: " + GeometryCalculator.cuboidVolume(v[0],v[1],v[2])
                                        + "\nمساحت کل: " + GeometryCalculator.cuboidSurfaceArea(v[0],v[1],v[2]);
                            });
                            break;
                        case 5:
                            promptTool("استوانه", "شعاع,ارتفاع؛ مثال: 2,5", input -> {
                                BigDecimal[] v = geometryValues(input, 2);
                                return "حجم: " + GeometryCalculator.cylinderVolume(v[0],v[1])
                                        + "\nمساحت کل: " + GeometryCalculator.cylinderSurfaceArea(v[0],v[1]);
                            });
                            break;
                        case 6:
                            promptTool("کره", "شعاع را وارد کن", input -> {
                                BigDecimal r = parseDecimal(input);
                                return "حجم: " + GeometryCalculator.sphereVolume(r)
                                        + "\nمساحت سطح: " + GeometryCalculator.sphereSurfaceArea(r);
                            });
                            break;
                        case 7:
                            promptTool("مخروط", "شعاع,ارتفاع؛ مثال: 3,4", input -> {
                                BigDecimal[] v = geometryValues(input, 2);
                                return "حجم: " + GeometryCalculator.coneVolume(v[0],v[1])
                                        + "\nمساحت کل: " + GeometryCalculator.coneSurfaceArea(v[0],v[1]);
                            });
                            break;
                        case 8:
                            promptTool("ذوزنقه", "قاعده اول,قاعده دوم,ارتفاع؛ مثال: 8,4,3", input -> {
                                BigDecimal[] v = geometryValues(input, 3);
                                return "مساحت: " + GeometryCalculator.trapezoidArea(v[0],v[1],v[2]);
                            });
                            break;
                        case 9:
                            promptTool("چندضلعی منتظم", "تعداد ضلع‌ها؛ مثال: 5", input -> {
                                int sides = Integer.parseInt(input.trim());
                                BigDecimal sum = GeometryCalculator.regularPolygonInteriorAngleSum(sides);
                                return "مجموع زاویه‌های داخلی: " + sum + " درجه"
                                        + "\nاندازه هر زاویه (در چندضلعی منتظم): "
                                        + sum.divide(BigDecimal.valueOf(sides), ExpressionEngine.MC);
                            });
                            break;
                    }
                }).setNegativeButton("بستن", null).show();
    }

    private BigDecimal[] geometryValues(String input, int expected) {
        String[] parts = input.trim().split(",");
        if (parts.length != expected)
            throw new IllegalArgumentException("دقیقاً " + expected + " عدد را با , جدا کن");
        BigDecimal[] values = new BigDecimal[expected];
        for (int i=0;i<expected;i++) values[i] = parseDecimal(parts[i].trim());
        return values;
    }

    private void promptGraphTool() {
        final EditText field = new EditText(this);
        field.setSingleLine(false);
        field.setMinLines(2);
        field.setTextSize(17);
        field.setHint("عبارت;xکمینه;xبیشینه;تعداد نمونه؛ مثال: x^2;-2;2;301");
        final AlertDialog graphDialog = new AlertDialog.Builder(this)
                .setTitle("رسم نمودار آفلاین").setView(field)
                .setPositiveButton("رسم نمودار", null)
                .setNegativeButton("انصراف", null).create();
        graphDialog.setOnShowListener(ignored ->
                graphDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    try {
                        String[] parts = field.getText().toString().trim().split(";");
                        if (parts.length != 4)
                            throw new IllegalArgumentException("چهار بخش را با ; جدا کن");
                        int samples = parseDecimal(parts[3].trim()).intValueExact();
                        List<GraphSampler.Point> points = CalculatorWorkbench.graph(engine,
                                parts[0].trim(), parseDecimal(parts[1].trim()).doubleValue(),
                                parseDecimal(parts[2].trim()).doubleValue(), samples);
                        graphDialog.dismiss();
                        showInteractiveGraph(parts[0].trim(), points);
                    } catch (Exception error) {
                        Toast.makeText(this, error.getMessage()==null?"ورودی نمودار نامعتبر است":error.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                }));
        graphDialog.show();
    }

    private void showInteractiveGraph(String expressionText, List<GraphSampler.Point> points) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(8), dp(6), dp(8), dp(4));
        TextView formula = new TextView(this);
        formula.setText("f(x) = " + expressionText + "    •    لمس: مختصات | کشیدن: جابه‌جایی | دو انگشت: بزرگ‌نمایی");
        formula.setTextColor(Color.rgb(205, 180, 235));
        formula.setTextSize(12);
        formula.setPadding(dp(4), dp(4), dp(4), dp(8));
        panel.addView(formula, matchWrap());

        final TextView coordinate = new TextView(this);
        coordinate.setText("برای دیدن مختصات، روی نمودار لمس کن");
        coordinate.setTextColor(Color.WHITE);
        coordinate.setTextSize(13);
        coordinate.setPadding(dp(8), dp(8), dp(8), dp(8));
        panel.addView(coordinate, matchWrap());

        final FunctionGraphView graph = new FunctionGraphView(points,
                value -> coordinate.setText(value));
        LinearLayout.LayoutParams graphParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(360));
        panel.addView(graph, graphParams);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels = {"＋ بزرگ‌نمایی", "− کوچک‌نمایی", "بازنشانی"};
        for (int i=0;i<labels.length;i++) {
            final int action = i;
            Button button = new Button(this);
            button.setText(labels[i]);
            button.setTextSize(12);
            styleButton(button, i==2);
            button.setOnClickListener(v -> {
                if (action==0) graph.zoom(1.35f);
                else if (action==1) graph.zoom(1f/1.35f);
                else graph.resetView();
            });
            controls.addView(button, new LinearLayout.LayoutParams(0, dp(46), 1f));
        }
        panel.addView(controls, matchWrap());
        new AlertDialog.Builder(this).setTitle("نمودار تعاملی تابع")
                .setView(panel).setPositiveButton("بستن", null).show();
    }

    private interface GraphCoordinateListener { void onCoordinate(String value); }

    private final class FunctionGraphView extends View {
        private final List<GraphSampler.Point> points;
        private final GraphCoordinateListener coordinateListener;
        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint curvePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private double minX, maxX, minY, maxY;
        private double initialMinX, initialMaxX, initialMinY, initialMaxY;
        private double selectedX = Double.NaN, selectedY = Double.NaN;
        private float lastTouchX, lastTouchY, downX, downY;
        private boolean moved;
        private final android.view.ScaleGestureDetector scaleDetector;

        FunctionGraphView(List<GraphSampler.Point> points,
                          GraphCoordinateListener coordinateListener) {
            super(MainActivity.this);
            this.points = points;
            this.coordinateListener = coordinateListener;
            setMinimumHeight(dp(280));
            gridPaint.setColor(Color.rgb(54, 46, 68));
            gridPaint.setStrokeWidth(dp(1));
            axisPaint.setColor(Color.rgb(154, 137, 177));
            axisPaint.setStrokeWidth(dp(2));
            curvePaint.setColor(Color.rgb(190, 125, 255));
            curvePaint.setStrokeWidth(dp(3));
            curvePaint.setStyle(Paint.Style.STROKE);
            curvePaint.setStrokeCap(Paint.Cap.ROUND);
            curvePaint.setStrokeJoin(Paint.Join.ROUND);
            labelPaint.setColor(Color.rgb(190, 180, 205));
            labelPaint.setTextSize(dp(10));
            markerPaint.setColor(Color.rgb(255, 220, 130));
            markerPaint.setStrokeWidth(dp(2));
            markerPaint.setStyle(Paint.Style.STROKE);
            double x0 = points.get(0).getX();
            double x1 = points.get(points.size()-1).getX();
            double y0 = Double.POSITIVE_INFINITY, y1 = Double.NEGATIVE_INFINITY;
            for (GraphSampler.Point point : points) if (point.isFinite()) {
                y0 = Math.min(y0, point.getY());
                y1 = Math.max(y1, point.getY());
            }
            if (!Double.isFinite(y0) || !Double.isFinite(y1)) { y0=-1; y1=1; }
            if (y0==y1) { y0-=1; y1+=1; }
            double margin=(y1-y0)*0.08;
            minX=initialMinX=x0; maxX=initialMaxX=x1;
            minY=initialMinY=y0-margin; maxY=initialMaxY=y1+margin;
            scaleDetector = new android.view.ScaleGestureDetector(MainActivity.this,
                    new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override public boolean onScale(android.view.ScaleGestureDetector detector) {
                    zoomAt(detector.getScaleFactor(), detector.getFocusX(), detector.getFocusY());
                    return true;
                }
            });
        }

        private float plotLeft() { return dp(42); }
        private float plotRight() { return getWidth()-dp(12); }
        private float plotTop() { return dp(16); }
        private float plotBottom() { return getHeight()-dp(32); }

        void zoom(float factor) { zoomAt(factor, (plotLeft()+plotRight())/2f, (plotTop()+plotBottom())/2f); }

        void resetView() {
            minX=initialMinX; maxX=initialMaxX;
            minY=initialMinY; maxY=initialMaxY;
            selectedX=Double.NaN; selectedY=Double.NaN;
            coordinateListener.onCoordinate("نمای اولیه نمودار بازنشانی شد");
            invalidate();
        }

        private void zoomAt(float factor, float focusX, float focusY) {
            if (!(factor>0) || !Float.isFinite(factor)) return;
            factor=Math.max(0.2f,Math.min(5f,factor));
            float width=Math.max(1f,plotRight()-plotLeft());
            float height=Math.max(1f,plotBottom()-plotTop());
            double fx=Math.max(0,Math.min(1,(focusX-plotLeft())/width));
            double fy=Math.max(0,Math.min(1,(focusY-plotTop())/height));
            double anchorX=minX+fx*(maxX-minX);
            double anchorY=maxY-fy*(maxY-minY);
            double nextMinX=anchorX-(anchorX-minX)/factor;
            double nextMaxX=anchorX+(maxX-anchorX)/factor;
            double xWidth=Math.min(nextMaxX-nextMinX,initialMaxX-initialMinX);
            if (nextMinX<initialMinX) { nextMinX=initialMinX; nextMaxX=nextMinX+xWidth; }
            if (nextMaxX>initialMaxX) { nextMaxX=initialMaxX; nextMinX=nextMaxX-xWidth; }
            double nextMinY=anchorY-(anchorY-minY)/factor;
            double nextMaxY=anchorY+(maxY-anchorY)/factor;
            if (Double.isFinite(nextMinX)&&Double.isFinite(nextMaxX)
                    && Double.isFinite(nextMinY)&&Double.isFinite(nextMaxY)
                    && nextMaxX-nextMinX>1e-12 && nextMaxY-nextMinY>1e-12
                    && nextMaxX-nextMinX<1e15 && nextMaxY-nextMinY<1e15) {
                minX=nextMinX; maxX=nextMaxX; minY=nextMinY; maxY=nextMaxY;
                invalidate();
            }
        }

        @Override public boolean onTouchEvent(android.view.MotionEvent event) {
            scaleDetector.onTouchEvent(event);
            switch (event.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    lastTouchX=downX=event.getX();
                    lastTouchY=downY=event.getY();
                    moved=false;
                    return true;
                case android.view.MotionEvent.ACTION_POINTER_DOWN:
                    moved=true;
                    return true;
                case android.view.MotionEvent.ACTION_MOVE:
                    if (scaleDetector.isInProgress()) { moved=true; return true; }
                    if (event.getPointerCount()==1) {
                        float dx=event.getX()-lastTouchX, dy=event.getY()-lastTouchY;
                        if (Math.abs(event.getX()-downX)+Math.abs(event.getY()-downY)>dp(5)) moved=true;
                        if (moved) {
                            double xShift=dx/Math.max(1f,plotRight()-plotLeft())*(maxX-minX);
                            double yShift=dy/Math.max(1f,plotBottom()-plotTop())*(maxY-minY);
                            minX-=xShift; maxX-=xShift;
                            if (minX<initialMinX) { maxX+=initialMinX-minX; minX=initialMinX; }
                            if (maxX>initialMaxX) { minX-=maxX-initialMaxX; maxX=initialMaxX; }
                            minY+=yShift; maxY+=yShift;
                            invalidate();
                        }
                        lastTouchX=event.getX(); lastTouchY=event.getY();
                    }
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                    if (!moved && !scaleDetector.isInProgress()) selectPoint(event.getX(),event.getY());
                    performClick();
                    return true;
                case android.view.MotionEvent.ACTION_CANCEL:
                    return true;
                default: return true;
            }
        }

        private void selectPoint(float x, float y) {
            if (x<plotLeft() || x>plotRight() || y<plotTop() || y>plotBottom()) return;
            double fx=(x-plotLeft())/(plotRight()-plotLeft());
            double fy=(y-plotTop())/(plotBottom()-plotTop());
            double targetX=minX+fx*(maxX-minX);
            GraphSampler.Point nearest=null;
            double distance=Double.POSITIVE_INFINITY;
            for (GraphSampler.Point point : points) if (point.isFinite()) {
                double candidate=Math.abs(point.getX()-targetX);
                if (candidate<distance) { distance=candidate; nearest=point; }
            }
            if (nearest==null) return;
            selectedX=nearest.getX();
            selectedY=nearest.getY();
            coordinateListener.onCoordinate(String.format(java.util.Locale.US,
                    "نقطهٔ روی تابع:  x = %.6g     f(x) = %.6g",selectedX,selectedY));
            invalidate();
        }

        @Override public boolean performClick() {
            super.performClick();
            return true;
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.drawColor(Color.rgb(17,15,24));
            float left=plotLeft(), right=plotRight(), top=plotTop(), bottom=plotBottom();
            if (right<=left || bottom<=top || points.size()<2) return;
            for (int i=0;i<=4;i++) {
                float y=top+(bottom-top)*i/4f;
                canvas.drawLine(left,y,right,y,gridPaint);
                double yValue=maxY-(maxY-minY)*i/4.0;
                canvas.drawText(String.format(java.util.Locale.US,"%.3g",yValue),dp(2),y-dp(3),labelPaint);
                float x=left+(right-left)*i/4f;
                canvas.drawLine(x,top,x,bottom,gridPaint);
                double xValue=minX+(maxX-minX)*i/4.0;
                canvas.drawText(String.format(java.util.Locale.US,"%.3g",xValue),x-dp(10),bottom+dp(16),labelPaint);
            }
            if (minY<=0 && maxY>=0) {
                float y0=(float)(bottom-(0-minY)/(maxY-minY)*(bottom-top));
                canvas.drawLine(left,y0,right,y0,axisPaint);
            }
            if (minX<=0 && maxX>=0) {
                float x0=(float)(left+(0-minX)/(maxX-minX)*(right-left));
                canvas.drawLine(x0,top,x0,bottom,axisPaint);
            }
            canvas.save();
            canvas.clipRect(left,top,right,bottom);
            Path path=new Path();
            boolean drawing=false;
            for (GraphSampler.Point point : points) {
                if (!point.isFinite() || point.getX()<minX || point.getX()>maxX) {
                    drawing=false; continue;
                }
                float px=(float)(left+(point.getX()-minX)/(maxX-minX)*(right-left));
                float py=(float)(bottom-(point.getY()-minY)/(maxY-minY)*(bottom-top));
                if (!Float.isFinite(py) || py<top-dp(2000) || py>bottom+dp(2000)) {
                    drawing=false; continue;
                }
                if (!drawing) { path.moveTo(px,py); drawing=true; }
                else path.lineTo(px,py);
            }
            canvas.drawPath(path,curvePaint);
            if (Double.isFinite(selectedX) && Double.isFinite(selectedY)) {
                float sx=(float)(left+(selectedX-minX)/(maxX-minX)*(right-left));
                float sy=(float)(bottom-(selectedY-minY)/(maxY-minY)*(bottom-top));
                markerPaint.setStyle(Paint.Style.STROKE);
                canvas.drawLine(sx,top,sx,bottom,markerPaint);
                canvas.drawLine(left,sy,right,sy,markerPaint);
                markerPaint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(sx,sy,dp(5),markerPaint);
            }
            canvas.restore();
        }
    }

    private void showToolResult(String result) {
        TextView output = new TextView(this);
        output.setText(result);
        output.setTextColor(Color.WHITE);
        output.setTextSize(16);
        output.setTextIsSelectable(true);
        output.setPadding(dp(16), dp(12), dp(16), dp(12));
        ScrollView container = new ScrollView(this);
        container.addView(output);
        new AlertDialog.Builder(this).setTitle("نتیجه")
                .setView(container)
                .setPositiveButton("کپی نتیجه", (dialog, which) -> {
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(ClipData.newPlainText("NIGHT MATH result", result));
                    Toast.makeText(this, "نتیجه کپی شد", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("بستن", null).show();
    }

    private void promptTool(String title, String hint, final ToolAction action) {
        final EditText field = new EditText(this);
        field.setSingleLine(false);
        field.setMinLines(2);
        field.setTextSize(17);
        field.setHint(hint);
        final AlertDialog toolDialog = new AlertDialog.Builder(this).setTitle(title).setView(field)
                .setPositiveButton("محاسبه", null)
                .setNegativeButton("انصراف", null).create();
        toolDialog.setOnShowListener(ignored -> toolDialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    try {
                        String result = action.run(field.getText().toString().trim());
                        toolDialog.dismiss();
                        showToolResult(result);
                    } catch (Exception error) {
                        Toast.makeText(this, error.getMessage()==null?"ورودی نامعتبر است":error.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                }));
        toolDialog.show();
    }

    private Matrix parseMatrix(String input) {
        String[] rows = input.trim().split(";");
        if (rows.length == 0) throw new IllegalArgumentException("ماتریس خالی است");
        BigDecimal[][] values = new BigDecimal[rows.length][];
        for (int r=0;r<rows.length;r++) {
            String row = rows[r].trim();
            if (row.isEmpty()) throw new IllegalArgumentException("سطر ماتریس خالی است");
            String[] cells = row.split(",");
            values[r] = new BigDecimal[cells.length];
            for (int col=0;col<cells.length;col++) {
                String cell = cells[col].trim();
                if (cell.isEmpty()) throw new IllegalArgumentException("درایه ماتریس خالی است");
                values[r][col] = parseDecimal(cell);
            }
        }
        return new Matrix(values);
    }

    private Polynomial parsePolynomial(String input) {
        String[] parts=input.split(",");
        if(parts.length==0 || parts.length>5)
            throw new IllegalArgumentException("حداکثر پنج ضریب از درجه صفر تا چهار وارد کن: c,b,a,d,e");
        BigDecimal[] coefficients=new BigDecimal[parts.length];
        for(int i=0;i<parts.length;i++) coefficients[i]=parseDecimal(parts[i].trim());
        return new Polynomial(coefficients);
    }

    private ComplexNumber parseComplex(String input) {
        String[] parts=input.split(",");
        if(parts.length!=2) throw new IllegalArgumentException("هر عدد مختلط باید به شکل a,b باشد");
        return new ComplexNumber(parseDecimal(parts[0].trim()),parseDecimal(parts[1].trim()));
    }

    private String polynomialText(Polynomial p) {
        StringBuilder out=new StringBuilder();
        for(int i=p.degree();i>=0;i--) {
            BigDecimal c=p.coefficient(i);
            if(c.signum()==0) continue;
            if(out.length()>0 && c.signum()>0) out.append(" + ");
            else if(c.signum()<0) out.append(" - ");
            BigDecimal magnitude=c.abs();
            if(i==0 || magnitude.compareTo(BigDecimal.ONE)!=0) out.append(magnitude.stripTrailingZeros().toPlainString());
            if(i>0) out.append("x");
            if(i>1) out.append("^").append(i);
        }
        return out.length()==0?"0":out.toString().trim();
    }

    private String matrixText(Matrix matrix) {
        StringBuilder out=new StringBuilder();
        for(int r=0;r<matrix.getRowCount();r++) {
            for(int c=0;c<matrix.getColumnCount();c++) {
                if(c>0) out.append("   ");
                out.append(matrix.get(r,c).stripTrailingZeros().toPlainString());
            }
            if(r+1<matrix.getRowCount()) out.append("\n");
        }
        return out.toString();
    }

    private void styleButton(Button button, boolean accent) {
        button.setTextColor(Color.rgb(242, 234, 255));
        button.setAllCaps(false);
        button.setBackgroundTintList(ColorStateList.valueOf(
                accent ? Color.argb(190, 92, 63, 139) : Color.argb(154, 30, 39, 62)));
        button.setElevation(dp(5));
        button.setTranslationZ(dp(2));
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }
    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
