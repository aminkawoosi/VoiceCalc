
package com.voicecalc;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import com.oncillaai.tinyava.engine.TinyAvaSpeaker;
import com.oncillaai.tinyava.engine.VoskSpeechRecognizer;

import java.io.OutputStream;
import java.math.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    private static final int MIC_PERMISSION = 1001;
    private static final int EXCEL_REQUEST = 2001;

    TextView display, status;
    Button sound, mic;

    String expr = "";
    boolean fresh = false;

    boolean speechEnabled = true;
    boolean modelReady = false;
    boolean listening = false;

    StringBuilder spokenBuffer = new StringBuilder();

    TinyAvaSpeaker speaker;
    VoskSpeechRecognizer vosk;
    CalculationHistory history;

    // ---------------- SPEECH ----------------

    void initSpeech() {

        speaker = new TinyAvaSpeaker(this);
        history = new CalculationHistory(this);

        vosk = new VoskSpeechRecognizer(
                this,
                new VoskSpeechRecognizer.Listener() {

                    @Override
                    public void onReady() {
                        runOnUiThread(() -> {
                            modelReady = true;
                            status.setText("تشخیص گفتار فارسی آماده است");
                        });
                    }

                    @Override
                    public void onPartialText(String text) {
                        runOnUiThread(() -> {

                            if (!listening) return;

                            String preview = spokenBuffer.toString()
                                    + " " + text;

                            display.setText(
                                    preview.trim().isEmpty()
                                            ? "..."
                                            : preview.trim()
                            );

                            status.setText("در حال شنیدن: " + text);
                        });
                    }

                    @Override
                    public void onText(String text) {

                        runOnUiThread(() -> {

                            if (!listening || text == null) return;

                            String clean = text.trim();

                            if (clean.isEmpty()) return;

                            if (spokenBuffer.length() > 0) {
                                spokenBuffer.append(" ");
                            }

                            spokenBuffer.append(clean);

                            String current = spokenBuffer.toString();

                            display.setText(current);
                            status.setText("دریافت شد: " + clean);

                            if (hasCalculateCommand(current)) {

                                spokenBuffer = new StringBuilder(
                                        removeCalculateCommand(current)
                                );

                                finishListeningAndCalculate();
                            }
                        });
                    }

                    @Override
                    public void onError(String message) {

                        runOnUiThread(() -> {

                            listening = false;

                            if (mic != null) {
                                mic.setText("🎙 محاسبه با صدا");
                            }

                            status.setText(message);
                            refresh();
                        });
                    }
                }
        );

        status.setText("در حال آماده‌سازی مدل گفتار فارسی...");
        vosk.initialize();
    }

    static boolean hasCalculateCommand(String s) {

        if (s == null) return false;

        String t = s.replace("‌", " ")
                .replace("  ", " ")
                .trim();

        return t.contains("حساب کن")
                || t.contains("حسابکن")
                || t.contains("مساوی")
                || t.contains("برابر");
    }

    static String removeCalculateCommand(String s) {

        return s.replace("حساب کن", " ")
                .replace("حسابکن", " ")
                .replace("مساوی است", " ")
                .replace("مساوی", " ")
                .replace("برابر است", " ")
                .replace("برابر", " ")
                .trim();
    }

    boolean startsWithOperator(String s) {

        if (s == null) return false;

        String t = s.trim();

        return t.startsWith("+")
                || t.startsWith("−")
                || t.startsWith("×")
                || t.startsWith("÷")
                || t.startsWith("^");
    }

    void mergeSpokenExpression() {

        String spoken = normalize(spokenBuffer.toString()).trim();

        if (spoken.isEmpty()) return;

        if (fresh) {

            if (startsWithOperator(spoken)) {
                expr = expr + spoken;
            } else {
                expr = spoken;
            }

        } else if (!expr.isEmpty() && startsWithOperator(spoken)) {

            expr = expr + spoken;

        } else if (!expr.isEmpty()) {

            expr = expr + spoken;

        } else {

            expr = spoken;
        }

        fresh = false;
    }

    void finishListeningAndCalculate() {

        if (!listening) return;

        listening = false;

        if (vosk != null) {
            vosk.stopListening();
        }

        if (mic != null) {
            mic.setText("🎙 محاسبه با صدا");
        }

        mergeSpokenExpression();
        refresh();

        if (expr.isEmpty()) {
            status.setText("عبارتی برای محاسبه دریافت نشد");
            return;
        }

        calculate();
    }

    void stopListeningKeepExpression() {

        if (!listening) return;

        listening = false;

        if (vosk != null) {
            vosk.stopListening();
        }

        if (mic != null) {
            mic.setText("🎙 محاسبه با صدا");
        }

        mergeSpokenExpression();

        refresh();
        status.setText("شنیدن متوقف شد");
    }

    // ---------------- NUMBER SPEECH ----------------

    static String numberWords(String n) {

        String[] a = {
                "صفر","یک","دو","سه","چهار","پنج","شش","هفت",
                "هشت","نه","ده","یازده","دوازده","سیزده",
                "چهارده","پانزده","شانزده","هفده","هجده","نوزده"
        };

        String[] tens = {
                "","","بیست","سی","چهل","پنجاه",
                "شصت","هفتاد","هشتاد","نود"
        };

        String[] hundreds = {
                "","صد","دویست","سیصد","چهارصد",
                "پانصد","ششصد","هفتصد","هشتصد","نهصد"
        };

        String[] scale = {
                "","هزار","میلیون","میلیارد",
                "تریلیون","کوادریلیون"
        };

        if (n.startsWith("-")) {
            return "منفی " + numberWords(n.substring(1));
        }

        String[] d = n.split("\\.", 2);
        String whole = d[0];

        ArrayList<String> groups = new ArrayList<>();
        int level = 0;

        for (int end = whole.length(); end > 0; end -= 3) {

            int start = Math.max(0, end - 3);
            int v = Integer.parseInt(whole.substring(start, end));

            if (v != 0) {

                ArrayList<String> parts = new ArrayList<>();

                if (v >= 100) {
                    parts.add(hundreds[v / 100]);
                    v %= 100;
                }

                if (v >= 20) {
                    parts.add(tens[v / 10]);
                    v %= 10;
                }

                if (v > 0) {
                    parts.add(a[v]);
                }

                String g = String.join(" و ", parts);

                if (level > 0) {
                    g += " " + (
                            level < scale.length
                                    ? scale[level]
                                    : "ضرب در ده به توان " + (level * 3)
                    );
                }

                groups.add(0, g);
            }

            level++;
        }

        String out = groups.isEmpty()
                ? "صفر"
                : String.join(" و ", groups);

        if (d.length > 1) {

            out += " ممیز";

            for (char c : d[1].toCharArray()) {
                if (c >= '0' && c <= '9') {
                    out += " " + a[c - '0'];
                }
            }
        }

        return out;
    }

    void speak(String number) {

        if (!speechEnabled || speaker == null) return;

        speaker.speak("نتیجه: " + numberWords(number));
    }

    // ---------------- NUMBER DISPLAY ----------------

    static String persianDigits(String s) {

        StringBuilder out = new StringBuilder();

        for (char c : s.toCharArray()) {

            if (c >= '0' && c <= '9') {
                out.append((char) ('۰' + c - '0'));
            } else {
                out.append(c);
            }
        }

        return out.toString();
    }

    static String formatNumber(String number) {

        if (number == null || number.isEmpty()) return "";

        String value = number.replace(',', '.');

        boolean negative = value.startsWith("-");

        if (negative) {
            value = value.substring(1);
        }

        String[] parts = value.split("\\.", 2);

        String integer = parts[0];
        StringBuilder grouped = new StringBuilder();

        for (int i = 0; i < integer.length(); i++) {

            if (i > 0 && (integer.length() - i) % 3 == 0) {
                grouped.append('٬');
            }

            grouped.append(integer.charAt(i));
        }

        String result = grouped.toString();

        if (parts.length > 1) {
            result += "٫" + parts[1];
        }

        if (negative) {
            result = "−" + result;
        }

        return persianDigits(result);
    }

    static String formatExpression(String expression) {

        if (expression == null || expression.isEmpty()) return "";

        Matcher matcher = Pattern.compile(
                "\\d+(?:\\.\\d+)?"
        ).matcher(expression);

        StringBuffer result = new StringBuffer();

        while (matcher.find()) {

            String formatted = formatNumber(matcher.group());

            matcher.appendReplacement(
                    result,
                    Matcher.quoteReplacement(formatted)
            );
        }

        matcher.appendTail(result);

        return result.toString();
    }

    // ---------------- LIFECYCLE ----------------

    @Override
    protected void onDestroy() {

        if (vosk != null) {
            vosk.release();
        }

        if (speaker != null) {
            speaker.release();
        }

        super.onDestroy();
    }

    int dp(int x) {
        return Math.round(
                x * getResources().getDisplayMetrics().density
        );
    }

    GradientDrawable bg(int color, int radius) {

        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));

        return d;
    }

    // ---------------- ABOUT ----------------

    void showAbout() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(24), dp(24), dp(24), dp(24));
        layout.setBackground(bg(0xff10283f, 20));

        TextView logo = new TextView(this);
        logo.setText("VoiceCalc");
        logo.setTextSize(30);
        logo.setTextColor(Color.WHITE);
        logo.setGravity(Gravity.CENTER);
        logo.setTypeface(null, 1);
        layout.addView(logo);

        TextView subtitle = new TextView(this);
        subtitle.setText("ماشین حساب صوتی هوشمند");
        subtitle.setTextSize(16);
        subtitle.setTextColor(0xffb7d5e7);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(8), 0, dp(20));
        layout.addView(subtitle);

        TextView developer = new TextView(this);
        developer.setText("DEVELOPED BY\nAmin Kawoosi");
        developer.setTextSize(19);
        developer.setTextColor(Color.WHITE);
        developer.setGravity(Gravity.CENTER);
        developer.setPadding(0, dp(12), 0, dp(20));
        layout.addView(developer);

        TextView details = new TextView(this);
        details.setText(
                "Version: 1.0\n\n" +
                "Package: com.voicecalc\n\n" +
                "© 2027 Amin Kawoosi\n" +
                "All rights reserved."
        );

        details.setTextSize(14);
        details.setTextColor(0xffb7d5e7);
        details.setGravity(Gravity.CENTER);
        layout.addView(details);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(layout)
                .setPositiveButton("بستن", (d, w) -> d.dismiss())
                .create();

        dialog.show();

        dialog.getWindow().setBackgroundDrawableResource(
                android.R.color.transparent
        );
    }

    // ---------------- HISTORY ----------------

    void showHistory() {

        if (history == null) {
            status.setText("تاریخچه هنوز آماده نیست");
            return;
        }

        ArrayList<CalculationHistory.Entry> entries = history.getAll();

        if (entries.isEmpty()) {

            new AlertDialog.Builder(this)
                    .setTitle("تاریخچه محاسبات")
                    .setMessage("هنوز محاسبه‌ای ثبت نشده است.")
                    .setPositiveButton("بستن", null)
                    .show();

            return;
        }

        StringBuilder text = new StringBuilder();

        for (int i = entries.size() - 1; i >= 0; i--) {

            CalculationHistory.Entry item = entries.get(i);

            text.append("شماره ")
                    .append(entries.size() - i)
                    .append("\n");

            text.append(item.date)
                    .append("\n");

            text.append(formatExpression(item.expression))
                    .append(" = ")
                    .append(formatExpression(item.result))
                    .append("\n\n");
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("تاریخچه محاسبات")
                .setMessage(text.toString())
                .setPositiveButton("کپی همه", (d, w) -> copyHistory())
                .setNegativeButton("بستن", null)
                .create();

        dialog.show();
    }

    void copyHistory() {

        ArrayList<CalculationHistory.Entry> entries = history.getAll();

        if (entries.isEmpty()) {
            status.setText("تاریخچه خالی است");
            return;
        }

        StringBuilder text = new StringBuilder();

        for (int i = 0; i < entries.size(); i++) {

            CalculationHistory.Entry item = entries.get(i);

            text.append(i + 1)
                    .append(". ")
                    .append(item.date)
                    .append("\n");

            text.append(formatExpression(item.expression))
                    .append(" = ")
                    .append(formatExpression(item.result))
                    .append("\n\n");
        }

        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);

        clipboard.setPrimaryClip(
                ClipData.newPlainText("VoiceCalc History", text.toString())
        );

        status.setText("تاریخچه در حافظه کپی شد");
    }

    // ---------------- EXCEL EXPORT ----------------

    void exportExcel() {

        if (history == null || history.getAll().isEmpty()) {

            status.setText("تاریخچه‌ای برای خروجی گرفتن وجود ندارد");
            return;
        }

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);

        intent.addCategory(Intent.CATEGORY_OPENABLE);

        intent.setType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        );

        intent.putExtra(
                Intent.EXTRA_TITLE,
                "VoiceCalc-History.xlsx"
        );

        startActivityForResult(intent, EXCEL_REQUEST);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == EXCEL_REQUEST
                && resultCode == RESULT_OK
                && data != null
                && data.getData() != null) {

            saveExcelFile(data.getData());
        }
    }

    void saveExcelFile(Uri uri) {

        try {

            OutputStream output = getContentResolver()
                    .openOutputStream(uri);

            if (output == null) {
                throw new Exception("امکان ایجاد فایل وجود ندارد");
            }

            try {
                ExcelExporter.write(output, history.getAll());
                output.flush();
            } finally {
                output.close();
            }

            status.setText("فایل Excel با موفقیت ذخیره شد");

            new AlertDialog.Builder(this)
                    .setTitle("خروجی Excel")
                    .setMessage("فایل تاریخچه با موفقیت ذخیره شد.")
                    .setPositiveButton("باشه", null)
                    .show();

        } catch (Exception e) {

            status.setText("خطا در ساخت فایل Excel");

            new AlertDialog.Builder(this)
                    .setTitle("خطا")
                    .setMessage(
                            "ذخیره فایل انجام نشد:\n" + e.getMessage()
                    )
                    .setPositiveButton("باشه", null)
                    .show();
        }
    }

    // ---------------- MAIN UI ----------------

    @Override
    public void onCreate(Bundle b) {

        super.onCreate(b);

        getWindow().setStatusBarColor(0xff10283f);
        getWindow().setNavigationBarColor(0xff10283f);

        history = new CalculationHistory(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(dp(16), dp(16), dp(16), dp(8));
        root.setBackgroundColor(0xff10283f);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        setContentView(root);

        TextView title = new TextView(this);
        title.setText("ماشین حساب صوتی");
        title.setTextSize(25);
        title.setTextColor(-1);
        title.setGravity(Gravity.CENTER);

        root.addView(title);

        display = new TextView(this);
        display.setTextSize(30);
        display.setTextColor(-1);
        display.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        display.setPadding(dp(16), dp(8), dp(16), dp(8));
        display.setBackground(bg(0xff203d55, 18));

        display.setSingleLine(false);
        display.setMaxLines(5);

        LinearLayout.LayoutParams screen =
                new LinearLayout.LayoutParams(-1, 0, 1.3f);

        screen.setMargins(0, dp(14), 0, dp(8));

        root.addView(display, screen);

        status = new TextView(this);
        status.setText("در حال آماده‌سازی...");
        status.setTextColor(0xffb7d5e7);
        status.setGravity(Gravity.CENTER);

        root.addView(status);

        sound = button("🔊 خواندن جواب: روشن", 0xff31536b);
        sound.setTextSize(15);

        sound.setOnClickListener(v -> {

            speechEnabled = !speechEnabled;

            if (!speechEnabled && speaker != null) {
                speaker.stop();
            }

            sound.setText(
                    speechEnabled
                            ? "🔊 خواندن جواب: روشن"
                            : "🔇 خواندن جواب: خاموش"
            );
        });

        root.addView(
                sound,
                new LinearLayout.LayoutParams(-1, dp(38))
        );

        mic = button("🎙 محاسبه با صدا", 0xff087f8c);

        mic.setOnClickListener(v -> {

            if (listening) {
                finishListeningAndCalculate();
            } else {
                listen();
            }
        });

        root.addView(
                mic,
                new LinearLayout.LayoutParams(-1, dp(58))
        );

        // History and Excel buttons

        LinearLayout toolsRow = new LinearLayout(this);
        toolsRow.setOrientation(LinearLayout.HORIZONTAL);
        toolsRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        root.addView(
                toolsRow,
                new LinearLayout.LayoutParams(-1, dp(44))
        );

        Button historyButton = button("📋 تاریخچه", 0xff31536b);
        historyButton.setTextSize(14);
        historyButton.setOnClickListener(v -> showHistory());

        Button excelButton = button("📊 خروجی Excel", 0xff087f8c);
        excelButton.setTextSize(14);
        excelButton.setOnClickListener(v -> exportExcel());

        LinearLayout.LayoutParams toolParam =
                new LinearLayout.LayoutParams(0, -1, 1);

        toolParam.setMargins(dp(3), dp(3), dp(3), dp(3));

        toolsRow.addView(historyButton, toolParam);
        toolsRow.addView(excelButton, toolParam);

        String[][] keys = {
                {"C","⌫","(",")"},
                {"7","8","9","÷"},
                {"4","5","6","×"},
                {"1","2","3","−"},
                {"0",".","=","+"}
        };

        for (String[] row : keys) {

            LinearLayout r = new LinearLayout(this);
            r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

            root.addView(
                    r,
                    new LinearLayout.LayoutParams(-1, 0, 1)
            );

            for (String k : row) {

                int c = k.equals("=")
                        ? 0xff087f8c
                        : ("÷×−+C⌫()".contains(k)
                        ? 0xff31536b
                        : 0xff223e54);

                Button key = button(k, c);
                key.setTextSize(23);
                key.setOnClickListener(v -> key(k));

                LinearLayout.LayoutParams p =
                        new LinearLayout.LayoutParams(0, -1, 1);

                p.setMargins(dp(3), dp(3), dp(3), dp(3));

                r.addView(key, p);
            }
        }

        TextView footer = new TextView(this);
        footer.setText("Developed by Amin Kawoosi");
        footer.setTextSize(12);
        footer.setTextColor(0xffb7d5e7);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(8), 0, dp(2));
        footer.setClickable(true);
        footer.setFocusable(true);
        footer.setOnClickListener(v -> showAbout());

        root.addView(
                footer,
                new LinearLayout.LayoutParams(-1, dp(30))
        );

        refresh();

        initSpeech();
    }

    Button button(String s, int c) {

        Button b = new Button(this);

        b.setText(s);
        b.setTextColor(-1);
        b.setAllCaps(false);
        b.setTextSize(19);
        b.setBackground(bg(c, 14));
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(0, 0, 0, 0);

        return b;
    }

    void refresh() {

        display.setText(
                expr.isEmpty()
                        ? "۰"
                        : formatExpression(expr)
        );
    }

    // ---------------- KEYPAD ----------------

    void key(String k) {

        if (listening) {

            if (k.equals("=")) {
                finishListeningAndCalculate();
                return;
            }

            stopListeningKeepExpression();
        }

        if (k.equals("C")) {

            expr = "";
            fresh = false;
            spokenBuffer.setLength(0);
            status.setText("آماده");

        } else if (k.equals("⌫")) {

            if (!expr.isEmpty()) {
                expr = expr.substring(0, expr.length() - 1);
            }

            fresh = false;

        } else if (k.equals("=")) {

            calculate();

        } else {

            if (fresh && !"+−×÷^".contains(k)) {
                expr = "";
            }

            fresh = false;
            expr += k;
        }

        refresh();
    }

    // ---------------- CALCULATE ----------------

    void calculate() {

        try {

            if (expr.trim().isEmpty()) {
                throw new IllegalArgumentException();
            }

            String originalExpression = expr;

            Parser p = new Parser(expr);
            BigDecimal n = p.parse();

            expr = n.stripTrailingZeros().toPlainString();

            fresh = true;
            status.setText("نتیجه");

            if (history != null) {
                history.add(
                        originalExpression,
                        expr
                );
            }

            speak(expr);

        } catch (Exception e) {

            status.setText("عبارت نامعتبر یا تقسیم بر صفر");
        }

        refresh();
    }

    // ---------------- MICROPHONE ----------------

    void listen() {

        if (!modelReady) {
            status.setText("مدل فارسی هنوز آماده نشده است");
            return;
        }

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    MIC_PERMISSION
            );

            return;
        }

        beginListening();
    }

    void beginListening() {

        if (vosk == null || !modelReady) return;

        try {

            spokenBuffer.setLength(0);

            // نتیجه قبلی عمداً پاک نمی‌شود.

            refresh();

            listening = true;

            mic.setText("⏹ پایان شنیدن و محاسبه");

            status.setText("گوش می‌دهم... صحبت کنید");

            vosk.startListening();

        } catch (Exception e) {

            listening = false;
            mic.setText("🎙 محاسبه با صدا");

            status.setText("خطا در شروع میکروفون: " + e.getMessage());
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == MIC_PERMISSION) {

            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                beginListening();

            } else {

                status.setText("اجازه استفاده از میکروفون داده نشد");
            }
        }
    }

    // ---------------- PERSIAN VOICE NORMALIZER ----------------

    static String normalize(String s) {

        if (s == null) return "";

        s = s.toLowerCase(Locale.ROOT)
                .replace('ي', 'ی')
                .replace('ك', 'ک')
                .replace('‌', ' ')
                .replace('٫', '.');

        for (int i = 0; i < 10; i++) {

            s = s.replace((char) ('۰' + i), (char) ('0' + i))
                    .replace((char) ('٠' + i), (char) ('0' + i));
        }

        s = s.replace("حساب کن", " ")
                .replace("حسابکن", " ")
                .replace("مساوی است", " ")
                .replace("مساوی", " ")
                .replace("برابر است", " ")
                .replace("برابر", " ")
                .replace("چند می شود", " ")
                .replace("چند میشود", " ")
                .replace("ضرب در", " × ")
                .replace("ضربدر", " × ")
                .replace("ضرب", " × ")
                .replace("تقسیم بر", " ÷ ")
                .replace("تقسیم", " ÷ ")
                .replace("به علاوه", " + ")
                .replace("بعلاوه", " + ")
                .replace("به اضافه", " + ")
                .replace("اضافه", " + ")
                .replace("جمع", " + ")
                .replace("منهای", " − ")
                .replace("منها", " − ")
                .replace("تفریق", " − ")
                .replace("به توان", " ^ ")
                .replace("*", " × ")
                .replace("/", " ÷ ")
                .replace("-", " − ")
                .replace("=", " ");

        String[] words = {
                "صفر", "یک", "یه", "دو", "سه", "چهار", "پنج",
                "شش", "هفت", "هشت", "نه", "ده", "یازده",
                "دوازده", "سیزده", "چهارده", "پانزده",
                "شانزده", "هفده", "هجده", "نوزده",
                "بیست", "سی", "چهل", "پنجاه", "شصت",
                "هفتاد", "هشتاد", "نود", "صد", "دویست",
                "سیصد", "چهارصد", "پانصد", "ششصد",
                "هفتصد", "هشتصد", "نهصد",
                "هزار", "میلیون", "میلیارد", "تریلیون"
        };

        BigInteger[] vals = new BigInteger[words.length];

        for (int i = 0; i < vals.length; i++) {
            vals[i] = BigInteger.ZERO;
        }

        for (int i = 0; i <= 19; i++) {
            vals[i] = BigInteger.valueOf(i);
        }

        vals[2] = BigInteger.ONE;

        vals[20] = BigInteger.valueOf(20);
        vals[21] = BigInteger.valueOf(30);
        vals[22] = BigInteger.valueOf(40);
        vals[23] = BigInteger.valueOf(50);
        vals[24] = BigInteger.valueOf(60);
        vals[25] = BigInteger.valueOf(70);
        vals[26] = BigInteger.valueOf(80);
        vals[27] = BigInteger.valueOf(90);

        vals[28] = BigInteger.valueOf(100);
        vals[29] = BigInteger.valueOf(200);
        vals[30] = BigInteger.valueOf(300);
        vals[31] = BigInteger.valueOf(400);
        vals[32] = BigInteger.valueOf(500);
        vals[33] = BigInteger.valueOf(600);
        vals[34] = BigInteger.valueOf(700);
        vals[35] = BigInteger.valueOf(800);
        vals[36] = BigInteger.valueOf(900);

        vals[37] = BigInteger.valueOf(1000);
        vals[38] = BigInteger.valueOf(1000000);
        vals[39] = BigInteger.valueOf(1000000000L);
        vals[40] = BigInteger.valueOf(1000000000000L);

        StringBuilder out = new StringBuilder();

        String[] tokens = s.trim().split("\\s+");

        BigInteger total = BigInteger.ZERO;
        BigInteger part = BigInteger.ZERO;

        boolean pending = false;

        for (String t : tokens) {

            if (t.isEmpty()) continue;

            int idx = Arrays.asList(words).indexOf(t);

            if (idx >= 0) {

                BigInteger v = vals[idx];

                pending = true;

                if (v.compareTo(BigInteger.valueOf(1000)) >= 0) {

                    BigInteger base = part.equals(BigInteger.ZERO)
                            ? BigInteger.ONE
                            : part;

                    total = total.add(base.multiply(v));
                    part = BigInteger.ZERO;

                } else {

                    part = part.add(v);
                }

            } else if (t.equals("و") && pending) {

                // ادامه عدد فارسی

            } else {

                if (pending) {

                    out.append(total.add(part).toString());

                    total = BigInteger.ZERO;
                    part = BigInteger.ZERO;
                    pending = false;
                }

                out.append(t);
            }
        }

        if (pending) {
            out.append(total.add(part).toString());
        }

        return out.toString().replace(" ", "");
    }

    // ---------------- EXPRESSION PARSER ----------------

    static class Parser {

        String s;
        int i = 0;

        MathContext mc = MathContext.DECIMAL128;

        Parser(String s) {
            this.s = s.replace(" ", "");
        }

        char peek() {
            return i < s.length() ? s.charAt(i) : '\0';
        }

        boolean take(char c) {

            if (peek() == c) {
                i++;
                return true;
            }

            return false;
        }

        BigDecimal parse() {

            BigDecimal v = sum();

            if (i != s.length()) {
                throw new IllegalArgumentException();
            }

            return v;
        }

        BigDecimal sum() {

            BigDecimal v = term();

            while (true) {

                if (take('+')) {
                    v = v.add(term());

                } else if (take('−')) {
                    v = v.subtract(term());

                } else {
                    return v;
                }
            }
        }

        BigDecimal term() {

            BigDecimal v = power();

            while (true) {

                if (take('×')) {
                    v = v.multiply(power());

                } else if (take('÷')) {
                    v = v.divide(power(), mc);

                } else {
                    return v;
                }
            }
        }

        BigDecimal power() {

            BigDecimal v = atom();

            if (take('^')) {

                int n = power().intValueExact();

                if (n < 0 || n > 1000) {
                    throw new IllegalArgumentException();
                }

                v = v.pow(n, mc);
            }

            return v;
        }

        BigDecimal atom() {

            if (take('−')) return atom().negate();
            if (take('+')) return atom();

            if (take('(')) {

                BigDecimal v = sum();

                if (!take(')')) {
                    throw new IllegalArgumentException();
                }

                return v;
            }

            int start = i;

            while (Character.isDigit(peek()) || peek() == '.') {
                i++;
            }

            if (start == i) {
                throw new IllegalArgumentException();
            }

            return new BigDecimal(s.substring(start, i));
        }
    }
}
