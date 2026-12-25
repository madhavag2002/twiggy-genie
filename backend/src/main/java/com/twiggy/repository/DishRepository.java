package com.twiggy.repository;

import com.twiggy.entity.Dish;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DishRepository extends JpaRepository<Dish, String> {

    /** Loads each dish with its restaurant in one query. */
    @Query("select d from Dish d join fetch d.restaurant order by d.id")
    List<Dish> findAllWithRestaurant();
}
