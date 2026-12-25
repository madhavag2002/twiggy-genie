package com.twiggy.dto;

import java.util.List;

public record SearchResponse(int count, List<RestaurantView> restaurants, String note) {
}
