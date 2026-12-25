package com.twiggy.controller;

import com.twiggy.dto.OrderResponse;
import com.twiggy.dto.PlaceOrderRequest;
import com.twiggy.dto.PlaceOrderResponse;
import com.twiggy.dto.PreviewRequest;
import com.twiggy.dto.PreviewResponse;
import com.twiggy.service.CurrentUser;
import com.twiggy.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final CurrentUser currentUser;
    private final OrderService orders;

    public OrderController(CurrentUser currentUser, OrderService orders) {
        this.currentUser = currentUser;
        this.orders = orders;
    }

    /** The body is optional. */
    @PostMapping("/preview")
    public PreviewResponse preview(@RequestBody(required = false) PreviewRequest request) {
        return orders.preview(currentUser.get().getId(), request == null ? null : request.avoidAllergens());
    }

    @PostMapping
    public PlaceOrderResponse place(@RequestBody PlaceOrderRequest request) {
        return orders.place(currentUser.get().getId(), request.confirmationId());
    }

    @GetMapping("/{id}")
    public OrderResponse track(@PathVariable("id") String id) {
        return orders.track(currentUser.get().getId(), id);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable("id") String id) {
        return orders.cancel(currentUser.get().getId(), id);
    }
}
