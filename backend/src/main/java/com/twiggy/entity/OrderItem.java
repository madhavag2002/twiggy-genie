package com.twiggy.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

/** Copies the dish name and price, so old orders stay correct even if the menu changes. */
@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private FoodOrder order;

    @Column(nullable = false)
    private String dishId;

    @Column(nullable = false)
    private String dishName;

    private int unitPrice;
    private int quantity;

    protected OrderItem() {
        // needed by JPA
    }

    OrderItem(FoodOrder order, String dishId, String dishName, int unitPrice, int quantity) {
        this.order = order;
        this.dishId = dishId;
        this.dishName = dishName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public String getDishId() { return dishId; }
    public String getDishName() { return dishName; }
    public int getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
}
