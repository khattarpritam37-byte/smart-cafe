package com.smartcafe.smart_cafe.repository;

import com.smartcafe.smart_cafe.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByOrderByDisplayOrderAscNameAsc();
    List<Category> findByActiveTrueOrderByDisplayOrderAscNameAsc();
    Optional<Category> findByNameIgnoreCase(String name);
}