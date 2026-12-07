package com.smartcafe.smart_cafe.controller;

import com.smartcafe.smart_cafe.entity.MenuItem;
import com.smartcafe.smart_cafe.repository.MenuItemRepository;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.view.RedirectView;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@RestController
public class AdminMenuImageController {

    private final MenuItemRepository menuItemRepository;

    public AdminMenuImageController(MenuItemRepository menuItemRepository) {
        this.menuItemRepository = menuItemRepository;
    }

    @GetMapping(value = "/admin/menu-images", produces = MediaType.TEXT_HTML_VALUE)
    public String imageManagerPage(@RequestParam(required = false) String updated,
                                   @RequestParam(required = false) String error) {
        List<MenuItem> items = menuItemRepository.findAll();
        items.sort(Comparator.comparing(MenuItem::getId, Comparator.nullsLast(Comparator.naturalOrder())));

        StringBuilder rows = new StringBuilder();
        for (MenuItem item : items) {
            String name = item.getName() != null ? item.getName() : "Item";
            String cat = (item.getCategory() != null && item.getCategory().getName() != null)
                    ? item.getCategory().getName() : "Menu";
            String imgUrl = item.getImageUrl() != null ? item.getImageUrl().trim() : "";

            String thumb = !imgUrl.isBlank()
                    ? "<img src=\"" + esc(imgUrl) + "\" alt=\"" + esc(name) + "\" class=\"thumb\" onerror=\"this.style.display='none'\">"
                    : "<div class=\"thumb empty\">No Image</div>";

            rows.append("<div class=\"row\">")
                    .append("<div class=\"left\">").append(thumb)
                    .append("<div><div class=\"cat\">").append(esc(cat)).append("</div>")
                    .append("<div class=\"title\">").append(esc(name)).append("</div>")
                    .append("<div class=\"url\">").append(!imgUrl.isBlank() ? esc(imgUrl) : "Image add nahi hui hai").append("</div></div></div>")
                    .append("<form method=\"post\" action=\"/admin/menu/upload-image\" enctype=\"multipart/form-data\" class=\"up-form\">")
                    .append("<input type=\"hidden\" name=\"itemId\" value=\"").append(item.getId()).append("\">")
                    .append("<input type=\"file\" name=\"imageFile\" accept=\"image/*\" required class=\"f-in\">")
                    .append("<button type=\"submit\" class=\"btn\">📷 Add Image</button>")
                    .append("</form></div>");
        }

        if (rows.length() == 0) {
            rows.append("<div class=\"empty-box\">Menu mein abhi koi item nahi hai.</div>");
        }

        String banner = "";
        if ("1".equals(updated)) {
            banner = "<div class=\"ok\">✅ Image add ho gayi! /menu par refresh karke dekh sakte hain.</div>";
        } else if ("1".equals(error)) {
            banner = "<div class=\"err\">⚠️ Kripya ek valid image file select karein.</div>";
        }

        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
                + "<title>Admin — Add Menu Item Images</title><style>"
                + "*{box-sizing:border-box;}body{margin:0;font-family:'Segoe UI',Arial,sans-serif;background:#f5f1ea;color:#1c1917;padding-bottom:30px;}"
                + ".top{background:linear-gradient(135deg,#18110d,#3b2416);color:#fff;padding:16px;display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;}"
                + ".top a{color:#fff;text-decoration:none;background:rgba(255,255,255,0.15);padding:7px 12px;border-radius:999px;font-size:12px;font-weight:700;}"
                + ".wrap{max-width:860px;margin:18px auto;padding:0 14px;}"
                + ".row{background:#fff;border:1px solid #e7e5e4;border-radius:16px;padding:12px;margin-bottom:10px;display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;box-shadow:0 4px 12px rgba(28,20,16,0.04);}"
                + ".left{display:flex;align-items:center;gap:12px;}"
                + ".thumb{width:76px;height:64px;border-radius:12px;object-fit:cover;background:#f5f5f4;}"
                + ".thumb.empty{display:flex;align-items:center;justify-content:center;font-size:11px;font-weight:700;color:#78716c;border:1px dashed #d6d3d1;}"
                + ".cat{font-size:10px;font-weight:800;color:#b45309;text-transform:uppercase;}.title{font-size:15px;font-weight:800;}.url{font-size:11px;color:#78716c;margin-top:2px;}"
                + ".up-form{display:flex;align-items:center;gap:8px;flex-wrap:wrap;}.f-in{max-width:210px;font-size:12px;}"
                + ".btn{background:#15803d;color:#fff;border:none;border-radius:999px;padding:9px 14px;font-size:12.5px;font-weight:800;cursor:pointer;}"
                + ".ok{background:#dcfce7;color:#166534;padding:10px 14px;border-radius:12px;font-weight:700;font-size:13px;margin-bottom:12px;}"
                + ".err{background:#fee2e2;color:#991b1b;padding:10px 14px;border-radius:12px;font-size:13px;font-weight:700;margin-bottom:12px;}"
                + ".empty-box{background:#fff;padding:24px;border-radius:14px;text-align:center;color:#78716c;}"
                + "</style></head><body>"
                + "<header class=\"top\"><strong>📷 Admin — Add Item Images</strong>"
                + "<div style=\"display:flex;gap:8px;\"><a href=\"/menu\">View Menu (/menu)</a><a href=\"/admin/dashboard\">← Dashboard</a></div></header>"
                + "<main class=\"wrap\">" + banner + rows + "</main></body></html>";
    }

    @PostMapping("/admin/menu/upload-image")
    public RedirectView uploadMenuImage(@RequestParam Long itemId,
                                        @RequestParam("imageFile") MultipartFile imageFile) {
        if (imageFile == null || imageFile.isEmpty()) {
            return new RedirectView("/admin/menu-images?error=1");
        }

        Optional<MenuItem> opt = menuItemRepository.findById(itemId);
        if (opt.isEmpty()) {
            return new RedirectView("/admin/menu-images?error=1");
        }

        String original = imageFile.getOriginalFilename() != null ? imageFile.getOriginalFilename() : "dish.jpg";
        String ext = ".jpg";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) {
            String rawExt = original.substring(dot).toLowerCase(Locale.ROOT);
            if (rawExt.matches("\\.(jpg|jpeg|png|webp|gif)")) {
                ext = rawExt;
            }
        }

        String filename = "item-" + itemId + "-" + UUID.randomUUID().toString().substring(0, 6) + ext;
        Path targetDir = Paths.get("uploads/menu").toAbsolutePath().normalize();

        try {
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(filename);
            Files.copy(imageFile.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);

            MenuItem item = opt.get();
            item.setImageUrl("/images/menu/" + filename);
            menuItemRepository.save(item);
            return new RedirectView("/admin/menu-images?updated=1");
        } catch (IOException e) {
            return new RedirectView("/admin/menu-images?error=1");
        }
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}