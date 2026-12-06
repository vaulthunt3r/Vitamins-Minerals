package ru.vitamins.guide;
import java.util.*;
public final class SymptomAnalyzerTest {
    private static int count;
    private static void check(boolean condition,String name) { if(!condition) throw new AssertionError(name);count++; }
    private static Set<String> choose(String... ids) {return new HashSet<>(Arrays.asList(ids));}
    public static void main(String[] args) {
        UiText.configure("ru", java.util.Collections.emptyMap());
        SymptomAnalyzer.Link b12=new SymptomAnalyzer.Link("vitamin-b12","Cited relation","b12");
        SymptomAnalyzer.Question duration=new SymptomAnalyzer.Question("duration","Как давно",false,Arrays.asList(
            new SymptomAnalyzer.Option("days","Дни"),new SymptomAnalyzer.Option("weeks","Недели")));
        SymptomAnalyzer.Question pattern=new SymptomAnalyzer.Question("pattern","Как проявляется",true,Arrays.asList(
            new SymptomAnalyzer.Option("first","Первое"),new SymptomAnalyzer.Option("second","Второе")));
        SymptomAnalyzer.Symptom fatigue=new SymptomAnalyzer.Symptom("fatigue","Утомлённость","Общее","Other causes","",Arrays.asList(b12,b12),false,
            "",Arrays.asList("быстрая утомляемость","хроническая усталость"),Collections.emptyList(),Arrays.asList(duration,pattern));
        SymptomAnalyzer.Symptom numbness=new SymptomAnalyzer.Symptom("numbness","Онемение","Нервы","Other causes","",Arrays.asList(b12));
        SymptomAnalyzer.Symptom urgent=new SymptomAnalyzer.Symptom("urgent","Боль в груди","Срочные","","Urgent help",Arrays.asList(b12));
        SymptomAnalyzer.Symptom child=new SymptomAnalyzer.Symptom("growth","Рост ребёнка","Детские","Other causes","",Arrays.asList(b12),true);
        List<SymptomAnalyzer.Symptom> catalog=Arrays.asList(fatigue,numbness,urgent,child,fatigue);
        check(SymptomAnalyzer.analyze(catalog,choose()).nutrients.isEmpty(),"empty selection");
        check(SymptomAnalyzer.analyze(catalog,choose("unknown")).selected.isEmpty(),"unknown ids ignored");
        SymptomAnalyzer.Result result=SymptomAnalyzer.analyze(catalog,choose("fatigue","numbness"));
        check(result.selected.size()==2,"duplicate records ignored");
        check(result.nutrients.size()==1,"one card for shared nutrient");
        check(result.nutrients.get("vitamin-b12").size()==2,"each distinct explanation retained, duplicate link ignored");
        result=SymptomAnalyzer.analyze(catalog,choose("fatigue","urgent"));
        check(result.urgent.size()==1,"red flag recognized");
        check(result.nutrients.isEmpty(),"red flag suppresses nutrient suggestions including own links");
        check(SymptomAnalyzer.filter(catalog," УТОМЛЕН ").size()==1,"normalized search also deduplicates canonical ids");
        check(SymptomAnalyzer.filter(catalog," усталость,   ХРОНИЧЕСКАЯ ").get(0)==fatigue,"alias words in either order with punctuation");
        check(SymptomAnalyzer.filter(catalog,"быстрая утомляемость").size()==1,"aliases produce one choice");
        check(SymptomAnalyzer.analyze(catalog,choose("fatigue","быстрая утомляемость")).selected.size()==1,"alias text is not a second symptom id");
        Set<String> answers=new HashSet<>();
        SymptomAnalyzer.setAnswer(answers,fatigue,duration,duration.options.get(0),true);
        SymptomAnalyzer.setAnswer(answers,fatigue,duration,duration.options.get(1),true);
        check(answers.size()==1&&SymptomAnalyzer.answerSummary(fatigue,answers).get(0).equals("Как давно: Недели"),"single answer replaces earlier duration");
        for(SymptomAnalyzer.Option option:pattern.options) SymptomAnalyzer.setAnswer(answers,fatigue,pattern,option,true);
        check(answers.size()==3&&SymptomAnalyzer.answerSummary(fatigue,answers).size()==2,"multiple details remain grouped under one question");
        check(SymptomAnalyzer.analyze(catalog,choose("fatigue")).nutrients.get("vitamin-b12").size()==1,"details do not multiply nutrient matches");
        SymptomAnalyzer.setAnswer(answers,fatigue,duration,null,true);
        check(answers.size()==2,"duration can be cleared");
        answers.add("unknown:question:option");
        SymptomAnalyzer.retainValidAnswers(catalog,choose("fatigue"),answers);
        check(answers.size()==2,"unknown saved answers removed");
        SymptomAnalyzer.clearAnswers(answers,"fatigue");
        check(answers.isEmpty(),"deselect clears all symptom details");
        SymptomAnalyzer.setAnswer(answers,fatigue,pattern,pattern.options.get(0),true);
        SymptomAnalyzer.retainValidAnswers(catalog,choose(),answers);
        check(answers.isEmpty(),"unselected answers not restored");
        check(SymptomAnalyzer.filter(catalog,"нетсовпадения").isEmpty(),"no fabricated search match");
        check(SymptomAnalyzer.forAge(catalog,false).stream().noneMatch(s->s.childOnly),"adult view excludes child-only signs");
        check(SymptomAnalyzer.forAge(catalog,true).size()==catalog.size(),"child view includes shared signs");
        Set<String> reviewIds=choose("fatigue","numbness");
        List<SymptomAnalyzer.Symptom> review=SymptomAnalyzer.visibleSymptoms(catalog,"усталость",reviewIds,true);
        check(review.size()==2&&review.contains(numbness)&&review.contains(fatigue),"review includes selections hidden by the last search without duplicates");
        check(review.get(0)==numbness&&review.get(1)==fatigue,"review preserves grouped alphabetical order");
        check(SymptomAnalyzer.visibleSymptoms(catalog,"усталость",reviewIds,false).equals(Arrays.asList(fatigue)),"all mode restores search filtering");
        check(SymptomAnalyzer.visibleSymptoms(catalog,"усталость",choose(),true).isEmpty(),"empty review does not show unselected search matches");
        check(SymptomAnalyzer.visibleSymptoms(catalog,"",choose("unknown"),true).isEmpty(),"unknown saved id has no fabricated review row");
        check(reviewIds.equals(choose("fatigue","numbness")),"switching views does not mutate the selection");
        check(SymptomAnalyzer.visibleSymptoms(SymptomAnalyzer.forAge(catalog,false),"",choose("growth","fatigue"),true).equals(Arrays.asList(fatigue)),"review respects age visibility");
        reviewIds.add("urgent");
        check(SymptomAnalyzer.visibleSymptoms(catalog,"усталость",reviewIds,true).contains(urgent),"urgent selected item is not hidden by the search during review");
        check(SymptomAnalyzer.analyze(catalog,reviewIds).nutrients.isEmpty(),"full selection keeps urgent precedence after reviewing");
        Set<String> restored=choose("fatigue","growth","unknown");
        Set<String> restoredAnswers=choose("fatigue:duration:weeks","growth:duration:days","unknown:duration:days");
        SymptomAnalyzer.retainValidSelection(SymptomAnalyzer.forAge(catalog,false),restored,restoredAnswers);
        check(restored.equals(choose("fatigue")),"restore removes unknown and age-inapplicable selections from the count");
        check(restoredAnswers.equals(choose("fatigue:duration:weeks")),"restore keeps valid details and removes orphaned answers");
        System.out.println("PASS: "+count+" symptom analysis checks.");
    }
}
