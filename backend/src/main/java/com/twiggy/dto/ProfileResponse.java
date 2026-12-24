package com.twiggy.dto;

import com.twiggy.entity.User;
import java.util.List;
import java.util.Locale;

/** Never includes the password hash. */
public record ProfileResponse(String id, String email, String diet, List<String> allergens,
                              String city, String address, double lat, double lng, int budget) {

    public static ProfileResponse from(User u) {
        return new ProfileResponse(u.getId().toString(), u.getEmail(),
                u.getDiet().name().toLowerCase(Locale.ROOT), u.getAllergens(), u.getCity(),
                u.getAddress(), u.getLat(), u.getLng(), u.getBudget());
    }
}
