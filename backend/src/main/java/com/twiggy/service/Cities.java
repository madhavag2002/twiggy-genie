package com.twiggy.service;

import com.twiggy.exception.ApiException;
import java.util.Locale;
import java.util.Map;

public final class Cities {

    public record City(String name, double lat, double lng) {
    }

    private static final Map<String, City> BY_NAME = Map.of(
            "bengaluru", new City("Bengaluru", 12.9716, 77.5946),
            "mumbai", new City("Mumbai", 19.0707, 72.8796),
            "delhi", new City("Delhi", 28.6182, 77.2077),
            "hyderabad", new City("Hyderabad", 17.3915, 78.4870),
            "chennai", new City("Chennai", 13.0813, 80.2821),
            "pune", new City("Pune", 18.5212, 73.8661));

    private static final Map<String, String> ALIASES = Map.of(
            "bangalore", "bengaluru", "bombay", "mumbai", "new delhi", "delhi", "madras", "chennai");

    private Cities() {
    }

    public static City find(String text) {
        String key = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        City city = BY_NAME.get(ALIASES.getOrDefault(key, key));
        if (city == null) {
            throw ApiException.invalid("city must be Bengaluru, Mumbai, Delhi, Hyderabad, Chennai or Pune");
        }
        return city;
    }
}
