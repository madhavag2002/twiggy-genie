package com.twiggy.service;

import com.twiggy.entity.Diet;
import com.twiggy.entity.Dish;
import com.twiggy.entity.VegType;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/** The only place that decides whether a user may have a dish. */
public final class DishRules {

    public record Violation(String code, String message) {
    }

    private DishRules() {
    }

    /** Empty means the dish is allowed. */
    public static Optional<Violation> check(Diet diet, Collection<String> avoid, Dish dish) {
        Set<String> untracked = new TreeSet<>(avoid);
        untracked.removeAll(Allergens.TRACKED);
        if (!untracked.isEmpty()) {
            return Optional.of(new Violation("ALLERGEN_UNVERIFIABLE",
                    "Our menu data does not track " + String.join(", ", untracked)
                            + ", so no dish can be confirmed safe"));
        }

        Set<String> found = new TreeSet<>(avoid);
        found.retainAll(dish.getAllergens());
        if (!found.isEmpty()) {
            return Optional.of(new Violation("ALLERGEN_BLOCKED",
                    dish.getName() + " contains " + String.join(", ", found)));
        }

        if (!fits(diet, dish)) {
            return Optional.of(new Violation("DIET_BLOCKED",
                    dish.getName() + " does not fit a " + diet.name().toLowerCase() + " diet"));
        }
        return Optional.empty();
    }

    private static boolean fits(Diet diet, Dish dish) {
        return switch (diet) {
            case VEG -> dish.getVegType() == VegType.VEG;
            case JAIN -> dish.getVegType() == VegType.VEG && dish.isJainFriendly();
            case EGGETARIAN -> dish.getVegType() != VegType.NONVEG;
            case NONVEG -> true;
        };
    }
}
