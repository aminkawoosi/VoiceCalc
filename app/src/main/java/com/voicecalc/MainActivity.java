
package com.voicecalc;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.math.*;
import java.util.*;
import java.util.regex.*;

public class MainActivity extends Activity {

    TextView display, status;
    String expr = "";
    boolean fresh = false;
    TextToSpeech tts;
    boolean speechReady = false, speechEnabled = true;
    Button sound;

    void initSpeech() {
        tts = new TextToSpeech(this, code -> {
            if (code == TextToSpeech.SUCCESS && tts != null) {
                Locale fa = new Locale("fa", "IR");
                int r = tts.setLanguage(fa);
                speechReady = r >= TextToSpeech.LANG_AVAILABLE;
                if (!speechReady && status != null)
                    status.setText("صدای فارسی در موتور گفتار نصب نیست");
            }
        });
    }

    static String numberWords(String n) {
        String[] a = {"صفر","یک","دو","سه","چهار","پنج","شش","هفت","هشت","نه","ده","یازده","دوازده","سیزده","چهارده","پانزده","شانزده","هفده","هجده","نوزده"};
        String[] tens = {"","","بیست","سی","چهل","پنجاه","شصت","هفتاد","هشتاد","نود"};
        String[] hundreds = {"","صد","دویست","سیصد","چهارصد","پانصد","ششصد","هفتصد","هشتصد","نهصد"};
        String[] scale = {"","هزار","میلیون","میلیارد","تریلیون","کوادریلیون"};

        if (n.startsWith("-"))
            return "منفی " + numberWords(n.substring(1));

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
                if (v > 0) parts.add(a[v]);

                String g = String.join(" و ", parts);
                if (level > 0)
                    g += " " + (level < scale.length ? scale[level] : "ضرب در ده به توان " + (level * 3));

                groups.add(0, g);
            }
            level++;
        }

        String out = groups.isEmpty() ? "صفر" : String.join(" و ", groups);

        if (d.length > 1) {
            out += " ممیز";
            for (char c : d[1].toCharArray())
                out += " " + a[c - '0'];
        }
        return out;
    }

    void speak(String number) {
        if (!speechEnabled) return;

        if (!speechReady) {
            status.setText("برای خواندن جواب، صدای فارسی را در تنظیمات گفتار نصب کنید");
            return;
        }

        tts.speak("نتیجه: " + numberWords(number),
                TextToSpeech.QUEUE_FLUSH, null, "result");
    }

    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }

    int dp(int x) {
        return Math.round(x * getResources().getDisplayMetrics().density);
    }

    GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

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
        developer.setText("DEVELOPED BY\\nAmin Kawoosi");
        developer.setTextSize(19);
        developer.setTextColor(Color.WHITE);
        developer.setGravity(Gravity.CENTER);
        developer.setPadding(0, dp(12), 0, dp(20));
        layout.addView(developer);

        TextView details = new TextView(this);
        details.setText(
                "Version: 1.0\\n\\n" +
                "Package: com.voicecalc\\n\\n" +
                "© 2027 Amin Kawoosi\\n" +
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
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    }

    public void onCreate(Bundle b) {
        super.onCreate(b);

        getWindow().setStatusBarColor(0xff10283f);
        getWindow().setNavigationBarColor(0xff10283f);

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
        display.setTextSize(36);
        display.setTextColor(-1);
        display.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        display.setPadding(dp(16), dp(8), dp(16), dp(8));
        display.setBackground(bg(0xff203d55, 18));

        LinearLayout.LayoutParams screen =
                new LinearLayout.LayoutParams(-1, 0, 1.3f);
        screen.setMargins(0, dp(14), 0, dp(8));
        root.addView(display, screen);

        status = new TextView(this);
        status.setText("برای گفتن محاسبه، میکروفون را بزنید");
        status.setTextColor(0xffb7d5e7);
        status.setGravity(Gravity.CENTER);
        root.addView(status);

        sound = button("🔊 خواندن جواب: روشن", 0xff31536b);
        sound.setTextSize(15);
        sound.setOnClickListener(v -> {
            speechEnabled = !speechEnabled;
            if (!speechEnabled && tts != null) tts.stop();
            sound.setText(speechEnabled ?
                    "🔊 خواندن جواب: روشن" :
                    "🔇 خواندن جواب: خاموش");
        });
        root.addView(sound, new LinearLayout.LayoutParams(-1, dp(38)));

        initSpeech();

        Button mic = button("🎙  محاسبه با صدا", 0xff087f8c);
        mic.setOnClickListener(v -> listen());
        root.addView(mic, new LinearLayout.LayoutParams(-1, dp(58)));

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
            root.addView(r, new LinearLayout.LayoutParams(-1, 0, 1));

            for (String k : row) {
                int c = k.equals("=") ? 0xff087f8c :
                        ("÷×−+C⌫()".contains(k) ? 0xff31536b : 0xff223e54);

                Button key = button(k, c);
                key.setTextSize(23);
                key.setOnClickListener(v -> key(k));

                LinearLayout.LayoutParams p =
                        new LinearLayout.LayoutParams(0, -1, 1);
                p.setMargins(dp(3), dp(3), dp(3), dp(3));
                r.addView(key, p);
            }
        }

        // Developer footer
        TextView footer = new TextView(this);
        footer.setText("Developed by Amin Kawoosi");
        footer.setTextSize(12);
        footer.setTextColor(0xffb7d5e7);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(8), 0, dp(2));
        footer.setClickable(true);
        footer.setFocusable(true);
        footer.setOnClickListener(v -> showAbout());

        root.addView(footer,
                new LinearLayout.LayoutParams(-1, dp(30)));

        refresh();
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
        display.setText(expr.isEmpty() ? "0" : expr);
    }

    void key(String k) {
        if (k.equals("C")) {
            expr = "";
            fresh = false;
            status.setText("آماده");
        } else if (k.equals("⌫")) {
            if (!expr.isEmpty())
                expr = expr.substring(0, expr.length() - 1);
            fresh = false;
        } else if (k.equals("=")) {
            calculate();
        } else {
            if (fresh && !"+−×÷".contains(k)) expr = "";
            fresh = false;
            expr += k;
        }
        refresh();
    }

    void calculate() {
        try {
            Parser p = new Parser(expr);
            BigDecimal n = p.parse();
            expr = n.stripTrailingZeros().toPlainString();
            fresh = true;
            status.setText("نتیجه");
            speak(expr);
        } catch (Exception e) {
            status.setText("عبارت نامعتبر یا تقسیم بر صفر");
        }
        refresh();
    }

    void listen() {
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR");
            i.putExtra(RecognizerIntent.EXTRA_PROMPT,
                    "مثلاً بیست و پنج ضربدر چهار");
            startActivityForResult(i, 42);
        } catch (Exception e) {
            status.setText("سرویس تشخیص گفتار در دسترس نیست");
        }
    }

    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);

        if (req == 42 && res == RESULT_OK && data != null) {
            ArrayList<String> a =
                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);

            if (a != null && !a.isEmpty()) {
                String s = a.get(0);
                try {
                    expr = normalize(s);
                    status.setText(s);
                    fresh = false;
                    refresh();
                    calculate();
                } catch (Exception e) {
                    status.setText("عبارت شنیده‌شده قابل محاسبه نیست");
                }
            }
        }
    }

    static String normalize(String s) {
        s = s.toLowerCase(Locale.ROOT)
                .replace('ي', 'ی')
                .replace('ك', 'ک')
                .replace('‌', ' ')
                .replace('٫', '.');

        // Convert Persian and Arabic digits to English digits
        for (int i = 0; i < 10; i++) {
            s = s.replace((char) ('۰' + i), (char) ('0' + i))
                 .replace((char) ('٠' + i), (char) ('0' + i));
        }

        // Convert spoken math operators before converting number words
        s = s.replace("ضرب در", " × ")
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
             .replace("مساوی است", " ")
             .replace("مساوی", " ")
             .replace("چند می شود", " ")
             .replace("چند میشود", " ")
             .replace("*", " × ")
             .replace("/", " ÷ ")
             .replace("-", " − ")
             .replace("=", " ");

        String[] words = {
            "صفر", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه",
            "ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده",
            "هفده", "هجده", "نوزده", "بیست", "سی", "چهل", "پنجاه", "شصت",
            "هفتاد", "هشتاد", "نود", "صد", "دویست", "سیصد", "چهارصد",
            "پانصد", "ششصد", "هفتصد", "هشتصد", "نهصد", "هزار", "میلیون"
        };

        int[] vals = {
            0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19,
            20, 30, 40, 50, 60, 70, 80, 90, 100, 200, 300, 400, 500, 600,
            700, 800, 900, 1000, 1000000
        };

        StringBuilder out = new StringBuilder();
        String[] tokens = s.trim().split("\\s+");
        long total = 0, part = 0;
        boolean pending = false;

        for (String t : tokens) {
            if (t.isEmpty()) continue;
            int idx = Arrays.asList(words).indexOf(t);

            if (idx >= 0) {
                int v = vals[idx];
                pending = true;
                if (v >= 1000) {
                    total += (part == 0 ? 1 : part) * v;
                    part = 0;
                } else {
                    part += v;
                }
            } else if (t.equals("و") && pending) {
                // Keep connected parts of a spoken number together
            } else {
                if (pending) {
                    out.append(total + part);
                    total = 0;
                    part = 0;
                    pending = false;
                }
                out.append(t);
            }
        }

        if (pending) out.append(total + part);
        return out.toString().replace(" ", "");
    }

    static class Parser {
        String s;
        int i = 0;
        MathContext mc = MathContext.DECIMAL64;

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
            if (i != s.length()) throw new IllegalArgumentException();
            return v;
        }

        BigDecimal sum() {
            BigDecimal v = term();
            while (true) {
                if (take('+')) v = v.add(term(), mc);
                else if (take('−')) v = v.subtract(term(), mc);
                else return v;
            }
        }

        BigDecimal term() {
            BigDecimal v = power();
            while (true) {
                if (take('×')) v = v.multiply(power(), mc);
                else if (take('÷')) v = v.divide(power(), mc);
                else return v;
            }
        }

        BigDecimal power() {
            BigDecimal v = atom();
            if (take('^')) {
                int n = power().intValueExact();
                if (n < 0 || n > 1000)
                    throw new IllegalArgumentException();
                v = v.pow(n, mc);
            }
            return v;
        }

        BigDecimal atom() {
            if (take('−')) return atom().negate();
            if (take('+')) return atom();

            if (take('(')) {
                BigDecimal v = sum();
                if (!take(')')) throw new IllegalArgumentException();
                return v;
            }

            int start = i;
            while (Character.isDigit(peek()) || peek() == '.') i++;

            if (start == i) throw new IllegalArgumentException();

            return new BigDecimal(s.substring(start, i));
        }
    }
}
