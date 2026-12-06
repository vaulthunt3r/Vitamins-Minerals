package ru.vitamins.guide;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable reference record. Content ships in assets and requires no network. */
public final class Nutrient {
    public final String id, code, name, subtitle, group, summary, sourceTitle, sourceUrl;
    public final List<String> aliases;

    public Nutrient(String id, String code, String name, String subtitle, String group,
                    String summary, List<String> aliases, String sourceTitle, String sourceUrl) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.subtitle = subtitle;
        this.group = group;
        this.summary = summary;
        this.aliases = Collections.unmodifiableList(new ArrayList<>(aliases));
        this.sourceTitle = sourceTitle;
        this.sourceUrl = sourceUrl;
    }

    public String groupLabel() {
        if (group.equals("vitamin")) return UiText.t("Витамин");
        if (group.equals("macro")) return UiText.t("Макроэлемент");
        return UiText.t("Микроэлемент");
    }
}
