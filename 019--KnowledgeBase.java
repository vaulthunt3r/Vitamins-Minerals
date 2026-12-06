package ru.vitamins.guide;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class KnowledgeBase {
    public final JSONObject details, sources;
    public final JSONArray products, regions, ages;
    public final List<SymptomAnalyzer.Symptom> symptoms;
    public final String reviewedAt, scope;

    public KnowledgeBase(Context context) throws Exception {
        JSONObject data;
        try (InputStream input = context.getAssets().open(UiText.asset("knowledge.json"))) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int length;
            while ((length = input.read(buffer)) != -1) output.write(buffer, 0, length);
            data = new JSONObject(output.toString("UTF-8"));
        }
        details = data.getJSONObject("details");
        sources = data.getJSONObject("sources");
        products = data.getJSONArray("products");
        regions = data.getJSONArray("regions");
        ages = data.getJSONArray("ages");
        reviewedAt = data.getString("reviewedAt");
        scope = data.getString("scope");
        List<SymptomAnalyzer.Symptom> loaded = new ArrayList<>();
        JSONArray records = data.getJSONArray("symptoms");
        for (int i = 0; i < records.length(); i++) {
            JSONObject row = records.getJSONObject(i);
            List<SymptomAnalyzer.Link> links = new ArrayList<>();
            JSONArray matches = row.getJSONArray("links");
            for (int j = 0; j < matches.length(); j++) {
                JSONObject match = matches.getJSONObject(j);
                links.add(new SymptomAnalyzer.Link(match.getString("nutrientId"), match.getString("explanation"), match.getString("source"),match.optString("context")));
            }
            List<SymptomAnalyzer.Question> questions = new ArrayList<>();
            JSONArray definitions = row.optJSONArray("questions");
            if (definitions != null) for (int j=0;j<definitions.length();j++) {
                JSONObject q=definitions.getJSONObject(j);
                JSONArray choices=q.getJSONArray("options");
                List<SymptomAnalyzer.Option> options=new ArrayList<>();
                for (int k=0;k<choices.length();k++) {
                    JSONObject option=choices.getJSONObject(k);
                    options.add(new SymptomAnalyzer.Option(option.getString("id"),option.getString("label")));
                }
                questions.add(new SymptomAnalyzer.Question(q.getString("id"),q.getString("prompt"),q.optBoolean("multiple"),options));
            }
            loaded.add(new SymptomAnalyzer.Symptom(row.getString("id"), row.getString("name"), row.getString("group"), row.getString("alternatives"), row.optString("urgency"), links, row.optBoolean("childOnly"),
                    row.optString("hint"),strings(row.optJSONArray("aliases")),strings(row.optJSONArray("contextSources")),questions));
        }
        symptoms = Collections.unmodifiableList(loaded);
    }
    private static List<String> strings(JSONArray values) {
        List<String> result=new ArrayList<>();
        if(values!=null) for(int i=0;i<values.length();i++) result.add(values.optString(i));
        return result;
    }

    public List<JSONObject> productsFor(String nutrientId, String regionId) {
        List<JSONObject> result = new ArrayList<>();
        for (int i = 0; i < products.length(); i++) {
            JSONObject product = products.optJSONObject(i);
            if (contains(product.optJSONArray("nutrients"), nutrientId)
                    && (regionId.equals("all") || contains(product.optJSONArray("regions"), regionId))) result.add(product);
        }
        return result;
    }

    public static boolean contains(JSONArray array, String value) {
        if (array == null) return false;
        for (int i = 0; i < array.length(); i++) if (value.equals(array.optString(i))) return true;
        return false;
    }
}
