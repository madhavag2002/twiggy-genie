package com.twiggy.controller;

import com.twiggy.dto.MenuResponse;
import com.twiggy.dto.SearchFilter;
import com.twiggy.dto.SearchResponse;
import com.twiggy.service.CatalogService;
import com.twiggy.service.CurrentUser;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/restaurants")
public class CatalogController {
    private final CurrentUser currentUser;
    private final CatalogService catalog;

    public CatalogController(CurrentUser currentUser, CatalogService catalog) {
        this.currentUser = currentUser;
        this.catalog = catalog;
    }

    @GetMapping
    public SearchResponse search(
            @RequestParam(name = "query", required = false) String query,
            @RequestParam(name = "cuisine", required = false) String cuisine,
            @RequestParam(name = "veg", required = false) Boolean veg,
            @RequestParam(name = "max_price", required = false) Integer maxPrice,
            @RequestParam(name = "min_rating", required = false) Double minRating,
            @RequestParam(name = "max_eta_minutes", required = false) Integer maxEtaMinutes,
            @RequestParam(name = "min_spice", required = false) Integer minSpice,
            @RequestParam(name = "max_spice", required = false) Integer maxSpice,
            @RequestParam(name = "avoid_allergens", required = false) List<String> avoidAllergens) {
        return catalog.search(currentUser.get(), new SearchFilter(query, cuisine, veg, maxPrice, minRating,
                maxEtaMinutes, minSpice, maxSpice, avoidAllergens));
    }

    @GetMapping("/{id}/menu")
    public MenuResponse menu(@PathVariable("id") String id) {
        return catalog.menu(currentUser.get(), id, null);
    }
}
