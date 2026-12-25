package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Only dish_id is required. */
public record AddToCartRequest(
        @JsonProperty("dish_id") String dishId,
        Integer quantity,
        @JsonProperty("set_quantity") Boolean setQuantity,
        @JsonProperty("replace_cart") Boolean replaceCart,
        @JsonProperty("avoid_allergens") List<String> avoidAllergens) {
}
