package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record CartResponse(
        @JsonProperty("restaurant_id") String restaurantId,
        @JsonProperty("restaurant_name") String restaurantName,
        List<CartLine> items,
        int total,
        @JsonProperty("eta_minutes") int etaMinutes) {
}
