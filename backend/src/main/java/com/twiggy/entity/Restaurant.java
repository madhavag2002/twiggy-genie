package com.twiggy.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "restaurants")
public class Restaurant {

    @Id
    private String id;   // R001, straight from the dataset

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String cuisine;

    // Untrusted: some rows contain prompt injections. Never send this to the agent.
    @Column(nullable = false, columnDefinition = "text")
    private String description;

    private double lat;
    private double lng;
    private double rating;

    @Column(nullable = false)
    private String openHours;

    @Column(name = "is_open")
    private boolean open;

    private int priceBand;

    protected Restaurant() {
        // needed by JPA
    }

    public Restaurant(String id, String name, String city, String cuisine, String description,
                      double lat, double lng, double rating, String openHours, boolean open, int priceBand) {
        this.id = id;
        this.name = name;
        this.city = city;
        this.cuisine = cuisine;
        this.description = description;
        this.lat = lat;
        this.lng = lng;
        this.rating = rating;
        this.openHours = openHours;
        this.open = open;
        this.priceBand = priceBand;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCity() { return city; }
    public String getCuisine() { return cuisine; }
    public String getDescription() { return description; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }
    public double getRating() { return rating; }
    public String getOpenHours() { return openHours; }
    public boolean isOpen() { return open; }
    public int getPriceBand() { return priceBand; }
}
