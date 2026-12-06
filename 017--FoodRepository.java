package ru.vitamins.guide;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class FoodRepository {
    public final List<JSONObject> foods=new ArrayList<>();
    public final JSONArray nutrients;
    public final JSONObject source;
    public FoodRepository(Context context) throws Exception {
        try(InputStream input=context.getAssets().open(UiText.asset("foods.json"))) {
            ByteArrayOutputStream output=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int length;
            while((length=input.read(buffer))!=-1)output.write(buffer,0,length);
            JSONObject data=new JSONObject(output.toString("UTF-8"));
            source=data.getJSONObject("source");nutrients=data.getJSONArray("nutrients");
            JSONArray entries=data.getJSONArray("foods");
            for(int i=0;i<entries.length();i++)foods.add(entries.getJSONObject(i));
            Collator collator=Collator.getInstance(UiText.locale());
            foods.sort((a,b)->collator.compare(a.optString("name"),b.optString("name")));
        }
    }
    public JSONObject find(String id) {
        for(JSONObject food:foods)if(food.optString("id").equals(id))return food;
        return null;
    }
    public List<JSONObject> search(String query) {
        List<JSONObject> result=new ArrayList<>();
        for(JSONObject food:foods)if(FoodCalculator.matches(food.optString("name"),food.optString("aliases"),query))result.add(food);
        return result;
    }
    public static Double value(JSONObject object,String key) {return object.has(key)?object.optDouble(key):null;}
    public static Double reference(JSONObject nutrient,int age,int sex,int life) {
        // A niacin equivalent also includes tryptophan; don't present incomplete niacin as full NE.
        if(nutrient.optString("id").equals("vitamin-b3"))return null;
        JSONObject ref=nutrient.optJSONArray("references").optJSONObject(age);
        if(ref==null)return null;
        return FoodCalculator.reference(value(ref,"male"),value(ref,"female"),value(ref,"pregnancy"),value(ref,"lactation"),sex,life,age);
    }
}
