package ru.vitamins.guide;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CatalogRepository {
    public final List<Nutrient> items;
    public final String reviewedAt;

    public CatalogRepository(Context context) throws Exception {
        JSONObject data;
        try (InputStream input = context.getAssets().open(UiText.asset("nutrients.json"))) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int length;
            while ((length = input.read(buffer)) != -1) bytes.write(buffer, 0, length);
            data = new JSONObject(bytes.toString("UTF-8"));
        }
        reviewedAt = data.getString("reviewedAt");
        JSONArray records = data.getJSONArray("items");
        List<Nutrient> loaded = new ArrayList<>();
        for (int i = 0; i < records.length(); i++) {
            JSONObject item = records.getJSONObject(i);
            List<String> aliases = new ArrayList<>();
            JSONArray names = item.getJSONArray("aliases");
            for (int j = 0; j < names.length(); j++) aliases.add(names.getString(j));
            JSONObject source = item.getJSONObject("source");
            loaded.add(new Nutrient(item.getString("id"), item.getString("code"), item.getString("name"),
                    item.getString("subtitle"), item.getString("group"), item.getString("summary"),
                    aliases, source.getString("title"), source.getString("url")));
        }
        items = Collections.unmodifiableList(loaded);
    }
}
