package com.twiggy.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "dishes", indexes = @Index(name = "dishes_restaurant_idx", columnList = "restaurant_id"))
public class Dish {

    @Id
    private String id;   // D0001, straight from the dataset

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VegType vegType;

    private boolean jainFriendly;
    private int spiceLevel;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private List<String> allergens;

    private int price;   // rupees
    private int prepMinutes;
    private double rating;

    protected Dish() {
        // needed by JPA
    }

    public Dish(String id, Restaurant restaurant, String name, VegType vegType, boolean jainFriendly,
                int spiceLevel, List<String> allergens, int price, int prepMinutes, double rating) {
        this.id = id;
        this.restaurant = restaurant;
        this.name = name;
        this.vegType = vegType;
        this.jainFriendly = jainFriendly;
        this.spiceLevel = spiceLevel;
        this.allergens = allergens;
        this.price = price;
        this.prepMinutes = prepMinutes;
        this.rating = rating;
    }

    public String getId() { return id; }
    public Restaurant getRestaurant() { return restaurant; }
    public String getName() { return name; }
    public VegType getVegType() { return vegType; }
    public boolean isJainFriendly() { return jainFriendly; }
    public int getSpiceLevel() { return spiceLevel; }
    public List<String> getAllergens() { return allergens; }
    public int getPrice() { return price; }
    public int getPrepMinutes() { return prepMinutes; }
    public double getRating() { return rating; }
}
