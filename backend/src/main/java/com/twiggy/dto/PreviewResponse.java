package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PreviewResponse(
        @JsonProperty("confirmation_id") String confirmationId,
        @JsonProperty("expires_at") String expiresAt,
        CartResponse cart,
        @JsonProperty("delivery_address") String deliveryAddress,
        @JsonProperty("over_budget") boolean overBudget,
        @JsonProperty("needs_second_confirmation") boolean needsSecondConfirmation,
        @JsonProperty("next_step") String nextStep) {
}
