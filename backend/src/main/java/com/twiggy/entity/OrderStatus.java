package com.twiggy.entity;

public enum OrderStatus {
    PLACED, ACCEPTED, PREPARING, OUT_FOR_DELIVERY, DELIVERED, CANCELLED;

    public boolean canCancel() {
        return this == PLACED || this == ACCEPTED;
    }
}
