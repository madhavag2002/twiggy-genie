package com.twiggy.repository;

import com.twiggy.entity.CartItem;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartItemRepository extends JpaRepository<CartItem, UUID> {

    /** Loads the items, dishes and restaurant in one query. */
    @Query("""
            select i from CartItem i join fetch i.dish d join fetch d.restaurant
            where i.user.id = :userId order by d.id""")
    List<CartItem> findCart(@Param("userId") UUID userId);
}
