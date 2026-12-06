package ru.vitamins.guide;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import org.json.JSONObject;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/** A small native, offline-first reference. No WebView or runtime dependencies. */
public final class MainActivity extends Activity {
    private int BG = 0xfff6f7f2, INK = 0xff22382f, MUTED = 0xff637168;
    private int GREEN = 0xff315e50, LINE = 0xffe1e6dc, WHITE = 0xffffffff;
    private static final String[] GROUPS = {"all", "vitamin", "macro", "micro"};
    private String[] LABELS;
    private boolean dark;
    private int ON_GREEN = 0xffffffff, ERROR = 0xff9c3b30, ACTION_BG = 0xffe5eddf;
    private CatalogRepository repository;
    private KnowledgeBase knowledge;
    private FoodRepository foodRepository;
    private String foodQuery="", selectedFoodId="", foodWeight="100";
    private int foodSex, foodLife;
    private LinearLayout foodRows, foodResults;
    private TextView foodCount, foodWeightError, foodResultTitle;
    private final Set<String> selectedSymptoms = new HashSet<>(), expandedSections = new HashSet<>();
    private final Set<String> symptomAnswers = new HashSet<>();
    private final Set<String> foodPer100gCards = new HashSet<>();
    private String symptomQuery = "", detailOrigin = "catalog", productRegion = "all";
    private int ageIndex = 6;
    private LinearLayout symptomRows;
    private TextView analyzeButton, symptomCount, symptomAllTab, symptomSelectedTab;
    private EditText symptomSearchInput;
    private boolean selectedSymptomsOnly;
    private LinearLayout root, rows;
    private ScrollView listScroll;
    private ScrollView readingScroll;
    private String readingPage = "";
    private boolean readingRestorePending;
    private final Map<String,ReadingPosition> readingPositions = new HashMap<>();
    private TextView count, sort;
    private EditText search;
    private final TextView[] chips = new TextView[4];
    private String group = "all", query = "", selectedId = "", screen = "catalog";
    private boolean descending;
    private int savedScroll;
    private Dialog drawer;
    private PopupMenu analysisMenu;

    @Override protected void attachBaseContext(android.content.Context base) {
        SharedPreferences settings = base.getSharedPreferences("appearance", MODE_PRIVATE);
        String language = settings.getString("language", "en");
        android.content.res.Configuration config = new android.content.res.Configuration(base.getResources().getConfiguration());
        config.setLocale("ru".equals(language) ? new java.util.Locale("ru") : java.util.Locale.ENGLISH);
        config.uiMode = (config.uiMode & ~android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                | (settings.getBoolean("dark", false) ? android.content.res.Configuration.UI_MODE_NIGHT_YES : android.content.res.Configuration.UI_MODE_NIGHT_NO);
        super.attachBaseContext(base.createConfigurationContext(config));
    }

    @Override public void onCreate(Bundle state) {
        dark = getSharedPreferences("appearance", MODE_PRIVATE).getBoolean("dark", false);
        setTheme(dark ? R.style.AppThemeDark : R.style.AppTheme);
        super.onCreate(state);
        if (dark) {
            BG=0xff121a17;INK=0xffe4ede7;MUTED=0xffabbcb1;GREEN=0xff9bceaf;
            LINE=0xff34463b;WHITE=0xff1e2a23;ON_GREEN=0xff10291b;ERROR=0xffffb4a6;ACTION_BG=0xff263e30;
        }
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        if (Build.VERSION.SDK_INT >= 29) getWindow().setNavigationBarContrastEnforced(false);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        try { AppLanguage.load(this);
            LABELS = new String[]{tr("Все"), tr("Витамины"), tr("Макроэлементы"), tr("Микроэлементы")};
            repository = new CatalogRepository(this); knowledge = new KnowledgeBase(this); foodRepository = new FoodRepository(this); }
        catch (Exception error) {
            android.util.Log.e("VitaminsGuide", "Unable to read bundled catalog", error);
            TextView message = text(tr("Не удалось открыть справочник. Переустановите приложение."), 18, INK, false);
            message.setPadding(dp(24), dp(48), dp(24), dp(24));
            setContentView(message);
            return;
        }
        SharedPreferences preferences = getPreferences(MODE_PRIVATE);
        group = preferences.getString("group", "all");
        query = preferences.getString("query", "");
        descending = preferences.getBoolean("descending", false);
        ageIndex = preferences.getInt("ageIndex", 6);
        productRegion = preferences.getString("productRegion", "all");
        foodQuery=preferences.getString("foodQuery", "");
        foodWeight=preferences.getString("foodWeight", "100");
        foodSex=preferences.getInt("foodSex",0);foodLife=preferences.getInt("foodLife",0);
        if (state != null) {
            group = state.getString("group", "all");
            query = state.getString("query", "");
            descending = state.getBoolean("descending");
            screen = state.getString("screen", "catalog");
            selectedId = state.getString("selectedId", "");
            savedScroll = state.getInt("scroll");
            symptomQuery = state.getString("symptomQuery", "");
            selectedSymptomsOnly = state.getBoolean("selectedSymptomsOnly", false);
            detailOrigin = state.getString("detailOrigin", "catalog");
            productRegion = state.getString("productRegion", "all");
            ageIndex = state.getInt("ageIndex", 6);
            foodQuery=state.getString("foodQuery", "");selectedFoodId=state.getString("selectedFoodId", "");
            foodWeight=state.getString("foodWeight", "100");foodSex=state.getInt("foodSex");foodLife=state.getInt("foodLife");
            ArrayList<String> symptoms = state.getStringArrayList("symptoms");
            if (symptoms != null) selectedSymptoms.addAll(symptoms);
            ArrayList<String> answers = state.getStringArrayList("symptomAnswers");
            if (answers != null) symptomAnswers.addAll(answers);
            ArrayList<String> expanded = state.getStringArrayList("expanded");
            if (expanded != null) expandedSections.addAll(expanded);
            ArrayList<String> foodOrder = state.getStringArrayList("foodPer100gCards");
            if (foodOrder != null) for (Nutrient item : repository.items)
                if (foodOrder.contains(item.id)) foodPer100gCards.add(item.id);
            Bundle positions=state.getBundle("readingPositions");
            if(positions!=null)for(String key:positions.keySet()) {
                Bundle position=positions.getBundle(key);
                if(position!=null&&validReadingPage(key))readingPositions.put(key,new ReadingPosition(
                        position.getString("anchor",""),position.getInt("offset"),position.getInt("y")));
            }
        }
        if (!java.util.Arrays.asList(GROUPS).contains(group)) group = "all";
        if (ageIndex < 0 || ageIndex >= knowledge.ages.length()) ageIndex = 6;
        normalizeFoodProfile();
        boolean knownRegion=false;
        for(int i=0;i<knowledge.regions.length();i++)knownRegion|=knowledge.regions.optJSONObject(i).optString("id").equals(productRegion);
        if(!knownRegion)productRegion="all";
        SymptomAnalyzer.retainValidSelection(SymptomAnalyzer.forAge(knowledge.symptoms,isChildProfile()),selectedSymptoms,symptomAnswers);
        render();
        if (state != null && state.getBoolean("drawer")) root.post(this::openDrawer);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        rememberReadingPosition();
        Bundle positions=new Bundle();
        for(Map.Entry<String,ReadingPosition> entry:readingPositions.entrySet()) {
            ReadingPosition position=entry.getValue();Bundle saved=new Bundle();
            saved.putString("anchor",position.anchor);saved.putInt("offset",position.offset);saved.putInt("y",position.fallbackY);
            positions.putBundle(entry.getKey(),saved);
        }
        state.putBundle("readingPositions",positions);
        if (screen.equals("catalog") && listScroll != null) savedScroll = listScroll.getScrollY();
        state.putString("group", group);
        state.putString("query", query);
        state.putBoolean("descending", descending);
        state.putString("screen", screen);
        state.putString("selectedId", selectedId);
        state.putInt("scroll", savedScroll);
        state.putBoolean("drawer", drawer != null && drawer.isShowing());
        state.putString("symptomQuery", symptomQuery);
        state.putBoolean("selectedSymptomsOnly",selectedSymptomsOnly);
        state.putString("detailOrigin", detailOrigin);
        state.putString("productRegion", productRegion);
        state.putInt("ageIndex", ageIndex);
        state.putString("foodQuery",foodQuery);state.putString("selectedFoodId",selectedFoodId);
        state.putString("foodWeight",foodWeight);state.putInt("foodSex",foodSex);state.putInt("foodLife",foodLife);
        state.putStringArrayList("symptoms", new ArrayList<>(selectedSymptoms));
        state.putStringArrayList("symptomAnswers", new ArrayList<>(symptomAnswers));
        state.putStringArrayList("expanded", new ArrayList<>(expandedSections));
        state.putStringArrayList("foodPer100gCards", new ArrayList<>(foodPer100gCards));
        super.onSaveInstanceState(state);
    }

    @Override protected void onPause() {
        super.onPause();
        getPreferences(MODE_PRIVATE).edit().putString("group", group).putString("query", query)
                .putBoolean("descending", descending).putInt("ageIndex", ageIndex).putString("productRegion",productRegion)
                .putString("foodQuery",foodQuery).putString("foodWeight",foodWeight).putInt("foodSex",foodSex).putInt("foodLife",foodLife).apply();
    }

    @Override protected void onDestroy() {
        if(analysisMenu!=null)analysisMenu.dismiss();
        if (drawer != null) drawer.dismiss();
        super.onDestroy();
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if(focused) applySystemBarAppearance();
    }

    private void applySystemBarAppearance() {
        if(Build.VERSION.SDK_INT>=30) {
            android.view.WindowInsetsController controller=getWindow().getInsetsController();
            if(controller!=null) {
                int mask=android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        |android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(dark?0:mask,mask);
            }
        }
    }

    @Override public void onBackPressed() {
        if (drawer != null && drawer.isShowing()) { drawer.dismiss(); return; }
        if (screen.equals("detail")) { screen = detailOrigin; render(); return; }
        if (screen.equals("foodDetail")) { screen = "foods"; render(); return; }
        if (screen.equals("analysis")) { screen = "symptoms"; render(); return; }
        if (!screen.equals("catalog")) { screen = "catalog"; render(); return; }
        super.onBackPressed();
    }

    private void render() {
        if(analysisMenu!=null)analysisMenu.dismiss();
        rememberReadingPosition();
        readingScroll=null;readingPage="";readingRestorePending=false;
        root = column();
        root.setBackgroundColor(BG);
        root.setFocusableInTouchMode(true);
        if (Build.VERSION.SDK_INT >= 30) root.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets edges = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            int bottom = Math.max(edges.bottom, insets.getInsets(WindowInsets.Type.ime()).bottom);
            view.setPadding(edges.left, edges.top, edges.right, bottom);
            return insets;
        });
        setContentView(root);
        root.post(this::applySystemBarAppearance);
        if (screen.equals("detail")) {
            Nutrient item = find(selectedId);
            if (item == null) screen = "catalog";
        }
        if(screen.equals("foodDetail")&&foodRepository.find(selectedFoodId)==null)screen="foods";
        if (screen.equals("detail")) renderDetail(find(selectedId));
        else if (screen.equals("sources")) renderSources();
        else if (screen.equals("settings")) renderSettings();
        else if (screen.equals("symptoms")) renderSymptoms();
        else if (screen.equals("analysis")) renderAnalysis();
        else if (screen.equals("foods")) renderFoods();
        else if (screen.equals("foodDetail")) renderFoodDetail();
        else renderCatalog();
        root.requestFocus();
        restoreReadingPosition();
    }

    private LinearLayout toolbar(boolean back, String title) {
        LinearLayout bar = row();
        bar.setPadding(dp(12), dp(4), dp(16), dp(4));
        Icon button = new Icon(back ? "back" : "menu", INK);
        button.setTag(back ? "back" : "menu");
        button.setContentDescription(back ? tr("Назад") : tr("Открыть боковое меню"));
        clickable(button, () -> { if (back) onBackPressed(); else openDrawer(); }, BG, 16);
        bar.addView(button, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView brand = text(title, 16, INK, true);
        brand.setPadding(dp(8), 0, 0, 0);
        if (Build.VERSION.SDK_INT >= 28) brand.setAccessibilityHeading(true);
        bar.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(bar);
        return bar;
    }

    private void renderCatalog() {
        toolbar(false, tr("Справочник"));
        LinearLayout header = column();
        header.setPadding(dp(24), dp(12), dp(24), 0);

        LinearLayout searchBox = row();
        searchBox.setBackground(shape(WHITE, 18));
        searchBox.setPadding(dp(8), 0, 0, 0);
        Icon magnifier = new Icon("search", MUTED);
        searchBox.addView(magnifier, new LinearLayout.LayoutParams(dp(40), dp(52)));
        search = new EditText(this);
        search.setTag("search");
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setTextColor(INK);
        search.setHintTextColor(MUTED);
        search.setHint(tr("Название или символ"));
        search.setContentDescription(tr("Поиск по названию или обозначению"));
        search.setPadding(0, dp(10), 0, dp(10));
        search.setBackgroundColor(Color.TRANSPARENT);
        search.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        search.setText(query);
        searchBox.addView(search, new LinearLayout.LayoutParams(0, -2, 1));
        Icon clear = new Icon("close", MUTED);
        clear.setTag("clear-search");
        clear.setContentDescription(tr("Очистить поиск"));
        clickable(clear, () -> search.setText(""), WHITE, 16);
        clear.setVisibility(query.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        searchBox.addView(clear, new LinearLayout.LayoutParams(dp(48), dp(52)));
        header.addView(searchBox);
        root.addView(header);

        HorizontalScrollView categories = new HorizontalScrollView(this);
        categories.setHorizontalScrollBarEnabled(false);
        categories.setClipToPadding(false);
        categories.setPadding(dp(24), dp(12), dp(24), dp(4));
        LinearLayout chipRow = row();
        for (int i = 0; i < GROUPS.length; i++) {
            final String value = GROUPS[i];
            TextView chip = text(LABELS[i], 13, MUTED, true);
            chip.setTag("group-" + value);
            chip.setGravity(Gravity.CENTER);
            chip.setMinHeight(dp(48));
            chip.setPadding(dp(15), dp(10), dp(15), dp(10));
            clickable(chip, () -> { group = value; savedScroll = 0; updateRows(true); }, WHITE, 24);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMarginEnd(dp(7));
            chipRow.addView(chip, lp);
            chips[i] = chip;
        }
        categories.addView(chipRow);
        root.addView(categories);
        int chosen = java.util.Arrays.asList(GROUPS).indexOf(group);
        categories.post(() -> categories.smoothScrollTo(chips[chosen].getLeft() - dp(20), 0));

        LinearLayout options = row();
        options.setPadding(dp(24), 0, dp(16), 0);
        count = text("", 12, MUTED, false);
        count.setTag("result-count");
        count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        options.addView(count, new LinearLayout.LayoutParams(0, -2, 1));
        sort = text("", 13, GREEN, true);
        sort.setTag("sort");
        sort.setGravity(Gravity.CENTER);
        sort.setPadding(dp(12), dp(12), dp(12), dp(12));
        sort.setMinHeight(dp(48));
        clickable(sort, () -> {
            PopupMenu menu = new PopupMenu(this, sort);
            menu.getMenu().add(0, 0, 0, tr("А–Я · по возрастанию")).setCheckable(true).setChecked(!descending);
            menu.getMenu().add(0, 1, 1, tr("Я–А · по убыванию")).setCheckable(true).setChecked(descending);
            menu.setOnMenuItemClickListener(item -> {
                descending = item.getItemId() == 1;
                savedScroll = 0;
                updateRows(true);
                return true;
            });
            menu.show();
        }, BG, 12);
        options.addView(sort);
        root.addView(options);
        listScroll = new ScrollView(this);
        listScroll.setTag("catalog-scroll");
        listScroll.setFillViewport(true);
        listScroll.setClipToPadding(false);
        listScroll.setPadding(dp(24), 0, dp(24), dp(20));
        rows = column();
        listScroll.addView(rows);
        root.addView(listScroll, new LinearLayout.LayoutParams(-1, 0, 1));
        updateRows(false);
        listScroll.post(() -> listScroll.scrollTo(0, savedScroll));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString();
                clear.setVisibility(query.isEmpty() ? View.INVISIBLE : View.VISIBLE);
                savedScroll = 0;
                updateRows(true);
            }
            public void afterTextChanged(Editable s) {}
        });
        search.setOnEditorActionListener((view, action, event) -> { hideKeyboard(); return true; });
    }

    private void updateRows(boolean resetScroll) {
        List<Nutrient> results = CatalogQuery.select(repository.items, group, query, descending);
        for (int i = 0; i < chips.length; i++) {
            boolean selected = group.equals(GROUPS[i]);
            chips[i].setTextColor(selected ? ON_GREEN : MUTED);
            chips[i].setSelected(selected);
            chips[i].setBackground(ripple(selected ? GREEN : WHITE, 24));
            chips[i].setContentDescription(LABELS[i] + (selected ? tr(", выбрано") : ""));
        }
        count.setText(tr("Найдено: ") + results.size() + tr(" из ") + repository.items.size());
        sort.setText(descending ? tr("↓  Я–А") : tr("↑  А–Я"));
        sort.setContentDescription(tr("Сортировка ") + (descending ? tr("Я–А") : tr("А–Я")) + tr(". Изменить порядок"));
        rows.removeAllViews();
        for (Nutrient item : results) {
            LinearLayout card = row();
            card.setPadding(dp(14), dp(16), dp(10), dp(16));
            card.setTag("nutrient-" + item.id);
            clickable(card, () -> {
                savedScroll = listScroll.getScrollY();
                hideKeyboard();
                selectedId = item.id;
                detailOrigin = "catalog";
                screen = "detail";
                render();
            }, WHITE, 20);
            card.setContentDescription(item.name + ", " + item.subtitle + tr(". Открыть карточку"));
            card.addView(symbol(item, false), new LinearLayout.LayoutParams(dp(52), dp(54)));
            LinearLayout labels = column();
            labels.setPadding(dp(14), 0, dp(6), 0);
            labels.addView(text(item.name, 16, INK, true));
            add(labels, text(item.subtitle, 12, MUTED, false), 4, 0);
            labels.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            card.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
            card.addView(new Icon("chevron", MUTED), new LinearLayout.LayoutParams(dp(20), dp(32)));
            add(rows, card, 0, 8);
        }
        if (results.isEmpty()) {
            LinearLayout empty = column();
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(14), dp(36), dp(14), dp(24));
            TextView title = text(tr("Ничего не найдено"), 21, INK, true);
            title.setTag("empty-state");
            empty.addView(title);
            TextView hint = text(tr("Проверьте название или попробуйте другую группу."), 14, MUTED, false);
            hint.setGravity(Gravity.CENTER);
            add(empty, hint, 10, 16);
            TextView reset = action(tr("Сбросить поиск и группу"), () -> {
                group = "all";
                query = "";
                savedScroll = 0;
                render();
            });
            reset.setTag("reset-filters");
            empty.addView(reset);
            rows.addView(empty);
        } else {
            TextView footer = text(tr("Все карточки доступны без интернета"), 11, MUTED, false);
            footer.setGravity(Gravity.CENTER);
            add(rows, footer, 12, 8);
        }
        if (resetScroll) listScroll.scrollTo(0, 0);
    }

    private void renderDetail(Nutrient item) {
        toolbar(true, tr("Справочник"));
        LinearLayout content = scrollContent();
        LinearLayout hero = column();
        hero.setPadding(dp(24), dp(24), dp(24), dp(24));
        hero.setBackground(shape(tint(item), 26));
        hero.addView(symbol(item, true), new LinearLayout.LayoutParams(dp(76), dp(76)));
        TextView groupTitle = text(item.groupLabel().toUpperCase(UiText.locale()), 11, MUTED, true);
        groupTitle.setLetterSpacing(.1f);
        add(hero, groupTitle, 24, 8);
        TextView title = text(item.name, 30, INK, true);
        title.setTag("detail-title");
        if (Build.VERSION.SDK_INT >= 28) title.setAccessibilityHeading(true);
        hero.addView(title);
        add(hero, text(item.subtitle, 15, MUTED, false), 8, 0);
        content.addView(hero);
        add(content, text(tr("Основные сведения · ") + displayDate(), 12, MUTED, false), 16, 8);
        agePicker(content);
        String[][] sections = {{"purpose",tr("Для чего нужен")},{"intake",tr("Как правильно принимать")},
            {"norms",tr("Нормы суточного потребления")},{"deficiency",tr("Нехватка: симптомы и последствия")},
            {"foods",tr("Содержание в продуктах")},{"products",tr("Препараты, лекарства и БАД")},
            {"losses",tr("Что мешает усвоению и увеличивает потери")},{"synergy",tr("Сочетания и взаимодействия")},
            {"facts",tr("Нюансы и факты")},{"sources",tr("Источники")}};
        for (String[] section : sections) accordion(content, item, section[0], section[1]);
        add(content, text(tr("Информация не заменяет обследование. Нормы потребления не являются назначением препарата."), 12, MUTED, false), 14, 8);
    }

    private void accordion(LinearLayout parent, Nutrient item, String id, String title) {
        String key = item.id + ":" + id;
        LinearLayout card = column();
        card.setBackground(shape(WHITE, 18));
        TextView header = text("", 16, INK, true);
        header.setPadding(dp(18), dp(18), dp(18), dp(18));
        header.setTag("section-" + id);
        header.setMinHeight(dp(56));
        LinearLayout body = column();
        body.setTag("body-" + id);
        body.setPadding(dp(18), 0, dp(18), dp(18));
        boolean initiallyOpen = expandedSections.contains(key);
        header.setText(title + (initiallyOpen ? "  −" : "  +"));
        header.setContentDescription(title + (initiallyOpen ? tr(", свернуть") : tr(", раскрыть")));
        body.setVisibility(initiallyOpen ? View.VISIBLE : View.GONE);
        if (initiallyOpen) fillSection(body, item, id);
        clickable(header, () -> {
            boolean open = body.getVisibility() != View.VISIBLE;
            if (open) { expandedSections.add(key); if (body.getChildCount() == 0) fillSection(body, item, id); }
            else expandedSections.remove(key);
            body.setVisibility(open ? View.VISIBLE : View.GONE);
            header.setText(title + (open ? "  −" : "  +"));
            header.setContentDescription(title + (open ? tr(", свернуть") : tr(", раскрыть")));
        }, WHITE, 18);
        card.addView(header);
        card.addView(body);
        add(parent, card, 0, 8);
    }

    private void fillSection(LinearLayout body, Nutrient item, String section) {
        JSONObject data = knowledge.details.optJSONObject(item.id);
        if (section.equals("products")) { renderProducts(body, item, data); return; }
        if (section.equals("sources")) {
            Set<String> refs = new java.util.LinkedHashSet<>();
            for (java.util.Iterator<String> keys = data.keys(); keys.hasNext();) {
                JSONObject block = data.optJSONObject(keys.next());
                JSONArray ids = block.optJSONArray("sources");
                if (ids != null) for (int i = 0; i < ids.length(); i++) refs.add(ids.optString(i));
            }
            bodyText(body, tr("Ссылки открываются в браузере и требуют интернета. Основные сведения проверены ") + displayDate() + "." +
                    (data.optJSONObject("intake").has("guide") ? tr(" Даты обновления подробных разделов указаны внутри них.") : ""));
            for (String ref : refs) sourceLink(body, ref);
            return;
        }
        JSONObject block = data.optJSONObject(section);
        if (section.equals("purpose") && block.has("roles")) {
            renderPurposeGuide(body, block);
            return;
        }
        if (section.equals("deficiency") && block.has("guide")) {
            renderDeficiencyGuide(body, block);
            return;
        }
        if (section.equals("foods") && block.has("entries")) {
            renderFoodTable(body, item, block);
            return;
        }
        if (section.equals("intake") && block.has("guide")) {
            renderIntakeGuide(body, block);
            return;
        }
        if (section.equals("losses") && block.has("factors")) {
            renderLossFactors(body, item, block);
            return;
        }
        if (section.equals("synergy") && block.has("combinations")) {
            renderSynergyGuide(body, item, block);
            return;
        }
        if (section.equals("facts") && block.has("tips")) {
            renderPracticalFacts(body, item, block);
            return;
        }
        if (section.equals("norms")) {
            bodyText(body, tr("Пищевое потребление за сутки, не дозировка препарата."));
            JSONObject ageNorm = block.optJSONArray("byAge").optJSONObject(ageIndex);
            TextView ageTitle = text(knowledge.ages.optJSONObject(ageIndex).optString("name") + " • " + ageNorm.optString("type"), 16, GREEN, true);
            ageTitle.setTag("norm-age"); add(body, ageTitle, 10, 8);
            JSONArray rows = ageNorm.optJSONArray("rows");
            for (int i = 0; i < rows.length(); i++) {
                JSONArray values = rows.optJSONArray(i);
                fact(body, values.optString(0), values.optString(1));
            }
            add(body, text(block.optString("note"),13,MUTED,false),12,8);
        } else {
            bodyText(body, block.optString("text"));
            if (section.equals("intake")) add(body, text((isChildProfile() ? tr("Для ребёнка форму и дозу проверяют с педиатром; взрослые схемы не переносят по массе таблетки. ") : "") + tr("Время суток, кратность и длительность курса — по инструкции конкретного средства и назначению. Правила одной формы не переносятся автоматически на другую."), 13, MUTED, false), 12, 8);
            if (section.equals("foods")) add(body, text(tr("Это примеры богатых источников, а не рейтинг всех продуктов на 100 г. Содержание зависит от вида, приготовления и обогащения.") + (isChildProfile() ? tr(" Для детей учитывают возраст, аллергию и безопасную форму продукта; этот список не является схемой прикорма.") : ""), 13, MUTED, false), 12, 8);
        }
        JSONArray refs = block.optJSONArray("sources");
        if (refs != null) for (int i = 0; i < refs.length(); i++) sourceLink(body, refs.optString(i));
    }

    private void renderPurposeGuide(LinearLayout body, JSONObject block) {
        Set<String> refs = new java.util.LinkedHashSet<>();
        JSONObject evidence = block.optJSONObject("evidenceNote");
        if (evidence != null) purposePoint(body, evidence, "purpose-evidence", refs);
        JSONArray roles = block.optJSONArray("roles");
        for (int i = 0; i < roles.length(); i++) {
            JSONObject role = roles.optJSONObject(i);
            purposePoint(body, role, "purpose-role-" + role.optString("id"), refs);
        }
        purposePoint(body, block.optJSONObject("interpretation"), "purpose-interpretation", refs);
        LinearLayout links = column(); links.setTag("purpose-sources");
        for (String ref : refs) sourceLink(links, ref);
        add(body, links, 6, 0);
        TextView reviewed = text(tr("Проверка источников: ") + displayDate(block.optString("reviewedAt")) + ".", 12, MUTED, false);
        reviewed.setTag("purpose-reviewed"); add(body, reviewed, 12, 4);
    }

    private void purposePoint(LinearLayout body, JSONObject point, String tag, Set<String> refs) {
        LinearLayout part = column(); part.setTag(tag);
        TextView heading = text(point.optString("title"), 16, INK, true);
        if (Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        add(part, heading, 12, 6);
        bodyText(part, point.optString("text"));
        JSONArray ids = point.optJSONArray("sources");
        for (int i = 0; i < ids.length(); i++) refs.add(ids.optString(i));
        add(body, part, 0, 6);
    }

    private void renderDeficiencyGuide(LinearLayout body, JSONObject block) {
        TextView context=text(block.optString("context"),14,GREEN,true);
        context.setTag("deficiency-context");add(body,context,4,10);
        JSONArray guide=block.optJSONArray("guide");
        for(int i=0;i<guide.length();i++) {
            JSONObject point=guide.optJSONObject(i);
            LinearLayout part=column();part.setTag("deficiency-"+point.optString("id"));
            add(part,text(point.optString("title"),16,INK,true),12,6);
            bodyText(part,point.optString("text"));
            JSONArray refs=point.optJSONArray("sources");
            for(int j=0;j<refs.length();j++)sourceLink(part,refs.optString(j));
            add(body,part,0,6);
        }
        if(isChildProfile()) {
            TextView note=text(tr("Проявления у ребёнка оценивают с учётом возраста и развития. Этот раздел не назначает анализы, препараты или дозы по списку жалоб."),13,MUTED,false);
            note.setTag("deficiency-child-note");add(body,note,12,6);
        }
        add(body,text(tr("Проверка источников: ")+displayDate(block.optString("reviewedAt"))+tr(". Совпадение признаков не подтверждает дефицит."),12,MUTED,false),12,4);
    }

    private String foodAmount(JSONObject amount) {
        java.text.DecimalFormat format=new java.text.DecimalFormat("0.##",
                new java.text.DecimalFormatSymbols(UiText.locale()));
        double low=amount.optDouble("min"),high=amount.optDouble("max");
        return format.format(low)+(Double.compare(low,high)==0?"":"–"+format.format(high));
    }

    private void renderFoodTable(LinearLayout body, Nutrient item, JSONObject block) {
        JSONArray entries=block.optJSONArray("entries");
        if(entries.length()==0) {
            bodyText(body,block.optString("text"));
            TextView note=text(block.optString("tableNote"),14,MUTED,false);
            note.setTag("food-evidence-note");add(body,note,12,8);
        } else {
            bodyText(body,tr("Содержание в порции источника и пересчёт на 100 г при известной массе. Это количество в продукте, а не усвоенное количество или рекомендуемая порция."));
            if(!block.optString("tableNote").isEmpty())bodyText(body,block.optString("tableNote"));
            List<FoodTableOrder.Entry> values = new ArrayList<>();
            int known = 0;
            boolean ranges = false;
            for (int i = 0; i < entries.length(); i++) {
                JSONObject entry = entries.optJSONObject(i), amount = entry.optJSONObject("per100g");
                double mass = entry.optJSONObject("portion").optDouble("massGrams", Double.NaN);
                boolean explicitMass = Double.isFinite(mass) && mass > 0 && amount != null;
                FoodTableOrder.Entry value = new FoodTableOrder.Entry(i,
                        explicitMass ? amount.optDouble("min", Double.NaN) : Double.NaN,
                        explicitMass ? amount.optDouble("max", Double.NaN) : Double.NaN);
                values.add(value);
                if (value.comparable()) known++;
                ranges |= value.range();
            }
            final int comparableCount = known;
            final boolean hasRanges = ranges;
            if (known == 0) foodPer100gCards.remove(item.id);
            TextView orderNote = text("", 13, MUTED, false);
            orderNote.setTag(known == 0 ? "food-order-unavailable" : "food-order-note");
            LinearLayout table = column(); table.setTag("food-rows");
            Runnable populate = () -> {
                boolean per100g = foodPer100gCards.contains(item.id);
                table.removeAllViews();
                orderNote.setText(comparableCount == 0
                        ? tr("Сравнение на 100 г недоступно: для этих порций в источнике не указана масса.")
                        : per100g
                        ? tr("По убыванию на 100 г: ") + comparableCount + tr(" из ") + entries.length() + tr(" продуктов.")
                            + (hasRanges ? tr(" Диапазоны упорядочены по нижней границе; при перекрытии нельзя уверенно сказать, где содержание выше.") : "")
                        : tr("Исходный порядок подборки. Размеры порций могут различаться."));
                boolean unknownHeading = false;
                if (per100g) foodGroupTitle(table, tr("Сравнение на 100 г"), "food-known-title");
                for (FoodTableOrder.Entry value : FoodTableOrder.order(values, per100g)) {
                    if (per100g && !value.comparable() && !unknownHeading) {
                        foodGroupTitle(table, tr("Без пересчёта на 100 г"), "food-unknown-title");
                        unknownHeading = true;
                    }
                    renderFoodRow(table, entries.optJSONObject(value.sourceIndex), block.optString("unit"), per100g, value.comparable());
                }
            };
            if (known > 0) {
                Spinner order = new Spinner(this); order.setTag("food-order");
                order.setContentDescription(tr("Порядок продуктов питания"));order.setMinimumHeight(dp(48));
                ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                        new String[]{tr("Исходный порядок"), tr("По содержанию на 100 г")});
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                order.setAdapter(adapter);order.setSelection(foodPer100gCards.contains(item.id) ? 1 : 0);
                body.addView(order, new LinearLayout.LayoutParams(-1, -2));
                order.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    public void onNothingSelected(AdapterView<?> parent) {}
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        if (!order.isAttachedToWindow()) return;
                        boolean per100g = position == 1;
                        if (per100g == foodPer100gCards.contains(item.id)) return;
                        if (per100g) foodPer100gCards.add(item.id); else foodPer100gCards.remove(item.id);
                        populate.run();
                    }
                });
            }
            add(body, orderNote, 8, 4);body.addView(table);populate.run();
            bodyText(body,tr("Показана выборка продуктов, а не полный рейтинг. Значения зависят от происхождения, приготовления и обогащения. Чашка (cup) — мера исходной таблицы; её объём не принимается за массу. Пересчёт из унций округлён для отображения."));
        }
        if(isChildProfile()) {
            TextView note=text(tr("Для ребёнка учитывают возраст, аллергию и безопасную форму еды. Табличные порции не являются схемой прикорма; цельные орехи и напитки из примеров не назначаются ребёнку этим списком."),13,MUTED,false);
            note.setTag("food-child-note");add(body,note,12,8);
        }
        add(body,text(tr("Источники таблицы проверены ")+displayDate(block.optString("reviewedAt"))+".",12,MUTED,false),12,4);
        if(entries.length()==0) {
            JSONArray refs=block.optJSONArray("sources");
            for(int i=0;i<refs.length();i++)sourceLink(body,refs.optString(i));
        }
    }

    private void foodGroupTitle(LinearLayout parent, String title, String tag) {
        TextView heading = text(title, 15, GREEN, true); heading.setTag(tag);
        if (Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        add(parent, heading, 12, 4);
    }

    private void renderFoodRow(LinearLayout parent, JSONObject entry, String unit, boolean per100g, boolean comparable) {
        String id = entry.optString("id");
        boolean emphasize100g = per100g && comparable;
        LinearLayout row = column();row.setTag("food-row-" + id);
        row.setPadding(dp(12),dp(10),dp(12),dp(8));row.setBackground(shape(BG,14));
        add(row,text(entry.optString("name"),15,INK,true),0,4);
        TextView converted = null;
        if (comparable) {
            converted = text("≈ " + foodAmount(entry.optJSONObject("per100g")) + " " + unit + tr(" на 100 г"),
                    emphasize100g ? 17 : 14, emphasize100g ? GREEN : INK, emphasize100g);
            converted.setTag("food-per100-" + id);
            if (emphasize100g) add(row,converted,2,2);
        }
        TextView amount = text(foodAmount(entry.optJSONObject("amount")) + " " + unit + (emphasize100g ? tr(" в исходной порции") : ""),
                emphasize100g ? 13 : 17, emphasize100g ? MUTED : GREEN, !emphasize100g);
        amount.setTag("food-amount-" + id);add(row,amount,2,2);
        add(row,text(tr("Порция: ") + entry.optJSONObject("portion").optString("label"),13,MUTED,false),0,4);
        if (converted != null) {
            if (!emphasize100g) add(row,converted,2,2);
        } else {
            TextView missing = text(tr("На 100 г: масса этой порции в источнике не указана."),12,MUTED,false);
            missing.setTag("food-mass-unknown-" + id);add(row,missing,2,2);
        }
        if (!entry.optString("note").isEmpty()) bodyText(row,entry.optString("note"));
        JSONArray refs = entry.optJSONArray("sources");
        for (int i = 0; i < refs.length(); i++) sourceLink(row,refs.optString(i));
        add(parent,row,8,0);
    }

    private void renderIntakeGuide(LinearLayout body, JSONObject block) {
        bodyText(body, block.optString("text"));
        JSONObject age = knowledge.ages.optJSONObject(ageIndex);
        JSONArray groups = block.optJSONArray("guide");
        for (int i = 0; i < groups.length(); i++) {
            JSONObject group = groups.optJSONObject(i);
            LinearLayout section = column();
            section.setTag("intake-group-" + group.optString("id"));
            TextView title = text(group.optString("title"), 16, GREEN, true);
            if (Build.VERSION.SDK_INT >= 28) title.setAccessibilityHeading(true);
            add(section, title, 18, 4);
            if (group.optString("id").equals("age")) {
                TextView label = text(age.optString("name"), 13, MUTED, true);
                label.setTag("intake-age");
                add(section, label, 0, 4);
            }
            JSONArray rules = group.optJSONArray("rules");
            int visibleRules = 0;
            for (int j = 0; j < rules.length(); j++) {
                JSONObject rule = rules.optJSONObject(j);
                JSONArray ageIds = rule.optJSONArray("ageIds");
                if (ageIds != null && !KnowledgeBase.contains(ageIds, age.optString("id"))) continue;
                LinearLayout entry = column();
                entry.setTag("intake-rule-" + rule.optString("id"));
                bodyText(entry, rule.optString("text"));
                JSONArray refs = rule.optJSONArray("sources");
                for (int k = 0; k < refs.length(); k++) sourceLink(entry, refs.optString(k));
                section.addView(entry);
                visibleRules++;
            }
            if (visibleRules > 0) body.addView(section);
        }
        add(body, text(tr("Источники раздела проверены ") + displayDate(block.optString("reviewedAt")) +
                tr(". Это выдержки о приёме; полные ограничения — в инструкции вашей упаковки."), 12, MUTED, false), 12, 4);
    }

    private void renderLossFactors(LinearLayout body, Nutrient item, JSONObject block) {
        bodyText(body, block.optString("text"));
        JSONObject evidence = block.optJSONObject("evidenceNote");
        if (evidence != null) {
            LinearLayout context = column();
            context.setTag("loss-evidence-note");
            add(context, text(tr("Что известно и где есть ограничения"), 14, INK, true), 8, 0);
            bodyText(context, evidence.optString("text"));
            JSONArray refs = evidence.optJSONArray("sources");
            for (int i = 0; i < refs.length(); i++) sourceLink(context, refs.optString(i));
            add(body, context, 0, 8);
        }
        if (isChildProfile()) {
            TextView note = text(tr("Детский / подростковый профиль: сведения о факторах не назначают напитки или добавки. Возрастные ограничения и изменение питания ребёнка обсуждают с педиатром."), 13, MUTED, false);
            note.setTag("loss-child-note");
            add(body, note, 8, 8);
        }
        JSONArray factors = block.optJSONArray("factors");
        for (int i = 0; i < factors.length(); i++) {
            JSONObject factor = factors.optJSONObject(i);
            String id = factor.optString("id");
            String key = item.id + ":loss-factor:" + id;
            String title = factor.optString("title");
            LinearLayout card = column();
            card.setBackground(shape(BG, 14));
            LinearLayout toggle = column();
            toggle.setPadding(dp(12), dp(12), dp(12), dp(12));
            toggle.setTag("loss-factor-" + id);
            toggle.setMinimumHeight(dp(64));
            TextView name = text(title, 15, INK, true);
            if (Build.VERSION.SDK_INT >= 28) name.setAccessibilityHeading(true);
            toggle.addView(name);
            add(toggle, text(factor.optString("mechanism"), 12, GREEN, false), 4, 0);
            LinearLayout detail = column();
            detail.setTag("loss-body-" + id);
            detail.setPadding(dp(12), 0, dp(12), dp(12));
            boolean initiallyOpen = expandedSections.contains(key);
            detail.setVisibility(initiallyOpen ? View.VISIBLE : View.GONE);
            name.setText(title + (initiallyOpen ? "  −" : "  +"));
            toggle.setContentDescription(title + ". " + factor.optString("mechanism") + (initiallyOpen ? tr(", свернуть") : tr(", раскрыть")));
            if (initiallyOpen) fillLossFactor(detail, factor);
            clickable(toggle, () -> {
                boolean open = detail.getVisibility() != View.VISIBLE;
                if (open) {
                    expandedSections.add(key);
                    if (detail.getChildCount() == 0) fillLossFactor(detail, factor);
                } else expandedSections.remove(key);
                detail.setVisibility(open ? View.VISIBLE : View.GONE);
                name.setText(title + (open ? "  −" : "  +"));
                toggle.setContentDescription(title + ". " + factor.optString("mechanism") + (open ? tr(", свернуть") : tr(", раскрыть")));
            }, BG, 14);
            card.addView(toggle);
            card.addView(detail);
            add(body, card, 8, 0);
        }
        add(body, text(tr("Источники раздела проверены ") + displayDate(block.optString("reviewedAt")) +
                tr(". Это справочные факторы, а не расчёт дефицита или дополнительной дозы."), 12, MUTED, false), 14, 4);
    }

    private void fillLossFactor(LinearLayout detail, JSONObject factor) {
        add(detail, text(tr("Что происходит"), 13, INK, true), 6, 0);
        bodyText(detail, factor.optString("effect"));
        add(detail, text(tr("Когда и насколько важно"), 13, INK, true), 8, 0);
        bodyText(detail, factor.optString("importance"));
        add(detail, text(tr("Что можно сделать"), 13, GREEN, true), 8, 0);
        bodyText(detail, factor.optString("action"));
        JSONArray refs = factor.optJSONArray("sources");
        for (int i = 0; i < refs.length(); i++) sourceLink(detail, refs.optString(i));
    }

    private void renderSynergyGuide(LinearLayout body, Nutrient item, JSONObject block) {
        bodyText(body, block.optString("text"));
        if (isChildProfile()) {
            TextView note = text(tr("Детский / подростковый профиль: исследования взрослых не задают детскую схему. Сочетания добавок и возрастные ограничения проверяют с педиатром."), 13, MUTED, false);
            note.setTag("synergy-child-note");
            add(body, note, 8, 8);
        }
        JSONArray combinations = block.optJSONArray("combinations");
        for (int i = 0; i < combinations.length(); i++) {
            JSONObject combination = combinations.optJSONObject(i);
            String id = combination.optString("id");
            String key = item.id + ":synergy-combination:" + id;
            String title = combination.optString("title");
            String context = combination.optString("context");
            LinearLayout card = column();
            card.setBackground(shape(BG, 14));
            LinearLayout toggle = column();
            toggle.setPadding(dp(12), dp(12), dp(12), dp(12));
            toggle.setTag("synergy-combination-" + id);
            toggle.setMinimumHeight(dp(64));
            TextView name = text(title, 15, INK, true);
            if (Build.VERSION.SDK_INT >= 28) name.setAccessibilityHeading(true);
            toggle.addView(name);
            add(toggle, text(context, 12, GREEN, false), 4, 0);
            LinearLayout detail = column();
            detail.setTag("synergy-body-" + id);
            detail.setPadding(dp(12), 0, dp(12), dp(12));
            boolean initiallyOpen = expandedSections.contains(key);
            detail.setVisibility(initiallyOpen ? View.VISIBLE : View.GONE);
            name.setText(title + (initiallyOpen ? "  −" : "  +"));
            toggle.setContentDescription(title + ". " + context + (initiallyOpen ? tr(", свернуть") : tr(", раскрыть")));
            if (initiallyOpen) fillSynergyCombination(detail, combination);
            clickable(toggle, () -> {
                boolean open = detail.getVisibility() != View.VISIBLE;
                if (open) {
                    expandedSections.add(key);
                    if (detail.getChildCount() == 0) fillSynergyCombination(detail, combination);
                } else expandedSections.remove(key);
                detail.setVisibility(open ? View.VISIBLE : View.GONE);
                name.setText(title + (open ? "  −" : "  +"));
                toggle.setContentDescription(title + ". " + context + (open ? tr(", свернуть") : tr(", раскрыть")));
            }, BG, 14);
            card.addView(toggle);
            card.addView(detail);
            add(body, card, 8, 0);
        }
        add(body, text(tr("Источники раздела проверены ") + displayDate(block.optString("reviewedAt")) +
                tr(". Точные правила формы и интервалы с лекарствами — в разделе «Как правильно принимать» и инструкции препарата."), 12, MUTED, false), 14, 4);
    }

    private void fillSynergyCombination(LinearLayout detail, JSONObject combination) {
        JSONArray points = combination.optJSONArray("points");
        for (int i = 0; i < points.length(); i++) {
            JSONObject point = points.optJSONObject(i);
            LinearLayout explanation = column();
            explanation.setTag("synergy-point-" + combination.optString("id") + "-" + point.optString("id"));
            add(explanation, text(point.optString("title"), 13, GREEN, true), 8, 0);
            bodyText(explanation, point.optString("text"));
            JSONArray refs = point.optJSONArray("sources");
            for (int j = 0; j < refs.length(); j++) sourceLink(explanation, refs.optString(j));
            detail.addView(explanation);
        }
    }

    private void renderPracticalFacts(LinearLayout body, Nutrient item, JSONObject block) {
        bodyText(body, block.optString("text"));
        JSONArray tips = block.optJSONArray("tips");
        for (int i = 0; i < tips.length(); i++) {
            JSONObject tip = tips.optJSONObject(i);
            String id = tip.optString("id");
            String key = item.id + ":fact-tip:" + id;
            String title = tip.optString("title");
            LinearLayout card = column();
            card.setBackground(shape(BG, 14));
            TextView toggle = text(title, 15, INK, true);
            toggle.setPadding(dp(12), dp(12), dp(12), dp(12));
            toggle.setMinHeight(dp(56));
            toggle.setGravity(Gravity.CENTER_VERTICAL);
            toggle.setTag("fact-tip-" + id);
            if (Build.VERSION.SDK_INT >= 28) toggle.setAccessibilityHeading(true);
            LinearLayout detail = column();
            detail.setTag("fact-body-" + id);
            detail.setPadding(dp(12), 0, dp(12), dp(12));
            boolean initiallyOpen = expandedSections.contains(key);
            detail.setVisibility(initiallyOpen ? View.VISIBLE : View.GONE);
            toggle.setText(title + (initiallyOpen ? "  −" : "  +"));
            toggle.setContentDescription(title + (initiallyOpen ? tr(", свернуть") : tr(", раскрыть")));
            if (initiallyOpen) fillPracticalFact(detail, tip);
            clickable(toggle, () -> {
                boolean open = detail.getVisibility() != View.VISIBLE;
                if (open) {
                    expandedSections.add(key);
                    if (detail.getChildCount() == 0) fillPracticalFact(detail, tip);
                } else expandedSections.remove(key);
                detail.setVisibility(open ? View.VISIBLE : View.GONE);
                toggle.setText(title + (open ? "  −" : "  +"));
                toggle.setContentDescription(title + (open ? tr(", свернуть") : tr(", раскрыть")));
            }, BG, 14);
            card.addView(toggle);
            card.addView(detail);
            add(body, card, 8, 0);
        }
        add(body, text(tr("Источники раздела проверены ") + displayDate(block.optString("reviewedAt")) + ".", 12, MUTED, false), 14, 4);
    }

    private void fillPracticalFact(LinearLayout detail, JSONObject tip) {
        bodyText(detail, tip.optString("text"));
        add(detail, text(tr("На практике"), 13, GREEN, true), 10, 0);
        bodyText(detail, tip.optString("practice"));
        Set<String> refs = new java.util.LinkedHashSet<>();
        JSONArray baseRefs = tip.optJSONArray("sources");
        for (int i = 0; i < baseRefs.length(); i++) refs.add(baseRefs.optString(i));
        JSONArray notes = tip.optJSONArray("ageNotes");
        String ageId = knowledge.ages.optJSONObject(ageIndex).optString("id");
        if (notes != null) for (int i = 0; i < notes.length(); i++) {
            JSONObject note = notes.optJSONObject(i);
            if (!KnowledgeBase.contains(note.optJSONArray("ageIds"), ageId)) continue;
            TextView ageNote = text(note.optString("text"), 14, INK, false);
            ageNote.setTag("fact-age-" + tip.optString("id"));
            ageNote.setTextIsSelectable(true);
            add(detail, ageNote, 12, 8);
            JSONArray noteRefs = note.optJSONArray("sources");
            for (int j = 0; j < noteRefs.length(); j++) refs.add(noteRefs.optString(j));
        }
        for (String ref : refs) sourceLink(detail, ref);
    }

    private void renderForms(LinearLayout parent, Nutrient item, JSONObject block) {
        String key = item.id + ":forms";
        String title = tr("Формы и состав: что сравнивать");
        TextView toggle = text("", 15, INK, true);
        toggle.setPadding(dp(12), dp(12), dp(12), dp(12));
        toggle.setMinHeight(dp(56)); toggle.setGravity(Gravity.CENTER_VERTICAL);
        toggle.setTag("forms-toggle");
        if (Build.VERSION.SDK_INT >= 28) toggle.setAccessibilityHeading(true);
        LinearLayout detail = column(); detail.setTag("forms-body");
        boolean initiallyOpen = expandedSections.contains(key);
        detail.setVisibility(initiallyOpen ? View.VISIBLE : View.GONE);
        toggle.setText(title + (initiallyOpen ? "  −" : "  +"));
        toggle.setContentDescription(title + (initiallyOpen ? tr(", свернуть") : tr(", раскрыть")));
        if (initiallyOpen) fillForms(detail, block);
        clickable(toggle, () -> {
            boolean open = detail.getVisibility() != View.VISIBLE;
            if (open) {
                expandedSections.add(key);
                if (detail.getChildCount() == 0) fillForms(detail, block);
            } else expandedSections.remove(key);
            detail.setVisibility(open ? View.VISIBLE : View.GONE);
            toggle.setText(title + (open ? "  −" : "  +"));
            toggle.setContentDescription(title + (open ? tr(", свернуть") : tr(", раскрыть")));
        }, BG, 14);
        add(parent, toggle, 6, 4);
        add(parent, detail, 0, 8);
    }

    private void fillForms(LinearLayout body, JSONObject block) {
        Set<String> refs = new java.util.LinkedHashSet<>();
        JSONArray guide = block.optJSONArray("guide");
        for (int i = 0; i < guide.length(); i++) {
            JSONObject point = guide.optJSONObject(i);
            formPoint(body, point.optString("title"), point, "forms-option-" + point.optString("id"), refs);
        }
        formPoint(body, tr("Что известно о различиях"), block.optJSONObject("comparison"), "forms-comparison", refs);
        formPoint(body, tr("Что проверить на упаковке"), block.optJSONObject("labelCheck"), "forms-label-check", refs);
        LinearLayout links = column(); links.setTag("forms-sources");
        for (String ref : refs) sourceLink(links, ref);
        add(body, links, 6, 0);
        TextView reviewed = text(tr("Проверка источников: ") + displayDate(block.optString("reviewedAt")) + ".", 12, MUTED, false);
        reviewed.setTag("forms-reviewed"); add(body, reviewed, 12, 4);
    }

    private void formPoint(LinearLayout body, String title, JSONObject point, String tag, Set<String> refs) {
        LinearLayout part = column(); part.setTag(tag);
        TextView heading = text(title, 15, INK, true);
        if (Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        add(part, heading, 12, 6);
        bodyText(part, point.optString("text"));
        JSONArray ids = point.optJSONArray("sources");
        for (int i = 0; i < ids.length(); i++) refs.add(ids.optString(i));
        add(body, part, 0, 6);
    }

    private void renderProducts(LinearLayout body, Nutrient item, JSONObject data) {
        JSONObject forms = data.optJSONObject("forms");
        if (forms.has("guide")) renderForms(body, item, forms);
        else bodyText(body, forms.optString("text"));
        add(body, text(tr("Примеры средств по инструкциям, каталогам брендов и аптечным страницам. Это не подбор лечения и не сравнение эффективности. БАД и лекарства имеют разный статус; одинаковый бренд в разных странах может иметь разный состав."), 13, MUTED, false), 12, 12);
        if (isChildProfile()) add(body, text(tr("Выбран детский / подростковый возраст. Каталог ниже не отфильтрован по допустимому возрасту и не назначает эти средства ребёнку. Возрастные ограничения проверяют в инструкции конкретной упаковки."), 14, INK, true), 0, 12);
        List<String> names = new ArrayList<>();
        int selected = 0;
        for (int i = 0; i < knowledge.regions.length(); i++) {
            JSONObject region = knowledge.regions.optJSONObject(i);
            names.add(region.optString("name"));
            if (region.optString("id").equals(productRegion)) selected = i;
        }
        Spinner regionPicker = new Spinner(this);
        regionPicker.setTag("product-region");
        regionPicker.setContentDescription(tr("Страна каталога препаратов"));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        regionPicker.setAdapter(adapter);
        regionPicker.setMinimumHeight(dp(48));
        body.addView(regionPicker, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout offers = column();
        offers.setTag("product-offers");
        body.addView(offers);
        regionPicker.setSelection(selected);
        Runnable showOffers=() -> {
                offers.removeAllViews();
                List<JSONObject> products = knowledge.productsFor(item.id, productRegion);
                TextView total=text(tr("В подборке: ")+products.size(),13,MUTED,false);
                total.setTag("product-count");add(offers,total,10,0);
                if (products.isEmpty()) bodyText(offers, tr("В проверенной подборке нет карточки для этого вещества и страны. Это не означает, что средства нет в продаже."));
                for (JSONObject product : products) {
                    TextView productTitle = heading(product.optString("name"));
                    productTitle.setTag("product-" + product.optString("id"));
                    add(offers, productTitle, 18, 6);
                    add(offers, text(product.optString("kind") + " • " + product.optString("market"), 12, GREEN, true), 0, 8);
                    if(!product.optString("company").isEmpty())bodyText(offers,product.optString("company"));
                    if(!product.optString("composition").isEmpty()) {
                        TextView composition=text(product.optString("composition"),14,INK,false);
                        composition.setTag("product-composition-"+product.optString("id"));add(offers,composition,4,6);
                    }
                    bodyText(offers, product.optString("note"));
                    if(!product.optString("ageNote").isEmpty()) {
                        TextView age=text(product.optString("ageNote"),13,MUTED,false);
                        age.setTag("product-age-"+product.optString("id"));add(offers,age,4,6);
                    }
                    TextView status=text(product.optString("status") + tr("\nПроверка страницы: ") + product.optString("checkedAt") + tr(". Остатки и доставка могут измениться."), 12, MUTED, false);
                    status.setTag("product-status-"+product.optString("id"));add(offers,status,10,4);
                    sourceLink(offers, product.optString("source"));
                    if (product.has("compositionSource")&&!product.optString("compositionSource").equals(product.optString("source"))) sourceLink(offers, product.optString("compositionSource"));
                }
                add(offers, text(tr("Проверяйте точный состав, дозировку, статус средства и продавца. Подборка не охватывает все бренды и аптеки указанных стран."), 12, MUTED, false), 16, 0);
        };
        showOffers.run();
        regionPicker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(AdapterView<?> parent) {}
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                if(!regionPicker.isAttachedToWindow())return;
                String region=knowledge.regions.optJSONObject(position).optString("id");
                if(region.equals(productRegion))return;
                productRegion=region;showOffers.run();
            }
        });
    }

    private void bodyText(LinearLayout parent, String value) {
        TextView view = text(value, 15, INK, false);
        view.setLineSpacing(dp(3), 1);
        view.setTextIsSelectable(true);
        add(parent, view, 6, 4);
    }

    private boolean isChildProfile() { return knowledge.ages.optJSONObject(ageIndex).optBoolean("child"); }

    private void agePicker(LinearLayout parent) {
        add(parent, text(tr("Возраст для норм, приёма и симптомов"), 12, MUTED, false), 8, 2);
        List<String> labels = new ArrayList<>();
        for (int i=0;i<knowledge.ages.length();i++) labels.add(knowledge.ages.optJSONObject(i).optString("name"));
        Spinner picker = new Spinner(this); picker.setTag("age-picker"); picker.setContentDescription(tr("Возрастная группа"));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        picker.setAdapter(adapter); picker.setMinimumHeight(dp(48)); picker.setSelection(ageIndex);
        add(parent,picker,0,8);
        picker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(AdapterView<?> p) {}
            public void onItemSelected(AdapterView<?> p,View v,int index,long id) {
                if(index==ageIndex) return;
                resetReadingPosition("symptoms");resetReadingPosition("analysis");
                if(detailOrigin.equals("analysis"))detailOrigin="symptoms";
                ageIndex=index; normalizeFoodProfile(); selectedSymptoms.clear(); symptomAnswers.clear(); selectedSymptomsOnly=false; render();
            }
        });
    }

    private void sourceLink(LinearLayout parent, String sourceId) {
        JSONObject ref = knowledge.sources.optJSONObject(sourceId);
        if (ref == null) return;
        TextView link = text(ref.optString("title") + " ↗", 12, GREEN, true);
        link.setPadding(0, dp(12), 0, dp(12));
        link.setMinHeight(dp(48));
        clickable(link, () -> openSource(ref.optString("url")), WHITE, 8);
        parent.addView(link);
    }

    private void renderSymptoms() {
        toolbar(false, tr("Симптомы"));
        LinearLayout header = column();
        header.setPadding(dp(24), dp(8), dp(24), dp(8));
        add(header, heading(tr("Что вас беспокоит?")), 0, 8);
        add(header, text(tr("Отметьте признаки и посмотрите их возможные связи с дефицитами. Это справочник, не диагноз."), 14, MUTED, false), 0, 10);
        agePicker(header);
        EditText input = new EditText(this);
        symptomSearchInput=input;
        input.setTag("symptom-search");
        input.setHint(tr("Симптом или привычное название")); input.setTextSize(15); input.setSingleLine(true);
        input.setTextColor(INK); input.setHintTextColor(MUTED);
        input.setPadding(dp(16), dp(14), dp(16), dp(14));
        input.setBackground(shape(WHITE, 16)); input.setText(symptomQuery);
        header.addView(input);
        input.setVisibility(selectedSymptomsOnly?View.GONE:View.VISIBLE);
        LinearLayout filters=row();
        symptomAllTab=text(tr("Все симптомы"),14,INK,true);symptomAllTab.setTag("symptom-filter-all");
        symptomSelectedTab=text("",14,INK,true);symptomSelectedTab.setTag("symptom-filter-selected");
        for(TextView tab:new TextView[]{symptomAllTab,symptomSelectedTab}) {
            tab.setGravity(Gravity.CENTER);tab.setMinHeight(dp(48));tab.setPadding(dp(8),dp(8),dp(8),dp(8));
        }
        clickable(symptomAllTab,()->setSymptomView(false),WHITE,16);
        clickable(symptomSelectedTab,()->setSymptomView(true),WHITE,16);
        filters.addView(symptomAllTab,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams selectedLayout=new LinearLayout.LayoutParams(0,-2,1);selectedLayout.leftMargin=dp(8);
        filters.addView(symptomSelectedTab,selectedLayout);add(header,filters,8,0);
        symptomCount = text("", 12, MUTED, false);
        symptomCount.setTag("symptom-count");
        add(header, symptomCount, 10, 4);
        ScrollView scroll = new ScrollView(this);
        LinearLayout listContent = column(); listContent.addView(header);
        symptomRows = column(); symptomRows.setPadding(dp(24), 0, dp(24), dp(12));
        listContent.addView(symptomRows); scroll.addView(listContent);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        trackReadingScroll(scroll);
        LinearLayout footer = column();
        footer.setPadding(dp(24), dp(8), dp(24), dp(12));
        analyzeButton = action(tr("Проанализировать"), () -> {
            if (selectedSymptoms.isEmpty()) return;
            resetReadingPosition("analysis");
            hideKeyboard(); screen = "analysis"; render();
        });
        analyzeButton.setTag("analyze");
        footer.addView(analyzeButton);
        TextView reset = text(tr("Снять все отметки"), 13, MUTED, true);
        reset.setGravity(Gravity.CENTER); reset.setMinHeight(dp(48)); reset.setTag("clear-symptoms");
        clickable(reset, () -> { selectedSymptoms.clear(); symptomAnswers.clear(); updateSymptoms(); }, BG, 12);
        footer.addView(reset);
        root.addView(footer);
        updateSymptoms();
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                resetReadingPosition("symptoms");symptomQuery = s.toString(); updateSymptoms();
            }
            public void afterTextChanged(Editable s) {}
        });
    }

    private void updateSymptoms() {
        symptomRows.removeAllViews();
        List<SymptomAnalyzer.Symptom> filtered = SymptomAnalyzer.visibleSymptoms(
                SymptomAnalyzer.forAge(knowledge.symptoms,isChildProfile()),symptomQuery,selectedSymptoms,selectedSymptomsOnly);
        String lastGroup = "";
        for (SymptomAnalyzer.Symptom symptom : filtered) {
            if (!symptom.group.equals(lastGroup)) { add(symptomRows, heading(symptom.group), 18, 8); lastGroup = symptom.group; }
            LinearLayout card = column(); card.setBackground(shape(WHITE,14));
            CheckBox check = new CheckBox(this);
            check.setText(symptom.name);
            check.setTag("symptom-" + symptom.id);
            check.setTextSize(15);
            check.setTextColor(symptom.urgency.isEmpty() ? INK : ERROR);
            check.setButtonTintList(ColorStateList.valueOf(GREEN));
            check.setPadding(dp(8), dp(12), dp(10), dp(12));
            check.setMinHeight(dp(56));
            check.setBackground(shape(WHITE, 14));
            check.setChecked(selectedSymptoms.contains(symptom.id));
            card.addView(check);
            if (!symptom.hint.isEmpty()) {
                TextView hint=text(symptom.hint,12,MUTED,false);
                hint.setPadding(dp(16),0,dp(16),dp(10)); card.addView(hint);
            }
            LinearLayout clarifications=column();
            clarifications.setPadding(dp(16),0,dp(16),dp(12));
            clarifications.setTag("clarifications-"+symptom.id);
            card.addView(clarifications);
            renderClarifications(clarifications,symptom);
            clarifications.setVisibility(check.isChecked()&&!symptom.questions.isEmpty()?View.VISIBLE:View.GONE);
            check.setOnCheckedChangeListener((button, chosen) -> {
                if (chosen) selectedSymptoms.add(symptom.id);
                else { selectedSymptoms.remove(symptom.id); SymptomAnalyzer.clearAnswers(symptomAnswers,symptom.id); }
                if(selectedSymptomsOnly&&!chosen) {updateSymptoms();return;}
                renderClarifications(clarifications,symptom);
                clarifications.setVisibility(chosen&&!symptom.questions.isEmpty()?View.VISIBLE:View.GONE);
                updateSymptomCount(filtered.size());
            });
            add(symptomRows, card, 0, 6);
        }
        if (filtered.isEmpty()) {
            if(selectedSymptomsOnly) {
                TextView empty=text(tr("Пока ничего не выбрано. Откройте «Все симптомы», чтобы добавить нужные пункты."),15,MUTED,false);
                empty.setTag("symptom-review-empty");add(symptomRows,empty,12,8);
            } else bodyText(symptomRows, tr("В этой базе такой симптом не найден. Это не означает, что он не важен или что дефицита нет."));
        }
        add(symptomRows, text(knowledge.scope, 12, MUTED, false), 16, 8);
        updateSymptomCount(filtered.size());
    }

    private void renderClarifications(LinearLayout panel, SymptomAnalyzer.Symptom symptom) {
        panel.removeAllViews();
        if (symptom.questions.isEmpty()) return;
        add(panel,text(tr("Уточнения по желанию · это одна жалоба"),12,MUTED,false),4,8);
        for (SymptomAnalyzer.Question question:symptom.questions) {
            add(panel,text(question.prompt,13,INK,true),8,4);
            if (question.multiple) {
                for (SymptomAnalyzer.Option option:question.options) {
                    CheckBox choice=new CheckBox(this);
                    choice.setText(option.label); choice.setTextSize(14); choice.setTextColor(INK);
                    choice.setButtonTintList(ColorStateList.valueOf(GREEN)); choice.setMinHeight(dp(48));
                    choice.setTag("answer-"+SymptomAnalyzer.answerKey(symptom,question,option));
                    choice.setChecked(symptomAnswers.contains(SymptomAnalyzer.answerKey(symptom,question,option)));
                    choice.setOnCheckedChangeListener((button,chosen)->SymptomAnalyzer.setAnswer(symptomAnswers,symptom,question,option,chosen));
                    panel.addView(choice);
                }
            } else {
                List<String> labels=new ArrayList<>(); labels.add(tr("Не уточнено"));
                int selected=0;
                for (int i=0;i<question.options.size();i++) {
                    SymptomAnalyzer.Option option=question.options.get(i); labels.add(option.label);
                    if(symptomAnswers.contains(SymptomAnalyzer.answerKey(symptom,question,option))) selected=i+1;
                }
                Spinner picker=new Spinner(this); picker.setTag("answer-"+symptom.id+":"+question.id);
                picker.setContentDescription(question.prompt); picker.setMinimumHeight(dp(48));
                ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                picker.setAdapter(adapter); picker.setSelection(selected); panel.addView(picker);
                picker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    public void onNothingSelected(AdapterView<?> parent) {}
                    public void onItemSelected(AdapterView<?> parent,View view,int index,long id) {
                        if (!picker.isAttachedToWindow()||!selectedSymptoms.contains(symptom.id)) return;
                        SymptomAnalyzer.setAnswer(symptomAnswers,symptom,question,index==0?null:question.options.get(index-1),true);
                    }
                });
            }
        }
    }

    private void updateSymptomCount(int shown) {
        symptomCount.setText((selectedSymptomsOnly?"":tr("Показано: ") + shown + "  •  ")+tr("Выбрано: ") + selectedSymptoms.size());
        symptomSelectedTab.setText(tr("Выбрано · ")+selectedSymptoms.size());
        TextView[] tabs={symptomAllTab,symptomSelectedTab};
        for(int i=0;i<tabs.length;i++) {
            boolean selected=i==(selectedSymptomsOnly?1:0);
            tabs[i].setSelected(selected);tabs[i].setTextColor(selected?ON_GREEN:MUTED);
            tabs[i].setBackground(ripple(selected?GREEN:WHITE,16));
            tabs[i].setContentDescription(tabs[i].getText()+(selected?tr(", выбрано"):""));
        }
        analyzeButton.setEnabled(!selectedSymptoms.isEmpty());
        analyzeButton.setAlpha(selectedSymptoms.isEmpty() ? .45f : 1f);
        analyzeButton.setText(tr("Проанализировать") + (selectedSymptoms.isEmpty() ? "" : " · " + selectedSymptoms.size()));
    }

    private void setSymptomView(boolean selectedOnly) {
        if(selectedSymptomsOnly==selectedOnly)return;
        hideKeyboard();root.requestFocus();resetReadingPosition("symptoms");
        selectedSymptomsOnly=selectedOnly;
        symptomSearchInput.setVisibility(selectedOnly?View.GONE:View.VISIBLE);
        updateSymptoms();
    }

    private void renderAnalysis() {
        LinearLayout bar=toolbar(true, tr("Результат анализа"));
        LinearLayout content = scrollContent();
        SymptomAnalyzer.Result result = SymptomAnalyzer.analyze(SymptomAnalyzer.forAge(knowledge.symptoms,isChildProfile()), selectedSymptoms);
        if (!result.urgent.isEmpty()) {
            TextView warning = heading(tr("Нужна срочная медицинская помощь"));
            warning.setTag("urgent-result"); warning.setTextColor(ERROR); content.addView(warning);
            bodyText(content, tr("Вы отметили признак, при котором нельзя ждать подбора витаминов. Если он есть сейчас или возник недавно, обратитесь в местную экстренную службу.") + (isChildProfile() ? "" : tr(" Не садитесь за руль самостоятельно.")));
            Set<String> urgentRefs = new java.util.LinkedHashSet<>();
            for (SymptomAnalyzer.Symptom symptom : result.urgent) {
                add(content, heading(symptom.name), 18, 8); bodyText(content, symptom.urgency);
                urgentRefs.addAll(symptom.contextSources);
            }
            for(String ref:urgentRefs) sourceLink(content,ref);
            return;
        }
        List<AnalysisOutline.Entry> outline=AnalysisOutline.forResult(repository.items,result);
        if(!outline.isEmpty()) {
            Icon contents=new Icon("contents",GREEN);contents.setTag("analysis-outline");
            contents.setContentDescription(tr("Перейти к разделу результата"));
            clickable(contents,()->showAnalysisOutline(contents,outline),BG,16);
            bar.addView(contents,new LinearLayout.LayoutParams(dp(48),dp(48)));
        }
        TextView title = heading(tr("Возможные справочные связи"));
        title.setTag("analysis-title"); content.addView(title);
        bodyText(content, tr("Совпадение симптомов не подтверждает дефицит. Список упорядочен по алфавиту, а не по вероятности. Он не назначает препараты или дозировки."));
        bodyText(content,tr("Подпись у связи поясняет условия, в которых она описана; это не оценка вероятности для вас."));
        bodyText(content,tr("Возраст: ") + knowledge.ages.optJSONObject(ageIndex).optString("name") + (isChildProfile() ? tr(". Детские признаки обсуждают с педиатром; взрослые препараты не назначают по этому списку.") : "."));
        if (!result.selected.isEmpty()) {
            LinearLayout selection=column(); selection.setTag("analysis-selection");
            TextView selectionTitle=heading(tr("Вы отметили · ")+result.selected.size());
            selectionTitle.setTag("analysis-selection-title");add(selection,selectionTitle,12,4);
            for(SymptomAnalyzer.Symptom symptom:result.selected) {
                add(selection,text(symptom.name,14,INK,true),8,2);
                for(String line:SymptomAnalyzer.answerSummary(symptom,symptomAnswers)) bodyText(selection,line);
            }
            if(!symptomAnswers.isEmpty()) bodyText(selection,tr("Уточнения описывают жалобу. Они не добавляют совпадений и не определяют вероятность дефицита."));
            content.addView(selection);
        }
        if (result.nutrients.isEmpty()) {
            TextView empty = text(tr("В текущей базе нет подтверждённых связей для выбранных признаков. Это не исключает заболевание или дефицит."), 16, INK, false);
            empty.setTag("analysis-empty"); add(content, empty, 20, 12);
        }
        for (AnalysisOutline.Entry entry:outline) {
            if(entry.nutrientId.isEmpty())continue;
            Nutrient item=find(entry.nutrientId);
            List<SymptomAnalyzer.Match> matches = result.nutrients.get(item.id);
            LinearLayout card = column(); card.setPadding(dp(18), dp(18), dp(18), dp(18)); card.setBackground(shape(WHITE, 20));
            card.setTag("association-" + item.id);
            TextView nutrientTitle=heading(item.name);nutrientTitle.setTag(entry.target);card.addView(nutrientTitle);
            for (SymptomAnalyzer.Match match : matches) {
                add(card, text(match.symptom.name, 14, GREEN, true), 14, 4);
                if(!match.link.context.isEmpty()) {
                    TextView context=text(match.link.context,12,MUTED,true);
                    context.setTag("association-context-"+match.symptom.id+"-"+item.id);add(card,context,0,6);
                }
                bodyText(card, match.link.explanation);
                sourceLink(card, match.link.source);
            }
            TextView open = action(tr("Открыть карточку"), () -> { selectedId = item.id; detailOrigin = "analysis"; screen = "detail"; render(); });
            open.setTag("association-open-" + item.id); add(card, open, 12, 0);
            add(content, card, 14, 0);
        }
        TextView otherCauses=heading(tr("Что ещё учитывать"));otherCauses.setTag("analysis-other-causes");
        add(content,otherCauses,24,10);
        for (SymptomAnalyzer.Symptom symptom : result.selected) {
            LinearLayout context=column();context.setTag("symptom-context-"+symptom.id);
            add(context, text(symptom.name, 14, INK, true), 12, 4);
            bodyText(context, symptom.alternatives);
            for(String ref:symptom.contextSources) sourceLink(context,ref);
            add(content,context,0,8);
        }
        bodyText(content, tr("Если симптомы сохраняются или нарастают, обсудите их с врачом. Полезно записать длительность, лекарства и добавки, изменения питания и результаты уже выполненных анализов. Список не определяет, какие анализы нужны каждому."));
        add(content, action(tr("Изменить выбранные симптомы"), () -> { screen = "symptoms"; render(); }), 18, 8);
    }

    private void showAnalysisOutline(View anchor,List<AnalysisOutline.Entry> outline) {
        if(analysisMenu!=null)analysisMenu.dismiss();
        PopupMenu popup=new PopupMenu(this,anchor,Gravity.END);analysisMenu=popup;
        for(int i=0;i<outline.size();i++)popup.getMenu().add(0,i,i,outline.get(i).label);
        popup.setOnMenuItemClickListener(item->{
            int index=item.getItemId();
            if(index<0||index>=outline.size())return false;
            jumpToAnalysisSection(outline.get(index).target);return true;
        });
        popup.setOnDismissListener(menu->{if(analysisMenu==menu)analysisMenu=null;});
        popup.show();
    }

    private void jumpToAnalysisSection(String tag) {
        final ScrollView scroll=readingScroll;
        if(scroll==null||!screen.equals("analysis"))return;
        final View target=scroll.findViewWithTag(tag);
        if(target==null)return;
        scroll.post(()->{
            if(readingScroll!=scroll||!screen.equals("analysis")||!target.isShown())return;
            ViewGroup content=(ViewGroup)scroll.getChildAt(0);
            android.graphics.Rect bounds=new android.graphics.Rect(0,0,target.getWidth(),target.getHeight());
            content.offsetDescendantRectToMyCoords(target,bounds);
            readingRestorePending=false;
            scroll.scrollTo(0,tag.equals("analysis-title")?0:Math.max(0,bounds.top-dp(8)));
            target.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,null);
            rememberReadingPosition();
        });
    }

    private String appVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException error) {
            return tr("не определена");
        }
    }

    private void normalizeFoodProfile() {
        if(foodSex<0||foodSex>2)foodSex=0;
        if(foodLife<0||foodLife>2||foodSex!=2||ageIndex<5||ageIndex>7)foodLife=0;
    }

    private EditText foodInput(String tag,String hint,String value) {
        EditText input=new EditText(this);input.setTag(tag);input.setHint(hint);input.setContentDescription(hint);
        input.setTextSize(16);input.setTextColor(INK);input.setHintTextColor(MUTED);input.setSingleLine(true);
        input.setMinHeight(dp(52));input.setPadding(dp(14),dp(10),dp(14),dp(10));input.setBackground(shape(WHITE,16));
        input.setText(value);return input;
    }

    private void renderFoods() {
        toolbar(false,tr("Продукты"));
        LinearLayout header=column();header.setPadding(dp(24),dp(12),dp(24),0);
        LinearLayout searchRow=row();
        EditText input=foodInput("food-search",tr("Найти продукт"),foodQuery);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        searchRow.addView(input,new LinearLayout.LayoutParams(0,-2,1));
        Icon clear=new Icon("close",MUTED);clear.setTag("food-clear-search");clear.setContentDescription(tr("Очистить поиск продуктов"));
        clickable(clear,()->input.setText(""),BG,16);searchRow.addView(clear,new LinearLayout.LayoutParams(dp(48),dp(52)));
        header.addView(searchRow);
        foodCount=text("",13,MUTED,false);foodCount.setTag("food-count");add(header,foodCount,12,0);root.addView(header);
        foodRows=scrollContent();refreshFoods();
        input.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int count,int after){}
            public void onTextChanged(CharSequence s,int st,int before,int count){foodQuery=s.toString();resetReadingPosition("foods");refreshFoods();}
            public void afterTextChanged(Editable e){}
        });
        input.setOnEditorActionListener((v,id,event)->{hideKeyboard();return true;});
    }

    private void refreshFoods() {
        foodRows.removeAllViews();List<JSONObject> matches=foodRepository.search(foodQuery);
        foodCount.setText(tr("Найдено: ")+matches.size()+tr(" из ")+foodRepository.foods.size()+tr(" · А–Я"));
        if(matches.isEmpty()) {
            TextView empty=text(tr("Продукт не найден. Попробуйте другое название или очистите поиск."),16,MUTED,false);
            empty.setTag("food-empty");add(foodRows,empty,12,12);return;
        }
        for(JSONObject food:matches) {
            TextView item=action(food.optString("name")+"  ›",()->{hideKeyboard();selectedFoodId=food.optString("id");screen="foodDetail";render();});
            item.setTag("food-item-"+food.optString("id"));add(foodRows,item,0,8);
        }
    }

    private void foodPicker(LinearLayout parent,String tag,String title,String[] options,int selected,java.util.function.IntConsumer change) {
        add(parent,text(title,12,MUTED,false),6,0);
        Spinner picker=new Spinner(this);picker.setTag(tag);picker.setContentDescription(title);picker.setMinimumHeight(dp(48));
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);picker.setAdapter(adapter);picker.setSelection(selected);
        add(parent,picker,0,4);
        picker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,View v,int index,long id){if(index!=selected)change.accept(index);}
        });
    }

    private void renderFoodDetail() {
        normalizeFoodProfile();JSONObject food=foodRepository.find(selectedFoodId);
        toolbar(true,tr("Состав порции"));LinearLayout content=scrollContent();
        TextView title=heading(food.optString("name"));title.setTag("food-title");add(content,title,0,12);
        add(content,text(tr("Вес съедобной части, г"),14,INK,true),0,6);
        EditText weight=foodInput("food-weight",tr("Вес съедобной части в граммах"),foodWeight);
        // Keep pasted text intact so invalid values are rejected, not silently changed (1e3 -> 13).
        weight.setKeyListener(android.text.method.TextKeyListener.getInstance());
        weight.setRawInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        weight.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);add(content,weight,0,0);
        foodWeightError=text("",13,ERROR,false);foodWeightError.setTag("food-weight-error");add(content,foodWeightError,4,0);
        agePicker(content);
        foodPicker(content,"food-sex",tr("Пол для расчёта нормы"),new String[]{tr("Не выбран"),tr("Мужской"),tr("Женский")},foodSex,index->{
            foodSex=index;normalizeFoodProfile();hideKeyboard();render();
        });
        if(foodSex==2&&ageIndex>=5&&ageIndex<=7)foodPicker(content,"food-life",tr("Особые нормы"),new String[]{tr("Обычная норма"),tr("Беременность"),tr("Кормление грудью")},foodLife,index->{foodLife=index;render();});
        add(content,text(tr("% от суточного потребления из всей еды и добавок (NIH/NASEM, США). Это содержание в порции; усвоение индивидуально. RDA — рекомендуемое, AI — адекватное потребление. Процент не является оценкой безопасности или дозой препарата."),12,MUTED,false),6,8);
        if(ageIndex<2)add(content,text(tr("Младенческий профиль служит для сравнения с нормой; он не определяет подходящий прикорм или схему кормления."),13,MUTED,false),0,8);
        foodResultTitle=heading("");foodResultTitle.setTag("food-results-title");add(content,foodResultTitle,12,8);
        foodResults=column();content.addView(foodResults);refreshFoodResults();
        weight.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int count,int after){}
            public void onTextChanged(CharSequence s,int st,int before,int count){foodWeight=s.toString();refreshFoodResults();}
            public void afterTextChanged(Editable e){}
        });
        weight.setOnEditorActionListener((v,id,event)->{hideKeyboard();return true;});
        add(content,heading(tr("Об этих данных")),20,8);
        add(content,text(tr("USDA SR Legacy · апрель 2018. Усреднённый состав на 100 г съедобной части. Взвешивайте продукт в указанном состоянии, без несъедобных частей: скорлупы, косточек и удаляемой кожуры. Состав зависит от сорта, производства и приготовления. Ноль — значение базы; «нет данных» не означает отсутствия вещества."),13,MUTED,false),0,10);
        add(content,text(food.optString("description")+"\nFDC "+food.optInt("fdcId")+" · NDB "+food.optString("ndb"),12,MUTED,false),0,8);
        TextView source=action(tr("Запись USDA ↗"),()->openSource("https://fdc.nal.usda.gov/food-details/"+food.optInt("fdcId")+"/nutrients"));
        source.setTag("food-source");add(content,source,0,8);
        add(content,text(tr("Для подробностей о норме и её ограничениях нажмите на вещество."),13,MUTED,false),0,8);
    }

    private void refreshFoodResults() {
        foodResults.removeAllViews();Double grams=FoodCalculator.grams(foodWeight);
        foodWeightError.setText(grams==null?tr("Введите вес больше 0 и до 10 000 г (до 3 знаков после запятой)."):"");
        foodWeightError.setVisibility(grams==null?View.VISIBLE:View.GONE);
        foodResultTitle.setText(grams==null?tr("Укажите вес порции"):tr("В порции ")+FoodCalculator.number(grams)+tr(" г"));
        if(grams==null)return;
        JSONObject amounts=foodRepository.find(selectedFoodId).optJSONObject("amounts");
        // Known values first. Missing data is visible separately and never becomes zero.
        for(int missing=0;missing<2;missing++) {
            if(missing==1)add(foodResults,heading(tr("Нет данных о содержании")),16,8);
            for(int i=0;i<foodRepository.nutrients.length();i++) {
                JSONObject spec=foodRepository.nutrients.optJSONObject(i);String id=spec.optString("id");
                boolean known=amounts.has(id);if(known!=(missing==0))continue;
                Nutrient nutrient=find(id);LinearLayout card=column();card.setPadding(dp(16),dp(12),dp(16),dp(12));
                card.setTag("food-nutrient-"+id);card.setMinimumHeight(dp(48));
                String name=nutrient.name+(id.equals("vitamin-k")?" · K1":"");
                add(card,text(name+"  ›",16,INK,true),0,4);
                TextView amount=text(known?"≈ "+FoodCalculator.number(FoodCalculator.portion(amounts.optDouble(id),grams))+" "+spec.optString("unit"):tr("Нет данных в этой записи USDA"),16,GREEN,true);
                amount.setTag("food-amount-"+id);card.addView(amount);
                if(known) {
                    Double reference=FoodRepository.reference(spec,ageIndex,foodSex,foodLife);
                    String share;
                    if(reference!=null)share=FoodCalculator.percentage(FoodCalculator.percent(FoodCalculator.portion(amounts.optDouble(id),grams),reference))
                            +tr(" от нормы ")+FoodCalculator.number(reference)+" "+spec.optString("unit")+tr("/сутки · ")+spec.optJSONArray("references").optJSONObject(ageIndex).optString("type");
                    else if(id.equals("vitamin-b3"))share=tr("% не рассчитан: ниацин в базе не включает вклад триптофана в ниациновые эквиваленты (NE).");
                    else share=foodSex==0?tr("Выберите пол для расчёта % от нормы"):tr("Для этого профиля нет сопоставимой нормы.");
                    TextView percent=text(share,13,MUTED,false);percent.setTag("food-percent-"+id);add(card,percent,4,0);
                    if(id.equals("vitamin-k"))add(card,text(tr("Учтён только K1; содержание K2 не включено."),12,MUTED,false),4,0);
                    if(id.equals("sodium"))add(card,text(tr("AI не является верхним пределом; стремиться к 100% за счёт соли не нужно."),12,MUTED,false),4,0);
                    if(id.equals("vitamin-c"))add(card,text(tr("Здесь базовая норма; для курящих взрослых NIH указывает дополнительно 35 мг/сутки."),12,MUTED,false),4,0);
                }
                StringBuilder spoken=new StringBuilder();
                for(int child=0;child<card.getChildCount();child++) {
                    View field=card.getChildAt(child);
                    if(field instanceof TextView)spoken.append(((TextView)field).getText()).append(". ");
                    field.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                }
                card.setContentDescription(spoken.append(tr("Открыть описание вещества")).toString());
                card.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
                clickable(card,()->{hideKeyboard();selectedId=id;detailOrigin="foodDetail";screen="detail";render();},WHITE,16);
                add(foodResults,card,0,8);
            }
        }
    }

    private void renderSources() {
        toolbar(true, tr("О справочнике"));
        LinearLayout content = scrollContent();
        TextView intro = text(tr("Витамины и минералы\nВерсия ") + appVersion(), 24, INK, true);
        content.addView(intro);
        add(content, text(tr("29 расширенных карточек: 13 витаминов, 7 макроэлементов и 9 микроэлементов. ") + knowledge.symptoms.size() + tr(" признаков в разделе «Симптомы». Это редактируемая справочная подборка, не полный медицинский атлас."), 16, MUTED, false), 18, 18);
        add(content,text(tr("Записей в разделе «Продукты»: ") + foodRepository.foods.size() + tr(". Основа — USDA SR Legacy (апрель 2018). Поиск и расчёт состава порции по весу съедобной части. Это усреднённые данные, а не анализ конкретного продукта. Поиск, вес и профиль расчёта сохраняются на устройстве."),16,INK,false),0,16);
        add(content,action(tr("USDA · Состав продуктов ↗"),()->openSource(foodRepository.source.optString("url"))),0,16);
        add(content, text(tr("Карточки, поиск и фильтры работают без интернета сразу после установки. Приложение не запрашивает сетевой доступ. Группа, поиск, порядок, возраст и страна препаратов сохраняются на устройстве. Место чтения сохраняется при переходах и повороте экрана в текущем сеансе."), 16, INK, false), 0, 24);
        add(content, heading(tr("Откуда информация")), 0, 12);
        add(content, text(tr("Краткие справочные описания подготовлены по материалам NIH Office of Dietary Supplements и MedlinePlus. В каждой карточке указан её источник. Дата проверки: ") + displayDate() + ".", 16, INK, false), 0, 16);
        add(content, action(tr("NIH · Витамины и минералы ↗"), () -> openSource("https://ods.od.nih.gov/factsheets/list-VitaminsMinerals/")), 0, 8);
        add(content, action(tr("MedlinePlus · Минералы ↗"), () -> openSource("https://medlineplus.gov/minerals.html")), 0, 16);
        add(content, text(tr("Внешние источники открываются в браузере и требуют интернета."), 13, MUTED, false), 0, 24);
        add(content, text(tr("Анализ симптомов сопоставляет выбранные признаки с источниками; он не определяет диагноз, вероятность дефицита или дозу. Выбор симптомов хранится в текущем сеансе и переживает поворот экрана, но не сохраняется в постоянные настройки."), 14, MUTED, false), 0, 16);
        add(content, text(tr("Нормы для 10 возрастных групп — NIH/NASEM (США), для натрия также приведено ограничение WHO. Европейские и местные нормы могут отличаться. Аптечные записи — датированные примеры, не гарантированные остатки и не перечень всех средств."), 14, MUTED, false), 0, 16);
    }

    private void openDrawer() {
        hideKeyboard();
        drawer = new Dialog(this);
        drawer.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = column();
        panel.setPadding(dp(20), dp(36), dp(20), dp(24));
        panel.setBackgroundColor(BG);
        LinearLayout top = row();
        TextView mark = text("V.", 36, GREEN, true);
        top.addView(mark, new LinearLayout.LayoutParams(0, -2, 1));
        Icon close = new Icon("close", INK);
        close.setContentDescription(tr("Закрыть боковое меню"));
        clickable(close, () -> drawer.dismiss(), BG, 16);
        top.addView(close, new LinearLayout.LayoutParams(dp(48), dp(48)));
        panel.addView(top);
        add(panel, text(tr("Витамины\nи минералы"), 25, INK, true), 18, 8);
        TextView guide = action(tr("Справочник"), () -> { drawer.dismiss(); screen = "catalog"; render(); });
        guide.setTag("drawer-catalog");
        guide.setSelected(screen.equals("catalog"));
        add(panel, guide, 0, 10);
        TextView symptoms = action(tr("Симптомы"), () -> {
            if (screen.equals("catalog")) savedScroll = listScroll.getScrollY();
            drawer.dismiss(); screen = "symptoms"; render();
        });
        symptoms.setTag("drawer-symptoms");
        add(panel, symptoms, 0, 10);
        TextView foods=action(tr("Продукты"),()->{
            if(screen.equals("catalog"))savedScroll=listScroll.getScrollY();
            drawer.dismiss();screen="foods";render();
        });
        foods.setTag("drawer-foods");add(panel,foods,0,10);
        TextView about = action(tr("О справочнике"), () -> {
            if (screen.equals("catalog")) savedScroll = listScroll.getScrollY();
            drawer.dismiss(); screen = "sources"; render();
        });
        about.setTag("drawer-sources");
        panel.addView(about);
        TextView settings = action(tr("Настройки"), () -> { drawer.dismiss(); screen = "settings"; render(); });
        settings.setTag("drawer-settings"); add(panel, settings, 10, 0);
        panel.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        add(panel, text(tr("●  Работает без интернета"), 13, GREEN, true), 24, 10);
        panel.addView(text(tr("Версия ") + appVersion(), 12, MUTED, false));
        ScrollView drawerScroll = new ScrollView(this); drawerScroll.setFillViewport(true);
        drawerScroll.addView(panel); drawer.setContentView(drawerScroll);
        Window window = drawer.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.width = Math.min(dp(340), getResources().getDisplayMetrics().widthPixels - dp(40));
            attributes.height = ViewGroup.LayoutParams.MATCH_PARENT;
            attributes.gravity = Gravity.START;
            attributes.dimAmount = .28f;
            window.setAttributes(attributes);
        }
        drawer.show();
    }

    private void renderSettings() {
        toolbar(true, tr("Настройки"));
        LinearLayout content = scrollContent();
        add(content, heading(tr("Язык")), 8, 12);
        settingChoice(content, "language-en", "English", UiText.language().equals("en"), () -> changeAppearance("en", dark));
        settingChoice(content, "language-ru", "Русский", UiText.language().equals("ru"), () -> changeAppearance("ru", dark));
        add(content, heading(tr("Оформление")), 24, 12);
        settingChoice(content, "theme-light", tr("Светлая"), !dark, () -> changeAppearance(UiText.language(), false));
        settingChoice(content, "theme-dark", tr("Тёмная"), dark, () -> changeAppearance(UiText.language(), true));
    }

    private void settingChoice(LinearLayout content, String tag, String label, boolean selected, Runnable action) {
        TextView button = text((selected ? "●  " : "○  ") + label, 16, INK, selected);
        button.setTag(tag); button.setSelected(selected); button.setMinHeight(dp(56));
        button.setGravity(Gravity.CENTER_VERTICAL); button.setPadding(dp(16), dp(12), dp(16), dp(12));
        button.setContentDescription(label + (selected ? tr(", выбрано") : ""));
        clickable(button, action, selected ? ACTION_BG : WHITE, 16); add(content, button, 0, 10);
    }

    private void changeAppearance(String language, boolean night) {
        if (UiText.language().equals(language) && dark == night) return;
        rememberReadingPosition();
        getSharedPreferences("appearance", MODE_PRIVATE).edit().putString("language", language).putBoolean("dark", night).apply();
        recreate();
    }

    private static String tr(String value) { return UiText.t(value); }

    private void openSource(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (ActivityNotFoundException error) { Toast.makeText(this, tr("На устройстве не найден браузер"), Toast.LENGTH_SHORT).show(); }
    }

    private String displayDate() {
        return displayDate(repository.reviewedAt);
    }

    private String displayDate(String value) {
        if (UiText.language().equals("en")) return value;
        String[] date = value.split("-");
        if (date.length != 3) return value;
        return date[2] + "." + date[1] + "." + date[0];
    }

    private Nutrient find(String id) {
        for (Nutrient item : repository.items) if (item.id.equals(id)) return item;
        return null;
    }

    private void hideKeyboard() {
        InputMethodManager manager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (root != null && manager != null) manager.hideSoftInputFromWindow(root.getWindowToken(), 0);
        if (root != null) root.clearFocus();
    }

    private LinearLayout scrollContent() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = column();
        content.setPadding(dp(24), dp(12), dp(24), dp(32));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        trackReadingScroll(scroll);
        return content;
    }

    private boolean validReadingPage(String page) {
        return page.equals("symptoms")||page.equals("analysis")||page.equals("sources")||page.equals("foods")||page.equals("settings")
                ||(page.startsWith("foodDetail:")&&foodRepository.find(page.substring(11))!=null)
                ||(page.startsWith("detail:")&&find(page.substring(7))!=null);
    }

    private void trackReadingScroll(ScrollView scroll) {
        readingScroll=scroll;
        readingPage=screen.equals("detail")?"detail:"+selectedId:screen.equals("foodDetail")?"foodDetail:"+selectedFoodId:screen;
        scroll.setTag("reading-scroll");
    }

    private void rememberReadingPosition() {
        if(readingScroll==null||readingRestorePending||readingScroll.getHeight()==0)return;
        readingPositions.put(readingPage,ReadingPosition.capture(readingScroll.getScrollY(),
                readingScroll.getHeight(),readingAnchors(readingScroll)));
    }

    private void resetReadingPosition(String page) {
        readingPositions.remove(page);
        if(readingScroll!=null&&readingPage.equals(page)) {
            readingRestorePending=false;readingScroll.scrollTo(0,0);
        }
    }

    private void restoreReadingPosition() {
        final ScrollView scroll=readingScroll;
        final ReadingPosition position=readingPositions.get(readingPage);
        if(scroll==null||position==null)return;
        readingRestorePending=true;
        scroll.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            public boolean onPreDraw() {
                if(scroll.getViewTreeObserver().isAlive())scroll.getViewTreeObserver().removeOnPreDrawListener(this);
                if(readingScroll==scroll&&readingRestorePending) {
                    int maximum=Math.max(0,scroll.getChildAt(0).getHeight()-scroll.getHeight()+scroll.getPaddingTop()+scroll.getPaddingBottom());
                    scroll.scrollTo(0,position.resolve(readingAnchors(scroll),maximum));
                    readingRestorePending=false;
                }
                return true;
            }
        });
    }

    private List<ReadingPosition.Anchor> readingAnchors(ScrollView scroll) {
        List<ReadingPosition.Anchor> anchors=new ArrayList<>();
        ViewGroup content=(ViewGroup)scroll.getChildAt(0);
        collectReadingAnchors(content,content,anchors);
        return anchors;
    }

    private void collectReadingAnchors(View view,ViewGroup content,List<ReadingPosition.Anchor> anchors) {
        if(view.getVisibility()!=View.VISIBLE)return;
        Object tag=view.getTag();
        if(tag instanceof String&&isReadingAnchor((String)tag)) {
            android.graphics.Rect bounds=new android.graphics.Rect(0,0,view.getWidth(),view.getHeight());
            content.offsetDescendantRectToMyCoords(view,bounds);
            anchors.add(new ReadingPosition.Anchor((String)tag,bounds.top));
        }
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++)
            collectReadingAnchors(((ViewGroup)view).getChildAt(i),content,anchors);
    }

    private boolean isReadingAnchor(String tag) {
        return tag.equals("detail-title")||tag.equals("age-picker")||tag.equals("norm-age")
                ||tag.startsWith("food-item-")||tag.startsWith("food-nutrient-")||tag.equals("food-results-title")
                ||tag.equals("food-order")||tag.equals("food-known-title")||tag.equals("food-unknown-title")
                ||tag.startsWith("section-")||tag.startsWith("purpose-")||tag.startsWith("forms-")||tag.startsWith("deficiency-")||tag.startsWith("food-row-")
                ||tag.startsWith("intake-rule-")||tag.startsWith("loss-factor-")||tag.startsWith("synergy-combination-")
                ||tag.startsWith("synergy-point-")||tag.startsWith("fact-tip-")||tag.startsWith("product-")
                ||(tag.startsWith("symptom-")&&!tag.equals("symptom-count")&&!tag.equals("symptom-search"))
                ||tag.startsWith("answer-")||tag.startsWith("association-")||tag.equals("urgent-result")
                ||tag.equals("analysis-title")||tag.equals("analysis-selection-title")||tag.equals("analysis-other-causes");
    }

    private void fact(LinearLayout parent, String label, String value) {
        LinearLayout field = column();
        field.setPadding(0, dp(10), 0, dp(10));
        field.addView(text(label, 12, MUTED, false));
        add(field, text(value, 15, INK, false), 4, 0);
        parent.addView(field);
    }

    private int tint(Nutrient item) {
        if (dark) return item.group.equals("vitamin") ? 0xff403b2b : item.group.equals("macro") ? 0xff293e2e : 0xff343342;
        return item.group.equals("vitamin") ? 0xfff2e8d7 : item.group.equals("macro") ? 0xffe3eddf : 0xffe9e5f3;
    }

    private TextView symbol(Nutrient item, boolean large) {
        TextView symbol = text(item.code, large ? 32 : 21, INK, true);
        symbol.setGravity(Gravity.CENTER);
        symbol.setBackground(shape(large ? WHITE : tint(item), large ? 22 : 16));
        symbol.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return symbol;
    }

    private TextView heading(String value) {
        TextView view = text(value, 18, INK, true);
        if (Build.VERSION.SDK_INT >= 28) view.setAccessibilityHeading(true);
        return view;
    }

    private TextView action(String label, Runnable handler) {
        TextView button = text(label, 14, GREEN, true);
        button.setPadding(dp(16), dp(15), dp(16), dp(15));
        button.setMinHeight(dp(48));
        clickable(button, handler, ACTION_BG, 16);
        return button;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setFontFeatureSettings("kern");
        view.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        view.setIncludeFontPadding(false);
        return view;
    }

    private LinearLayout column() { LinearLayout view = new LinearLayout(this); view.setOrientation(LinearLayout.VERTICAL); return view; }
    private LinearLayout row() { LinearLayout view = new LinearLayout(this); view.setOrientation(LinearLayout.HORIZONTAL); view.setGravity(Gravity.CENTER_VERTICAL); return view; }
    private int dp(float value) { return (int) (value * getResources().getDisplayMetrics().density + .5f); }
    private GradientDrawable shape(int color, int radius) { GradientDrawable shape = new GradientDrawable(); shape.setColor(color); shape.setCornerRadius(dp(radius)); return shape; }
    private RippleDrawable ripple(int color, int radius) { return new RippleDrawable(ColorStateList.valueOf(dark ? 0x309bceaf : 0x18315e50), shape(color, radius), shape(WHITE, radius)); }
    private void clickable(View view, Runnable handler, int color, int radius) {
        view.setBackground(ripple(color, radius));
        view.setFocusable(true);
        view.setOnClickListener(v -> handler.run());
        if (Build.VERSION.SDK_INT >= 26 && view.getContentDescription() != null) view.setTooltipText(view.getContentDescription());
    }
    private void add(LinearLayout parent, View child, int top, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(top); lp.bottomMargin = dp(bottom); parent.addView(child, lp);
    }

    private final class Icon extends View {
        private final String kind;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Icon(String kind, int color) {
            super(MainActivity.this); this.kind = kind;
            paint.setColor(color); paint.setStrokeWidth(1.7f); paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND); paint.setStrokeJoin(Paint.Join.ROUND);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override public void setContentDescription(CharSequence label) {
            super.setContentDescription(label); setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas); canvas.save();
            float size = dp(22); canvas.translate((getWidth() - size) / 2, (getHeight() - size) / 2); canvas.scale(size / 24, size / 24);
            if (kind.equals("menu")) { canvas.drawLine(4, 6, 20, 6, paint); canvas.drawLine(4, 12, 20, 12, paint); canvas.drawLine(4, 18, 15, 18, paint); }
            else if (kind.equals("contents")) {
                for(int y:new int[]{6,12,18}) {canvas.drawCircle(4,y,.8f,paint);canvas.drawLine(9,y,20,y,paint);}
            }
            else if (kind.equals("search")) { canvas.drawCircle(10.5f, 10.5f, 6.5f, paint); canvas.drawLine(15.5f, 15.5f, 21, 21, paint); }
            else if (kind.equals("close")) { canvas.drawLine(7, 7, 17, 17, paint); canvas.drawLine(7, 17, 17, 7, paint); }
            else if (kind.equals("back")) { canvas.drawLine(5, 12, 20, 12, paint); canvas.drawLine(5, 12, 11, 6, paint); canvas.drawLine(5, 12, 11, 18, paint); }
            else { canvas.drawLine(9, 6, 15, 12, paint); canvas.drawLine(15, 12, 9, 18, paint); }
            canvas.restore();
        }
    }
}
