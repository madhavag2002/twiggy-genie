package com.twiggy.config;

import com.twiggy.dto.DishSeed;
import com.twiggy.dto.RestaurantSeed;
import com.twiggy.entity.Dish;
import com.twiggy.entity.Restaurant;
import com.twiggy.entity.VegType;
import com.twiggy.repository.RestaurantRepository;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Copies the dataset into Postgres when the app starts on an empty database. */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final RestaurantRepository restaurants;
    private final EntityManager entityManager;
    private final JsonMapper json;

    public DataSeeder(RestaurantRepository restaurants, EntityManager entityManager, JsonMapper json) {
        this.restaurants = restaurants;
        this.entityManager = entityManager;
        this.json = json;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (restaurants.count() > 0) {
            log.info("Dataset already loaded");
            return;
        }

        RestaurantSeed[] restaurantRows = read("seed/restaurants.json", RestaurantSeed[].class);
        DishSeed[] dishRows = read("seed/dishes.json", DishSeed[].class);

        Map<String, Restaurant> byId = new HashMap<>();
        for (RestaurantSeed r : restaurantRows) {
            Restaurant restaurant = new Restaurant(r.id(), r.name(), r.city(), r.cuisine(), r.description(),
                    r.lat(), r.lng(), r.rating(), r.openHours(), r.open(), r.priceBand());
            entityManager.persist(restaurant);
            byId.put(r.id(), restaurant);
        }

        for (DishSeed d : dishRows) {
            entityManager.persist(new Dish(d.id(), byId.get(d.restaurantId()), d.name(),
                    VegType.valueOf(d.vegType().toUpperCase(Locale.ROOT)), d.jainFriendly(), d.spiceLevel(),
                    d.allergens(), d.price(), d.prepMinutes(), d.rating()));
        }
        log.info("Loaded {} restaurants and {} dishes", restaurantRows.length, dishRows.length);
    }

    private <T> T read(String path, Class<T> type) throws IOException {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            return json.readValue(in, type);
        }
    }
}
