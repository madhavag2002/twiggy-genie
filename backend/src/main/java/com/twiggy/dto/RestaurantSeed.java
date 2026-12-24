package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RestaurantSeed(
        String id,
        String name,
        String city,
        String cuisine,
        String description,
        double lat,
        double lng,
        double rating,
        @JsonProperty("open_hours") String openHours,
        @JsonProperty("is_open") boolean open,
        @JsonProperty("price_band") int priceBand) {
}
