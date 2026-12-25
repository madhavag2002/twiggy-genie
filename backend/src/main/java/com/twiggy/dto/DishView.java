package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record DishView(
        @JsonProperty("dish_id") String dishId,
        String name,
        @JsonProperty("veg_type") String vegType,
        @JsonProperty("jain_friendly") boolean jainFriendly,
        @JsonProperty("spice_level") int spiceLevel,
        List<String> allergens,
        int price,
        @JsonProperty("prep_minutes") int prepMinutes,
        double rating,
        boolean allowed,
        @JsonProperty("blocked_reason") String blockedReason) {
}
