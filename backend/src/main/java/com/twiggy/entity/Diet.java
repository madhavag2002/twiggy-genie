package com.twiggy.entity;

import com.twiggy.exception.ApiException;
import java.util.Locale;

public enum Diet {
    VEG, JAIN, EGGETARIAN, NONVEG;

    public static Diet parse(String text) {
        String key = text == null ? "" : text.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        return switch (key) {
            case "veg", "vegetarian" -> VEG;
            case "jain" -> JAIN;
            case "eggetarian" -> EGGETARIAN;
            case "nonveg", "nonvegetarian" -> NONVEG;
            default -> throw ApiException.invalid("diet must be veg, jain, eggetarian or nonveg");
        };
    }
}
