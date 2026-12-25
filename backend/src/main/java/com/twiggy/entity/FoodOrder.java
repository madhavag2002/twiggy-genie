package com.twiggy.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Called FoodOrder because "order" is a reserved word in SQL and JPA queries. */
@Entity
@Table(name = "orders")
public class FoodOrder {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    @Column(nullable = false, unique = true)
    private String confirmationId;   // unique: one confirmation can never create two orders

    @Column(nullable = false)
    private String address;

    private int total;
    private int etaMinutes;

    @Column(nullable = false)
    private Instant placedAt;

    private Instant cancelledAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<OrderItem> items = new ArrayList<>();

    protected FoodOrder() {
        // needed by JPA
    }

    public FoodOrder(String id, User user, Restaurant restaurant, String confirmationId, String address,
                     int total, int etaMinutes, Instant placedAt) {
        this.id = id;
        this.user = user;
        this.restaurant = restaurant;
        this.confirmationId = confirmationId;
        this.address = address;
        this.total = total;
        this.etaMinutes = etaMinutes;
        this.placedAt = placedAt;
    }

    public void addItem(Dish dish, int quantity) {
        items.add(new OrderItem(this, dish.getId(), dish.getName(), dish.getPrice(), quantity));
    }

    public void cancel(Instant when) { this.cancelledAt = when; }

    public String getId() { return id; }
    public User getUser() { return user; }
    public Restaurant getRestaurant() { return restaurant; }
    public String getConfirmationId() { return confirmationId; }
    public String getAddress() { return address; }
    public int getTotal() { return total; }
    public int getEtaMinutes() { return etaMinutes; }
    public Instant getPlacedAt() { return placedAt; }
    public Instant getCancelledAt() { return cancelledAt; }
    public List<OrderItem> getItems() { return items; }
}
