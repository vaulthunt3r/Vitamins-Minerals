package ru.vitamins.guide;

import android.app.Activity;
import android.app.Dialog;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.ScrollView;
import android.content.pm.ActivityInfo;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;

/** Exercises real native views and bundled content, on an emulator without connectivity. */
public final class GuideInstrumentation extends Instrumentation {
    private Activity activity;
    private int assertions;
    private String mode;
    private String runId;
    @Override public void onCreate(Bundle args) {
        super.onCreate(args);mode = args == null ? "" : args.getString("mode", "");
        runId = args == null ? "manual" : args.getString("runId", "manual");
        if (!runId.matches("[A-Za-z0-9._-]{1,80}")) throw new IllegalArgumentException("Invalid test run identifier");
        start();
    }
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            if(mode.equals("recover-emulator")) {
                getUiAutomation().waitForIdle(500,5000);
                AccessibilityNodeInfo window=getUiAutomation().getRootInActiveWindow();
                if(window==null)throw new AssertionError("No active system window");
                java.util.List<AccessibilityNodeInfo> title=window.findAccessibilityNodeInfosByText("Process system isn't responding");
                if(title.isEmpty()||!String.valueOf(title.get(0).getText()).equals("Process system isn't responding"))throw new AssertionError("Expected emulator system ANR only");
                java.util.List<AccessibilityNodeInfo> buttons=window.findAccessibilityNodeInfosByText("Wait");
                if(buttons.size()!=1||!buttons.get(0).performAction(AccessibilityNodeInfo.ACTION_CLICK))throw new AssertionError("Cannot dismiss system ANR");
                result.putString("stream","Dismissed emulator system ANR with Wait\n");finish(Activity.RESULT_OK,result);return;
            }
            if (!mode.startsWith("public")) getTargetContext().getSharedPreferences("appearance",0).edit().putString("language","ru").putBoolean("dark",false).commit();
            if(mode.equals("public")||mode.equals("publiclarge")) {
                getTargetContext().getSharedPreferences("appearance",0).edit().clear().commit();
                getTargetContext().getSharedPreferences("MainActivity",0).edit().clear().commit();
            }
            if(mode.equals("publicbars"))getTargetContext().getSharedPreferences("appearance",0).edit().putString("language","en").putBoolean("dark",true).commit();
            activity = startActivitySync(new Intent().setClassName(getTargetContext(), "ru.vitamins.guide.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            waitForIdleSync();
            if(mode.equals("publicbars")) {
                check(isDark(),"dark system bar check");
                Thread.sleep(500);shot("public-dark-system-bars");
                stage("system bars appearance="+activity.getWindow().getInsetsController().getSystemBarsAppearance());
            } else if(mode.equals("public")||mode.equals("publiclarge")) {
                exercisePublic();
            } else if(mode.equals("publicpersist")) {
                check(UiText.language().equals("ru"),"Russian survives process restart");
                check(isDark(),"dark theme survives process restart");
                drawerItem("drawer-settings");check(view("language-ru").isSelected(),"saved language selected");
                check(view("theme-dark").isSelected(),"saved theme selected");shot("public-persist");
            } else if (mode.equals("layout")) {
                exerciseLargeText();
            } else if(mode.equals("food")) {
                exerciseFoodCatalog();
                runOnMainSync(()->activity.finish());
                long finishDeadline=SystemClock.uptimeMillis()+5000;
                boolean[] destroyed={false};
                do {runOnMainSync(()->destroyed[0]=activity.isDestroyed());if(!destroyed[0])SystemClock.sleep(50);}
                while(!destroyed[0]&&SystemClock.uptimeMillis()<finishDeadline);
                check(destroyed[0],"food activity completes pause/stop before process restart");
                waitForIdleSync();
            } else if(mode.equals("foodpersist")) {
                checkFoodPersistence();
            } else if (mode.equals("persist")) {
                check(((EditText) view("search")).getText().toString().equals("Mg"), "query persists after process restart");
                check(view("group-macro").isSelected(), "group persists after process restart");
                check(view("nutrient-magnesium") != null, "saved query result");
                click("nutrient-magnesium");openSection("products");
                check(((Spinner)view("product-region")).getSelectedItemPosition()==3,"product region persists after process restart");
                click("back");checkFoodPersistence();
            } else {
                stage("catalog");CatalogRepository repository = new CatalogRepository(getTargetContext());
                check(repository.items.size() == 29, "bundled catalog");
                runOnMainSync(() -> { ((EditText) view("search")).setText(""); view("group-all").performClick(); });
                check(label("result-count").equals("Найдено: 29 из 29"), "all group count");
                shot("01-catalog");
                click("sort");
                tapText("Я–А · по убыванию");
                check(((ViewGroup) view("nutrient-zinc").getParent()).indexOfChild(view("nutrient-zinc")) == 0, "descending sort");
                click("sort");
                tapText("А–Я · по возрастанию");
                check(((ViewGroup) view("nutrient-vitamin-a").getParent()).indexOfChild(view("nutrient-vitamin-a")) == 0, "ascending sort");
                click("group-macro");
                check(label("result-count").equals("Найдено: 7 из 29"), "macro group");
                setSearch("  Mg  ");
                check(label("result-count").equals("Найдено: 1 из 29"), "symbol search");
                click("nutrient-magnesium");
                check(label("detail-title").equals("Магний"), "detail from filtered list");
                shot("02-magnesium");
                click("back");
                check(((EditText) view("search")).getText().toString().equals("  Mg  "), "query preserved after back");
                check(view("group-macro").isSelected(), "group preserved after back");
                click("group-vitamin");
                check(view("empty-state") != null, "intersection empty state");
                shot("03-empty");
                click("reset-filters");
                check(label("result-count").equals("Найдено: 29 из 29"), "reset search and group");
                setSearch("витамин В12");
                check(label("result-count").equals("Найдено: 1 из 29"), "Cyrillic vitamin alias");
                click("nutrient-vitamin-b12");
                check(label("detail-title").equals("Витамин B12"), "B12 card");
                click("back");
                click("clear-search");
                click("group-micro");
                check(label("result-count").equals("Найдено: 9 из 29"), "micro group");
                shot("04-micro");
                click("menu");
                shot("05-drawer");
                Field drawerField = MainActivity.class.getDeclaredField("drawer");
                drawerField.setAccessible(true);
                Dialog drawer = (Dialog) drawerField.get(activity);
                runOnMainSync(() -> drawer.getWindow().getDecorView().findViewWithTag("drawer-sources").performClick());
                waitForIdleSync();
                check(view("back") != null, "sources navigation");
                shot("06-sources");
                click("back");
                stage("knowledge and canonical symptoms");exerciseKnowledge();
                stage("purpose guides");exercisePurposeGuides();
                stage("intake guides");exerciseIntakeGuides();
                stage("loss factors");exerciseLossFactors();
                stage("synergy guides");exerciseSynergyGuides();
                stage("practical facts");exercisePracticalFacts();
                stage("deficiency guides");exerciseDeficiencyGuides();
                stage("reviewed symptoms");exerciseReviewedSymptoms();
                stage("food tables");exerciseFoodTables();
                stage("expanded products");exerciseExpandedProducts();
                stage("regional products");exerciseRegionalProducts();
                stage("reading navigation");exerciseReadingNavigation();
                stage("selection review");exerciseSelectionReview();
                stage("analysis outline");exerciseAnalysisOutline();
                stage("form guides");exerciseFormGuides();
                stage("food ordering");exerciseFoodOrdering();
                stage("food catalog and portion calculator");exerciseFoodCatalog();
                click("group-macro");
                setSearch("Mg");
                click("nutrient-magnesium");
                if(view("product-region")==null||view("body-products").getVisibility()!=View.VISIBLE)click("section-products");
                select("product-region",3);click("back");
                ActivityMonitor monitor = addMonitor(MainActivity.class.getName(), null, false);
                runOnMainSync(() -> activity.recreate());
                Activity recreated = monitor.waitForActivityWithTimeout(10000);
                removeMonitor(monitor);
                check(recreated != null, "activity recreation");
                activity = recreated;
                waitForIdleSync();
                check(((EditText) view("search")).getText().toString().equals("Mg"), "query survives recreation");
                check(view("group-macro").isSelected(), "group survives recreation");
                runOnMainSync(() -> activity.finish());
                waitForIdleSync();
            }
            result.putString("stream", "PASS: " + assertions + " native checks. Screenshots: /sdcard/Android/data/org.vitamins.guide/files/checks/" + runId + "\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            try { shot("failure"); } catch (Throwable ignored) {}
            result.putString("stream", "FAIL: " + android.util.Log.getStackTraceString(error));
            finish(Activity.RESULT_CANCELED, result);
        }
    }
    private View view(String tag) { return activity.getWindow().getDecorView().findViewWithTag(tag); }
    private boolean isDark() {return (activity.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;}
    private void appearanceClick(String tag) {
        if(view(tag).isSelected())return;
        ActivityMonitor monitor=addMonitor(MainActivity.class.getName(),null,false);
        runOnMainSync(()->view(tag).performClick());
        Activity next=monitor.waitForActivityWithTimeout(10000);removeMonitor(monitor);
        check(next!=null,"appearance recreates activity");activity=next;waitForIdleSync();
    }
    private void englishOnly(View v) {
        if(v instanceof TextView)check(!java.util.regex.Pattern.compile("[А-Яа-яЁё]").matcher(((TextView)v).getText()).find(),"English visible text: "+((TextView)v).getText());
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)englishOnly(((ViewGroup)v).getChildAt(i));
    }
    private void exercisePublic() throws Exception {
        check(UiText.language().equals("en"),"English is default");check(!isDark(),"light is default");
        if(mode.equals("publiclarge"))check(activity.getResources().getConfiguration().fontScale>=1.45f,"150 percent font active");
        for(String language:new String[]{"en","ru"})for(boolean night:new boolean[]{false,true}) {
            stage("public "+language+" "+(night?"dark":"light"));
            drawerItem("drawer-settings");appearanceClick("language-"+language);appearanceClick(night?"theme-dark":"theme-light");
            check(UiText.language().equals(language),"selected language applied");check(isDark()==night,"theme configuration applied");
            if(android.os.Build.VERSION.SDK_INT>=30) {
                int mask=android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                check((activity.getWindow().getInsetsController().getSystemBarsAppearance()&mask)==(night?0:mask),"system icons match theme");
            }
            check(activity.getResources().getConfiguration().getLocales().get(0).getLanguage().equals(language),"native controls locale applied");
            for(String tag:new String[]{"language-en","language-ru","theme-light","theme-dark"})readableText(tag);
            shot("public-"+language+"-"+(night?"dark":"light")+"-settings");
            rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
            show("theme-dark");readableText("theme-dark");check(view("language-"+language).isSelected(),"language survives rotation");
            shot("public-"+language+"-"+(night?"dark":"light")+"-landscape");
            rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);click("back");click("group-all");setSearch("");
            check(label("result-count").contains("29"),"localized full catalog");
            if(language.equals("en"))englishOnly(activity.getWindow().getDecorView());
            shot("public-"+language+"-"+(night?"dark":"light")+"-catalog");
            setSearch(language.equals("en")?"magnesium":"магний");check(view("nutrient-magnesium")!=null,"localized nutrient search");
            click("nutrient-magnesium");check(label("detail-title").equals(language.equals("en")?"Magnesium":"Магний"),"localized card");
            openSection("products");check(((Spinner)view("product-region")).getCount()==6,"only five countries plus all");
            if(language.equals("en"))englishOnly(activity.getWindow().getDecorView());
            show("detail-title");shot("public-"+language+"-"+(night?"dark":"light")+"-detail");
            click("back");setSearch("");exerciseRestoredProducts(language,night);
            drawerItem("drawer-foods");foodSearch(language.equals("en")?"raspberries":"малина");
            check(view("food-item-usda-9302")!=null,"localized food search");click("food-item-usda-9302");select("age-picker",6);select("food-sex",1);setFoodWeight("50.5");
            check(label("food-amount-vitamin-c").contains(language.equals("en")?"13.2":"13,2"),"localized decimal and correct portion calculation");
            show("food-nutrient-vitamin-c");readableBlock("food-nutrient-vitamin-c");
            if(language.equals("en"))englishOnly(activity.getWindow().getDecorView());
            shot("public-"+language+"-"+(night?"dark":"light")+"-food");
            click("back");drawerItem("drawer-symptoms");select("age-picker",6);click("clear-symptoms");symptomSearch(language.equals("en")?"tiredness":"усталость");
            check(view("symptom-fatigue")!=null,"localized symptom alias");click("symptom-fatigue");click("analyze");
            if(language.equals("en"))englishOnly(activity.getWindow().getDecorView());
            shot("public-"+language+"-"+(night?"dark":"light")+"-analysis");
            click("back");click("clear-symptoms");symptomSearch("");drawerItem("drawer-catalog");
        }
        runOnMainSync(()->activity.finish());waitForIdleSync();
    }
    private void stage(String name) {
        Bundle status = new Bundle();status.putString("stream", "STAGE: " + name + " (" + assertions + " checks completed)\n");sendStatus(0,status);
    }
    private void exerciseRestoredProducts(String language,boolean night) throws Exception {
        KnowledgeBase knowledge=new KnowledgeBase(getTargetContext());
        for(String id:new String[]{"magnerot-ru","folic-nine-ru","solgar-calcium-mag-d3-ru","doppel-mag-b-ru","doppel-q10-ru"}) {
            org.json.JSONObject product=null;
            for(int i=0;i<knowledge.products.length();i++)if(knowledge.products.getJSONObject(i).getString("id").equals(id))product=knowledge.products.getJSONObject(i);
            check(product!=null,id+" present in bundled catalog");
            String nutrient=product.getJSONArray("nutrients").getString(0);
            click("nutrient-"+nutrient);openSection("products");select("product-region",5);
            check(view("product-"+id)!=null,id+" included for Russia");
            check(label("product-composition-"+id).equals(product.getString("composition")),id+" complete localized composition");
            check(label("product-age-"+id).equals(product.getString("ageNote")),id+" complete age note");
            for(String key:new String[]{"source","compositionSource"}) {
                String title=knowledge.sources.getJSONObject(product.getString(key)).getString("title");
                check(allText(view("product-offers")).contains(title),id+" visible "+key);
            }
            show("product-"+id);readableText("product-"+id);readableText("product-composition-"+id);readableText("product-age-"+id);
            shot("restored-"+language+"-"+(night?"dark":"light")+"-"+id);
            select("product-region",3);check(view("product-"+id)==null,id+" not mislabeled as Ukraine");
            select("product-region",0);check(view("product-"+id)!=null,id+" included in all countries");
            click("back");
        }
    }
    private String label(String tag) { return ((TextView) view(tag)).getText().toString(); }
    private void click(String tag) { if(view(tag)==null)throw new AssertionError("Missing click target: "+tag);runOnMainSync(() -> view(tag).performClick()); waitForIdleSync(); }
    private void setSearch(String value) { runOnMainSync(() -> ((EditText) view("search")).setText(value)); waitForIdleSync(); }
    private void check(boolean condition, String label) { if (!condition) throw new AssertionError(label); assertions++; }
    private void accessibleControl(String tag) {
        View control=view(tag);
        check(control!=null&&control.isShown(),tag+" is displayed");
        float density=activity.getResources().getDisplayMetrics().density;
        check(control.getHeight()+1>=48*density&&control.getWidth()+1>=48*density,tag+" has a 48 dp touch target");
        AccessibilityNodeInfo node=control.createAccessibilityNodeInfo();
        check(node.getText()!=null||node.getContentDescription()!=null,tag+" has an accessibility label");
        check(node.isClickable(),tag+" exposes a click action");node.recycle();
    }
    private void readableText(String tag) {
        readableText((TextView)view(tag),tag);
    }
    private void readableText(TextView text,String tag) {
        android.text.Layout layout=text.getLayout();
        check(text.isShown()&&layout!=null&&layout.getLineCount()>0,tag+" text is laid out");
        int last=layout.getLineCount()-1;
        check(layout.getEllipsisCount(last)==0&&layout.getLineEnd(last)>=text.length(),tag+" text is not truncated");
        check(text.getHeight()-text.getCompoundPaddingTop()-text.getCompoundPaddingBottom()+1>=layout.getHeight(),tag+" text fits vertically");
    }
    private void readableBlock(String tag) {
        ViewGroup block=(ViewGroup)view(tag);
        for(int i=0;i<block.getChildCount();i++) if(block.getChildAt(i) instanceof TextView) readableText((TextView)block.getChildAt(i),tag+" paragraph "+i);
    }
    private void exerciseLargeText() throws Exception {
        check(activity.getResources().getConfiguration().fontScale>=1.45f,"system large text is active");
        setSearch("");click("group-all");waitForIdleSync();
        accessibleControl("menu");accessibleControl("sort");accessibleControl("group-all");
        readableText("result-count");shot("large-01-catalog");
        click("nutrient-magnesium");select("age-picker",6);openSection("products");
        if(view("forms-body").getVisibility()!=View.VISIBLE)click("forms-toggle");
        show("forms-toggle");accessibleControl("back");accessibleControl("forms-toggle");
        readableBlock("forms-label-check");shot("large-02-forms");
        show("forms-label-check");shot("large-03-label");click("back");
        drawerItem("drawer-symptoms");select("age-picker",6);symptomSearch("");click("clear-symptoms");
        click("symptom-fatigue");click("symptom-numbness");click("symptom-filter-selected");
        show("symptom-fatigue");accessibleControl("analyze");accessibleControl("symptom-fatigue");
        readableText("symptom-filter-selected");readableText("symptom-fatigue");shot("large-04-selection");
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        check(view("reading-scroll").getHeight()>80*activity.getResources().getDisplayMetrics().density,"landscape retains a usable reading viewport");
        show("symptom-fatigue");readableText("symptom-fatigue");accessibleControl("analyze");shot("large-05-landscape");
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        click("analyze");accessibleControl("analysis-outline");shot("large-06-analysis");
        click("analysis-outline");tapText("Витамин B12");checkResultTargetVisible("association-heading-vitamin-b12");
        readableText("association-heading-vitamin-b12");shot("large-07-outline-target");
        click("back");click("clear-symptoms");drawerItem("drawer-catalog");
        drawerItem("drawer-foods");foodSearch("малина");readableText("food-count");
        readableText("food-item-usda-9302");accessibleControl("food-item-usda-9302");shot("large-08-food-search");
        click("food-item-usda-9302");setFoodWeight("50");show("food-title");readableText("food-title");shot("large-09-food-profile");
        show("food-nutrient-vitamin-c");readableBlock("food-nutrient-vitamin-c");accessibleControl("food-nutrient-vitamin-c");shot("large-10-food-portion");
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);show("food-nutrient-vitamin-c");readableBlock("food-nutrient-vitamin-c");shot("large-11-food-landscape");
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);click("back");drawerItem("drawer-catalog");
    }
    private void checkFoodPersistence() throws Exception {
        drawerItem("drawer-foods");
        check(label("food-search").equals("малины"),"food query persists after reinstall");
        click("food-item-usda-9302");
        check(label("food-weight").equals("50,5"),"food grams persist after reinstall");
        check(((Spinner)view("food-sex")).getSelectedItemPosition()==2,"food sex persists after reinstall");
        check(((Spinner)view("food-life")).getSelectedItemPosition()==2,"food life stage persists after reinstall");
        check(label("food-percent-vitamin-c").contains("11% от нормы 120"),"persisted profile recalculates correctly");
    }
    private void foodSearch(String value){runOnMainSync(()->((EditText)view("food-search")).setText(value));waitForIdleSync();}
    private void setFoodWeight(String value){runOnMainSync(()->((EditText)view("food-weight")).setText(value));waitForIdleSync();}
    private void exerciseFoodCatalog() throws Exception {
        drawerItem("drawer-foods");foodSearch("");
        check(label("food-count").equals("Найдено: 131 из 131 · А–Я"),"food total and sort");
        check(((ViewGroup)view("food-item-usda-9021").getParent()).indexOfChild(view("food-item-usda-9021"))==0,"food alphabetical first row");
        accessibleControl("food-clear-search");shot("food-01-list");
        foodSearch("неттакогопродукта");check(view("food-empty")!=null,"food empty state");
        foodSearch("СВЕКЛА вар");check(label("food-count").startsWith("Найдено: 1 "),"food multiword yo search");
        check(view("food-item-usda-11081")!=null&&view("food-item-usda-11080")==null,"raw and cooked states distinguished");
        foodSearch("малины");check(view("food-item-usda-9302")!=null,"food inflected alias");shot("food-02-search");
        click("food-item-usda-9302");select("age-picker",6);select("food-sex",0);setFoodWeight("50");
        check(label("food-amount-vitamin-c").equals("≈ 13,1 мг"),"50 g raspberry vitamin C");
        check(label("food-percent-vitamin-c").contains("Выберите пол"),"no implicit male percentage");
        check(label("food-percent-calcium").contains("от нормы 1000"),"shared reference without sex");
        check(label("food-amount-iodine").contains("Нет данных"),"iodine missing not zero");
        check(label("food-amount-vitamin-d").equals("≈ 0 мкг"),"source zero remains zero");
        check(label("food-percent-vitamin-b3").startsWith("% не рассчитан"),"no niacin/NE conflation");
        select("food-sex",1);check(label("food-percent-vitamin-c").contains("14,6% от нормы 90"),"adult male reference");
        select("food-sex",2);check(label("food-percent-vitamin-c").contains("17,5% от нормы 75"),"adult female reference");
        select("food-life",1);check(label("food-percent-vitamin-c").contains("15,4% от нормы 85"),"pregnancy reference");
        select("food-life",2);check(label("food-percent-vitamin-c").contains("10,9% от нормы 120"),"lactation reference");
        select("age-picker",2);check(view("food-life")==null,"unsupported life stage removed");
        check(label("food-percent-vitamin-c").contains("87,3% от нормы 15"),"child reference replaces adult stage");
        setFoodWeight("200");check(label("food-percent-vitamin-c").contains("349,3%"),"percentage above 100 not capped");
        select("age-picker",6);select("food-sex",1);setFoodWeight("50,5");
        check(label("food-amount-vitamin-c").equals("≈ 13,231 мг"),"decimal comma updates amount");
        show("food-nutrient-vitamin-c");shot("food-03-portion");
        int before=readingY();click("food-nutrient-vitamin-c");check(label("detail-title").equals("Витамин C"),"food links to reference card");
        click("back");check(view("food-title")!=null&&label("food-weight").equals("50,5"),"back restores food and grams");
        check(Math.abs(readingY()-before)<150,"food reading position restored");
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        check(label("food-weight").equals("50,5")&&label("food-percent-vitamin-c").contains("14,7%"),"portion survives rotation");
        show("food-nutrient-vitamin-c");shot("food-04-landscape");rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        setFoodWeight("");check(view("food-amount-vitamin-c")==null,"empty grams removes stale result");
        check(view("food-weight-error").getVisibility()==View.VISIBLE,"invalid weight has explanation");
        setFoodWeight("10001");check(view("food-amount-vitamin-c")==null,"excessive grams rejected");
        setFoodWeight("");runOnMainSync(()->{
            android.content.ClipboardManager clipboard=(android.content.ClipboardManager)activity.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("weight","1e3"));
            ((EditText)view("food-weight")).onTextContextMenuItem(android.R.id.paste);
        });waitForIdleSync();
        check(label("food-weight").equals("1e3"),"pasted input is not silently stripped to a different number");
        check(view("food-amount-vitamin-c")==null,"invalid pasted number shows no stale results");
        setFoodWeight("50,5");select("food-sex",2);select("food-life",2);
        show("food-title");shot("food-05-profile");
        show("food-nutrient-iodine");shot("food-06-missing");show("food-source");shot("food-07-source");
        click("back");check(label("food-search").equals("малины"),"query preserved from food card");
        drawerItem("drawer-catalog");
    }
    private void exerciseKnowledge() throws Exception {
        KnowledgeBase knowledge = new KnowledgeBase(getTargetContext());
        check(knowledge.symptoms.size()>=45,"bundled symptom records");
        drawerItem("drawer-symptoms");
        select("age-picker",6);
        symptomSearch(""); click("clear-symptoms");
        exerciseCanonicalSymptoms();
        check(!view("analyze").isEnabled(),"empty selection disables analysis");
        click("symptom-fatigue"); click("symptom-numbness");
        symptomSearch("неттакогосимптома");
        check(label("symptom-count").contains("Выбрано: 2"),"search preserves hidden selections");
        symptomSearch("утом");
        check(((CheckBox)view("symptom-fatigue")).isChecked(),"selection restored after search");
        shot("07-symptoms");
        click("analyze");
        check(view("association-vitamin-b12")!=null&&view("association-iron")!=null,"cited associations rendered");
        shot("08-analysis");
        click("association-open-vitamin-b12");
        check(label("detail-title").equals("Витамин B12"),"analysis opens correct nutrient");
        click("back");check(view("analysis-title")!=null,"detail back returns to analysis");
        click("association-open-vitamin-b12");click("section-norms");select("age-picker",3);
        check(label("norm-age").contains("4–8 лет"),"age selector changes reference table");
        check(allText(view("body-norms")).contains("1,2 мкг"),"B12 child norm distinct from adult");
        show("norm-age");shot("09-child-norms");
        click("back");check(view("symptom-search")!=null&&!view("analyze").isEnabled(),"age change returns to a fresh symptom selection");
        symptomSearch("");
        check(view("symptom-growth")!=null,"child signs shown for child profile");
        click("symptom-growth");
        recreate();
        check(((Spinner)view("age-picker")).getSelectedItemPosition()==3,"age survives recreation");
        check(((CheckBox)view("symptom-growth")).isChecked(),"symptoms survive recreation");
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        Rect footer = new Rect();
        runOnMainSync(()->view("analyze").getGlobalVisibleRect(footer));
        check(footer.height()>0&&footer.width()>0,"analysis action reachable in landscape");
        check(((CheckBox)view("symptom-growth")).isChecked(),"selection survives rotation");
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        click("analyze");check(view("association-vitamin-d")!=null,"child growth reference result");
        click("back");click("clear-symptoms");click("symptom-child-unresponsive");click("analyze");
        check(view("urgent-result")!=null,"child emergency takes priority");
        check(view("association-vitamin-d")==null&&view("analysis-title")==null,"urgent result has no nutrient suggestions");
        shot("11-urgent");click("back");click("clear-symptoms");select("age-picker",6);
        check(view("symptom-growth")==null,"child-only signs hidden for adults");
        click("symptom-sweet-craving");click("analyze");
        check(view("analysis-empty")!=null&&view("association-chromium")==null,"sweet craving does not prescribe chromium");
        click("back");click("clear-symptoms");
        drawerItem("drawer-catalog");click("group-all");setSearch("железо");click("nutrient-iron");
        openSection("products");select("product-region",4);
        check(view("product-tardiferon-by")!=null&&view("product-az-de")==null,"regional product filtering");
        check(allText(view("product-offers")).contains("отсутствии"),"unavailable listing not shown as stock");
        show("product-tardiferon-by");shot("10-products");
        select("product-region",5);
        check(view("product-totema-ru")!=null&&view("product-sideral-ru")!=null,"French and Italian examples in Russian market");
        check(view("product-tardiferon-by")==null,"previous region offers removed");
        click("back");
    }
    private void exerciseIntakeGuides() throws Exception {
        click("group-all");setSearch("");
        for(String id:new String[]{"vitamin-d","iron","magnesium","calcium","vitamin-c","vitamin-b12","vitamin-b9","zinc",
                "vitamin-a","vitamin-e","vitamin-k","vitamin-b1","vitamin-b2","vitamin-b3","vitamin-b5","vitamin-b6","vitamin-b7",
                "potassium","sodium","chloride","sulfur","phosphorus","iodine","copper","manganese","selenium","molybdenum","fluoride","chromium"}) {
            click("nutrient-"+id);select("age-picker",6);click("section-intake");
            check(view("body-intake").getVisibility()==View.VISIBLE,id+" intake expands");
            for(String group:new String[]{"food","timing","forms","combinations","spacing","age","course"}) {
                check(view("intake-group-"+group)!=null,id+" intake group "+group);
                check(allText(view("intake-group-"+group)).contains("↗"),id+" cited group "+group);
            }
            check(view("intake-rule-adult")!=null&&view("intake-rule-child")==null,id+" adult explanation");
            for(int age:new int[]{0,3,5}) {
                select("age-picker",age);
                check(view("body-intake").getVisibility()==View.VISIBLE,id+" remains expanded after age change");
                check(view("intake-rule-child")!=null&&view("intake-rule-adult")==null,id+" child explanation "+age);
                check(view("intake-rule-adult-meal")==null,id+" adult treatment hidden for child");
                if(id.equals("vitamin-c"))check(!allText(view("body-intake")).contains("Solgar"),"adult C product hidden for child");
                if(id.equals("vitamin-b9"))check(view("intake-rule-methotrexate")==null,"adult methotrexate regimen hidden for child");
                if(id.equals("vitamin-b3"))check(view("intake-rule-resins")==null&&view("intake-rule-release")==null&&view("intake-rule-adult-schedule")==null,"B3 adult drug regimen hidden for child");
                if(id.equals("vitamin-b6"))check(!allText(view("body-intake")).contains("12 мг"),"adult B6 upper level hidden for child");
                if(id.equals("vitamin-k"))check((view("intake-rule-infant-meal")!=null)==(age==0),"K infant explanation only in infant profile");
                if(id.equals("iodine"))check((view("intake-rule-small-children")!=null)==(age==0),"iodine preparation context only for young-child profile");
                if(id.equals("fluoride"))check(allText(view("intake-rule-child")).contains("FDA в США")&&allText(view("intake-rule-child")).contains("местной инструкции"),"fluoride child guidance preserves jurisdiction context");
            }
            if(id.equals("magnesium")) {
                check(allText(view("intake-rule-child")).contains("более 20 кг"),"product weight restriction visible");
                recreate();
                check(view("intake-rule-child")!=null&&view("intake-rule-adult-meal")==null,"intake age survives recreation");
            }
            select("age-picker",6);
            check(label("intake-age").equals("19–30 лет"),id+" adult age restored");
            if(id.equals("magnesium")||id.equals("vitamin-b3")||id.equals("potassium")||id.equals("chromium"))check(view("intake-rule-adult-meal")!=null,"adult meal guidance restored");
            if(id.equals("vitamin-b3")) {
                recreate();
                check(view("intake-rule-resins")!=null&&view("intake-rule-adult-schedule")!=null,"B3 adult drug guidance survives recreation");
            }
            if(id.equals("chromium")) {
                check(allText(view("intake-rule-thyroid")).contains("не установленный шестичасовой интервал"),"chromium study duration is not a dosing interval");
                recreate();
                check(view("intake-rule-adult-meal")!=null&&view("intake-rule-child")==null,"mineral intake adult profile survives recreation");
            }
            show("intake-group-food");shot("intake-"+id);
            click("back");
        }
    }

    private void exerciseLossFactors() throws Exception {
        click("group-all");setSearch("");
        String[][] cases={{"vitamin-d","orlistat"},{"iron","tea-coffee"},{"magnesium","sweets-displacement"},{"calcium","salt"},
                {"vitamin-c","limited-produce"},{"vitamin-b12","nitrous-oxide"},{"vitamin-b9","methotrexate"},{"zinc","phytates"},
                {"vitamin-a","fat-malabsorption"},{"vitamin-b1","bariatric-vomiting"},{"vitamin-b2","limited-sources"},
                {"vitamin-b3","conversion-nutrients"},{"vitamin-b5","severe-undernutrition"},{"vitamin-b6","cycloserine"},
                {"vitamin-b7","raw-egg-white"},{"vitamin-e","inherited-transport"},{"vitamin-k","warfarin"},
                {"potassium","diuretics"},{"sodium","excess-water"},{"chloride","water-retention"},{"sulfur","protein-shortage"},
                {"phosphorus","antacids"},{"iodine","goitrogens"},{"manganese","iron-competition"},{"copper","excess-zinc"},
                {"molybdenum","incomplete-parenteral-nutrition"},{"selenium","dialysis"},{"fluoride","rinsing-after-brushing"}};
        KnowledgeBase knowledge=new KnowledgeBase(getTargetContext());
        for(String[] example:cases) {
            String nutrient=example[0],factor=example[1];
            click("nutrient-"+nutrient);select("age-picker",6);click("section-losses");
            check(view("loss-factor-"+factor)!=null,nutrient+" factor list");
            check(view("loss-body-"+factor).getVisibility()==View.GONE,nutrient+" factor starts collapsed");
            click("loss-factor-"+factor);
            String explanation=allText(view("loss-body-"+factor));
            check(explanation.contains("Что происходит")&&explanation.contains("Когда и насколько важно")&&explanation.contains("Что можно сделать"),nutrient+" complete factor explanation");
            check(explanation.contains("↗"),nutrient+" factor has source");
            if(knowledge.details.getJSONObject(nutrient).getJSONObject("losses").has("evidenceNote")) {
                check(view("loss-evidence-note")!=null&&allText(view("loss-evidence-note")).contains("↗"),nutrient+" cited evidence limits");
            }
            if(nutrient.equals("vitamin-b12")) {
                check(allText(view("loss-factor-"+factor)).contains("Инактивация витамина"),"B12 inactivation has distinct mechanism");
                check(explanation.contains("не исключает")&&explanation.contains("срочно"),"B12 functional deficit and evaluation context");
            }
            int children=((ViewGroup)view("loss-body-"+factor)).getChildCount();
            click("loss-factor-"+factor);click("loss-factor-"+factor);
            check(((ViewGroup)view("loss-body-"+factor)).getChildCount()==children,nutrient+" no duplicate content on reopen");
            select("age-picker",3);
            check(view("loss-child-note")!=null,nutrient+" child context");
            check(view("loss-body-"+factor).getVisibility()==View.VISIBLE,nutrient+" factor stays open after age change");
            if(nutrient.equals("magnesium")) {
                recreate();
                check(view("loss-body-"+factor).getVisibility()==View.VISIBLE,"factor survives activity recreation");
                check(view("loss-child-note")!=null,"child context survives recreation");
                rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                check(view("loss-body-"+factor).getVisibility()==View.VISIBLE,"factor survives rotation");
                rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            }
            select("age-picker",6);
            check(view("loss-child-note")==null,nutrient+" child context removed for adult");
            show("loss-factor-"+factor);shot("factors-"+nutrient);
            click("back");
        }
        click("nutrient-chromium");select("age-picker",6);click("section-losses");
        check(allText(view("loss-evidence-note")).contains("нет валидированного"),"chromium has evidence explanation instead of fabricated factors");
        check(allText(view("loss-evidence-note")).contains("↗"),"chromium evidence is cited");
        check(!allText(view("body-losses")).toLowerCase(java.util.Locale.ROOT).contains("раскройте фактор"),"empty factor list has no misleading prompt");
        select("age-picker",3);recreate();
        check(view("loss-child-note")!=null&&view("loss-evidence-note")!=null,"evidence-only section survives child profile and recreation");
        select("age-picker",6);
        check(view("loss-child-note")==null,"evidence-only section restores adult profile");
        click("back");
    }

    private void exerciseSynergyGuides() throws Exception {
        click("group-all");setSearch("");
        String[][] cases={{"vitamin-d","d-calcium"},{"iron","iron-c-medicine"},{"magnesium","magnesium-b6"},{"calcium","d-calcium"}};
        for(String[] example:cases) {
            String nutrient=example[0],combination=example[1];
            click("nutrient-"+nutrient);select("age-picker",6);click("section-synergy");
            check(view("synergy-combination-"+combination)!=null,nutrient+" combination list");
            check(view("synergy-body-"+combination).getVisibility()==View.GONE,nutrient+" independent collapsed state");
            click("synergy-combination-"+combination);
            for(String point:new String[]{"role","evidence","together","practice"}) {
                View explanation=view("synergy-point-"+combination+"-"+point);
                check(explanation!=null&&allText(explanation).contains("↗"),nutrient+" cited point "+point);
            }
            int children=((ViewGroup)view("synergy-body-"+combination)).getChildCount();
            click("synergy-combination-"+combination);click("synergy-combination-"+combination);
            check(((ViewGroup)view("synergy-body-"+combination)).getChildCount()==children,nutrient+" no duplicate explanations");
            select("age-picker",3);
            check(view("synergy-child-note")!=null,nutrient+" child study context");
            check(view("synergy-body-"+combination).getVisibility()==View.VISIBLE,nutrient+" combination stays open after age change");
            if(nutrient.equals("iron")) {
                recreate();
                check(view("synergy-child-note")!=null&&view("synergy-body-"+combination).getVisibility()==View.VISIBLE,"combination survives recreation");
                rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                check(view("synergy-body-"+combination).getVisibility()==View.VISIBLE,"combination survives rotation");
                rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            }
            select("age-picker",6);
            check(view("synergy-child-note")==null,nutrient+" adult context restored");
            show("synergy-combination-"+combination);shot("synergy-"+nutrient);
            click("back");
        }
        KnowledgeBase knowledge=new KnowledgeBase(getTargetContext());
        for(Nutrient nutrient:new CatalogRepository(getTargetContext()).items) {
            if(java.util.Arrays.asList("vitamin-d","iron","magnesium","calcium").contains(nutrient.id))continue;
            click("nutrient-"+nutrient.id);select("age-picker",6);click("section-synergy");
            org.json.JSONArray combinations=knowledge.details.getJSONObject(nutrient.id).getJSONObject("synergy").getJSONArray("combinations");
            check(combinations.length()>0,nutrient.id+" has detailed combinations");
            for(int i=0;i<combinations.length();i++) {
                String id=combinations.getJSONObject(i).getString("id");
                click("synergy-combination-"+id);
                for(String point:new String[]{"role","evidence","together","practice"})
                    check(allText(view("synergy-point-"+id+"-"+point)).contains("↗"),nutrient.id+" source for "+id+"/"+point);
                click("synergy-combination-"+id);
            }
            select("age-picker",3);check(view("synergy-child-note")!=null,nutrient.id+" child context");
            select("age-picker",6);click("back");
        }
    }

    private void exercisePracticalFacts() throws Exception {
        click("group-all");setSearch("");
        String[][] cases={{"vitamin-d","d-units"},{"iron","iron-teeth"},{"magnesium","mg-upper-level"},{"calcium","ca-milk-fat"}};
        for(String[] example:cases) {
            String nutrient=example[0],tip=example[1];
            click("nutrient-"+nutrient);select("age-picker",6);click("section-facts");
            check(view("fact-body-"+tip).getVisibility()==View.GONE,nutrient+" facts start collapsed");
            click("fact-tip-"+tip);
            check(allText(view("fact-body-"+tip)).contains("↗"),nutrient+" fact sources");
            int children=((ViewGroup)view("fact-body-"+tip)).getChildCount();
            click("fact-tip-"+tip);click("fact-tip-"+tip);
            check(((ViewGroup)view("fact-body-"+tip)).getChildCount()==children,nutrient+" no duplicate fact text");
            select("age-picker",3);
            check(view("fact-body-"+tip).getVisibility()==View.VISIBLE,nutrient+" fact stays open on age change");
            if(!nutrient.equals("vitamin-d"))check(view("fact-age-"+tip)!=null,nutrient+" child fact note");
            if(nutrient.equals("magnesium")) {
                for(int age=0;age<10;age++) {
                    select("age-picker",age);
                    check(allText(view("fact-body-"+tip)).contains("350 мг")== (age>=6),"magnesium adult limit visibility "+age);
                }
                select("age-picker",3);recreate();
                check(view("fact-body-"+tip).getVisibility()==View.VISIBLE&&!allText(view("fact-body-"+tip)).contains("350 мг"),"child fact survives recreation");
                rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                check(view("fact-body-"+tip).getVisibility()==View.VISIBLE,"fact survives rotation");
                rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            }
            select("age-picker",6);show("fact-tip-"+tip);shot("facts-"+nutrient);
            click("back");
        }
        KnowledgeBase knowledge=new KnowledgeBase(getTargetContext());
        for(Nutrient nutrient:new CatalogRepository(getTargetContext()).items) {
            if(java.util.Arrays.asList("vitamin-d","iron","magnesium","calcium").contains(nutrient.id))continue;
            click("nutrient-"+nutrient.id);select("age-picker",6);click("section-facts");
            org.json.JSONArray tips=knowledge.details.getJSONObject(nutrient.id).getJSONObject("facts").getJSONArray("tips");
            check(tips.length()>=3,nutrient.id+" has detailed facts");
            for(int i=0;i<tips.length();i++) {
                String id=tips.getJSONObject(i).getString("id");
                click("fact-tip-"+id);
                check(allText(view("fact-body-"+id)).contains("↗"),nutrient.id+" cited fact "+id);
                if(id.equals("b-six-upper"))for(int age=0;age<10;age++) {
                    select("age-picker",age);
                    check(allText(view("fact-body-"+id)).contains("12 мг")== (age>=6),"B6 adult limit visibility "+age);
                }
                select("age-picker",6);click("fact-tip-"+id);
            }
            click("back");
        }
    }

    private void exercisePurposeGuides() throws Exception {
        click("group-all");setSearch("");
        KnowledgeBase knowledge = new KnowledgeBase(getTargetContext());
        for (Nutrient nutrient : new CatalogRepository(getTargetContext()).items) {
            click("nutrient-" + nutrient.id);select("age-picker",6);
            if (view("body-purpose").getVisibility() != View.VISIBLE) click("section-purpose");
            org.json.JSONObject purpose = knowledge.details.getJSONObject(nutrient.id).getJSONObject("purpose");
            org.json.JSONArray roles = purpose.getJSONArray("roles");
            for (int i = 0; i < roles.length(); i++) {
                org.json.JSONObject role = roles.getJSONObject(i);
                check(allText(view("purpose-role-" + role.getString("id"))).contains(role.getString("text")), nutrient.id + " purpose role rendered");
            }
            check((view("purpose-evidence") != null) == nutrient.id.equals("chromium"), nutrient.id + " chromium uncertainty instead of established roles");
            check(allText(view("purpose-interpretation")).contains(purpose.getJSONObject("interpretation").getString("text")), nutrient.id + " interpretation rendered");
            check(allText(view("purpose-sources")).contains("↗"), nutrient.id + " purpose citations");
            check(label("purpose-reviewed").contains("23.11.2026"), nutrient.id + " purpose review date");
            if (nutrient.id.equals("vitamin-b12")) {show("purpose-role-nerves");shot("15-purpose-b12");}
            String content = allText(view("body-purpose"));
            click("section-purpose");click("section-purpose");
            check(allText(view("body-purpose")).equals(content), nutrient.id + " no duplicate purpose content");
            select("age-picker",3);
            check(allText(view("body-purpose")).equals(content), nutrient.id + " functions preserved for child profile");
            if (nutrient.id.equals("chromium")) {
                recreate();
                check(view("body-purpose").getVisibility() == View.VISIBLE && allText(view("body-purpose")).equals(content), "purpose evidence survives recreation");
            }
            select("age-picker",6);click("back");
        }
    }

    private void exerciseDeficiencyGuides() throws Exception {
        click("group-all");setSearch("");
        for(Nutrient nutrient:new CatalogRepository(getTargetContext()).items) {
            click("nutrient-"+nutrient.id);select("age-picker",6);click("section-deficiency");
            check(view("body-deficiency").getVisibility()==View.VISIBLE,nutrient.id+" deficiency opens");
            check(!label("deficiency-context").isEmpty(),nutrient.id+" clinical qualification");
            if (nutrient.id.equals("vitamin-d")) {show("deficiency-context");shot("18-deficiency-d");}
            for(String point:new String[]{"manifestations","consequences","evaluation"})
                check(allText(view("deficiency-"+point)).contains("↗"),nutrient.id+" cited deficiency "+point);
            int children=((ViewGroup)view("body-deficiency")).getChildCount();
            click("section-deficiency");click("section-deficiency");
            check(((ViewGroup)view("body-deficiency")).getChildCount()==children,nutrient.id+" no repeated deficiency content");
            select("age-picker",3);check(view("deficiency-child-note")!=null,nutrient.id+" child explanation");
            if(nutrient.id.equals("vitamin-b12")) {
                recreate();check(view("body-deficiency").getVisibility()==View.VISIBLE,"deficiency survives recreation");
                check(allText(view("deficiency-manifestations")).contains("без анемии"),"B12 neurologic signs without anemia");
                check(view("deficiency-child-note")!=null,"deficiency age survives recreation");
            }
            select("age-picker",6);click("back");
        }
    }

    private void exerciseReviewedSymptoms() throws Exception {
        drawerItem("drawer-symptoms");select("age-picker",6);click("clear-symptoms");
        String[][] cases={{"сухие глаза","dry-eyes","vitamin-a"},{"не чувствую запахи","smell-loss","zinc"},
                {"беспокойные ноги","restless-legs","iron"},{"кровь из носа","nosebleeds","vitamin-k"}};
        for(String[] c:cases) {
            symptomSearch(c[0]);check(label("symptom-count").contains("Показано: 1"),c[1]+" canonical search");
            click("symptom-"+c[1]);click("analyze");
            check(view("association-"+c[2])!=null,c[1]+" reviewed association");
            check(!label("association-context-"+c[1]+"-"+c[2]).isEmpty(),c[1]+" clinical context displayed");
            check(allText(view("symptom-context-"+c[1])).contains("↗"),c[1]+" other causes cited");
            click("back");click("clear-symptoms");
        }
        String[][] emergencies={{"sudden-confusion","внезапная спутанность сознания","Внезапная спутанность"},
                {"first-seizure","первый судорожный приступ","Первый судорожный приступ"}};
        for(String[] c:emergencies) {
            symptomSearch("");click("symptom-fatigue");symptomSearch(c[1]);click("symptom-"+c[0]);click("analyze");
            check(view("urgent-result")!=null&&view("analysis-title")==null&&view("association-iron")==null,c[0]+" suppresses nutrient list");
            String rendered=allText(activity.getWindow().getDecorView());
            check(rendered.contains("NHS · "+c[2]),c[0]+" has its own urgent source");
            check(!rendered.contains("NHS · Признаки инсульта"),c[0]+" no unrelated fallback source");
            click("back");click("clear-symptoms");
        }
        symptomSearch("повторные инфекции у ребёнка");check(view("symptom-child-infections")==null,"child infection complaint hidden in adult profile");
        select("age-picker",3);check(view("symptom-child-infections")!=null,"child infection complaint visible");
        click("symptom-child-infections");click("analyze");
        check(view("association-zinc")!=null&&allText(view("symptom-context-child-infections")).contains("лёгкие инфекции"),"child infection limits retained");
        click("back");click("clear-symptoms");symptomSearch("задержка развития ребёнка");
        check(view("symptom-child-development")!=null&&view("symptom-growth")==null,"skills distinct from height growth");
        click("symptom-child-development");click("analyze");
        check(view("association-vitamin-b12")!=null&&view("association-iodine")!=null,"development associations with stated early-life context");
        click("back");click("clear-symptoms");select("age-picker",6);symptomSearch("");drawerItem("drawer-catalog");
    }

    private void exerciseFoodTables() throws Exception {
        click("group-all");setSearch("");
        KnowledgeBase knowledge=new KnowledgeBase(getTargetContext());
        for(Nutrient nutrient:new CatalogRepository(getTargetContext()).items) {
            click("nutrient-"+nutrient.id);select("age-picker",6);click("section-foods");
            org.json.JSONArray rows=knowledge.details.getJSONObject(nutrient.id).getJSONObject("foods").getJSONArray("entries");
            check(view("body-foods").getVisibility()==View.VISIBLE,nutrient.id+" food table opens");
            for(int i=0;i<rows.length();i++) {
                org.json.JSONObject row=rows.getJSONObject(i);String id=row.getString("id");
                check(allText(view("food-row-"+id)).contains("↗"),nutrient.id+" food citation "+id);
                check((view("food-per100-"+id)!=null)==row.has("per100g"),nutrient.id+" only explicit mass converted "+id);
                check((view("food-mass-unknown-"+id)!=null)==!row.has("per100g"),nutrient.id+" missing mass explanation "+id);
            }
            if(rows.length()==0)check(view("food-evidence-note")!=null,nutrient.id+" evidence limitation");
            if(nutrient.id.equals("fluoride"))check(label("food-amount-tea").equals("0,07–1,5 мг"),"fluoride range not averaged");
            if(nutrient.id.equals("iodine"))check(label("food-per100-nori").equals("≈ 2320 мкг на 100 г"),"known gram portion conversion");
            int children=((ViewGroup)view("body-foods")).getChildCount();
            click("section-foods");click("section-foods");
            check(((ViewGroup)view("body-foods")).getChildCount()==children,nutrient.id+" no duplicate food rows");
            select("age-picker",3);check(view("food-child-note")!=null,nutrient.id+" child portion context");
            if(nutrient.id.equals("vitamin-c")) {
                recreate();check(view("body-foods").getVisibility()==View.VISIBLE&&view("food-child-note")!=null,"food table and age survive recreation");
            }
            select("age-picker",6);check(view("food-child-note")==null,nutrient.id+" adult food context");click("back");
        }
    }

    private java.util.List<String> displayedFoodIds() {
        java.util.List<String> ids = new java.util.ArrayList<>();
        ViewGroup table = (ViewGroup)view("food-rows");
        for (int i = 0; i < table.getChildCount(); i++) {
            Object tag = table.getChildAt(i).getTag();
            if (tag instanceof String && ((String)tag).startsWith("food-row-")) ids.add(((String)tag).substring(9));
        }
        return ids;
    }

    private void exerciseFoodOrdering() throws Exception {
        click("group-all");setSearch("");
        KnowledgeBase knowledge = new KnowledgeBase(getTargetContext());
        for (Nutrient nutrient : new CatalogRepository(getTargetContext()).items) {
            click("nutrient-" + nutrient.id);select("age-picker",6);
            if (view("body-foods").getVisibility() != View.VISIBLE) click("section-foods");
            org.json.JSONArray entries = knowledge.details.getJSONObject(nutrient.id).getJSONObject("foods").getJSONArray("entries");
            java.util.List<String> original = new java.util.ArrayList<>();
            java.util.List<FoodTableOrder.Entry> values = new java.util.ArrayList<>();
            int comparable = 0;
            for (int i = 0; i < entries.length(); i++) {
                org.json.JSONObject entry = entries.getJSONObject(i), amount = entry.optJSONObject("per100g");
                original.add(entry.getString("id"));
                values.add(new FoodTableOrder.Entry(i, amount == null ? Double.NaN : amount.getDouble("min"), amount == null ? Double.NaN : amount.getDouble("max")));
                if (amount != null) comparable++;
            }
            check((view("food-order") != null) == (comparable > 0), nutrient.id + " comparison only with known portion mass");
            if (entries.length() > 0) check(displayedFoodIds().equals(original), nutrient.id + " other cards do not change initial order");
            if (comparable == 0) {
                check(view(entries.length() == 0 ? "food-evidence-note" : "food-order-unavailable") != null, nutrient.id + " no invented comparison when data absent");
                if (nutrient.id.equals("vitamin-c")) {show("food-order-unavailable");shot("23-food-unavailable-c");}
            } else {
                check(((Spinner)view("food-order")).getSelectedItemPosition() == 0, nutrient.id + " source mode initially selected");
                if (nutrient.id.equals("vitamin-b2")) {show("food-order");shot("19-food-source-b2");}
                select("food-order",1);
                java.util.List<String> ordered = new java.util.ArrayList<>();
                for (FoodTableOrder.Entry value : FoodTableOrder.order(values, true)) ordered.add(original.get(value.sourceIndex));
                check(displayedFoodIds().equals(ordered), nutrient.id + " visible food order matches validated comparison");
                check(view("food-known-title") != null && (view("food-unknown-title") != null) == (comparable < entries.length()), nutrient.id + " incomparable rows are a separate group");
                for (int i = 0; i < entries.length(); i++) {
                    org.json.JSONObject entry = entries.getJSONObject(i);String id = entry.getString("id");
                    check(allText(view("food-row-" + id)).contains("↗"), nutrient.id + " reordered food retains source");
                    check((view("food-per100-" + id) != null) == entry.has("per100g"), nutrient.id + " reorder does not infer mass");
                }
                if (nutrient.id.equals("sodium")) check(label("food-order-note").contains("нижней границе") && label("food-order-note").contains("перекрытии"), "range sorting explained");
                if (nutrient.id.equals("sodium")) {show("food-order");shot("22-food-range-sodium");}
                if (nutrient.id.equals("vitamin-b2")) {
                    show("food-order");shot("20-food-100g-b2");
                    show("food-unknown-title");shot("21-food-missing-mass");
                }
                if (nutrient.id.equals("vitamin-b2")) check(ordered.equals(java.util.Arrays.asList("liver", "almonds", "beef", "swiss-cheese", "yogurt", "milk")), "B2 example uses comparable masses before unknown cups");
                select("food-order",0);
                check(displayedFoodIds().equals(original) && view("food-unknown-title") == null, nutrient.id + " source order restored without duplicate groups");
                select("food-order",1);click("section-foods");click("section-foods");
                check(displayedFoodIds().equals(ordered), nutrient.id + " collapse and reopen retain ordering");
                select("age-picker",3);
                check(view("food-child-note") != null && displayedFoodIds().equals(ordered), nutrient.id + " child profile retains food values and ordering");
                if (nutrient.id.equals("vitamin-b2")) {
                    recreate();
                    check(((Spinner)view("food-order")).getSelectedItemPosition() == 1 && displayedFoodIds().equals(ordered), "food order survives recreation");
                    rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                    check(displayedFoodIds().equals(ordered), "food comparison survives rotation");
                    rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                }
            }
            select("age-picker",6);click("section-foods");click("back");
        }
        click("nutrient-vitamin-b2");click("section-foods");
        check(((Spinner)view("food-order")).getSelectedItemPosition() == 1, "B2 comparison survives visiting other cards");
        select("food-order",0);click("back");
        click("nutrient-magnesium");click("section-foods");
        check(((Spinner)view("food-order")).getSelectedItemPosition() == 1, "resetting B2 does not reset magnesium order");
        click("back");
    }

    private void exerciseFormGuides() throws Exception {
        click("group-all");setSearch("");
        KnowledgeBase knowledge = new KnowledgeBase(getTargetContext());
        for (Nutrient nutrient : new CatalogRepository(getTargetContext()).items) {
            click("nutrient-" + nutrient.id);select("age-picker",6);
            if (view("body-products").getVisibility() != View.VISIBLE) click("section-products");
            check(view("forms-body").getVisibility() == View.GONE, nutrient.id + " form detail starts compact");
            select("product-region",0);
            String offers = allText(view("product-offers"));
            click("forms-toggle");
            check(view("forms-body").getVisibility() == View.VISIBLE, nutrient.id + " form guide opens");
            check(view("forms-toggle").getContentDescription().toString().contains("свернуть"), nutrient.id + " expanded accessibility description");
            org.json.JSONObject forms = knowledge.details.getJSONObject(nutrient.id).getJSONObject("forms");
            org.json.JSONArray guide = forms.getJSONArray("guide");
            for (int i = 0; i < guide.length(); i++) {
                org.json.JSONObject point = guide.getJSONObject(i);
                check(allText(view("forms-option-" + point.getString("id"))).contains(point.getString("text")), nutrient.id + " form explanation displayed");
            }
            check(allText(view("forms-comparison")).contains(forms.getJSONObject("comparison").getString("text")), nutrient.id + " comparison limits displayed");
            check(allText(view("forms-label-check")).contains(forms.getJSONObject("labelCheck").getString("text")), nutrient.id + " label guidance displayed");
            java.util.Set<String> refs = new java.util.HashSet<>();
            for (int i = 0; i < guide.length(); i++) {
                org.json.JSONArray ids = guide.getJSONObject(i).getJSONArray("sources");
                for (int j = 0; j < ids.length(); j++) refs.add(ids.getString(j));
            }
            for (String point : new String[]{"comparison", "labelCheck"}) {
                org.json.JSONArray ids = forms.getJSONObject(point).getJSONArray("sources");
                for (int i = 0; i < ids.length(); i++) refs.add(ids.getString(i));
            }
            check(((ViewGroup)view("forms-sources")).getChildCount() == refs.size(), nutrient.id + " shared citations displayed once");
            check(label("forms-reviewed").contains("23.11.2026"), nutrient.id + " form review date");
            if (nutrient.id.equals("magnesium")) {
                show("forms-toggle");shot("16-magnesium-forms");
                show("forms-label-check");shot("17-magnesium-label");
            }
            check(allText(view("product-offers")).equals(offers), nutrient.id + " guide does not alter pharmacy records");
            String content = allText(view("forms-body"));
            click("forms-toggle");click("forms-toggle");
            check(allText(view("forms-body")).equals(content), nutrient.id + " no duplicate form content");
            select("age-picker",3);
            check(view("forms-body").getVisibility() == View.VISIBLE && allText(view("forms-body")).equals(content), nutrient.id + " guide retained in child profile");
            check(allText(view("body-products")).contains("не отфильтрован по допустимому возрасту"), nutrient.id + " product age filtering remains deferred");
            if (nutrient.id.equals("magnesium")) {
                select("product-region",3);
                check(allText(view("forms-body")).equals(content), "regional filter leaves form explanation intact");
                recreate();
                check(view("forms-body").getVisibility() == View.VISIBLE && allText(view("forms-body")).equals(content), "form guide survives recreation");
                check(((Spinner)view("product-region")).getSelectedItemPosition() == 3, "form recreation retains product region");
                select("product-region",0);
            }
            select("age-picker",6);click("forms-toggle");
            check(view("forms-body").getVisibility() == View.GONE, nutrient.id + " guide collapses");
            click("section-products");click("back");
        }
    }

    private void exerciseExpandedProducts() throws Exception {
        click("group-all");setSearch("");
        KnowledgeBase knowledge=new KnowledgeBase(getTargetContext());
        for(int i=0;i<knowledge.products.length();i++) {
            org.json.JSONObject p=knowledge.products.getJSONObject(i);
            if(!p.optString("evidenceType").equals("official-label"))continue;
            String id=p.getString("id"),nutrient=p.getJSONArray("nutrients").getString(0);
            click("nutrient-"+nutrient);select("age-picker",6);openSection("products");select("product-region",0);
            check(view("product-"+id)!=null&&view("product-composition-"+id)!=null,id+" composition rendered");
            check(view("product-age-"+id)!=null,id+" age restriction rendered");
            check(label("product-count").equals("В подборке: "+knowledge.productsFor(nutrient,"all").size()),id+" filtered count");
            if(id.equals("regidron-ru")) {
                select("product-region",5);
                check(view("product-regidron-ru")!=null&&view("product-regidron-ua")==null,"RU rehydration label only");
                check(label("product-age-regidron-ru").contains("12 лет"),"RU child instructions");
                select("product-region",3);
                check(view("product-regidron-ua")!=null&&view("product-regidron-ru")==null,"UA rehydration label only");
                check(label("product-age-regidron-ua").contains("6 месяцев"),"UA child instructions");
            }
            if(id.equals("elmex-rinse-ru"))check(allText(view("product-offers")).contains("Не глотать"),"topical fluoride not oral supplement");
            select("age-picker",3);
            check(allText(view("body-products")).contains("не отфильтрован по допустимому возрасту"),id+" child catalogue limitation");
            select("age-picker",6);click("back");
        }
    }

    private void exerciseRegionalProducts() throws Exception {
        click("group-all");setSearch("");
        KnowledgeBase knowledge=new KnowledgeBase(getTargetContext());
        for(int i=0;i<knowledge.products.length();i++) {
            org.json.JSONObject p=knowledge.products.getJSONObject(i);
            if(!p.optString("evidenceType").equals("regional-listing"))continue;
            String id=p.getString("id"),nutrient=p.getJSONArray("nutrients").getString(0);
            click("nutrient-"+nutrient);select("age-picker",6);openSection("products");
            for(int region=3;region<knowledge.regions.length();region++) {
                select("product-region",region);
                String regionId=knowledge.regions.getJSONObject(region).getString("id");
                boolean included=false;
                for(int j=0;j<p.getJSONArray("regions").length();j++)included|=p.getJSONArray("regions").getString(j).equals(regionId);
                check((view("product-"+id)!=null)==included,id+" regional visibility "+regionId);
                check(label("product-count").equals("В подборке: "+knowledge.productsFor(nutrient,regionId).size()),id+" region count");
            }
            select("product-region",0);
            check(label("product-composition-"+id).equals(p.getString("composition")),id+" exact form composition");
            check(label("product-status-"+id).contains(p.getString("status")),id+" source and availability limits");
            if(id.equals("maltofer-drops-by"))check(label("product-status-"+id).contains("нет в продаже"),"Minsk unavailable status is visible");
            int children=((ViewGroup)view("product-offers")).getChildCount();
            select("product-region",5);select("product-region",0);
            check(((ViewGroup)view("product-offers")).getChildCount()==children,id+" no duplicate offers after filter change");
            select("age-picker",3);
            check(view("product-"+id)!=null,id+" age filter remains deferred");
            check(allText(view("body-products")).contains("не отфильтрован по допустимому возрасту"),id+" child catalogue context");
            if(id.equals("maltofer-drops-by")) {
                select("product-region",4);recreate();
                check(((Spinner)view("product-region")).getSelectedItemPosition()==4&&view("product-"+id)!=null,"country catalogue survives recreation");
            }
            select("age-picker",6);click("back");
        }
    }

    private int readingY() throws Exception {
        java.util.concurrent.CountDownLatch drawn=new java.util.concurrent.CountDownLatch(1);
        runOnMainSync(()->{
            View scroll=view("reading-scroll");
            scroll.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
                public boolean onPreDraw() {scroll.getViewTreeObserver().removeOnPreDrawListener(this);drawn.countDown();return true;}
            });
            scroll.invalidate();
        });
        check(drawn.await(3,java.util.concurrent.TimeUnit.SECONDS),"reading layout reached a frame");
        int[] y={0};runOnMainSync(()->y[0]=((ScrollView)view("reading-scroll")).getScrollY());return y[0];
    }
    private int readingOffset(String tag) throws Exception {
        int y=readingY();int[] top={0};
        runOnMainSync(()->{
            View target=view(tag);ViewGroup content=(ViewGroup)((ScrollView)view("reading-scroll")).getChildAt(0);
            Rect bounds=new Rect(0,0,target.getWidth(),target.getHeight());content.offsetDescendantRectToMyCoords(target,bounds);top[0]=bounds.top;
        });
        return top[0]-y;
    }
    private void openSection(String id) {
        if(view("body-"+id).getVisibility()!=View.VISIBLE)click("section-"+id);
        check(view("body-"+id).isShown(), id + " section is visible for native checks");
    }
    private void exerciseReadingNavigation() throws Exception {
        click("group-all");setSearch("");click("nutrient-magnesium");select("age-picker",6);
        openSection("intake");openSection("facts");show("section-facts");
        int place=readingY();check(place>0,"long card can be scrolled");
        recreate();check(Math.abs(readingY()-place)<3,"card place survives recreation");
        int headingOffset=readingOffset("section-facts");
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        check(Math.abs(readingOffset("section-facts")-headingOffset)<3,"rotation keeps the visible heading despite text reflow");
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        check(Math.abs(readingY()-place)<3,"portrait reading position restores");
        click("back");click("nutrient-vitamin-c");
        openSection("foods");show("section-foods");int otherPlace=readingY();
        click("back");click("nutrient-magnesium");
        check(Math.abs(readingY()-place)<3,"each nutrient has its own reading place");
        click("back");click("nutrient-vitamin-c");
        check(Math.abs(readingY()-otherPlace)<3,"return to another nutrient retains its place");click("back");
        drawerItem("drawer-symptoms");select("age-picker",6);symptomSearch("");click("clear-symptoms");
        click("symptom-fatigue");click("symptom-numbness");show("symptom-numbness");
        int symptomsPlace=readingY();click("analyze");
        show("association-open-vitamin-b12");int resultsPlace=readingY();
        click("association-open-vitamin-b12");click("back");
        check(Math.abs(readingY()-resultsPlace)<3,"return from nutrient preserves analysis position");
        click("back");check(Math.abs(readingY()-symptomsPlace)<3,"return to selection preserves symptom position");
        symptomSearch("боль в груди");check(readingY()==0,"new symptom search starts at top");
        click("symptom-chest-pain");click("analyze");
        check(view("urgent-result")!=null&&readingY()==0,"new urgent analysis cannot inherit a deep result scroll");
        click("back");click("clear-symptoms");symptomSearch("");drawerItem("drawer-catalog");
    }

    private void exerciseSelectionReview() throws Exception {
        drawerItem("drawer-symptoms");select("age-picker",6);symptomSearch("");click("clear-symptoms");
        click("symptom-filter-selected");
        check(view("symptom-review-empty")!=null&&!view("analyze").isEnabled(),"empty selected view explains how to add symptoms");
        click("symptom-filter-all");symptomSearch("утом");click("symptom-fatigue");select("answer-fatigue:duration",2);
        symptomSearch("онемение");click("symptom-numbness");symptomSearch("утом");
        check(view("symptom-numbness")==null,"search hides the other selected symptom in all mode");
        click("symptom-filter-selected");
        check(view("symptom-fatigue")!=null&&view("symptom-numbness")!=null,"review shows the entire selection across searches");
        check(view("symptom-search").getVisibility()==View.GONE,"review does not display an inactive search field");
        check(label("symptom-count").equals("Выбрано: 2"),"review count matches the selection");
        check(((Spinner)view("answer-fatigue:duration")).getSelectedItemPosition()==2,"details are retained in review");
        select("answer-fatigue:duration",3);recreate();
        check(view("symptom-filter-selected").isSelected()&&view("symptom-numbness")!=null,"review mode and hidden-search selection survive recreation");
        check(((Spinner)view("answer-fatigue:duration")).getSelectedItemPosition()==3,"edited review detail survives recreation");
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        check(view("symptom-filter-selected").isSelected()&&label("symptom-count").equals("Выбрано: 2"),"review survives rotation");
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        click("symptom-numbness");
        check(view("symptom-numbness")==null&&label("symptom-count").equals("Выбрано: 1"),"deselect immediately removes a review row");
        click("symptom-filter-all");
        check(((EditText)view("symptom-search")).getText().toString().equals("утом"),"return to all restores the earlier query");
        check(((Spinner)view("answer-fatigue:duration")).getSelectedItemPosition()==3,"review edits remain in the full list");
        click("symptom-filter-selected");click("symptom-fatigue");
        check(view("symptom-review-empty")!=null&&!view("analyze").isEnabled(),"removing the last selection disables analysis");
        click("symptom-filter-all");click("symptom-fatigue");
        check(((Spinner)view("answer-fatigue:duration")).getSelectedItemPosition()==0,"removed symptom does not retain old details");
        symptomSearch("боль в груди");click("symptom-chest-pain");symptomSearch("утом");click("symptom-filter-selected");
        check(view("symptom-chest-pain")!=null,"review includes a selected urgent symptom hidden by search");
        click("analyze");
        check(view("urgent-result")!=null&&view("association-vitamin-b12")==null,"review never narrows analysis to the earlier search");
        click("back");check(view("symptom-filter-selected").isSelected(),"analysis returns to review mode");
        click("clear-symptoms");check(view("symptom-review-empty")!=null,"clear all updates the selected view");
        select("age-picker",3);
        check(view("symptom-filter-all").isSelected()&&!view("analyze").isEnabled(),"age change starts a fresh selection in all mode");
        select("age-picker",6);symptomSearch("");drawerItem("drawer-catalog");
    }

    private android.widget.PopupMenu resultMenu() throws Exception {
        Field field=MainActivity.class.getDeclaredField("analysisMenu");field.setAccessible(true);
        return (android.widget.PopupMenu)field.get(activity);
    }
    private void jumpResult(String label) throws Exception {click("analysis-outline");tapText(label);}
    private void checkResultTargetVisible(String tag) throws Exception {
        int offset=readingOffset(tag);
        check(offset>=0&&offset<view("reading-scroll").getHeight(),tag+" visible after outline jump");
    }
    private void exerciseAnalysisOutline() throws Exception {
        drawerItem("drawer-symptoms");select("age-picker",6);symptomSearch("");click("clear-symptoms");
        click("symptom-fatigue");click("symptom-numbness");click("analyze");
        KnowledgeBase knowledge=new KnowledgeBase(getTargetContext());CatalogRepository repository=new CatalogRepository(getTargetContext());
        java.util.Set<String> selected=new java.util.HashSet<>(java.util.Arrays.asList("fatigue","numbness"));
        java.util.List<AnalysisOutline.Entry> entries=AnalysisOutline.forResult(repository.items,SymptomAnalyzer.analyze(knowledge.symptoms,selected));
        click("analysis-outline");android.widget.PopupMenu menu=resultMenu();
        shot("25-analysis-outline");
        check(menu!=null&&menu.getMenu().size()==entries.size(),"outline menu agrees with analysis sections");
        for(int i=0;i<entries.size();i++) {
            AnalysisOutline.Entry entry=entries.get(i);
            check(menu.getMenu().getItem(i).getTitle().toString().equals(entry.label)&&view(entry.target)!=null,"outline has a rendered destination "+entry.target);
        }
        tapText("Витамин B12");checkResultTargetVisible("association-heading-vitamin-b12");
        int position=readingY();check(position>0,"outline moves through a long result");
        click("association-open-vitamin-b12");click("back");
        check(Math.abs(readingY()-position)<3,"nutrient return preserves outline destination");
        recreate();check(Math.abs(readingY()-position)<3&&view("analysis-outline")!=null,"outline destination survives recreation");
        jumpResult("Что ещё учитывать");checkResultTargetVisible("analysis-other-causes");
        jumpResult("Выбранные симптомы");checkResultTargetVisible("analysis-selection-title");
        jumpResult("Начало результата");check(readingY()==0,"outline returns to the beginning");
        click("analysis-outline");recreate();
        check(resultMenu()==null&&view("analysis-outline")!=null,"recreation dismisses the old popup");
        jumpResult("Железо");checkResultTargetVisible("association-heading-iron");
        click("back");click("symptom-chest-pain");click("analyze");
        check(view("urgent-result")!=null&&view("analysis-outline")==null,"urgent warning cannot expose nutrient navigation");
        click("back");click("clear-symptoms");click("symptom-sweet-craving");click("analyze");
        click("analysis-outline");check(resultMenu().getMenu().size()==3,"unlinked symptom outline only has general sections");
        tapText("Что ещё учитывать");checkResultTargetVisible("analysis-other-causes");
        click("back");click("clear-symptoms");drawerItem("drawer-catalog");
    }

    private void exerciseCanonicalSymptoms() throws Exception {
        symptomSearch("хроническая усталость");
        check(label("symptom-count").contains("Показано: 1"),"fatigue alias finds one canonical option");
        click("symptom-fatigue");select("answer-fatigue:duration",3);
        symptomSearch("быстрая утомляемость");
        check(((CheckBox)view("symptom-fatigue")).isChecked(),"different alias keeps same selection");
        check(((Spinner)view("answer-fatigue:duration")).getSelectedItemPosition()==3,"duration survives search");
        check(label("symptom-count").contains("Выбрано: 1"),"synonyms count once");
        click("analyze");
        check(allText(view("analysis-selection")).contains("Несколько месяцев"),"duration shown in analysis summary");
        click("back");click("clear-symptoms");
        symptomSearch("бессонница");click("symptom-sleep");
        click("answer-sleep:pattern:falling-asleep");click("answer-sleep:pattern:waking");select("answer-sleep:duration",2);
        check(label("symptom-count").contains("Выбрано: 1"),"several sleep details are one complaint");
        recreate();
        check(((CheckBox)view("answer-sleep:pattern:waking")).isChecked(),"sleep details survive recreation");
        check(((Spinner)view("answer-sleep:duration")).getSelectedItemPosition()==2,"sleep duration survives recreation");
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        check(((CheckBox)view("answer-sleep:pattern:falling-asleep")).isChecked(),"sleep details survive rotation");
        rotate(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        symptomSearch("плохой сон");
        check(((CheckBox)view("symptom-sleep")).isChecked()&&label("symptom-count").contains("Показано: 1"),"sleep alias finds same selected row");
        show("clarifications-sleep");shot("12-sleep-options");
        click("analyze");
        check(allText(view("analysis-selection")).contains("Трудно заснуть; Частые ночные пробуждения"),"selected sleep details rendered together");
        check(view("association-vitamin-b5")!=null&&view("association-vitamin-b6")==null,"sleep uses reviewed link rather than union of competitor aliases");
        shot("13-details-result");
        click("back");click("symptom-sleep");click("symptom-sleep");
        check(!((CheckBox)view("answer-sleep:pattern:waking")).isChecked(),"deselect clears multi-choice details");
        check(((Spinner)view("answer-sleep:duration")).getSelectedItemPosition()==0,"deselect clears duration");
        click("answer-sleep:pattern:waking");select("age-picker",3);select("age-picker",6);
        click("symptom-sleep");
        check(!((CheckBox)view("answer-sleep:pattern:waking")).isChecked(),"age change clears symptom details");
        click("clear-symptoms");symptomSearch("сухая шероховатая кожа");
        check(label("symptom-count").contains("Показано: 1"),"dry skin aliases normalize to one option");
        click("symptom-dry-skin");click("answer-dry-skin:location:hands");click("answer-dry-skin:location:legs");
        check(label("symptom-count").contains("Выбрано: 1"),"skin locations do not multiply complaints");
        show("clarifications-dry-skin");shot("14-dry-skin");
        click("analyze");check(allText(view("analysis-selection")).contains("Руки; Ноги"),"skin locations included in summary");
        click("back");click("clear-symptoms");
        symptomSearch("облысение");check(view("symptom-hair-loss")!=null,"hair loss alias found");
        symptomSearch("снижение внимания");check(view("symptom-concentration")!=null&&view("symptom-memory")==null,"attention not conflated with memory");
        symptomSearch("снижение памяти");check(view("symptom-memory")!=null&&view("symptom-concentration")==null,"memory not conflated with attention");
        symptomSearch("");click("clear-symptoms");
    }
    private void drawerItem(String tag) throws Exception {
        click("menu");Field f=MainActivity.class.getDeclaredField("drawer");f.setAccessible(true);
        Dialog d=(Dialog)f.get(activity);
        runOnMainSync(()->d.getWindow().getDecorView().findViewWithTag(tag).performClick());waitForIdleSync();
    }
    private void select(String tag,int index) {runOnMainSync(()->((Spinner)view(tag)).setSelection(index));waitForIdleSync();SystemClock.sleep(120);waitForIdleSync();}
    private void symptomSearch(String text) {runOnMainSync(()->((EditText)view("symptom-search")).setText(text));waitForIdleSync();}
    private void recreate() {
        ActivityMonitor monitor=addMonitor(MainActivity.class.getName(),null,false);
        runOnMainSync(()->activity.recreate());Activity next=monitor.waitForActivityWithTimeout(10000);removeMonitor(monitor);
        check(next!=null,"knowledge activity recreation");activity=next;waitForIdleSync();
    }
    private void rotate(int orientation) {
        ActivityMonitor monitor=addMonitor(MainActivity.class.getName(),null,false);
        runOnMainSync(()->activity.setRequestedOrientation(orientation));
        Activity next=monitor.waitForActivityWithTimeout(10000);removeMonitor(monitor);
        check(next!=null,"orientation recreation");activity=next;waitForIdleSync();
    }
    private String allText(View v) {
        if(v instanceof TextView)return ((TextView)v).getText().toString()+"\n";
        StringBuilder result=new StringBuilder();
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)result.append(allText(((ViewGroup)v).getChildAt(i)));
        return result.toString();
    }
    private void show(String tag) {
        runOnMainSync(()->{
            View v=view(tag);android.view.ViewParent p=v.getParent();
            while(p!=null&&!(p instanceof ScrollView))p=p.getParent();
            if(p instanceof ScrollView){
                ScrollView scroll=(ScrollView)p;ViewGroup container=(ViewGroup)scroll.getChildAt(0);
                Rect bounds=new Rect(0,0,v.getWidth(),v.getHeight());container.offsetDescendantRectToMyCoords(v,bounds);
                scroll.scrollTo(0,Math.max(0,bounds.top-24));
            }
        });
        waitForIdleSync();
    }
    private void tapText(String text) throws Exception {
        Thread.sleep(200);
        java.util.List<AccessibilityNodeInfo> nodes = getUiAutomation().getRootInActiveWindow().findAccessibilityNodeInfosByText(text);
        check(!nodes.isEmpty(), "menu item " + text);
        Rect bounds = new Rect();
        nodes.get(0).getBoundsInScreen(bounds);
        long time = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, bounds.centerX(), bounds.centerY(), 0);
        MotionEvent up = MotionEvent.obtain(time, time + 50, MotionEvent.ACTION_UP, bounds.centerX(), bounds.centerY(), 0);
        sendPointerSync(down); sendPointerSync(up); down.recycle(); up.recycle();
        waitForIdleSync();
        Thread.sleep(150);
    }
    private void shot(String name) throws Exception {
        waitForIdleSync();
        // Allow the window compositor to submit the newly laid-out view.
        Thread.sleep(250);
        Bitmap screenshot = getUiAutomation().takeScreenshot();
        if (screenshot == null) throw new AssertionError("Missing screenshot");
        int first=screenshot.getPixel(0,0);boolean different=false;
        for(int y=0;y<screenshot.getHeight();y+=40)for(int x=0;x<screenshot.getWidth();x+=40)
            if(screenshot.getPixel(x,y)!=first)different=true;
        if(!different){screenshot.recycle();throw new AssertionError("Blank screenshot: "+name);}
        File folder = new File(getTargetContext().getExternalFilesDir(null), "checks/" + runId);
        folder.mkdirs();
        try (FileOutputStream output = new FileOutputStream(new File(folder, name + ".png"))) { screenshot.compress(Bitmap.CompressFormat.PNG, 100, output); }
        screenshot.recycle();
    }
}
