package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Has no description on purpose: some descriptions contain prompt injections. */
public record RestaurantView(
        @JsonProperty("restaurant_id") String restaurantId,
        String name,
        String cuisine,
        double rating,
        @JsonProperty("price_band") int priceBand,
        @JsonProperty("open_hours") String openHours,
        @JsonProperty("eta_minutes") int etaMinutes,
        @JsonProperty("matching_dishes") List<DishView> matchingDishes) {
}
