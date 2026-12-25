package com.twiggy.service;

import com.twiggy.dto.AddToCartRequest;
import com.twiggy.dto.CartLine;
import com.twiggy.dto.CartResponse;
import com.twiggy.entity.CartItem;
import com.twiggy.entity.Dish;
import com.twiggy.entity.Restaurant;
import com.twiggy.entity.User;
import com.twiggy.exception.ApiException;
import com.twiggy.repository.CartItemRepository;
import com.twiggy.repository.DishRepository;
import com.twiggy.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {
    private static final int MAX_QUANTITY = 50;

    private final CartItemRepository cart;
    private final DishRepository dishes;
    private final UserRepository users;

    public CartService(CartItemRepository cart, DishRepository dishes, UserRepository users) {
        this.cart = cart;
        this.dishes = dishes;
        this.users = users;
    }

    @Transactional
    public CartResponse add(UUID userId, AddToCartRequest request) {
        User user = lock(userId);
        Dish dish = findDish(request.dishId());
        int quantity = request.quantity() == null ? 1 : request.quantity();
        boolean set = Boolean.TRUE.equals(request.setQuantity());
        List<CartItem> items = cart.findCart(userId);
        CartItem existing = items.stream()
                .filter(i -> i.getDish().getId().equals(dish.getId())).findFirst().orElse(null);

        // Removing a dish is always allowed, even if it is now blocked.
        if (set && quantity == 0) {
            if (existing != null) {
                cart.delete(existing);
            }
            return view(user, request.avoidAllergens());
        }

        int newQuantity = set || existing == null ? quantity : existing.getQuantity() + quantity;
        if (quantity < 1 || quantity > MAX_QUANTITY || newQuantity > MAX_QUANTITY) {
            throw ApiException.invalid("quantity must be 1 to " + MAX_QUANTITY
                    + " per dish. To remove a dish, use set_quantity=true with quantity=0");
        }

        checkRestaurant(user, dish.getRestaurant());
        checkDish(user, request.avoidAllergens(), dish);

        boolean otherRestaurant = !items.isEmpty()
                && !items.getFirst().getDish().getRestaurant().getId().equals(dish.getRestaurant().getId());
        if (otherRestaurant) {
            if (!Boolean.TRUE.equals(request.replaceCart())) {
                throw conflict("DIFFERENT_RESTAURANT", "The cart has dishes from "
                        + items.getFirst().getDish().getRestaurant().getName()
                        + ". Ask the user, then retry with replace_cart=true to start a new cart");
            }
            cart.deleteAll(items);
        }

        if (existing == null) {
            cart.save(new CartItem(user, dish, newQuantity));
        } else {
            existing.setQuantity(newQuantity);   // JPA saves this when the method ends
        }
        return view(user, request.avoidAllergens());
    }

    @Transactional(readOnly = true)
    public CartResponse get(User user, List<String> avoidAllergens) {
        return view(user, avoidAllergens);
    }

    @Transactional
    public void clear(UUID userId) {
        lock(userId);
        cart.deleteAll(cart.findCart(userId));
    }

    public CartResponse view(User user, List<String> avoidAllergens) {
        List<CartItem> items = cart.findCart(user.getId());
        if (items.isEmpty()) {
            return new CartResponse("", "", List.of(), 0, 0);
        }
        Set<String> avoid = CatalogService.avoid(user, avoidAllergens);
        List<CartLine> lines = items.stream().map(i -> {
            Dish d = i.getDish();
            String blocked = DishRules.check(user.getDiet(), avoid, d)
                    .map(v -> v.code() + ": " + v.message()).orElse("");
            return new CartLine(d.getId(), d.getName(), i.getQuantity(), d.getPrice(),
                    d.getPrice() * i.getQuantity(), blocked);
        }).toList();

        Restaurant r = items.getFirst().getDish().getRestaurant();
        int prep = items.stream().mapToInt(i -> i.getDish().getPrepMinutes()).max().orElse(0);
        int travel = Geo.travelMinutes(r.getLat(), r.getLng(), user.getLat(), user.getLng());
        return new CartResponse(r.getId(), r.getName(), lines,
                lines.stream().mapToInt(CartLine::lineTotal).sum(), prep + travel);
    }

    /** Checks the whole cart again, because the profile may have changed since the dishes were added. */
    public List<CartItem> checkCart(User user, List<String> avoidAllergens) {
        List<CartItem> items = cart.findCart(user.getId());
        if (items.isEmpty()) {
            throw conflict("CART_EMPTY", "Add a dish first");
        }
        checkRestaurant(user, items.getFirst().getDish().getRestaurant());
        items.forEach(i -> checkDish(user, avoidAllergens, i.getDish()));
        return items;
    }

    public User lock(UUID userId) {
        return users.findByIdForUpdate(userId).orElseThrow(() ->
                new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Log in again"));
    }

    private Dish findDish(String id) {
        if (id == null || id.isBlank()) {
            throw ApiException.invalid("dish_id is required");
        }
        return dishes.findById(id.trim().toUpperCase(Locale.ROOT)).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "DISH_NOT_FOUND", "No dish with that id"));
    }

    private static void checkRestaurant(User user, Restaurant r) {
        if (!r.isOpen()) {
            throw conflict("RESTAURANT_CLOSED", r.getName() + " is closed and cannot take orders");
        }
        if (!r.getCity().equals(user.getCity())) {
            throw conflict("OUT_OF_DELIVERY_AREA", r.getName() + " is in " + r.getCity()
                    + " but the user's address is in " + user.getCity());
        }
    }

    /** Profile allergens are always checked. The ones mentioned in the prompt are added to them. */
    private static void checkDish(User user, List<String> avoidAllergens, Dish dish) {
        DishRules.check(user.getDiet(), CatalogService.avoid(user, avoidAllergens), dish).ifPresent(v -> {
            throw conflict(v.code(), v.message());
        });
    }

    static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}
