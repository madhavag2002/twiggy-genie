package com.twiggy.mcp;

import com.twiggy.dto.AddToCartRequest;
import com.twiggy.dto.CartResponse;
import com.twiggy.dto.MenuResponse;
import com.twiggy.dto.OrderResponse;
import com.twiggy.dto.PlaceOrderResponse;
import com.twiggy.dto.PreviewResponse;
import com.twiggy.dto.SearchFilter;
import com.twiggy.dto.SearchResponse;
import com.twiggy.entity.User;
import com.twiggy.exception.ApiException;
import com.twiggy.service.CartService;
import com.twiggy.service.CatalogService;
import com.twiggy.service.CurrentUser;
import com.twiggy.service.OrderService;
import java.util.List;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * The 8 tools. Each one finds the user and calls a service: no rules live here.
 * Parameters are snake_case because MCP clients see these exact names.
 */
@Component
public class TwiggyMcpTools {
    private static final Logger log = LoggerFactory.getLogger(TwiggyMcpTools.class);
    private static final String AVOID = "Allergens the user mentioned in chat. Send them on every call; "
            + "profile allergens are always checked anyway";

    private final CurrentUser currentUser;
    private final CatalogService catalog;
    private final CartService carts;
    private final OrderService orders;

    public TwiggyMcpTools(CurrentUser currentUser, CatalogService catalog, CartService carts, OrderService orders) {
        this.currentUser = currentUser;
        this.catalog = catalog;
        this.carts = carts;
        this.orders = orders;
    }

    @McpTool(name = "search_restaurants", generateOutputSchema = true,
            description = "Find open restaurants in the user's city, each with up to 3 matching dishes. Results "
                    + "already respect the user's diet and allergens. Every filter is optional.")
    public SearchResponse searchRestaurants(
            @McpToolParam(description = "Words from a dish or restaurant name, e.g. 'chicken biryani'", required = false) String query,
            @McpToolParam(description = "North Indian, South Indian, Biryani, Chinese, Street Food, Desserts, Healthy or Seafood", required = false) String cuisine,
            @McpToolParam(description = "true for vegetarian dishes only", required = false) Boolean veg,
            @McpToolParam(description = "Highest price of one dish, in rupees", required = false) Integer max_price,
            @McpToolParam(description = "Lowest restaurant rating, 0 to 5", required = false) Double min_rating,
            @McpToolParam(description = "Longest delivery time in minutes", required = false) Integer max_eta_minutes,
            @McpToolParam(description = "Lowest spice level, 0 to 5. Use 3 for 'spicy'", required = false) Integer min_spice,
            @McpToolParam(description = "Highest spice level, 0 to 5. Use 2 for 'less spicy'", required = false) Integer max_spice,
            @McpToolParam(description = AVOID, required = false) List<String> avoid_allergens) {
        return run(user -> catalog.search(user, new SearchFilter(query, cuisine, veg, max_price, min_rating,
                max_eta_minutes, min_spice, max_spice, avoid_allergens)));
    }

    @McpTool(name = "get_menu", generateOutputSchema = true,
            description = "Full menu of one restaurant. Dishes with allowed=false break the user's diet or "
                    + "allergens and cannot be added.")
    public MenuResponse getMenu(
            @McpToolParam(description = "Restaurant id such as R001", required = true) String restaurant_id,
            @McpToolParam(description = AVOID, required = false) List<String> avoid_allergens) {
        return run(user -> catalog.menu(user, restaurant_id, avoid_allergens));
    }

    @McpTool(name = "add_to_cart", generateOutputSchema = true,
            description = "Add a dish, or change its quantity. For 'make it two' use set_quantity=true with "
                    + "quantity=2. To remove a dish use set_quantity=true with quantity=0. To swap a dish, "
                    + "remove it and then add the new one.")
    public CartResponse addToCart(
            @McpToolParam(description = "Dish id such as D0001", required = true) String dish_id,
            @McpToolParam(description = "How many, 1 to 50. Default 1", required = false) Integer quantity,
            @McpToolParam(description = "true sets the exact quantity instead of adding. Default false", required = false) Boolean set_quantity,
            @McpToolParam(description = "true starts a new cart when the current one is from another restaurant. Ask the user first", required = false) Boolean replace_cart,
            @McpToolParam(description = AVOID, required = false) List<String> avoid_allergens) {
        return run(user -> carts.add(user.getId(),
                new AddToCartRequest(dish_id, quantity, set_quantity, replace_cart, avoid_allergens)));
    }

    @McpTool(name = "view_cart", generateOutputSchema = true,
            description = "Show the user's cart. An item with a blocked_reason must be removed before ordering.")
    public CartResponse viewCart(
            @McpToolParam(description = AVOID, required = false) List<String> avoid_allergens) {
        return run(user -> carts.get(user, avoid_allergens));
    }

    @McpTool(name = "preview_order", generateOutputSchema = true,
            description = "Check the cart and get a confirmation_id. This does not place an order. Show the "
                    + "preview to the user and wait for a clear yes.")
    public PreviewResponse previewOrder(
            @McpToolParam(description = AVOID, required = false) List<String> avoid_allergens) {
        return run(user -> orders.preview(user.getId(), avoid_allergens));
    }

    @McpTool(name = "place_order", generateOutputSchema = true,
            description = "Place the previewed order. Call only after the user says yes to the latest preview. If "
                    + "status is SECOND_CONFIRMATION_REQUIRED, nothing was ordered: ask the user again first.")
    public PlaceOrderResponse placeOrder(
            @McpToolParam(description = "confirmation_id from preview_order", required = true) String confirmation_id) {
        return run(user -> orders.place(user.getId(), confirmation_id));
    }

    @McpTool(name = "track_order", generateOutputSchema = true,
            description = "Get the live status of one of the user's orders.")
    public OrderResponse trackOrder(
            @McpToolParam(description = "order_id from place_order", required = true) String order_id) {
        return run(user -> orders.track(user.getId(), order_id));
    }

    @McpTool(name = "cancel_order", generateOutputSchema = true,
            description = "Cancel an order. Works only before it is PREPARING.")
    public OrderResponse cancelOrder(
            @McpToolParam(description = "order_id from place_order", required = true) String order_id) {
        return run(user -> orders.cancel(user.getId(), order_id));
    }

    /** Puts the error code in the message, which is the only part of an error an MCP client sees. */
    private <T> T run(Function<User, T> action) {
        try {
            return action.apply(currentUser.get());
        } catch (ApiException e) {
            throw new IllegalStateException(e.getCode() + ": " + e.getMessage());
        } catch (RuntimeException e) {
            log.error("Tool call failed", e);
            throw new IllegalStateException("INTERNAL_ERROR: Something went wrong. Try again");
        }
    }
}
