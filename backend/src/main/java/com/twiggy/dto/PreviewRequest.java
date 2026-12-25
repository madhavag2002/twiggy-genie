package com.twiggy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record PreviewRequest(@JsonProperty("avoid_allergens") List<String> avoidAllergens) {
}
