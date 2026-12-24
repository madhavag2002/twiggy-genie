package com.twiggy.service;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class Allergens {

    public static final Set<String> TRACKED =
            Set.of("dairy", "gluten", "soy", "peanut", "tree_nut", "egg", "shellfish");

    private static final Map<String, Set<String>> SYNONYMS = Map.ofEntries(
            Map.entry("groundnut", Set.of("peanut")),
            Map.entry("nut", Set.of("peanut", "tree_nut")),
            Map.entry("treenut", Set.of("tree_nut")),
            Map.entry("cashew", Set.of("tree_nut")),
            Map.entry("almond", Set.of("tree_nut")),
            Map.entry("walnut", Set.of("tree_nut")),
            Map.entry("pistachio", Set.of("tree_nut")),
            Map.entry("milk", Set.of("dairy")),
            Map.entry("lactose", Set.of("dairy")),
            Map.entry("paneer", Set.of("dairy")),
            Map.entry("cheese", Set.of("dairy")),
            Map.entry("wheat", Set.of("gluten")),
            Map.entry("soya", Set.of("soy")),
            Map.entry("prawn", Set.of("shellfish")),
            Map.entry("shrimp", Set.of("shellfish")),
            Map.entry("crab", Set.of("shellfish")));

    private Allergens() {
    }

    /** Unknown names are kept, so Phase 4 can refuse dishes it cannot confirm are safe. */
    public static List<String> normalise(Collection<String> raw) {
        Set<String> out = new TreeSet<>();
        if (raw == null) {
            return List.of();
        }
        for (String item : raw) {
            if (item == null) {
                continue;
            }
            for (String part : item.split("[,;]")) {
                String key = part.trim().toLowerCase(Locale.ROOT)
                        .replaceAll("[^\\p{L}\\p{N}]+", "_").replaceAll("^_|_$", "");
                if (key.isEmpty() || key.equals("none")) {
                    continue;
                }
                String singular = key.endsWith("s") ? key.substring(0, key.length() - 1) : key;
                if (TRACKED.contains(singular)) {
                    out.add(singular);
                } else {
                    out.addAll(SYNONYMS.getOrDefault(singular, Set.of(key)));
                }
            }
        }
        return List.copyOf(out);
    }
}
