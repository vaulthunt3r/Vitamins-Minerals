package ru.vitamins.guide;
import java.util.*;

public final class AnalysisOutlineTest {
    private static int count;
    private static void check(boolean condition,String message) {if(!condition)throw new AssertionError(message);count++;}
    private static Nutrient nutrient(String id,String code,String name,String group) {
        return new Nutrient(id,code,name,"",group,"",Collections.emptyList(),"","");
    }
    private static SymptomAnalyzer.Symptom symptom(String id,String urgency,String... nutrients) {
        List<SymptomAnalyzer.Link> links=new ArrayList<>();
        for(String nutrient:nutrients)links.add(new SymptomAnalyzer.Link(nutrient,"Explanation","Source"));
        return new SymptomAnalyzer.Symptom(id,id,"Group","Other causes",urgency,links);
    }
    public static void main(String[] args) {
        UiText.configure("ru", java.util.Collections.emptyMap());
        Nutrient mg=nutrient("mg","Mg","Магний","macro");
        List<Nutrient> catalog=Arrays.asList(mg,nutrient("b12","B12","Витамин B12","vitamin"),
                nutrient("k","K","Калий","macro"),nutrient("vk","K","Витамин K","vitamin"),
                nutrient("fe","Fe","Железо","micro"),nutrient("b2","B2","Витамин B2","vitamin"),mg);
        List<SymptomAnalyzer.Symptom> symptoms=Arrays.asList(symptom("one","","b12","b12","mg","vk"),
                symptom("two","","b2","k","unknown"),symptom("urgent","Urgent help","mg"),symptom("unlinked",""));
        Set<String> selection=new HashSet<>(Arrays.asList("one","two"));
        SymptomAnalyzer.Result result=SymptomAnalyzer.analyze(symptoms,selection);
        List<AnalysisOutline.Entry> outline=AnalysisOutline.forResult(catalog,result);
        String[] nutrientIds=outline.stream().filter(e->!e.nutrientId.isEmpty()).map(e->e.nutrientId).toArray(String[]::new);
        check(String.join(",",nutrientIds).equals("b2,b12,vk,k,mg"),"only known related nutrients, naturally ordered and deduplicated");
        check(outline.size()==8&&outline.get(0).target.equals("analysis-title")&&outline.get(1).target.equals("analysis-selection-title"),"outline starts with result and selected symptoms");
        check(outline.get(outline.size()-1).target.equals("analysis-other-causes"),"other causes remain reachable after nutrients");
        check(outline.stream().map(e->e.target).distinct().count()==outline.size(),"every outline entry has a unique destination");
        check(outline.stream().anyMatch(e->e.nutrientId.equals("vk")&&e.label.equals("Витамин K"))
                &&outline.stream().anyMatch(e->e.nutrientId.equals("k")&&e.label.equals("Калий")),"same symbol does not conflate nutrient names");
        check(result.nutrients.containsKey("unknown")&&result.nutrients.get("mg").size()==1&&selection.size()==2,"outline does not rewrite the source analysis or selection");
        check(catalog.get(0)==mg&&catalog.size()==7,"catalog order and records remain unchanged");
        SymptomAnalyzer.Result urgent=SymptomAnalyzer.analyze(symptoms,new HashSet<>(Arrays.asList("one","urgent")));
        urgent.nutrients.putAll(result.nutrients);
        check(AnalysisOutline.forResult(catalog,urgent).isEmpty(),"urgent result has no outline even if stale nutrient matches exist");
        SymptomAnalyzer.Result unlinked=SymptomAnalyzer.analyze(symptoms,new HashSet<>(Arrays.asList("unlinked")));
        List<AnalysisOutline.Entry> plain=AnalysisOutline.forResult(catalog,unlinked);
        check(plain.size()==3&&plain.stream().allMatch(e->e.nutrientId.isEmpty()),"unlinked symptom retains general sections without invented nutrients");
        check(AnalysisOutline.forResult(catalog,SymptomAnalyzer.analyze(symptoms,Collections.emptySet())).isEmpty(),"empty selection does not expose navigation to an analysis");
        unlinked.nutrients.put("mg",Collections.emptyList());
        check(AnalysisOutline.forResult(catalog,unlinked).size()==3,"empty match lists cannot create an unexplained nutrient entry");
        System.out.println("AnalysisOutline: "+count+" result navigation checks passed.");
    }
}
