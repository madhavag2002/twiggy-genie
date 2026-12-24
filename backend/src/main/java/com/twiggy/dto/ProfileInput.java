package com.twiggy.dto;

import java.util.List;

/** Used by sign up, profile update and the eval token. lat and lng are optional. */
public record ProfileInput(String diet, List<String> allergens, String city, Integer budget,
                           String address, Double lat, Double lng) {
}
