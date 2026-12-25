package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** status is ORDER_PLACED, or SECOND_CONFIRMATION_REQUIRED with a new confirmation_id and no order. */
public record PlaceOrderResponse(
        String status,
        @JsonProperty("order_id") String orderId,
        @JsonProperty("confirmation_id") String confirmationId,
        int total,
        String message) {
}
