package com.smartcafe.smart_cafe.service;

import com.smartcafe.smart_cafe.entity.Category;
import com.smartcafe.smart_cafe.repository.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class CategorySeeder {

    @Bean
    public CommandLineRunner seedCategories(CategoryRepository categoryRepository) {
        return args -> {
            List<String> initialCategories = List.of(
                    "Sandwich Affair",
                    "Burger",
                    "Noodles",
                    "Friends Fries",
                    "Momo Shomo",
                    "My Love Maggie",
                    "Thirsty",
                    "Indian Starter",
                    "Mom's Kitchen",
                    "Soups",
                    "On Your Demand",
                    "Thali & Combo"
            );

            int order = 1;
            for (String name : initialCategories) {
                if (categoryRepository.findByNameIgnoreCase(name).isEmpty()) {
                    Category category = new Category();
                    category.setName(name);
                    category.setDescription(name + " specials");
                    category.setDisplayOrder(order);
                    category.setActive(true);
                    categoryRepository.save(category);
                }
                order++;
            }
        };
    }
}