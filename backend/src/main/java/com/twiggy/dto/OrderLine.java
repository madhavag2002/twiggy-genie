package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OrderLine(
        @JsonProperty("dish_id") String dishId,
        String name,
        int quantity,
        @JsonProperty("unit_price") int unitPrice) {
}
