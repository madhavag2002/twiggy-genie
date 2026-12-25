package com.twiggy.repository;

import com.twiggy.entity.FoodOrder;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<FoodOrder, String> {
    Optional<FoodOrder> findByIdAndUserId(String id, UUID userId);
}
