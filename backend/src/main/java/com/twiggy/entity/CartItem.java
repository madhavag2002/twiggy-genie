package com.twiggy.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

/** A user's cart is simply all the rows with their user_id. */
@Entity
@Table(name = "cart_items", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "dish_id"}))
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dish_id", nullable = false)
    private Dish dish;

    private int quantity;

    protected CartItem() {
        // needed by JPA
    }

    public CartItem(User user, Dish dish, int quantity) {
        this.user = user;
        this.dish = dish;
        this.quantity = quantity;
    }

    public void setQuantity(int quantity) { this.quantity = quantity; }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public Dish getDish() { return dish; }
    public int getQuantity() { return quantity; }
}
