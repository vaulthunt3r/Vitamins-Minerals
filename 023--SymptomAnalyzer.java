package ru.vitamins.guide;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;

/** A cited reference lookup, deliberately not a diagnostic probability model. */
public final class SymptomAnalyzer {
    private SymptomAnalyzer() {}

    public static final class Link {
        public final String nutrientId, explanation, source, context;
        public Link(String nutrientId, String explanation, String source) {
            this(nutrientId,explanation,source,"");
        }
        public Link(String nutrientId, String explanation, String source, String context) {
            this.nutrientId = nutrientId; this.explanation = explanation; this.source = source; this.context = context;
        }
    }
    public static final class Symptom {
        public final String id, name, group, alternatives, urgency, hint;
        public final List<Link> links;
        public final List<String> aliases, contextSources;
        public final List<Question> questions;
        public final boolean childOnly;
        public Symptom(String id, String name, String group, String alternatives, String urgency, List<Link> links) {
            this(id,name,group,alternatives,urgency,links,false);
        }
        public Symptom(String id, String name, String group, String alternatives, String urgency, List<Link> links, boolean childOnly) {
            this(id,name,group,alternatives,urgency,links,childOnly,"",Collections.emptyList(),Collections.emptyList(),Collections.emptyList());
        }
        public Symptom(String id, String name, String group, String alternatives, String urgency, List<Link> links, boolean childOnly,
                       String hint, List<String> aliases, List<String> contextSources, List<Question> questions) {
            this.id = id; this.name = name; this.group = group; this.alternatives = alternatives;
            this.urgency = urgency; this.links = Collections.unmodifiableList(new ArrayList<>(links));
            this.childOnly = childOnly;
            this.hint = hint;
            this.aliases = Collections.unmodifiableList(new ArrayList<>(aliases));
            this.contextSources = Collections.unmodifiableList(new ArrayList<>(contextSources));
            this.questions = Collections.unmodifiableList(new ArrayList<>(questions));
        }
    }
    public static final class Option {
        public final String id, label;
        public Option(String id, String label) { this.id=id; this.label=label; }
    }
    public static final class Question {
        public final String id, prompt;
        public final boolean multiple;
        public final List<Option> options;
        public Question(String id, String prompt, boolean multiple, List<Option> options) {
            this.id=id; this.prompt=prompt; this.multiple=multiple;
            this.options=Collections.unmodifiableList(new ArrayList<>(options));
        }
    }
    public static String answerKey(Symptom symptom, Question question, Option option) {
        return symptom.id+":"+question.id+":"+option.id;
    }
    public static void setAnswer(Set<String> answers, Symptom symptom, Question question, Option option, boolean chosen) {
        if (!question.multiple) answers.removeIf(key -> key.startsWith(symptom.id+":"+question.id+":"));
        if (option == null) return;
        if (chosen) answers.add(answerKey(symptom,question,option));
        else answers.remove(answerKey(symptom,question,option));
    }
    public static void clearAnswers(Set<String> answers, String symptomId) {
        answers.removeIf(key -> key.startsWith(symptomId+":"));
    }
    public static void retainValidAnswers(List<Symptom> catalog, Set<String> selectedIds, Set<String> answers) {
        Set<String> valid = new HashSet<>();
        for (Symptom s:catalog) if (selectedIds.contains(s.id))
            for (Question q:s.questions) for (Option o:q.options) valid.add(answerKey(s,q,o));
        answers.retainAll(valid);
    }
    public static void retainValidSelection(List<Symptom> catalog, Set<String> selectedIds, Set<String> answers) {
        Set<String> valid=new HashSet<>();
        for(Symptom symptom:catalog)valid.add(symptom.id);
        selectedIds.retainAll(valid);
        retainValidAnswers(catalog,selectedIds,answers);
    }
    public static List<String> answerSummary(Symptom symptom, Set<String> answers) {
        List<String> lines = new ArrayList<>();
        for (Question q:symptom.questions) {
            List<String> labels = new ArrayList<>();
            for (Option o:q.options) if (answers.contains(answerKey(symptom,q,o))) labels.add(o.label);
            if (!labels.isEmpty()) lines.add(q.prompt+": "+String.join("; ",labels));
        }
        return lines;
    }
    public static final class Match {
        public final Symptom symptom;
        public final Link link;
        Match(Symptom symptom, Link link) { this.symptom = symptom; this.link = link; }
    }
    public static final class Result {
        public final List<Symptom> selected = new ArrayList<>();
        public final List<Symptom> urgent = new ArrayList<>();
        public final TreeMap<String, List<Match>> nutrients = new TreeMap<>();
    }

    public static Result analyze(List<Symptom> catalog, Set<String> selectedIds) {
        Result result = new Result();
        Set<String> seen = new HashSet<>();
        for (Symptom symptom : catalog) {
            if (!selectedIds.contains(symptom.id) || !seen.add(symptom.id)) continue;
            result.selected.add(symptom);
            if (!symptom.urgency.isEmpty()) result.urgent.add(symptom);
        }
        // A red-flag selection takes priority over suggesting reference cards.
        if (!result.urgent.isEmpty()) return result;
        for (Symptom symptom : result.selected) {
            Set<String> linked = new HashSet<>();
            for (Link link : symptom.links) {
                if (!linked.add(link.nutrientId)) continue;
                List<Match> matches = result.nutrients.get(link.nutrientId);
                if (matches == null) { matches = new ArrayList<>(); result.nutrients.put(link.nutrientId, matches); }
                matches.add(new Match(symptom, link));
            }
        }
        return result;
    }

    public static List<Symptom> filter(List<Symptom> catalog, String query) {
        String normalized = normalize(query);
        List<Symptom> results = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Symptom symptom : catalog) {
            String text = normalize(symptom.name + " " + symptom.group + " " + String.join(" ",symptom.aliases));
            boolean matches = true;
            for (String term:normalized.split(" ")) if (!text.contains(term)) { matches=false; break; }
            if (matches && seen.add(symptom.id)) results.add(symptom);
        }
        Collator collator = Collator.getInstance(UiText.locale());
        results.sort((a, b) -> { int groupOrder = collator.compare(a.group, b.group); return groupOrder != 0 ? groupOrder : collator.compare(a.name, b.name); });
        return results;
    }
    /** Review always shows the entire selection, including items hidden by search. */
    public static List<Symptom> visibleSymptoms(List<Symptom> catalog, String query, Set<String> selectedIds, boolean selectedOnly) {
        List<Symptom> result=filter(catalog,selectedOnly?"":query);
        if(selectedOnly)result.removeIf(symptom->!selectedIds.contains(symptom.id));
        return result;
    }

    private static String normalize(String text) {
        return text.toLowerCase(UiText.locale()).replace('ё','е').replaceAll("[^\\p{L}\\p{N}]+"," ").trim();
    }

    public static List<Symptom> forAge(List<Symptom> catalog, boolean child) {
        List<Symptom> results = new ArrayList<>();
        for (Symptom symptom : catalog) if (child || !symptom.childOnly) results.add(symptom);
        return results;
    }
}
