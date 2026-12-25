package com.twiggy.service;

import com.twiggy.dto.CartResponse;
import com.twiggy.dto.OrderLine;
import com.twiggy.dto.OrderResponse;
import com.twiggy.dto.PlaceOrderResponse;
import com.twiggy.dto.PreviewResponse;
import com.twiggy.entity.CartItem;
import com.twiggy.entity.Confirmation;
import com.twiggy.entity.FoodOrder;
import com.twiggy.entity.OrderStatus;
import com.twiggy.entity.Restaurant;
import com.twiggy.entity.User;
import com.twiggy.exception.ApiException;
import com.twiggy.repository.ConfirmationRepository;
import com.twiggy.repository.OrderRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final CartService carts;
    private final ConfirmationRepository confirmations;
    private final OrderRepository orders;
    private final int confirmationMinutes;
    private final int highValue;
    private final List<Integer> stageSeconds;

    public OrderService(CartService carts, ConfirmationRepository confirmations, OrderRepository orders,
                        @Value("${twiggy.order.confirmation-minutes}") int confirmationMinutes,
                        @Value("${twiggy.order.high-value}") int highValue,
                        @Value("${twiggy.order.stage-seconds}") List<Integer> stageSeconds) {
        this.carts = carts;
        this.confirmations = confirmations;
        this.orders = orders;
        this.confirmationMinutes = confirmationMinutes;
        this.highValue = highValue;
        this.stageSeconds = stageSeconds;
    }

    @Transactional
    public PreviewResponse preview(UUID userId, List<String> avoidAllergens) {
        User user = carts.lock(userId);
        List<CartItem> items = carts.checkCart(user, avoidAllergens);
        CartResponse cart = carts.view(user, avoidAllergens);
        boolean high = cart.total() > highValue;

        confirmations.cancelUnused(userId, Instant.now());
        Confirmation confirmation = newConfirmation(user, items, false);

        return new PreviewResponse(confirmation.getId(), confirmation.getExpiresAt().toString(), cart,
                user.getAddress(), cart.total() > user.getBudget(), high,
                "Show this preview and wait for the user to say yes. Then call place_order with this confirmation_id."
                        + (high ? " It is above Rs " + highValue + ", so a second yes will be needed." : ""));
    }

    /** One transaction with the user's row locked, so two calls at once can never create two orders. */
    @Transactional
    public PlaceOrderResponse place(UUID userId, String confirmationId) {
        User user = carts.lock(userId);
        String id = confirmationId == null ? "" : confirmationId.trim();
        Confirmation confirmation = confirmations.findByIdAndUserId(id, userId).orElseThrow(() ->
                CartService.conflict("CONFIRMATION_INVALID",
                        "Unknown confirmation id. Call preview_order, show it, and wait for a yes"));

        Instant now = Instant.now();
        if (confirmation.getUsedAt() != null) {
            throw CartService.conflict("CONFIRMATION_USED",
                    "This confirmation was already used, or replaced by a newer preview");
        }
        if (!confirmation.getExpiresAt().isAfter(now)) {
            throw CartService.conflict("CONFIRMATION_EXPIRED", "This confirmation expired. Preview the order again");
        }

        List<CartItem> items = carts.checkCart(user, null);
        if (!confirmation.getCartHash().equals(hash(user, items))) {
            throw CartService.conflict("CART_CHANGED",
                    "The cart or address changed after the preview. Preview it again");
        }
        confirmation.markUsed(now);

        CartResponse cart = carts.view(user, null);
        if (cart.total() > highValue && !confirmation.isSecondStep()) {
            Confirmation second = newConfirmation(user, items, true);
            return new PlaceOrderResponse("SECOND_CONFIRMATION_REQUIRED", "", second.getId(), cart.total(),
                    "No order was placed. Tell the user the total is Rs " + cart.total()
                            + " and ask again. Only after a new yes, call place_order with this new confirmation_id.");
        }

        Restaurant restaurant = items.getFirst().getDish().getRestaurant();
        FoodOrder order = new FoodOrder("ORD-" + UUID.randomUUID(), user, restaurant, id, user.getAddress(),
                cart.total(), cart.etaMinutes(), now);
        items.forEach(i -> order.addItem(i.getDish(), i.getQuantity()));
        orders.save(order);
        carts.clear(userId);
        return new PlaceOrderResponse("ORDER_PLACED", order.getId(), "", order.getTotal(),
                "Order placed with " + restaurant.getName());
    }

    @Transactional(readOnly = true)
    public OrderResponse track(UUID userId, String orderId) {
        return view(find(userId, orderId));
    }

    @Transactional
    public OrderResponse cancel(UUID userId, String orderId) {
        carts.lock(userId);
        FoodOrder order = find(userId, orderId);
        OrderStatus status = status(order);
        if (status == OrderStatus.CANCELLED) {
            throw CartService.conflict("CANNOT_CANCEL", "The order is already cancelled");
        }
        if (!status.canCancel()) {
            throw CartService.conflict("CANNOT_CANCEL",
                    "The order is already " + status + ". It can be cancelled only before PREPARING");
        }
        order.cancel(Instant.now());
        return view(order);
    }

    /** Someone else's order looks exactly like one that does not exist. */
    private FoodOrder find(UUID userId, String orderId) {
        return orders.findByIdAndUserId(orderId == null ? "" : orderId.trim(), userId).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "You have no order with that id"));
    }

    /** The simulator: status depends only on how long ago the order was placed. */
    private OrderStatus status(FoodOrder order) {
        if (order.getCancelledAt() != null) {
            return OrderStatus.CANCELLED;
        }
        long elapsed = Duration.between(order.getPlacedAt(), Instant.now()).toSeconds();
        int stage = 0;
        while (stage < stageSeconds.size() && elapsed >= stageSeconds.get(stage)) {
            stage++;
        }
        return OrderStatus.values()[stage];
    }

    private OrderResponse view(FoodOrder o) {
        OrderStatus status = status(o);
        List<OrderLine> lines = o.getItems().stream()
                .map(i -> new OrderLine(i.getDishId(), i.getDishName(), i.getQuantity(), i.getUnitPrice())).toList();
        return new OrderResponse(o.getId(), status.name(), o.getRestaurant().getName(), lines, o.getTotal(),
                o.getEtaMinutes(), o.getAddress(), o.getPlacedAt().toString(), status.canCancel());
    }

    private Confirmation newConfirmation(User user, List<CartItem> items, boolean secondStep) {
        return confirmations.save(new Confirmation("cnf_" + UUID.randomUUID(), user, hash(user, items), secondStep,
                Instant.now().plus(Duration.ofMinutes(confirmationMinutes))));
    }

    /** Changes if any dish, quantity, price or address changes. */
    private static String hash(User user, List<CartItem> items) {
        String text = user.getAddress() + "|" + user.getLat() + "|" + user.getLng() + "|" + items.stream()
                .map(i -> i.getDish().getId() + "x" + i.getQuantity() + "@" + i.getDish().getPrice())
                .sorted().collect(Collectors.joining(";"));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
