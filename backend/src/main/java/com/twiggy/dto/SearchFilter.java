package com.twiggy.dto;

import java.util.List;

/** Any field can be null, which means "do not filter by this". */
public record SearchFilter(String query, String cuisine, Boolean veg, Integer maxPrice, Double minRating,
                           Integer maxEtaMinutes, Integer minSpice, Integer maxSpice,
                           List<String> avoidAllergens) {
}
