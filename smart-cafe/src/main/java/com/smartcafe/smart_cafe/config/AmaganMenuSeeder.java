package com.smartcafe.smart_cafe.config;

import com.smartcafe.smart_cafe.entity.Category;
import com.smartcafe.smart_cafe.entity.MenuItem;
import com.smartcafe.smart_cafe.repository.CategoryRepository;
import com.smartcafe.smart_cafe.repository.MenuItemRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class AmaganMenuSeeder {

    @Bean
    CommandLineRunner seedAmaganMenu(CategoryRepository categoryRepository,
                                     MenuItemRepository menuItemRepository) {
        return args -> {
            List<MenuItem> existingItems = menuItemRepository.findAll();

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "Sandwich Affair", 1, List.of(
                            item("Veg Creamie", 80, "VEG"),
                            item("Tandoori", 80, "VEG"),
                            item("Panner", 100, "VEG"),
                            item("Corn & Cheese", 100, "VEG"),
                            item("Chicken", 150, "NON_VEG")
                    ));

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "Bursty Burger", 2, List.of(
                            item("Farm Loaded", 100, "VEG"),
                            item("Aloo Paty", 60, "VEG"),
                            item("Panner", 80, "VEG"),
                            item("Chesse", 100, "VEG")
                    ));

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "Noodles", 3, List.of(
                            item("Vegetable", 90, "VEG"),
                            item("Corn & Mushroom", 100, "VEG"),
                            item("Panner", 100, "VEG"),
                            item("Chicken", 150, "NON_VEG")
                    ));

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "Friends Fries", 4, List.of(
                            item("Peri Peri Fries", 120, "VEG"),
                            item("Creamy Fries", 150, "VEG")
                    ));

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "Momo Shomo", 5, List.of(
                            item("Vegetable", 80, "VEG"),
                            item("Panner", 100, "VEG"),
                            item("Chilly", 180, "VEG"),
                            item("Chicken", 120, "NON_VEG"),
                            item("Creamy", 150, "VEG")
                    ));

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "My Love Maggie", 6, List.of(
                            item("Vegetable", 80, "VEG"),
                            item("Chesse", 100, "VEG"),
                            item("Panner", 100, "VEG"),
                            item("Makhana Masala Maggie", 80, "VEG")
                    ));

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "Thirsty", 7, List.of(
                            item("Tea", 30, "VEG"),
                            item("Masala Tea", 40, "VEG"),
                            item("Cappuccino", 80, "VEG"),
                            item("Cold coffee", 120, "VEG")
                    ));

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "Indian Starter", 8, List.of(
                            item("Chilly Panner", 200, "VEG"),
                            item("Chilly Mushroom", 200, "VEG"),
                            item("Chilly Potato", 200, "VEG"),
                            item("Chilly Chicken", 300, "NON_VEG"),
                            item("Honey Chilly Potato", 200, "VEG"),
                            item("Chicken 65", 300, "NON_VEG"),
                            item("Panner 65", 200, "VEG"),
                            item("Spring Roll", 100, "VEG")
                    ));

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "Mom's Kitchen", 9, List.of(
                            item("Aloo Paratha", 60, "VEG"),
                            item("Aloo pyaj Paratha", 60, "VEG"),
                            item("Panner Paratha", 80, "VEG"),
                            item("Gobi Paratha", 80, "VEG"),
                            item("Chesse Paratha", 80, "VEG"),
                            item("Egg Paratha", 80, "NON_VEG"),
                            item("Omelette", 60, "NON_VEG"),
                            item("Bread omelette", 80, "NON_VEG"),
                            item("Band maska", 50, "VEG"),
                            item("Butter toast", 50, "VEG"),
                            item("Plain Roti", 15, "VEG"),
                            item("Butter Roti", 20, "VEG"),
                            item("Steam Rice", 100, "VEG"),
                            item("Jeera Rice", 100, "VEG"),
                            item("Schezwan Rice", 200, "VEG"),
                            item("Fried Rice", 200, "VEG"),
                            item("Dal Makhani", 240, "VEG"),
                            item("Dal Tadka", 240, "VEG"),
                            item("Shahi Panner", 260, "VEG"),
                            item("Kadai Panner", 260, "VEG"),
                            item("Matter Panner", 240, "VEG"),
                            item("Panner Butter Masala", 260, "VEG"),
                            item("Mushroom Masala", 250, "VEG"),
                            item("Panner Bhujia", 260, "VEG"),
                            item("Panner tikka masala", 260, "VEG"),
                            item("Butter Chicken", 480, "NON_VEG"),
                            item("Kadai Chicken", 480, "NON_VEG"),
                            item("Chicken Masala", 480, "NON_VEG"),
                            item("Chicken tikka Masala", 480, "NON_VEG"),
                            item("Chicken curry", 480, "NON_VEG"),
                            item("Fish curry", 400, "NON_VEG"),
                            item("Egg curry", 200, "NON_VEG"),
                            item("Egg boil", 40, "NON_VEG"),
                            item("Manchurian", 200, "VEG")
                    ));

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "Soups", 10, List.of(
                            item("Vegetable", 100, "VEG"),
                            item("Lemon & coriander", 100, "VEG"),
                            item("Manchow", 100, "VEG"),
                            item("Mushroom", 100, "VEG"),
                            item("Corn", 100, "VEG"),
                            item("Chicken", 160, "NON_VEG")
                    ));

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "On your demand", 11, List.of(
                            item("Mushroom Duplex", 380, "VEG"),
                            item("Chilly Cauliflower", 200, "VEG"),
                            item("Onion Ring", 200, "VEG"),
                            item("Vegetable crispy", 200, "VEG"),
                            item("Chicken Fry", 200, "NON_VEG"),
                            item("Fish Fry", 200, "NON_VEG"),
                            item("Vegetable Roll", 100, "VEG"),
                            item("Panner Roll", 150, "VEG"),
                            item("Chicken Roll", 160, "NON_VEG"),
                            item("Masala papad", 120, "VEG"),
                            item("Crispy corn", 200, "VEG"),
                            item("Masala peanuts", 100, "VEG"),
                            item("Salted makhana", 120, "VEG"),
                            item("Crispy chilli baby corn", 200, "VEG"),
                            item("Corn chaat", 200, "VEG")
                    ));

            seedCategoryWithItems(categoryRepository, menuItemRepository, existingItems,
                    "Thali & Combo", 12, List.of(
                            item("Paratha Thali", 150, "VEG"),
                            item("Veg Thali", 150, "VEG"),
                            item("Delux Thali", 260, "VEG"),
                            item("Dal & Rice", 100, "VEG"),
                            item("Panner & Rice", 150, "VEG"),
                            item("Chicken thali", 200, "NON_VEG"),
                            item("Egg curry thali", 150, "NON_VEG"),
                            item("Mutton curry thali", 300, "NON_VEG"),
                            item("Fish thali", 200, "NON_VEG")
                    ));
        };
    }

    private void seedCategoryWithItems(CategoryRepository categoryRepository,
                                       MenuItemRepository menuItemRepository,
                                       List<MenuItem> existingItems,
                                       String categoryName,
                                       int displayOrder,
                                       List<SeedDish> dishes) {
        Category category = categoryRepository.findByNameIgnoreCase(categoryName)
                .orElseGet(() -> {
                    Category c = new Category();
                    c.setName(categoryName);
                    c.setDisplayOrder(displayOrder);
                    c.setActive(true);
                    return categoryRepository.save(c);
                });

        for (SeedDish dish : dishes) {
            boolean alreadyExists = existingItems.stream().anyMatch(m ->
                    m.getCategory() != null
                            && m.getCategory().getId() != null
                            && m.getCategory().getId().equals(category.getId())
                            && m.getName() != null
                            && m.getName().equalsIgnoreCase(dish.name())
            );
            if (!alreadyExists) {
                MenuItem menuItem = new MenuItem();
                menuItem.setCategory(category);
                menuItem.setName(dish.name());
                menuItem.setPrice(BigDecimal.valueOf(dish.price()));
                menuItem.setDietaryType(dish.dietaryType());
                menuItem.setPrepTimeMinutes(20);
                menuItem.setAvailable(true);
                menuItem.setOutOfStock(false);
                menuItemRepository.save(menuItem);
            }
        }
    }

    private SeedDish item(String name, int price, String dietaryType) {
        return new SeedDish(name, price, dietaryType);
    }

    private record SeedDish(String name, int price, String dietaryType) {}
}