package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PlaceOrderRequest(@JsonProperty("confirmation_id") String confirmationId) {
}
