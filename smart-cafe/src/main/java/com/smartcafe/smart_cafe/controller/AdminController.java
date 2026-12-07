package com.smartcafe.smart_cafe.controller;

import com.smartcafe.smart_cafe.entity.Category;
import com.smartcafe.smart_cafe.entity.MenuItem;
import com.smartcafe.smart_cafe.repository.CategoryRepository;
import com.smartcafe.smart_cafe.repository.MenuItemRepository;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.view.RedirectView;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@RestController
public class AdminController {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".webp");

    private final CategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;

    public AdminController(CategoryRepository categoryRepository,
                           MenuItemRepository menuItemRepository) {
        this.categoryRepository = categoryRepository;
        this.menuItemRepository = menuItemRepository;
    }

    @RequestMapping("/")
    public RedirectView rootToAdminDashboard() {
        return new RedirectView("/admin/dashboard");
    }

    @PostMapping(value = "/admin/menu-items", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public RedirectView addMenuItem(@RequestParam String name,
                                    @RequestParam Long categoryId,
                                    @RequestParam BigDecimal price,
                                    @RequestParam(defaultValue = "VEG") String dietaryType,
                                    @RequestParam(required = false) MultipartFile imageFile) {
        if (name == null || name.isBlank() || price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            return new RedirectView("/admin/menu?status=error");
        }
        Category category = categoryRepository.findById(categoryId).orElse(null);
        if (category == null) {
            return new RedirectView("/admin/menu?status=error");
        }

        String savedImageUrl = null;
        if (imageFile != null && !imageFile.isEmpty()) {
            String ext = extractAllowedExtension(imageFile.getOriginalFilename());
            if (ext == null) {
                return new RedirectView("/admin/menu?status=error");
            }
            try {
                Path uploadDir = Paths.get("uploads", "menu-images");
                Files.createDirectories(uploadDir);
                String fileName = UUID.randomUUID() + ext;
                Path targetPath = uploadDir.resolve(fileName);
                Files.copy(imageFile.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
                savedImageUrl = "/uploads/menu-images/" + fileName;
            } catch (IOException e) {
                return new RedirectView("/admin/menu?status=error");
            }
        }

        MenuItem item = new MenuItem();
        item.setName(name.trim());
        item.setCategory(category);
        item.setPrice(price);
        item.setDietaryType(dietaryType);
        item.setImageUrl(savedImageUrl);
        item.setAvailable(true);
        item.setOutOfStock(false);
        menuItemRepository.save(item);

        return new RedirectView("/admin/menu?status=added");
    }

    private String extractAllowedExtension(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return null;
        }
        String ext = originalFilename.substring(originalFilename.lastIndexOf('.')).toLowerCase();
        return ALLOWED_EXTENSIONS.contains(ext) ? ext : null;
    }
}