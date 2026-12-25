package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CartLine(
        @JsonProperty("dish_id") String dishId,
        String name,
        int quantity,
        @JsonProperty("unit_price") int unitPrice,
        @JsonProperty("line_total") int lineTotal,
        @JsonProperty("blocked_reason") String blockedReason) {
}
