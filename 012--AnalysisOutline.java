package ru.vitamins.guide;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Navigation to the rendered result, without ranking or adding associations. */
public final class AnalysisOutline {
    private AnalysisOutline() {}

    public static final class Entry {
        public final String target, label, nutrientId;
        private Entry(String target,String label,String nutrientId) {
            this.target=target;this.label=label;this.nutrientId=nutrientId;
        }
    }

    public static List<Entry> forResult(List<Nutrient> catalog,SymptomAnalyzer.Result result) {
        if(!result.urgent.isEmpty()||result.selected.isEmpty())return Collections.emptyList();
        List<Entry> entries=new ArrayList<>();
        entries.add(new Entry("analysis-title",UiText.t("Начало результата"),""));
        entries.add(new Entry("analysis-selection-title",UiText.t("Выбранные симптомы"),""));
        Set<String> seen=new HashSet<>();
        for(Nutrient nutrient:CatalogQuery.select(catalog,"all","",false)) {
            List<SymptomAnalyzer.Match> matches=result.nutrients.get(nutrient.id);
            if(matches!=null&&!matches.isEmpty()&&seen.add(nutrient.id))
                entries.add(new Entry("association-heading-"+nutrient.id,nutrient.name,nutrient.id));
        }
        entries.add(new Entry("analysis-other-causes",UiText.t("Что ещё учитывать"),""));
        return Collections.unmodifiableList(entries);
    }
}
