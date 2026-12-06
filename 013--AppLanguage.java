package ru.vitamins.guide;

import android.content.Context;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

final class AppLanguage {
    private AppLanguage() {}
    static void load(Context context) throws Exception {
        try (InputStream input = context.getAssets().open("ui-en.json")) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192]; int length;
            while ((length = input.read(buffer)) != -1) output.write(buffer, 0, length);
            JSONObject data = new JSONObject(output.toString("UTF-8"));
            Map<String, String> translations = new HashMap<>();
            Iterator<String> keys = data.keys();
            while (keys.hasNext()) { String key = keys.next(); translations.put(key, data.getString(key)); }
            UiText.configure(context.getSharedPreferences("appearance", Context.MODE_PRIVATE).getString("language", "en"), translations);
        }
    }
}
