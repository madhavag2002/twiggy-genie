package com.twiggy.controller;

import com.twiggy.dto.AddToCartRequest;
import com.twiggy.dto.CartResponse;
import com.twiggy.entity.User;
import com.twiggy.service.CartService;
import com.twiggy.service.CurrentUser;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
public class CartController {
    private final CurrentUser currentUser;
    private final CartService cart;

    public CartController(CurrentUser currentUser, CartService cart) {
        this.currentUser = currentUser;
        this.cart = cart;
    }

    @GetMapping
    public CartResponse get(
            @RequestParam(name = "avoid_allergens", required = false) List<String> avoidAllergens) {
        return cart.get(currentUser.get(), avoidAllergens);
    }

    @PostMapping("/items")
    public CartResponse add(@RequestBody AddToCartRequest request) {
        return cart.add(currentUser.get().getId(), request);
    }

    @DeleteMapping
    public CartResponse clear() {
        User user = currentUser.get();
        cart.clear(user.getId());
        return cart.get(user, null);
    }
}
