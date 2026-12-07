package com.smartcafe.smart_cafe.repository;

import com.smartcafe.smart_cafe.entity.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {
    List<MenuItem> findByCategoryIdOrderByNameAsc(Long categoryId);
    List<MenuItem> findByAvailableTrueAndOutOfStockFalseOrderByNameAsc();
}