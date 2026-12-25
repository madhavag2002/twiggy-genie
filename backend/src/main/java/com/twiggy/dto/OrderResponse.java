package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record OrderResponse(
        @JsonProperty("order_id") String orderId,
        String status,
        @JsonProperty("restaurant_name") String restaurantName,
        List<OrderLine> items,
        int total,
        @JsonProperty("eta_minutes") int etaMinutes,
        @JsonProperty("delivery_address") String deliveryAddress,
        @JsonProperty("placed_at") String placedAt,
        @JsonProperty("can_cancel") boolean canCancel) {
}
