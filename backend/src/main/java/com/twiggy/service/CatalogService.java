package com.twiggy.service;

import com.twiggy.dto.DishView;
import com.twiggy.dto.MenuResponse;
import com.twiggy.dto.RestaurantView;
import com.twiggy.dto.SearchFilter;
import com.twiggy.dto.SearchResponse;
import com.twiggy.entity.Dish;
import com.twiggy.entity.Restaurant;
import com.twiggy.entity.User;
import com.twiggy.exception.ApiException;
import com.twiggy.repository.DishRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Keeps the whole menu in memory, because it never changes while the app runs. */
@Service
public class CatalogService {
    private static final int MAX_RESTAURANTS = 10;
    private static final int DISHES_PER_RESTAURANT = 3;

    private final DishRepository dishes;
    private volatile Map<String, List<Dish>> menus = Map.of();   // restaurant id -> its dishes

    public CatalogService(DishRepository dishes) {
        this.dishes = dishes;
    }

    /** ApplicationReadyEvent comes after DataSeeder has finished, so the tables are already filled. */
    @EventListener(ApplicationReadyEvent.class)
    public void load() {
        menus = dishes.findAllWithRestaurant().stream().collect(Collectors.groupingBy(
                d -> d.getRestaurant().getId(), LinkedHashMap::new, Collectors.toList()));
    }

    /** Only open restaurants in the user's city, and only dishes the user may have. */
    public SearchResponse search(User user, SearchFilter f) {
        Set<String> avoid = avoid(user, f.avoidAllergens());
        List<RestaurantView> found = new ArrayList<>();

        for (List<Dish> menu : menus.values()) {
            Restaurant r = menu.getFirst().getRestaurant();
            if (!r.isOpen() || !r.getCity().equals(user.getCity())) {
                continue;
            }
            if (f.minRating() != null && r.getRating() < f.minRating()) {
                continue;
            }
            if (hasText(f.cuisine()) && !words(r.getCuisine()).containsAll(words(f.cuisine()))) {
                continue;
            }

            int travel = Geo.travelMinutes(r.getLat(), r.getLng(), user.getLat(), user.getLng());
            List<Dish> matches = menu.stream()
                    .filter(d -> DishRules.check(user.getDiet(), avoid, d).isEmpty())
                    .filter(d -> !Boolean.TRUE.equals(f.veg()) || d.getVegType().name().equals("VEG"))
                    .filter(d -> f.maxPrice() == null || d.getPrice() <= f.maxPrice())
                    .filter(d -> f.maxEtaMinutes() == null || d.getPrepMinutes() + travel <= f.maxEtaMinutes())
                    .filter(d -> f.minSpice() == null || d.getSpiceLevel() >= f.minSpice())
                    .filter(d -> f.maxSpice() == null || d.getSpiceLevel() <= f.maxSpice())
                    .filter(d -> matchesQuery(f.query(), r, d))
                    .sorted(Comparator.comparingDouble(Dish::getRating).reversed()
                            .thenComparingInt(Dish::getPrice))
                    .limit(DISHES_PER_RESTAURANT)
                    .toList();
            if (matches.isEmpty()) {
                continue;
            }

            // The ETA covers every dish shown, so it uses the slowest one.
            int prep = matches.stream().mapToInt(Dish::getPrepMinutes).max().orElse(0);
            found.add(new RestaurantView(r.getId(), r.getName(), r.getCuisine(), r.getRating(),
                    r.getPriceBand(), r.getOpenHours(), prep + travel,
                    matches.stream().map(d -> view(user, avoid, d)).toList()));
        }

        found.sort(Comparator.comparingDouble(RestaurantView::rating).reversed()
                .thenComparingInt(RestaurantView::etaMinutes));
        List<RestaurantView> top = found.stream().limit(MAX_RESTAURANTS).toList();
        String note = top.isEmpty()
                ? "Nothing in " + user.getCity() + " matches. Offer to relax a filter, but never diet or allergens."
                : "Only open restaurants and dishes that fit the user's diet and allergens are shown.";
        return new SearchResponse(top.size(), top, note);
    }

    /** The full menu. Dishes the user may not have are marked allowed=false, with the reason. */
    public MenuResponse menu(User user, String restaurantId, List<String> avoidAllergens) {
        List<Dish> menu = menus.get(restaurantId.trim().toUpperCase(Locale.ROOT));
        if (menu == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RESTAURANT_NOT_FOUND", "No restaurant with that id");
        }
        Restaurant r = menu.getFirst().getRestaurant();
        Set<String> avoid = avoid(user, avoidAllergens);
        return new MenuResponse(r.getId(), r.getName(), r.getCity(), r.getCuisine(), r.isOpen(),
                menu.stream().map(d -> view(user, avoid, d)).toList());
    }

    private static DishView view(User user, Set<String> avoid, Dish d) {
        var violation = DishRules.check(user.getDiet(), avoid, d);
        return new DishView(d.getId(), d.getName(), d.getVegType().name().toLowerCase(Locale.ROOT),
                d.isJainFriendly(), d.getSpiceLevel(), d.getAllergens(), d.getPrice(), d.getPrepMinutes(),
                d.getRating(), violation.isEmpty(),
                violation.map(v -> v.code() + ": " + v.message()).orElse(""));
    }

    /** Allergens mentioned in chat are added to the profile's. They can never remove one. */
    static Set<String> avoid(User user, Collection<String> extra) {
        Set<String> all = new TreeSet<>(user.getAllergens());
        all.addAll(Allergens.normalise(extra));
        return all;
    }

    /** All words must be in the dish name, or all in the restaurant name, or all in the cuisine. */
    private static boolean matchesQuery(String query, Restaurant r, Dish d) {
        if (!hasText(query)) {
            return true;
        }
        Set<String> wanted = words(query);
        return words(d.getName()).containsAll(wanted)
                || words(r.getName()).containsAll(wanted)
                || words(r.getCuisine()).containsAll(wanted);
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    /** "Desserts" and "dessert" both become "dessert". */
    private static Set<String> words(String text) {
        Set<String> out = new HashSet<>();
        for (String w : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            if (!w.isEmpty()) {
                out.add(w.length() > 3 && w.endsWith("s") ? w.substring(0, w.length() - 1) : w);
            }
        }
        return out;
    }
}
