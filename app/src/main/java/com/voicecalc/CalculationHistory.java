
package com.voicecalc;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class CalculationHistory {

    private static final String FILE_NAME = "calculation_history.json";

    private final Context context;

    public CalculationHistory(Context context) {
        this.context = context.getApplicationContext();
    }

    public static class Entry {

        public String date;
        public String expression;
        public String result;

        public Entry(String date, String expression, String result) {
            this.date = date;
            this.expression = expression;
            this.result = result;
        }
    }

    private File getFile() {
        return new File(context.getFilesDir(), FILE_NAME);
    }

    public synchronized void add(String expression, String result) {

        try {

            JSONArray history = readArray();

            JSONObject item = new JSONObject();

            String date = new SimpleDateFormat(
                    "yyyy/MM/dd HH:mm:ss",
                    Locale.getDefault()
            ).format(new Date());

            item.put("date", date);
            item.put("expression", expression);
            item.put("result", result);

            history.put(item);

            writeArray(history);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public synchronized ArrayList<Entry> getAll() {

        ArrayList<Entry> entries = new ArrayList<>();

        try {

            JSONArray history = readArray();

            for (int i = 0; i < history.length(); i++) {

                JSONObject item = history.getJSONObject(i);

                entries.add(new Entry(
                        item.optString("date"),
                        item.optString("expression"),
                        item.optString("result")
                ));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return entries;
    }

    public synchronized void clear() {

        try {
            writeArray(new JSONArray());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private JSONArray readArray() {

        File file = getFile();

        if (!file.exists()) {
            return new JSONArray();
        }

        try {

            byte[] data = java.nio.file.Files.readAllBytes(
                    file.toPath()
            );

            String content = new String(
                    data,
                    StandardCharsets.UTF_8
            );

            return new JSONArray(content);

        } catch (Exception e) {

            e.printStackTrace();
            return new JSONArray();
        }
    }

    private void writeArray(JSONArray array) throws Exception {

        File file = getFile();

        FileOutputStream output = new FileOutputStream(file);

        try {

            output.write(
                    array.toString(2).getBytes(StandardCharsets.UTF_8)
            );

            output.flush();

        } finally {
            output.close();
        }
    }

}
