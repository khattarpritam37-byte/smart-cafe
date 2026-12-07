package com.smartcafe.smart_cafe.controller;

import com.smartcafe.smart_cafe.entity.Category;
import com.smartcafe.smart_cafe.entity.MenuItem;
import com.smartcafe.smart_cafe.repository.CategoryRepository;
import com.smartcafe.smart_cafe.repository.MenuItemRepository;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@RestController
public class AdminProductController {

    private final MenuItemRepository menuItemRepository;
    private final CategoryRepository categoryRepository;

    public AdminProductController(MenuItemRepository menuItemRepository,
                                  CategoryRepository categoryRepository) {
        this.menuItemRepository = menuItemRepository;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping(value = "/admin/menu", produces = MediaType.TEXT_HTML_VALUE)
    public String adminMenuPage(@RequestParam(required = false) String msg,
                                @RequestParam(required = false) String err) {
        List<Category> categories = categoryRepository.findAllByOrderByDisplayOrderAscNameAsc();
        List<MenuItem> items = menuItemRepository.findAll();
        items.sort(Comparator.comparing(MenuItem::getId, Comparator.nullsLast(Comparator.naturalOrder())));

        StringBuilder catOptionsAdd = new StringBuilder();
        for (Category c : categories) {
            catOptionsAdd.append("<option value=\"").append(c.getId()).append("\">")
                    .append(esc(c.getName())).append("</option>");
        }

        StringBuilder rows = new StringBuilder();
        for (MenuItem item : items) {
            Long id = item.getId();
            String name = item.getName() != null ? item.getName() : "";
            String catName = (item.getCategory() != null && item.getCategory().getName() != null)
                    ? item.getCategory().getName() : "General";
            Long curCatId = (item.getCategory() != null) ? item.getCategory().getId() : null;
            String diet = item.getDietaryType() != null ? item.getDietaryType() : "VEG";
            BigDecimal price = item.getPrice() != null ? item.getPrice() : BigDecimal.ZERO;
            BigDecimal finalPrice = item.getFinalPrice() != null ? item.getFinalPrice() : price;
            boolean outStock = item.isOutOfStock();
            String imgUrl = item.getImageUrl() != null ? item.getImageUrl().trim() : "";

            StringBuilder catOptsRow = new StringBuilder();
            catOptsRow.append("<option value=\"\">-- Default --</option>");
            for (Category c : categories) {
                boolean sel = curCatId != null && curCatId.equals(c.getId());
                catOptsRow.append("<option value=\"").append(c.getId()).append("\"")
                        .append(sel ? " selected" : "").append(">")
                        .append(esc(c.getName())).append("</option>");
            }

            String thumb = !imgUrl.isBlank()
                    ? "<img src=\"" + esc(imgUrl) + "\" alt=\"" + esc(name) + "\" class=\"thumb\" onerror=\"this.style.display='none'\">"
                    : "<div class=\"thumb ph\">No Photo</div>";

            String searchAttr = esc((name + " " + catName + " " + diet).toLowerCase(Locale.ROOT));

            rows.append("<div class=\"item-card\" data-search=\"").append(searchAttr).append("\">")
                    .append("<div class=\"item-head\"><div class=\"head-l\">").append(thumb)
                    .append("<div><div class=\"item-cat\">").append(esc(catName)).append("</div>")
                    .append("<div class=\"item-name\">").append(esc(name)).append("</div>")
                    .append("<div class=\"item-sub\">₹").append(finalPrice)
                    .append(price.compareTo(finalPrice) > 0 ? " <span class=\"strike\">₹" + price + "</span>" : "")
                    .append(" &bull; ").append(esc(diet))
                    .append(outStock ? " &bull; <span class=\"bad\">Out of Stock</span>" : " &bull; <span class=\"good\">Available</span>")
                    .append("</div></div></div>")
                    .append("<form method=\"post\" action=\"/admin/menu/delete\" onsubmit=\"return confirm('Kya aap is product ko remove karna chahte hain?');\">")
                    .append("<input type=\"hidden\" name=\"id\" value=\"").append(id).append("\">")
                    .append("<button type=\"submit\" class=\"btn-del\">🗑️ Remove</button>")
                    .append("</form></div>")

                    .append("<form method=\"post\" action=\"/admin/menu/update\" enctype=\"multipart/form-data\" class=\"upd-grid\">")
                    .append("<input type=\"hidden\" name=\"id\" value=\"").append(id).append("\">")
                    .append("<div><label class=\"lbl\">Name</label><input class=\"in\" type=\"text\" name=\"name\" value=\"").append(esc(name)).append("\" required></div>")
                    .append("<div><label class=\"lbl\">Category</label><select class=\"in\" name=\"categoryId\">").append(catOptsRow).append("</select></div>")
                    .append("<div><label class=\"lbl\">Price (₹)</label><input class=\"in\" type=\"number\" step=\"0.01\" name=\"price\" value=\"").append(price).append("\" required></div>")
                    .append("<div><label class=\"lbl\">Offer Price (₹)</label><input class=\"in\" type=\"number\" step=\"0.01\" name=\"finalPrice\" value=\"").append(finalPrice).append("\"></div>")
                    .append("<div><label class=\"lbl\">Type</label><select class=\"in\" name=\"dietaryType\">")
                    .append("<option value=\"VEG\"").append("VEG".equalsIgnoreCase(diet) ? " selected" : "").append(">Veg</option>")
                    .append("<option value=\"NON_VEG\"").append("NON_VEG".equalsIgnoreCase(diet) ? " selected" : "").append(">Non-Veg</option>")
                    .append("</select></div>")
                    .append("<div><label class=\"lbl\">Stock</label><select class=\"in\" name=\"outOfStock\">")
                    .append("<option value=\"false\"").append(!outStock ? " selected" : "").append(">Available</option>")
                    .append("<option value=\"true\"").append(outStock ? " selected" : "").append(">Out of Stock</option>")
                    .append("</select></div>")
                    .append("<div class=\"span-2\"><label class=\"lbl\">Change / Add Image (optional)</label><input class=\"in\" type=\"file\" name=\"imageFile\" accept=\"image/*\"></div>")
                    .append("<div class=\"span-2 end\"><button type=\"submit\" class=\"btn-upd\">💾 Update Product</button></div>")
                    .append("</form></div>");
        }

        if (rows.length() == 0) {
            rows.append("<div class=\"empty\">Koi product nahi mila. Upar form se pehla product add karein.</div>");
        }

        String alertHtml = "";
        if ("added".equals(msg)) {
            alertHtml = "<div class=\"ok\">✅ Naya product add ho gaya!</div>";
        } else if ("updated".equals(msg)) {
            alertHtml = "<div class=\"ok\">✅ Product update ho gaya!</div>";
        } else if ("deleted".equals(msg)) {
            alertHtml = "<div class=\"ok\">✅ Product remove ho gaya!</div>";
        } else if ("1".equals(err)) {
            alertHtml = "<div class=\"err\">⚠️ Kripya sahi details bharein.</div>";
        }

        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
                + "<title>Admin — Manage Products</title><style>"
                + "*{box-sizing:border-box;}body{margin:0;font-family:'Segoe UI',Arial,sans-serif;background:#f5f1ea;color:#1c1917;padding-bottom:36px;scroll-behavior:smooth;}"
                + ".top{background:linear-gradient(135deg,#18110d,#3b2416);color:#fff;padding:16px;display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;}"
                + ".top-links{display:flex;gap:8px;flex-wrap:wrap;}"
                + ".top a{color:#fff;text-decoration:none;background:rgba(255,255,255,0.15);padding:7px 12px;border-radius:999px;font-size:12px;font-weight:700;}"
                + ".wrap{max-width:960px;margin:18px auto;padding:0 14px;}"
                + ".add-card{background:#fff;border:1px solid #e7e5e4;border-radius:18px;padding:16px;margin-bottom:20px;box-shadow:0 6px 18px rgba(28,20,16,0.05);}"
                + ".add-card h2{margin:0 0 10px;font-size:17px;}"
                + ".add-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;}"
                + ".lbl{display:block;font-size:11.5px;font-weight:700;color:#44403c;margin-bottom:3px;}"
                + ".in{width:100%;min-height:40px;padding:8px 10px;border-radius:10px;border:1px solid #d6d3d1;font-size:13.5px;background:#fff;}"
                + ".btn-add{margin-top:12px;background:#15803d;color:#fff;border:none;border-radius:999px;padding:10px 18px;font-size:14px;font-weight:800;cursor:pointer;}"
                + ".list-head{display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:12px;}"
                + ".list-head h2{margin:0;font-size:18px;}"
                + ".search-in{min-width:230px;max-width:320px;width:100%;padding:9px 14px;border-radius:999px;border:1px solid #d6d3d1;font-size:13.5px;background:#fff;}"
                + ".item-card{background:#fff;border:1px solid #e7e5e4;border-radius:18px;padding:14px;margin-bottom:12px;box-shadow:0 4px 14px rgba(28,20,16,0.04);}"
                + ".item-head{display:flex;justify-content:space-between;align-items:center;gap:10px;padding-bottom:10px;border-bottom:1px solid #f5f5f4;flex-wrap:wrap;}"
                + ".head-l{display:flex;align-items:center;gap:10px;}"
                + ".thumb{width:64px;height:54px;border-radius:10px;object-fit:cover;background:#f5f5f4;}"
                + ".thumb.ph{display:flex;align-items:center;justify-content:center;font-size:10px;font-weight:700;color:#78716c;border:1px dashed #d6d3d1;}"
                + ".item-cat{font-size:10px;font-weight:800;color:#b45309;text-transform:uppercase;}"
                + ".item-name{font-size:15.5px;font-weight:800;}.item-sub{font-size:12px;color:#57534e;margin-top:2px;}"
                + ".strike{text-decoration:line-through;color:#a8a29e;}.good{color:#15803d;font-weight:700;}.bad{color:#b91c1c;font-weight:700;}"
                + ".btn-del{background:#fef2f2;color:#b91c1c;border:1px solid #fecaca;border-radius:999px;padding:7px 12px;font-size:12px;font-weight:800;cursor:pointer;}"
                + ".upd-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin-top:10px;}"
                + ".span-2{grid-column:span 2;}.end{display:flex;justify-content:flex-end;align-items:flex-end;}"
                + ".btn-upd{background:#d97706;color:#1c1917;border:none;border-radius:999px;padding:9px 16px;font-size:13px;font-weight:800;cursor:pointer;}"
                + ".ok{background:#dcfce7;color:#166534;padding:10px 14px;border-radius:12px;font-weight:700;font-size:13px;margin-bottom:12px;}"
                + ".err{background:#fee2e2;color:#991b1b;padding:10px 14px;border-radius:12px;font-size:13px;font-weight:700;margin-bottom:12px;}"
                + ".empty{background:#fff;padding:24px;border-radius:14px;text-align:center;color:#78716c;}"
                + "@media(max-width:700px){.add-grid,.upd-grid{grid-template-columns:1fr 1fr;}}"
                + "@media(max-width:480px){.add-grid,.upd-grid{grid-template-columns:1fr;}.span-2{grid-column:span 1;}}"
                + "</style></head><body>"
                + "<header class=\"top\"><strong>🍽️ Admin — Products Manager</strong>"
                + "<div class=\"top-links\"><a href=\"#add-product\">Add products</a><a href=\"#all-products\">all products (" + items.size() + ")</a><a href=\"/menu\">Open Menu</a><a href=\"/admin/dashboard\">← Dashboard</a></div></header>"
                + "<main class=\"wrap\">" + alertHtml
                + "<section id=\"add-product\" class=\"add-card\"><h2>➕ Add products</h2>"
                + "<form method=\"post\" action=\"/admin/menu/add\" enctype=\"multipart/form-data\">"
                + "<div class=\"add-grid\">"
                + "<div><label class=\"lbl\">Product Name *</label><input class=\"in\" type=\"text\" name=\"name\" placeholder=\"e.g. Cheese Burst Pizza\" required></div>"
                + "<div><label class=\"lbl\">Category</label><select class=\"in\" name=\"categoryId\"><option value=\"\">-- Default --</option>" + catOptionsAdd + "</select></div>"
                + "<div><label class=\"lbl\">Price (₹) *</label><input class=\"in\" type=\"number\" step=\"0.01\" name=\"price\" placeholder=\"149\" required></div>"
                + "<div><label class=\"lbl\">Offer Price (₹)</label><input class=\"in\" type=\"number\" step=\"0.01\" name=\"finalPrice\" placeholder=\"Optional\"></div>"
                + "<div><label class=\"lbl\">Dietary Type</label><select class=\"in\" name=\"dietaryType\"><option value=\"VEG\">Veg</option><option value=\"NON_VEG\">Non-Veg</option></select></div>"
                + "<div><label class=\"lbl\">Image (optional)</label><input class=\"in\" type=\"file\" name=\"imageFile\" accept=\"image/*\"></div>"
                + "</div>"
                + "<button type=\"submit\" class=\"btn-add\">➕ Add Product</button>"
                + "</form></section>"

                + "<section id=\"all-products\">"
                + "<div class=\"list-head\"><h2>📦 all products (" + items.size() + ")</h2>"
                + "<input id=\"prodSearch\" class=\"search-in\" type=\"search\" placeholder=\"🔍 Search product or category...\"></div>"
                + "<div id=\"prodList\">" + rows + "</div>"
                + "</section>"
                + "</main>"
                + "<script>"
                + "const ps=document.getElementById('prodSearch');"
                + "if(ps){ps.addEventListener('input',()=>{const q=ps.value.toLowerCase().trim();"
                + "document.querySelectorAll('#prodList .item-card').forEach(c=>{const s=c.getAttribute('data-search')||'';"
                + "c.style.display=(!q||s.includes(q))?'':'none';});});}"
                + "</script></body></html>";
    }

    @PostMapping("/admin/menu/add")
    public RedirectView addProduct(@RequestParam String name,
                                   @RequestParam(required = false) Long categoryId,
                                   @RequestParam BigDecimal price,
                                   @RequestParam(required = false) BigDecimal finalPrice,
                                   @RequestParam(defaultValue = "VEG") String dietaryType,
                                   @RequestParam(value = "imageFile", required = false) MultipartFile imageFile) {
        if (name == null || name.isBlank() || price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            return new RedirectView("/admin/menu?err=1#add-product");
        }

        MenuItem item = new MenuItem();
        item.setName(name.trim());
        item.setPrice(price);
        item.setFinalPrice((finalPrice != null && finalPrice.compareTo(BigDecimal.ZERO) > 0) ? finalPrice : price);
        item.setDietaryType(dietaryType);
        item.setAvailable(true);
        item.setOutOfStock(false);
        attachCategory(item, categoryId);

        MenuItem saved = menuItemRepository.save(item);
        String savedImg = saveImageIfPresent(saved.getId(), imageFile);
        if (savedImg != null) {
            saved.setImageUrl(savedImg);
            menuItemRepository.save(saved);
        }
        return new RedirectView("/admin/menu?msg=added#all-products");
    }

    @PostMapping("/admin/menu/update")
    public RedirectView updateProduct(@RequestParam Long id,
                                      @RequestParam String name,
                                      @RequestParam(required = false) Long categoryId,
                                      @RequestParam BigDecimal price,
                                      @RequestParam(required = false) BigDecimal finalPrice,
                                      @RequestParam(defaultValue = "VEG") String dietaryType,
                                      @RequestParam(defaultValue = "false") boolean outOfStock,
                                      @RequestParam(value = "imageFile", required = false) MultipartFile imageFile) {
        Optional<MenuItem> opt = menuItemRepository.findById(id);
        if (opt.isEmpty() || name == null || name.isBlank() || price == null) {
            return new RedirectView("/admin/menu?err=1#all-products");
        }

        MenuItem item = opt.get();
        item.setName(name.trim());
        item.setPrice(price);
        item.setFinalPrice((finalPrice != null && finalPrice.compareTo(BigDecimal.ZERO) > 0) ? finalPrice : price);
        item.setDietaryType(dietaryType);
        item.setOutOfStock(outOfStock);
        item.setAvailable(!outOfStock);
        attachCategory(item, categoryId);

        String savedImg = saveImageIfPresent(item.getId(), imageFile);
        if (savedImg != null) {
            item.setImageUrl(savedImg);
        }

        menuItemRepository.save(item);
        return new RedirectView("/admin/menu?msg=updated#all-products");
    }

    @PostMapping("/admin/menu/delete")
    public RedirectView deleteProduct(@RequestParam Long id) {
        if (menuItemRepository.existsById(id)) {
            menuItemRepository.deleteById(id);
        }
        return new RedirectView("/admin/menu?msg=deleted#all-products");
    }

    private void attachCategory(MenuItem item, Long categoryId) {
        if (categoryId != null) {
            categoryRepository.findById(categoryId).ifPresent(item::setCategory);
        }
    }

    private String saveImageIfPresent(Long itemId, MultipartFile imageFile) {
        if (imageFile == null || imageFile.isEmpty()) {
            return null;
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
            Files.copy(imageFile.getInputStream(), targetDir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            return "/images/menu/" + filename;
        } catch (IOException e) {
            return null;
        }
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}