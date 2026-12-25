package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record MenuResponse(
        @JsonProperty("restaurant_id") String restaurantId,
        String name,
        String city,
        String cuisine,
        @JsonProperty("is_open") boolean open,
        List<DishView> dishes) {
}
