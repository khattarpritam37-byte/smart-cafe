package com.smartcafe.smart_cafe.controller;

import com.smartcafe.smart_cafe.entity.CafeTable;
import com.smartcafe.smart_cafe.entity.CafeUser;
import com.smartcafe.smart_cafe.entity.Category;
import com.smartcafe.smart_cafe.entity.CustomerOrder;
import com.smartcafe.smart_cafe.entity.MenuItem;
import com.smartcafe.smart_cafe.repository.CafeTableRepository;
import com.smartcafe.smart_cafe.repository.CafeUserRepository;
import com.smartcafe.smart_cafe.repository.CategoryRepository;
import com.smartcafe.smart_cafe.repository.CustomerOrderRepository;
import com.smartcafe.smart_cafe.repository.MenuItemRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@RestController
public class CustomerMenuController {

    private final CategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final CafeTableRepository cafeTableRepository;
    private final CustomerOrderRepository customerOrderRepository;
    private final CafeUserRepository cafeUserRepository;

    public CustomerMenuController(CategoryRepository categoryRepository,
                                  MenuItemRepository menuItemRepository,
                                  CafeTableRepository cafeTableRepository,
                                  CustomerOrderRepository customerOrderRepository,
                                  CafeUserRepository cafeUserRepository) {
        this.categoryRepository = categoryRepository;
        this.menuItemRepository = menuItemRepository;
        this.cafeTableRepository = cafeTableRepository;
        this.customerOrderRepository = customerOrderRepository;
        this.cafeUserRepository = cafeUserRepository;
    }

    private boolean isCurrentUserAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }

    @GetMapping(value = "/menu", produces = MediaType.TEXT_HTML_VALUE)
    public String customerMenu(@RequestParam(required = false) String table,
                               @RequestParam(required = false) String placed,
                               @RequestParam(required = false) String error,
                               HttpSession session) {
        String preselectedTable = (table != null && !table.isBlank()) ? table.trim() : "";
        String tableLabel = "Choose Table or Delivery";
        if (!preselectedTable.isBlank()) {
            CafeTable found = findMatchingTable(preselectedTable);
            tableLabel = (found != null && found.getTableNumber() != null)
                    ? found.getTableNumber()
                    : formatTableName(preselectedTable);
        }

        String loggedUserName = "";
        String loggedPhone = "";
        String loggedAddress = "";

        Object sessUserIdObj = session.getAttribute(CustomerAuthProfileController.SESSION_USER_ID);
        if (sessUserIdObj instanceof Long userId) {
            Optional<CafeUser> optUser = cafeUserRepository.findById(userId);
            if (optUser.isPresent()) {
                CafeUser u = optUser.get();
                loggedUserName = u.getFullName() != null ? u.getFullName().trim() : "";
                loggedPhone = u.getPhone() != null ? u.getPhone().trim() : "";
                loggedAddress = u.getDefaultAddress() != null ? u.getDefaultAddress().trim() : "";
            }
        }
        if (loggedUserName.isBlank()) {
            Object sessName = session.getAttribute(CustomerAuthProfileController.SESSION_USER_NAME);
            if (sessName != null) loggedUserName = sessName.toString().trim();
        }
        if (loggedPhone.isBlank()) {
            Object sessPhone = session.getAttribute(CustomerAuthProfileController.SESSION_USER_PHONE);
            if (sessPhone != null) loggedPhone = sessPhone.toString().trim();
        }

        boolean isLoggedIn = !loggedUserName.isBlank();
        String authHref = isLoggedIn
                ? "/menu/profile" + (!preselectedTable.isBlank() ? "?table=" + esc(preselectedTable) : "")
                : "/menu/auth" + (!preselectedTable.isBlank() ? "?table=" + esc(preselectedTable) : "");
        String authPillHtml = isLoggedIn
                ? "<a class=\"user-pill\" href=\"" + authHref + "\">👤 " + esc(loggedUserName) + "</a>"
                : "<a class=\"login-pill\" href=\"" + authHref + "\">👤 Login / Signup</a>";

        String drawerAdminItem = isCurrentUserAdmin()
                ? "<a class=\"nav-item\" href=\"/admin/dashboard\">⚙️ Admin Dashboard</a>"
                : "";

        List<CustomerOrder> allOrders = customerOrderRepository.findAll();
        allOrders.sort(Comparator.comparing(CustomerOrder::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));

        List<String> tableChoices = buildTableChoices();
        StringBuilder tableOptionsHtml = new StringBuilder();
        tableOptionsHtml.append("<option value=\"\">-- Select Table (1 to 10) --</option>");
        for (String tName : tableChoices) {
            boolean selected = !preselectedTable.isBlank()
                    && (tName.equalsIgnoreCase(preselectedTable)
                    || tName.equalsIgnoreCase(formatTableName(preselectedTable)));
            tableOptionsHtml.append("<option value=\"").append(esc(tName)).append("\"")
                    .append(selected ? " selected" : "").append(">")
                    .append(esc(tName)).append("</option>");
        }

        List<Category> categories = categoryRepository.findAllByOrderByDisplayOrderAscNameAsc();
        List<MenuItem> items = menuItemRepository.findAll();

        StringBuilder catTiles = new StringBuilder();
        catTiles.append("<button type=\"button\" class=\"cat-tile active\" data-cat=\"\">"
                + "<span class=\"cat-ico\">✨</span><span>All</span></button>");
        for (Category c : categories) {
            String cname = c.getName() != null ? c.getName() : "";
            catTiles.append("<button type=\"button\" class=\"cat-tile\" data-cat=\"")
                    .append(esc(cname.toLowerCase())).append("\">")
                    .append("<span class=\"cat-ico\">").append(categoryEmoji(cname)).append("</span>")
                    .append("<span>").append(esc(cname)).append("</span></button>");
        }

        StringBuilder cards = new StringBuilder();
        int idx = 0;
        for (MenuItem item : items) {
            String name = item.getName() != null ? item.getName() : "";
            String cat = (item.getCategory() != null && item.getCategory().getName() != null)
                    ? item.getCategory().getName() : "General";
            String diet = item.getDietaryType() != null ? item.getDietaryType().toUpperCase() : "VEG";
            BigDecimal origPrice = item.getPrice() != null ? item.getPrice() : BigDecimal.ZERO;
            BigDecimal finalPrice = (item.getFinalPrice() != null) ? item.getFinalPrice() : origPrice;
            boolean hasDiscount = origPrice.compareTo(finalPrice) > 0;
            boolean soldOut = item.isOutOfStock() || !item.isAvailable();
            String cardId = "k_" + (idx++);

            String imgHtml = (item.getImageUrl() != null && !item.getImageUrl().isBlank())
                    ? "<div class=\"img-box\"><img class=\"m-img\" src=\"" + esc(item.getImageUrl()) + "\" alt=\"" + esc(name) + "\" loading=\"lazy\" onerror=\"this.parentElement.innerHTML='<div class=\\'m-img ph\\'>☕ Amagan Café</div>'\">"
                    + (hasDiscount ? "<span class=\"save-tag\">Offer</span>" : "") + "</div>"
                    : "<div class=\"img-box\"><div class=\"m-img ph\">☕ Amagan Café</div>"
                    + (hasDiscount ? "<span class=\"save-tag\">Offer</span>" : "") + "</div>";

            String dBadge = "NON_VEG".equalsIgnoreCase(diet) ? "Non-Veg" : "Veg";
            String dClass = "NON_VEG".equalsIgnoreCase(diet) ? "diet nv" : "diet v";
            String searchData = esc((name + " " + cat + " " + diet).toLowerCase());

            String priceHtml = hasDiscount
                    ? "<div class=\"price-wrap\"><strong class=\"d-price\">₹" + finalPrice + "</strong><span class=\"o-price\">₹" + origPrice + "</span></div>"
                    : "<div class=\"price-wrap\"><strong class=\"d-price\">₹" + finalPrice + "</strong></div>";

            cards.append("<div class=\"dish-card\" data-s=\"").append(searchData)
                    .append("\" data-cat=\"").append(esc(cat.toLowerCase()))
                    .append("\" data-diet=\"").append(esc(diet)).append("\">")
                    .append(imgHtml)
                    .append("<div class=\"dish-body\">")
                    .append("<div><div class=\"d-cat\">").append(esc(cat)).append("</div>")
                    .append("<div class=\"d-title\">").append(esc(name)).append("</div></div>")
                    .append("<div class=\"dish-meta\">").append(priceHtml).append("<span class=\"").append(dClass).append("\">").append(dBadge).append("</span></div>");

            if (soldOut) {
                cards.append("<div class=\"sold-btn\">Out of Stock</div>");
            } else {
                cards.append("<div class=\"act-slot\" id=\"slot-").append(cardId).append("\">")
                        .append("<button type=\"button\" class=\"add-full\" onclick=\"addByKey('").append(cardId).append("')\">Add +</button>")
                        .append("</div>");
            }

            cards.append("</div></div>");
        }

        if (cards.length() == 0) {
            cards.append("<div class=\"empty-menu\">✨ Fresh dishes are being added to Amagan Café menu.</div>");
        }

        String trackingBanner = "";
        if (placed != null && !placed.isBlank()) {
            String code = placed.trim();
            CustomerOrder ord = allOrders.stream()
                    .filter(o -> code.equalsIgnoreCase(o.getOrderNumber()))
                    .findFirst()
                    .orElse(null);
            String st = (ord != null && ord.getOrderStatus() != null) ? ord.getOrderStatus().toUpperCase() : "PENDING";
            BigDecimal ordAmt = (ord != null && ord.getTotalAmount() != null) ? ord.getTotalAmount() : BigDecimal.ZERO;
            String paySt = (ord != null && ord.getPaymentStatus() != null) ? ord.getPaymentStatus() : "";
            String payTag = "COD_PENDING".equalsIgnoreCase(paySt)
                    ? "Cash on Delivery (COD)"
                    : ("UPI_PENDING".equalsIgnoreCase(paySt) ? "UPI / QR" : "Pay at Counter");
            String refreshHref = "/menu?" + (!preselectedTable.isBlank() ? "table=" + esc(preselectedTable) + "&" : "") + "placed=" + esc(code);
            String dedicatedTrackHref = "/menu/track?order=" + esc(code);

            int step = 1;
            if ("PREPARING".equals(st)) step = 2;
            else if ("READY".equals(st)) step = 3;
            else if ("COMPLETED".equals(st)) step = 4;

            trackingBanner = "<div class=\"track-card\">"
                    + "<div class=\"track-head\"><div><strong>🎉 Order " + esc(code) + "</strong> &bull; ₹" + ordAmt
                    + " <span class=\"pay-pill\">" + esc(payTag) + "</span></div>"
                    + "<div style=\"display:flex;gap:6px;flex-wrap:wrap;\">"
                    + "<a class=\"track-page-btn\" href=\"" + dedicatedTrackHref + "\">📍 Live Track Page</a>"
                    + "<a class=\"ref-btn\" href=\"" + refreshHref + "\">🔄 Refresh</a>"
                    + "</div></div>"
                    + "<div class=\"steps\">"
                    + "<span class=\"st " + (step >= 1 ? "done" : "") + "\">1. New Order</span>"
                    + "<span class=\"st " + (step >= 2 ? "done" : "") + "\">2. Preparing</span>"
                    + "<span class=\"st " + (step >= 3 ? "done" : "") + "\">3. Ready</span>"
                    + "<span class=\"st " + (step >= 4 ? "done" : "") + "\">4. Served</span>"
                    + "</div></div>";
        } else if ("1".equals(error)) {
            trackingBanner = "<div class=\"err-bar\">⚠️ Please add items and fill required table/phone or delivery details.</div>";
        }

        StringBuilder catalogJs = new StringBuilder("const CATALOG={");
        int cIdx = 0;
        for (MenuItem item : items) {
            String name = item.getName() != null ? item.getName() : "";
            BigDecimal price = (item.getFinalPrice() != null)
                    ? item.getFinalPrice()
                    : (item.getPrice() != null ? item.getPrice() : BigDecimal.ZERO);
            if (cIdx > 0) catalogJs.append(",");
            catalogJs.append("\"k_").append(cIdx++).append("\":{name:\"")
                    .append(escJs(name)).append("\",price:").append(price).append("}");
        }
        catalogJs.append("};");

        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, maximum-scale=1.0\"><title>Amagan Café — Good Food, Good Mood!</title><style>"
                + ":root{--bg:#f5f1ea;--card:#ffffff;--ink:#1c1917;--mut:#78716c;--espresso:#18110d;--amber:#f59e0b;--g2:#15803d;--gbg:#dcfce7;}"
                + "*{box-sizing:border-box;-webkit-tap-highlight-color:transparent;}body{margin:0;font-family:'Segoe UI',Arial,sans-serif;background:var(--bg);color:var(--ink);padding-bottom:125px;}"
                + ".hero{position:relative;min-height:315px;background:var(--espresso);color:#fff;overflow:hidden;display:flex;align-items:flex-end;border-bottom:3px solid rgba(245,158,11,0.5);}"
                + ".hero-bg{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;object-position:center 42%;filter:brightness(0.68);}"
                + ".hero-ov{position:absolute;inset:0;background:linear-gradient(180deg,rgba(18,12,8,0.68) 0%,rgba(18,12,8,0.34) 45%,rgba(18,12,8,0.94) 100%);}"
                + ".hero-in{position:relative;z-index:2;width:100%;max-width:980px;margin:0 auto;padding:16px 16px 24px;}"
                + ".top-bar{display:flex;justify-content:space-between;align-items:center;gap:10px;margin-bottom:12px;}"
                + ".brand{font-size:13px;letter-spacing:1.4px;font-weight:800;color:#fcd34d;text-transform:uppercase;background:rgba(0,0,0,0.48);backdrop-filter:blur(6px);padding:7px 13px;border-radius:999px;border:1px solid rgba(252,211,77,0.35);display:inline-flex;align-items:center;gap:6px;}"
                + ".ham-btn{width:40px;height:40px;border-radius:12px;border:1px solid rgba(255,255,255,0.25);background:rgba(0,0,0,0.52);color:#fff;font-size:20px;font-weight:700;cursor:pointer;display:inline-flex;align-items:center;justify-content:center;}"
                + ".sub-action-row{display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin-bottom:34px;}"
                + ".login-pill{text-decoration:none;background:#16a34a;color:#fff;padding:7px 14px;border-radius:999px;font-size:12.5px;font-weight:800;box-shadow:0 4px 12px rgba(22,163,74,0.35);}"
                + ".user-pill{text-decoration:none;background:#f0fdf4;color:#14532d;border:1.5px solid #86efac;padding:7px 14px;border-radius:999px;font-size:12.5px;font-weight:800;}"
                + ".tbl-pill{text-decoration:none;background:rgba(245,158,11,0.95);color:#1c1917;padding:7px 14px;border-radius:999px;font-size:12.5px;font-weight:800;}"
                + ".drawer-backdrop{position:fixed;inset:0;background:rgba(0,0,0,0.55);display:none;justify-content:flex-end;z-index:80;}.drawer-backdrop.open{display:flex;}"
                + ".drawer-panel{width:280px;max-width:85vw;height:100%;background:#18110d;color:#fff;padding:20px 16px;display:flex;flex-direction:column;gap:10px;box-shadow:-10px 0 30px rgba(0,0,0,0.45);}"
                + ".drawer-head{display:flex;justify-content:space-between;align-items:center;padding-bottom:12px;border-bottom:1px solid rgba(255,255,255,0.14);}"
                + ".drawer-head strong{color:#fcd34d;font-size:15px;}"
                + ".drawer-close{border:none;background:rgba(255,255,255,0.12);color:#fff;width:32px;height:32px;border-radius:9px;font-size:18px;cursor:pointer;}"
                + ".nav-item{text-decoration:none;color:#f5f5f4;padding:11px 13px;border-radius:12px;background:rgba(255,255,255,0.06);font-size:13.5px;font-weight:700;display:block;}"
                + ".nav-item:hover{background:rgba(245,158,11,0.2);color:#fde68a;}"
                + ".hero h1{margin:0 0 6px;font-size:30px;font-weight:800;line-height:1.15;text-shadow:0 2px 10px rgba(0,0,0,0.5);}"
                + ".hero p{margin:0 0 14px;font-size:13.5px;color:#f5f5f4;max-width:560px;line-height:1.45;}"
                + ".cta-row{display:flex;gap:10px;align-items:center;flex-wrap:wrap;}"
                + ".cta-order{background:var(--amber);color:#1c1917;text-decoration:none;padding:9px 17px;border-radius:999px;font-size:13px;font-weight:800;box-shadow:0 4px 14px rgba(245,158,11,0.38);}"
                + ".cta-track{background:rgba(255,255,255,0.15);color:#fff;text-decoration:none;padding:9px 14px;border-radius:999px;font-size:12.5px;font-weight:700;border:1px solid rgba(255,255,255,0.24);}"
                + ".cta-tag{font-size:12px;color:#fde68a;font-weight:700;}"
                + ".wrap{max-width:980px;margin:0 auto;padding:14px;}"
                + ".info-strip{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin-bottom:14px;}"
                + ".info-pill{background:#fff;border:1px solid #e7e5e4;border-radius:14px;padding:10px 12px;display:flex;align-items:center;gap:9px;box-shadow:0 4px 12px rgba(28,20,16,0.04);}"
                + ".info-ico{font-size:20px;}.info-pill strong{display:block;font-size:12.5px;color:var(--espresso);}.info-pill small{font-size:11px;color:var(--mut);}"
                + ".story-grid{display:grid;grid-template-columns:repeat(2,1fr);gap:12px;margin-bottom:16px;}"
                + ".story-card{position:relative;height:155px;border-radius:18px;overflow:hidden;background:#292524;box-shadow:0 6px 18px rgba(28,20,16,0.08);border:1px solid #e7e5e4;}"
                + ".story-card img{width:100%;height:100%;object-fit:cover;display:block;}"
                + ".story-ov{position:absolute;inset:0;background:linear-gradient(180deg,rgba(0,0,0,0.08) 25%,rgba(18,12,8,0.86) 100%);display:flex;flex-direction:column;justify-content:flex-end;padding:12px;color:#fff;}"
                + ".story-pill{align-self:flex-start;background:rgba(245,158,11,0.92);color:#1c1917;font-size:10px;font-weight:800;padding:2px 8px;border-radius:999px;text-transform:uppercase;margin-bottom:4px;}"
                + ".story-card strong{font-size:14px;line-height:1.25;}.story-card small{font-size:11px;color:#e7e5e4;margin-top:2px;}"
                + ".filter-bar{display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin-bottom:14px;}"
                + ".search{flex:1;min-width:220px;min-height:46px;padding:10px 18px;border-radius:999px;border:1px solid #d6d3d1;font-size:14px;background:#fff;box-shadow:0 4px 14px rgba(28,20,16,0.05);outline:none;}"
                + ".search:focus{border-color:var(--amber);}"
                + ".diet-tabs{display:flex;gap:6px;}"
                + ".d-tab{border:1.5px solid #e7e5e4;background:#fff;color:#44403c;padding:9px 13px;border-radius:999px;font-size:12px;font-weight:800;cursor:pointer;}"
                + ".d-tab.active{border-color:var(--espresso);background:var(--espresso);color:#fff;}"
                + ".sec-h{font-size:16px;font-weight:800;margin:4px 0 10px;color:var(--espresso);}"
                + ".cat-row{display:flex;gap:9px;overflow-x:auto;padding-bottom:8px;margin-bottom:16px;-webkit-overflow-scrolling:touch;}"
                + ".cat-tile{min-width:82px;background:#fff;border:1.5px solid #e7e5e4;border-radius:16px;padding:10px 8px;display:flex;flex-direction:column;align-items:center;gap:5px;cursor:pointer;font-size:12px;font-weight:700;color:var(--ink);flex-shrink:0;transition:transform 0.15s ease;}"
                + ".cat-tile:hover{transform:translateY(-2px);}"
                + ".cat-tile.active{border-color:var(--g2);background:#f0fdf4;color:#14532d;box-shadow:0 4px 12px rgba(21,128,61,0.12);}"
                + ".cat-ico{font-size:21px;line-height:1;}"
                + ".grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(180px,1fr));gap:13px;}"
                + ".dish-card{background:var(--card);border-radius:18px;overflow:hidden;border:1px solid #e7e5e4;display:flex;flex-direction:column;box-shadow:0 6px 16px rgba(28,20,16,0.05);transition:transform 0.18s ease,box-shadow 0.18s ease;}"
                + ".dish-card:hover{transform:translateY(-3px);box-shadow:0 12px 24px rgba(28,20,16,0.1);}"
                + ".img-box{position:relative;overflow:hidden;background:#f5f5f4;}"
                + ".m-img{width:100%;height:136px;object-fit:cover;display:block;}"
                + ".m-img.ph{display:flex;align-items:center;justify-content:center;background:linear-gradient(135deg,#f5f0e8,#e7dfd3);color:#57534e;font-weight:800;font-size:13px;}"
                + ".save-tag{position:absolute;top:8px;left:8px;background:#d97706;color:#fff;font-size:10px;font-weight:800;padding:3px 8px;border-radius:999px;text-transform:uppercase;}"
                + ".dish-body{padding:11px;display:flex;flex-direction:column;flex:1;justify-content:space-between;gap:9px;}"
                + ".d-cat{font-size:10px;font-weight:800;text-transform:uppercase;letter-spacing:0.7px;color:#b45309;margin-bottom:2px;}"
                + ".d-title{font-size:14.5px;font-weight:800;line-height:1.25;color:var(--espresso);}"
                + ".dish-meta{display:flex;justify-content:space-between;align-items:center;gap:6px;}"
                + ".price-wrap{display:flex;align-items:baseline;gap:5px;}.d-price{font-size:15.5px;font-weight:800;color:var(--ink);}.o-price{font-size:11.5px;color:var(--mut);text-decoration:line-through;}"
                + ".diet{font-size:10.5px;font-weight:700;padding:2px 7px;border-radius:999px;}.diet.v{background:var(--gbg);color:#166534;}.diet.nv{background:#fee2e2;color:#991b1b;}"
                + ".add-full{width:100%;background:var(--g2);color:#fff;border:none;border-radius:999px;padding:9px 12px;font-size:13px;font-weight:800;cursor:pointer;}"
                + ".step-full{width:100%;display:flex;justify-content:space-between;align-items:center;background:#f0fdf4;border:1.5px solid var(--g2);border-radius:999px;padding:3px 6px;}"
                + ".st-b{width:28px;height:28px;border-radius:50%;border:none;background:var(--g2);color:#fff;font-weight:800;cursor:pointer;}"
                + ".st-q{font-weight:800;font-size:14px;color:#14532d;}"
                + ".sold-btn{width:100%;text-align:center;background:#f5f5f4;color:#a8a29e;border-radius:999px;padding:8px;font-size:12px;font-weight:700;}"
                + ".empty-menu{grid-column:1/-1;background:#fff;border:1px dashed #d6d3d1;border-radius:16px;padding:28px;text-align:center;color:var(--mut);font-weight:600;}"
                + ".cafe-footer{margin-top:26px;background:linear-gradient(145deg,#18110d,#2a1c12);color:#e7e5e4;border-radius:22px;padding:22px 18px;border:1px solid rgba(251,191,36,0.22);box-shadow:0 12px 28px rgba(24,17,13,0.14);}"
                + ".footer-top{display:grid;grid-template-columns:1.2fr 1fr 1fr;gap:18px;padding-bottom:18px;border-bottom:1px solid rgba(255,255,255,0.12);}"
                + ".footer-brand strong{color:#fcd34d;font-size:18px;display:block;margin-bottom:6px;}"
                + ".footer-brand p{margin:0;color:#d6d3d1;font-size:12.5px;line-height:1.5;}"
                + ".footer-col h4{margin:0 0 10px;font-size:12px;letter-spacing:0.9px;text-transform:uppercase;color:#fbbf24;}"
                + ".contact-list{display:flex;flex-direction:column;gap:8px;}"
                + ".c-link{display:flex;align-items:center;gap:8px;text-decoration:none;color:#f5f5f4;font-size:13px;font-weight:600;background:rgba(255,255,255,0.06);padding:8px 11px;border-radius:12px;border:1px solid rgba(255,255,255,0.08);transition:background 0.15s ease;}"
                + ".c-link:hover{background:rgba(245,158,11,0.18);color:#fde68a;}"
                + ".social-row{display:flex;flex-direction:column;gap:8px;}"
                + ".soc-btn{display:flex;align-items:center;justify-content:space-between;text-decoration:none;color:#fff;font-size:13px;font-weight:700;padding:9px 12px;border-radius:12px;transition:transform 0.15s ease;}"
                + ".soc-btn:hover{transform:translateX(2px);}"
                + ".soc-ig{background:linear-gradient(135deg,#9333ea,#db2777,#f59e0b);}"
                + ".soc-fb{background:linear-gradient(135deg,#1d4ed8,#2563eb);}"
                + ".footer-bottom{display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;padding-top:14px;font-size:12px;color:#a8a29e;}"
                + ".f-links{display:flex;gap:8px;flex-wrap:wrap;}.f-links a{color:#f5f5f4;text-decoration:none;font-size:12px;font-weight:700;background:rgba(255,255,255,0.09);padding:6px 12px;border-radius:999px;}"
                + ".float-cart{position:fixed;left:12px;right:12px;bottom:12px;max-width:560px;margin:0 auto;background:var(--espresso);color:#fff;border:1px solid rgba(251,191,36,0.35);border-radius:20px;padding:12px 15px;box-shadow:0 12px 28px rgba(0,0,0,0.34);z-index:30;}"
                + ".fc-top{display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;}"
                + ".fc-btn{width:100%;background:var(--g2);color:#fff;border:none;border-radius:999px;padding:11px 14px;font-size:14px;font-weight:800;cursor:pointer;}"
                + ".sheet{position:fixed;inset:0;background:rgba(0,0,0,0.62);display:none;align-items:flex-end;justify-content:center;z-index:60;}.sheet.open{display:flex;}"
                + ".sheet-box{background:#fff;width:100%;max-width:540px;border-radius:22px 22px 0 0;padding:18px;max-height:92vh;overflow-y:auto;}"
                + ".c-item{display:flex;justify-content:space-between;align-items:center;gap:8px;padding:10px 0;border-bottom:1px solid #f5f5f4;font-size:14px;}"
                + ".qty-b{padding:4px 10px;margin:0 3px;border-radius:8px;border:1px solid #d6d3d1;background:#fafaf9;font-weight:800;cursor:pointer;}"
                + ".rm-b{padding:4px 8px;margin-left:4px;border-radius:8px;border:1px solid #fecaca;background:#fef2f2;color:#b91c1c;font-weight:700;cursor:pointer;}"
                + ".bill-box{background:#f0fdf4;border:1px solid #bbf7d0;border-radius:12px;padding:10px 12px;margin:10px 0;font-size:13px;}"
                + ".bill-row{display:flex;justify-content:space-between;margin:3px 0;}"
                + ".mode-switch{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin:10px 0 6px;}"
                + ".mode-btn{padding:10px;border-radius:12px;border:1.5px solid #d6d3d1;background:#fafaf9;font-size:13px;font-weight:800;cursor:pointer;color:#44403c;}"
                + ".mode-btn.active{border-color:var(--g2);background:#f0fdf4;color:#14532d;}"
                + ".sub-panel{background:#fafaf9;border:1px solid #e7e5e4;border-radius:14px;padding:10px;margin:8px 0;}"
                + ".f-lbl{display:block;font-size:11.5px;font-weight:700;color:#44403c;margin:4px 0 2px;}"
                + ".f-in{width:100%;min-height:44px;padding:9px 12px;border-radius:11px;border:1px solid #d6d3d1;margin:4px 0 8px;font-size:14px;background:#fff;}"
                + ".track-card{background:#fff;border:1.5px solid #86efac;border-radius:16px;padding:14px;margin-bottom:14px;box-shadow:0 4px 14px rgba(21,128,61,0.08);}"
                + ".track-head{display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:10px;font-size:13px;flex-wrap:wrap;}"
                + ".pay-pill{background:#fef3c7;color:#92400e;font-size:11px;font-weight:800;padding:2px 8px;border-radius:999px;margin-left:4px;}"
                + ".track-page-btn{text-decoration:none;background:#15803d;color:#fff;padding:6px 11px;border-radius:999px;font-size:12px;font-weight:700;}"
                + ".ref-btn{text-decoration:none;background:#f0fdf4;color:#166534;padding:6px 11px;border-radius:999px;font-size:12px;font-weight:700;}"
                + ".steps{display:grid;grid-template-columns:repeat(4,1fr);gap:6px;text-align:center;font-size:11px;font-weight:700;}"
                + ".st{background:#f5f5f4;color:#78716c;padding:7px 4px;border-radius:9px;}.st.done{background:var(--gbg);color:#166534;}"
                + ".err-bar{background:#fee2e2;color:#991b1b;padding:11px 14px;border-radius:12px;margin-bottom:14px;font-weight:700;font-size:13px;}"
                + "@media(max-width:720px){.footer-top{grid-template-columns:1fr;}}"
                + "@media(max-width:560px){.hero{min-height:275px;}.sub-action-row{margin-bottom:26px;}.hero h1{font-size:24px;}.info-strip{grid-template-columns:1fr;}.story-grid{grid-template-columns:1fr 1fr;gap:9px;}.story-card{height:136px;}.grid{grid-template-columns:repeat(2,1fr);gap:10px;}.m-img{height:115px;}}"
                + "</style></head><body>"
                + "<div class=\"drawer-backdrop\" id=\"navDrawer\" onclick=\"if(event.target===this)toggleDrawer(false)\">"
                + "<div class=\"drawer-panel\">"
                + "<div class=\"drawer-head\"><strong>☕ AMAGAN CAFÉ</strong><button type=\"button\" class=\"drawer-close\" onclick=\"toggleDrawer(false)\">&times;</button></div>"
                + "<a class=\"nav-item\" href=\"#menu-start\" onclick=\"toggleDrawer(false)\">🍽️ Browse Menu</a>"
                + "<a class=\"nav-item\" href=\"" + authHref + "\">👤 " + (isLoggedIn ? "My Profile (" + esc(loggedUserName) + ")" : "Login / Signup") + "</a>"
                + "<a class=\"nav-item\" href=\"/menu/track\">📍 Track Live Order</a>"
                + drawerAdminItem
                + "</div></div>"
                + "<header class=\"hero\">"
                + "<img class=\"hero-bg\" src=\"/images/cafe.jpg\" alt=\"Amagan Café\" onerror=\"this.style.display='none'\">"
                + "<div class=\"hero-ov\"></div>"
                + "<div class=\"hero-in\">"
                + "<div class=\"top-bar\"><span class=\"brand\">☕ AMAGAN CAFÉ</span>"
                + "<button type=\"button\" class=\"ham-btn\" aria-label=\"Open Menu\" onclick=\"toggleDrawer(true)\">&#9776;</button></div>"
                + "<div class=\"sub-action-row\">" + authPillHtml
                + "<a class=\"tbl-pill\" href=\"#order-sheet-trigger\" onclick=\"event.preventDefault();openSheet();\">🍽️ " + esc(tableLabel) + "</a></div>"
                + "<h1>Good Food, Good Mood!</h1>"
                + "<p>Warm lights, mountain breeze, and freshly cooked favourites served straight to your table or doorstep with Cash on Delivery.</p>"
                + "<div class=\"cta-row\"><a class=\"cta-order\" href=\"#menu-start\">Explore Menu ↓</a><a class=\"cta-track\" href=\"/menu/track\">📍 Track Order</a><span class=\"cta-tag\">Dine-In &bull; COD Delivery</span></div>"
                + "</div></header>"
                + "<main class=\"wrap\">"
                + trackingBanner
                + "<section class=\"info-strip\">"
                + "<div class=\"info-pill\"><span class=\"info-ico\">⚡</span><div><strong>Freshly Prepared</strong><small>Served hot in 15–20 mins</small></div></div>"
                + "<div class=\"info-pill\"><span class=\"info-ico\">💵</span><div><strong>COD &amp; UPI Available</strong><small>Cash on Delivery or Pay at Table</small></div></div>"
                + "<div class=\"info-pill\"><span class=\"info-ico\">🕙</span><div><strong>Open Daily</strong><small>10:00 AM – 10:30 PM</small></div></div>"
                + "</section>"
                + "<section class=\"story-grid\">"
                + "<div class=\"story-card\"><img src=\"/images/chef.jpg\" alt=\"Our Chef\" loading=\"lazy\" onerror=\"this.style.display='none'\"><div class=\"story-ov\"><span class=\"story-pill\">Live Kitchen</span><strong>Made Fresh by Our Chef</strong><small>Hot noodles, momos &amp; handcrafted bites</small></div></div>"
                + "<div class=\"story-card\"><img src=\"/images/pahad.jpg\" alt=\"Pahad View\" loading=\"lazy\" onerror=\"this.style.display='none'\"><div class=\"story-ov\"><span class=\"story-pill\">Pahad Vibes</span><strong>Clouds, Hills &amp; Coffee</strong><small>Sip warm brews with the mountain mist</small></div></div>"
                + "</section>"
                + "<div id=\"menu-start\"></div>"
                + "<div class=\"filter-bar\">"
                + "<input id=\"sIn\" class=\"search\" type=\"search\" placeholder=\"🔍 Search coffee, burger, pizza, momos, maggi...\">"
                + "<div class=\"diet-tabs\">"
                + "<button type=\"button\" class=\"d-tab active\" data-diet=\"\">All</button>"
                + "<button type=\"button\" class=\"d-tab\" data-diet=\"VEG\">🟢 Veg</button>"
                + "<button type=\"button\" class=\"d-tab\" data-diet=\"NON_VEG\">🔴 Non-Veg</button>"
                + "</div></div>"
                + "<div class=\"sec-h\">Explore Categories</div>"
                + "<div class=\"cat-row\" id=\"chips\">" + catTiles + "</div>"
                + "<div class=\"sec-h\">Signature &amp; Popular Picks</div>"
                + "<div class=\"grid\" id=\"grid\">" + cards + "</div>"
                + "<footer class=\"cafe-footer\">"
                + "<div class=\"footer-top\">"
                + "<div class=\"footer-brand\"><strong>☕ Amagan Café</strong><p>Freshly brewed coffee, hot snacks &amp; comforting meals served at your table or delivered to your doorstep with Cash on Delivery.</p></div>"
                + "<div class=\"footer-col\"><h4>Contact Us</h4><div class=\"contact-list\">"
                + "<a class=\"c-link\" href=\"tel:+919876543210\">📞 +91 98765 43210</a>"
                + "<a class=\"c-link\" href=\"mailto:hello@amagancafe.in\">✉️ hello@amagancafe.in</a>"
                + "</div></div>"
                + "<div class=\"footer-col\"><h4>Follow Us</h4><div class=\"social-row\">"
                + "<a class=\"soc-btn soc-ig\" href=\"https://instagram.com/amagancafe\" target=\"_blank\" rel=\"noopener\"><span>📸 Instagram Page</span><span>@amagancafe →</span></a>"
                + "<a class=\"soc-btn soc-fb\" href=\"https://facebook.com/amagancafe\" target=\"_blank\" rel=\"noopener\"><span>📘 Facebook Page</span><span>Amagan Café →</span></a>"
                + "</div></div>"
                + "</div>"
                + "<div class=\"footer-bottom\">"
                + "<span>© 2026 Amagan Café • All rights reserved</span>"
                + "<div class=\"f-links\"><a href=\"#menu-start\">Menu</a><a href=\"/menu/track\">Track Order</a><a href=\"" + authHref + "\">" + (isLoggedIn ? "Profile" : "Login / Signup") + "</a></div>"
                + "</div>"
                + "</footer>"
                + "</main>"
                + "<div class=\"float-cart\">"
                + "<div class=\"fc-top\"><div><strong>🛒 Your Tray</strong><br><small id=\"cCount\" style=\"color:#fde68a;\">0 items &bull; Tap below to order</small></div><strong id=\"cTotal\" style=\"font-size:20px;\">₹0</strong></div>"
                + "<button type=\"button\" class=\"fc-btn\" onclick=\"openSheet()\">View Tray &amp; Place Order</button>"
                + "</div>"

                + "<div class=\"sheet\" id=\"sheet\"><div class=\"sheet-box\">"
                + "<div style=\"display:flex;justify-content:space-between;align-items:center;\"><h3 style=\"margin:0;\">🛒 Your Order</h3><button type=\"button\" onclick=\"closeSheet()\" style=\"border:none;background:none;font-size:24px;cursor:pointer;\">&times;</button></div>"
                + "<div id=\"cList\" style=\"margin-top:8px;\"></div>"
                + "<div class=\"bill-box\" id=\"billBox\" style=\"display:none;\">"
                + "<div class=\"bill-row\"><span>Item Total</span><strong id=\"bSub\">₹0</strong></div>"
                + "<div class=\"bill-row\"><span>Delivery / Table Charge</span><strong style=\"color:#15803d;\">FREE</strong></div>"
                + "<div class=\"bill-row\" style=\"border-top:1px dashed #86efac;padding-top:5px;margin-top:5px;\"><strong>Grand Total</strong><strong id=\"bGrand\">₹0</strong></div>"
                + "</div>"
                + "<form method=\"post\" action=\"/menu/order\" onsubmit=\"return prepareOrder()\">"
                + "<input type=\"hidden\" id=\"orderTypeInput\" name=\"orderType\" value=\"AT_CAFE\">"
                + "<input type=\"hidden\" name=\"tableToken\" value=\"" + esc(preselectedTable) + "\">"
                + "<input type=\"hidden\" id=\"summaryInput\" name=\"summary\">"
                + "<input type=\"hidden\" id=\"totalInput\" name=\"totalAmount\">"
                + "<div class=\"mode-switch\">"
                + "<button type=\"button\" id=\"btnCafe\" class=\"mode-btn active\" onclick=\"setMode('AT_CAFE')\">🪑 At Café (Table)</button>"
                + "<button type=\"button\" id=\"btnDelivery\" class=\"mode-btn\" onclick=\"setMode('DELIVERY')\">🛵 Delivery (COD)</button>"
                + "</div>"
                + "<div id=\"cafeFields\" class=\"sub-panel\">"
                + "<label class=\"f-lbl\">Kaun si Table par laana hai? *</label>"
                + "<select id=\"tableSelect\" name=\"selectedTable\" class=\"f-in\">" + tableOptionsHtml + "</select>"
                + "<label class=\"f-lbl\">Your Phone Number *</label>"
                + "<input type=\"tel\" id=\"cafePhone\" name=\"cafePhone\" value=\"" + esc(loggedPhone) + "\" class=\"f-in\" placeholder=\"📱 10-digit Mobile Number\">"
                + "<label class=\"f-lbl\">Your Name (optional)</label>"
                + "<input type=\"text\" name=\"cafeGuestName\" value=\"" + esc(loggedUserName) + "\" class=\"f-in\" placeholder=\"👤 Name\">"
                + "</div>"
                + "<div id=\"deliveryFields\" class=\"sub-panel\" style=\"display:none;\">"
                + "<label class=\"f-lbl\">Your Phone Number *</label>"
                + "<input type=\"tel\" id=\"deliveryPhone\" name=\"deliveryPhone\" value=\"" + esc(loggedPhone) + "\" class=\"f-in\" placeholder=\"📱 10-digit Mobile Number\">"
                + "<label class=\"f-lbl\">Delivery Address / Jagah *</label>"
                + "<input type=\"text\" id=\"deliveryAddress\" name=\"deliveryAddress\" value=\"" + esc(loggedAddress) + "\" class=\"f-in\" placeholder=\"🏠 House/Flat No., Street, Landmark\">"
                + "<label class=\"f-lbl\">Area / Colony / Sector *</label>"
                + "<input type=\"text\" id=\"deliveryArea\" name=\"deliveryArea\" class=\"f-in\" placeholder=\"📍 Area / Locality\">"
                + "<label class=\"f-lbl\">Your Name (optional)</label>"
                + "<input type=\"text\" name=\"deliveryGuestName\" value=\"" + esc(loggedUserName) + "\" class=\"f-in\" placeholder=\"👤 Name\">"
                + "</div>"
                + "<input type=\"text\" name=\"instructions\" class=\"f-in\" placeholder=\"📝 Taste Note (e.g. Less spicy, extra cheese)\">"
                + "<label class=\"f-lbl\">Payment Method *</label>"
                + "<select id=\"paymentSelect\" name=\"paymentMode\" class=\"f-in\">"
                + "<option value=\"COD\">💵 Cash on Delivery (COD)</option>"
                + "<option value=\"PAY_AT_COUNTER\" selected>🏪 Pay at Counter / Cash</option>"
                + "<option value=\"UPI_AT_TABLE\">📱 UPI / QR Scan</option>"
                + "</select>"
                + "<button type=\"submit\" class=\"fc-btn\" style=\"margin-top:6px;\">✅ Confirm Order</button>"
                + "</form></div></div>"

                + "<script>"
                + catalogJs
                + "const cart={};let activeCat='';let activeDiet='';let orderMode='AT_CAFE';"
                + "function toggleDrawer(open){const d=document.getElementById('navDrawer');if(!d)return;d.classList.toggle('open',Boolean(open));}"
                + "function setMode(m){orderMode=m;document.getElementById('orderTypeInput').value=m;"
                + "document.getElementById('btnCafe').classList.toggle('active',m==='AT_CAFE');"
                + "document.getElementById('btnDelivery').classList.toggle('active',m==='DELIVERY');"
                + "document.getElementById('cafeFields').style.display=(m==='AT_CAFE')?'block':'none';"
                + "document.getElementById('deliveryFields').style.display=(m==='DELIVERY')?'block':'none';"
                + "const paySel=document.getElementById('paymentSelect');"
                + "if(paySel){paySel.value=(m==='DELIVERY')?'COD':'PAY_AT_COUNTER';}}"
                + "function addByKey(k){const item=CATALOG[k];if(!item)return;if(!cart[k])cart[k]={key:k,name:item.name,price:Number(item.price),qty:0};cart[k].qty+=1;syncAll();}"
                + "function chgByKey(k,d){if(!cart[k])return;cart[k].qty+=d;if(cart[k].qty<=0)delete cart[k];syncAll();}"
                + "function remByKey(k){delete cart[k];syncAll();}"
                + "function syncCardSlots(){Object.keys(CATALOG).forEach(k=>{const slot=document.getElementById('slot-'+k);if(!slot)return;const entry=cart[k];if(entry&&entry.qty>0){slot.innerHTML='<div class=\"step-full\"><button type=\"button\" class=\"st-b\" onclick=\"chgByKey(\\''+k+'\\',-1)\">−</button><span class=\"st-q\">'+entry.qty+'</span><button type=\"button\" class=\"st-b\" onclick=\"chgByKey(\\''+k+'\\',1)\">+</button></div>';}else{slot.innerHTML='<button type=\"button\" class=\"add-full\" onclick=\"addByKey(\\''+k+'\\')\">Add +</button>';}});}"
                + "function renderCart(){const vals=Object.values(cart);let q=0,t=0;let html='';"
                + "vals.forEach(x=>{q+=x.qty;t+=x.price*x.qty;html+='<div class=\"c-item\"><div><strong>'+x.name+'</strong><br><small>₹'+x.price+' &times; '+x.qty+' = ₹'+(x.price*x.qty)+'</small></div><div><button type=\"button\" class=\"qty-b\" onclick=\"chgByKey(\\''+x.key+'\\',-1)\">−</button><strong>'+x.qty+'</strong><button type=\"button\" class=\"qty-b\" onclick=\"chgByKey(\\''+x.key+'\\',1)\">+</button><button type=\"button\" class=\"rm-b\" onclick=\"remByKey(\\''+x.key+'\\')\">🗑️</button></div></div>';});"
                + "if(!html)html='<p style=\"color:#78716c;\">🛒 Your tray is empty. Tap Add + on any dish.</p>';"
                + "document.getElementById('cList').innerHTML=html;"
                + "const billBox=document.getElementById('billBox');"
                + "if(billBox){billBox.style.display=q>0?'block':'none';document.getElementById('bSub').textContent='₹'+t;document.getElementById('bGrand').textContent='₹'+t;}"
                + "document.getElementById('cCount').textContent=q+(q===1?' item':' items')+' • Ready to order';"
                + "document.getElementById('cTotal').textContent='₹'+t;}"
                + "function syncAll(){syncCardSlots();renderCart();}"
                + "function openSheet(){renderCart();document.getElementById('sheet').classList.add('open');}"
                + "function closeSheet(){document.getElementById('sheet').classList.remove('open');}"
                + "function prepareOrder(){const vals=Object.values(cart);if(!vals.length){alert('Please add at least one item!');return false;}"
                + "if(orderMode==='AT_CAFE'){"
                + "const tbl=document.getElementById('tableSelect').value.trim();"
                + "const ph=document.getElementById('cafePhone').value.trim();"
                + "if(!tbl){alert('Please select which table to serve at (Table 1 to 10)!');return false;}"
                + "if(!ph){alert('Please enter your phone number!');return false;}"
                + "}else{"
                + "const ph=document.getElementById('deliveryPhone').value.trim();"
                + "const addr=document.getElementById('deliveryAddress').value.trim();"
                + "const area=document.getElementById('deliveryArea').value.trim();"
                + "if(!ph||!addr||!area){alert('Please enter phone number, delivery address/jagah, and area!');return false;}"
                + "}"
                + "let tot=0,parts=[];vals.forEach(x=>{tot+=x.price*x.qty;parts.push(x.name+' × '+x.qty);});"
                + "document.getElementById('summaryInput').value=parts.join(', ');document.getElementById('totalInput').value=tot;return true;}"
                + "const sIn=document.getElementById('sIn'),cards=Array.from(document.querySelectorAll('.dish-card'));"
                + "function filterMenu(){const q=(sIn.value||'').toLowerCase().trim();cards.forEach(c=>{const okS=!q||(c.getAttribute('data-s')||'').includes(q);const okC=!activeCat||(c.getAttribute('data-cat')||'')===activeCat;const okD=!activeDiet||(c.getAttribute('data-diet')||'')===activeDiet;c.style.display=(okS&&okC&&okD)?'':'none';});}"
                + "sIn.addEventListener('input',filterMenu);"
                + "document.querySelectorAll('#chips .cat-tile').forEach(b=>{b.addEventListener('click',()=>{document.querySelectorAll('#chips .cat-tile').forEach(x=>x.classList.remove('active'));b.classList.add('active');activeCat=b.getAttribute('data-cat')||'';filterMenu();});});"
                + "document.querySelectorAll('.d-tab').forEach(b=>{b.addEventListener('click',()=>{document.querySelectorAll('.d-tab').forEach(x=>x.classList.remove('active'));b.classList.add('active');activeDiet=b.getAttribute('data-diet')||'';filterMenu();});});"
                + "syncAll();"
                + "</script></body></html>";
    }

    @GetMapping(value = "/menu/track", produces = MediaType.TEXT_HTML_VALUE)
    public String trackOrderPage(@RequestParam(required = false) String order,
                                 @RequestParam(required = false) String phone,
                                 HttpSession session) {
        String cleanOrder = (order != null) ? order.trim() : "";
        String cleanPhone = normalizePhone(phone);
        if (cleanPhone.isBlank()) {
            Object sessPhone = session.getAttribute(CustomerAuthProfileController.SESSION_USER_PHONE);
            if (sessPhone != null) cleanPhone = normalizePhone(sessPhone.toString());
        }

        List<CustomerOrder> allOrders = customerOrderRepository.findAll();
        allOrders.sort(Comparator.comparing(CustomerOrder::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));

        List<CustomerOrder> matched = new ArrayList<>();
        for (CustomerOrder o : allOrders) {
            boolean byCode = !cleanOrder.isBlank()
                    && o.getOrderNumber() != null
                    && cleanOrder.equalsIgnoreCase(o.getOrderNumber().trim());
            boolean byPh = !cleanPhone.isBlank()
                    && o.getCustomerPhone() != null
                    && normalizePhone(o.getCustomerPhone()).equals(cleanPhone);
            if (byCode || byPh) {
                matched.add(o);
            }
        }

        StringBuilder cardsHtml = new StringBuilder();
        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd MMM, hh:mm a");

        for (CustomerOrder o : matched) {
            String code = o.getOrderNumber() != null ? o.getOrderNumber() : ("#" + o.getId());
            String st = o.getOrderStatus() != null ? o.getOrderStatus().trim().toUpperCase() : "PENDING";
            BigDecimal amt = o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO;
            String details = o.getSpecialInstructions() != null ? o.getSpecialInstructions() : "";
            String created = o.getCreatedAt() != null ? o.getCreatedAt().format(fmt) : "";

            int step = 1;
            String statusHeadline = "Order Received — Waiting for Kitchen";
            if ("PREPARING".equals(st)) {
                step = 2;
                statusHeadline = "Chef is Preparing Your Order";
            } else if ("READY".equals(st)) {
                step = 3;
                statusHeadline = "Order is Ready to Serve / Dispatch!";
            } else if ("COMPLETED".equals(st)) {
                step = 4;
                statusHeadline = "Order Completed — Enjoy Your Meal!";
            } else if ("CANCELLED".equals(st)) {
                step = 0;
                statusHeadline = "Order Cancelled";
            }

            cardsHtml.append("<div class=\"t-card\">")
                    .append("<div class=\"t-top\"><div><div class=\"t-code\">").append(esc(code)).append("</div>")
                    .append("<div class=\"t-time\">").append(esc(created)).append("</div></div>")
                    .append("<div class=\"t-amt\">₹").append(amt).append("</div></div>")
                    .append("<div class=\"t-msg\">").append(esc(statusHeadline)).append("</div>")
                    .append("<div class=\"t-steps\">")
                    .append("<div class=\"t-st ").append(step >= 1 ? "on" : "").append("\">1. New</div>")
                    .append("<div class=\"t-st ").append(step >= 2 ? "on" : "").append("\">2. Preparing</div>")
                    .append("<div class=\"t-st ").append(step >= 3 ? "on" : "").append("\">3. Ready</div>")
                    .append("<div class=\"t-st ").append(step >= 4 ? "on" : "").append("\">4. Served</div>")
                    .append("</div>")
                    .append("<div class=\"t-meta\">").append(esc(details)).append("</div>")
                    .append("</div>");
        }

        if (cardsHtml.length() == 0) {
            String msg = (cleanOrder.isBlank() && cleanPhone.isBlank())
                    ? "Upar apna <strong>Order ID</strong> (e.g. <code>AMG-...</code>) ya <strong>10-digit Mobile Number</strong> daal kar Track karein."
                    : "Is Order ID ya Mobile Number ke liye koi order nahi mila.";
            cardsHtml.append("<div class=\"empty-box\">").append(msg).append("</div>");
        }

        String selfRefreshUrl = "/menu/track?order=" + esc(cleanOrder) + "&phone=" + esc(cleanPhone);
        String trackDashLink = isCurrentUserAdmin() ? "<a href=\"/admin/dashboard\">Dashboard</a>" : "";

        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
                + "<meta http-equiv=\"refresh\" content=\"10\"><title>Amagan Café — Live Order Tracker</title><style>"
                + "*{box-sizing:border-box;}body{margin:0;font-family:'Segoe UI',Arial,sans-serif;background:#f5f1ea;color:#1c1917;padding-bottom:32px;}"
                + ".top{background:linear-gradient(135deg,#18110d,#3b2416);color:#fff;padding:18px 16px;}"
                + ".top-in{max-width:720px;margin:0 auto;display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;}"
                + ".top h1{margin:4px 0 0;font-size:22px;}.sub{font-size:12px;color:#fcd34d;font-weight:700;}"
                + ".links{display:flex;gap:8px;flex-wrap:wrap;}.links a{text-decoration:none;color:#fff;background:rgba(255,255,255,0.14);padding:7px 12px;border-radius:999px;font-size:12px;font-weight:700;}"
                + ".wrap{max-width:720px;margin:0 auto;padding:14px;}"
                + ".search-box{background:#fff;border:1px solid #e7e5e4;border-radius:16px;padding:14px;margin-bottom:14px;box-shadow:0 4px 14px rgba(0,0,0,0.04);}"
                + ".f-row{display:grid;grid-template-columns:1fr 1fr;gap:10px;}"
                + ".in{width:100%;min-height:44px;padding:9px 12px;border-radius:11px;border:1px solid #d6d3d1;font-size:14px;}"
                + ".act-row{display:flex;gap:8px;margin-top:10px;}"
                + ".btn-go{flex:1;background:#15803d;color:#fff;border:none;border-radius:999px;padding:10px 14px;font-size:14px;font-weight:800;cursor:pointer;}"
                + ".btn-ref{text-decoration:none;background:#f0fdf4;color:#166534;border:1px solid #86efac;border-radius:999px;padding:10px 14px;font-size:13px;font-weight:700;display:inline-flex;align-items:center;}"
                + ".t-card{background:#fff;border:1px solid #e7e5e4;border-radius:18px;padding:15px;margin-bottom:12px;box-shadow:0 6px 18px rgba(28,20,16,0.05);}"
                + ".t-top{display:flex;justify-content:space-between;align-items:flex-start;gap:10px;}"
                + ".t-code{font-size:17px;font-weight:800;color:#18110d;}.t-time{font-size:12px;color:#78716c;margin-top:2px;}.t-amt{font-size:18px;font-weight:800;color:#15803d;}"
                + ".t-msg{margin:10px 0;font-size:13.5px;font-weight:700;color:#b45309;}"
                + ".t-steps{display:grid;grid-template-columns:repeat(4,1fr);gap:6px;margin:10px 0;}"
                + ".t-st{background:#f5f5f4;color:#78716c;padding:8px 4px;border-radius:10px;text-align:center;font-size:11.5px;font-weight:800;}"
                + ".t-st.on{background:#dcfce7;color:#166534;}"
                + ".t-meta{font-size:12px;color:#57534e;background:#fafaf9;padding:9px 11px;border-radius:11px;border:1px solid #f5f5f4;margin-top:8px;}"
                + ".empty-box{background:#fff;border:1px dashed #d6d3d1;border-radius:16px;padding:24px;text-align:center;color:#78716c;font-size:13.5px;}"
                + "@media(max-width:540px){.f-row{grid-template-columns:1fr;}}"
                + "</style></head><body>"
                + "<header class=\"top\"><div class=\"top-in\"><div><div class=\"sub\">☕ AMAGAN CAFÉ &bull; LIVE TRACKER</div><h1>Track Your Order</h1></div>"
                + "<div class=\"links\"><a href=\"/menu\">← Back to Menu</a>" + trackDashLink + "</div></div></header>"
                + "<main class=\"wrap\">"
                + "<form method=\"get\" action=\"/menu/track\" class=\"search-box\">"
                + "<div class=\"f-row\">"
                + "<input class=\"in\" type=\"text\" name=\"order\" value=\"" + esc(cleanOrder) + "\" placeholder=\"🔖 Order ID (e.g. AMG-25A191)\">"
                + "<input class=\"in\" type=\"tel\" name=\"phone\" value=\"" + esc(cleanPhone) + "\" placeholder=\"📱 Mobile Number (10 digits)\">"
                + "</div>"
                + "<div class=\"act-row\"><button type=\"submit\" class=\"btn-go\">🔍 Track Order</button><a class=\"btn-ref\" href=\"" + selfRefreshUrl + "\">🔄 Refresh</a></div>"
                + "</form>"
                + cardsHtml
                + "</main></body></html>";
    }

    @PostMapping("/menu/order")
    public RedirectView placeOrder(@RequestParam(required = false) String orderType,
                                   @RequestParam(required = false) String tableToken,
                                   @RequestParam(required = false) String selectedTable,
                                   @RequestParam(required = false) String cafePhone,
                                   @RequestParam(required = false) String cafeGuestName,
                                   @RequestParam(required = false) String deliveryPhone,
                                   @RequestParam(required = false) String deliveryAddress,
                                   @RequestParam(required = false) String deliveryArea,
                                   @RequestParam(required = false) String deliveryGuestName,
                                   @RequestParam(required = false) String instructions,
                                   @RequestParam(required = false) String paymentMode,
                                   @RequestParam(required = false) String totalAmount,
                                   @RequestParam(required = false) String summary) {
        String cleanedAmt = (totalAmount != null) ? totalAmount.replaceAll("[^0-9.]", "").trim() : "";
        BigDecimal amt = BigDecimal.ZERO;
        if (!cleanedAmt.isBlank()) {
            try {
                amt = new BigDecimal(cleanedAmt);
            } catch (NumberFormatException ignored) {
                amt = BigDecimal.ZERO;
            }
        }

        boolean isDelivery = "DELIVERY".equalsIgnoreCase(orderType);
        String phoneRaw = isDelivery ? deliveryPhone : cafePhone;
        String phone = normalizePhone(phoneRaw);
        if (phone.length() > 24) {
            phone = phone.substring(0, 24);
        }

        String chosenTable = (selectedTable != null && !selectedTable.isBlank())
                ? selectedTable.trim()
                : ((tableToken != null && !tableToken.isBlank()) ? formatTableName(tableToken.trim()) : "");

        String addr = (deliveryAddress != null) ? deliveryAddress.trim() : "";
        String area = (deliveryArea != null) ? deliveryArea.trim() : "";

        if (amt.compareTo(BigDecimal.ZERO) <= 0 || phone.isBlank()
                || (!isDelivery && chosenTable.isBlank())
                || (isDelivery && (addr.isBlank() || area.isBlank()))) {
            String qs = (tableToken != null && !tableToken.isBlank()) ? "?table=" + tableToken + "&error=1" : "?error=1";
            return new RedirectView("/menu" + qs);
        }

        String rawName = isDelivery ? deliveryGuestName : cafeGuestName;
        String guest = (rawName != null && !rawName.isBlank()) ? rawName.trim() : (isDelivery ? "Delivery Guest" : "Guest");
        if (guest.length() > 95) {
            guest = guest.substring(0, 95);
        }

        CafeTable resolvedTable = resolveOrCreateTable(isDelivery ? "DELIVERY" : chosenTable);

        String modeLabel = isDelivery
                ? "Mode: DELIVERY | Addr: " + addr + ", Area: " + area + " | Phone: " + phone
                : "Mode: AT_CAFE (" + chosenTable + ") | Phone: " + phone;

        String itemsPart = (summary != null && !summary.isBlank()) ? "Items: " + summary.trim() : "";
        String notePart = (instructions != null && !instructions.isBlank()) ? " | Note: " + instructions.trim() : "";
        String payNormalized = (paymentMode != null) ? paymentMode.trim().toUpperCase() : "PAY_AT_COUNTER";
        String payPart;
        String payStatus;
        if ("COD".equals(payNormalized)) {
            payPart = " | Pay: Cash on Delivery (COD)";
            payStatus = "COD_PENDING";
        } else if ("UPI_AT_TABLE".equals(payNormalized)) {
            payPart = " | Pay: UPI / QR";
            payStatus = "UPI_PENDING";
        } else {
            payPart = " | Pay: Cash / Counter";
            payStatus = "UNPAID";
        }

        String combinedNotes = (modeLabel + (itemsPart.isBlank() ? "" : " | " + itemsPart) + notePart + payPart).trim();
        if (combinedNotes.length() > 295) {
            combinedNotes = combinedNotes.substring(0, 295);
        }

        String code = "AMG-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        CustomerOrder order = new CustomerOrder();
        order.setOrderNumber(code);
        order.setCafeTable(resolvedTable);
        order.setCustomerName(guest);
        order.setCustomerPhone(phone);
        order.setSpecialInstructions(combinedNotes);
        order.setOrderStatus("PENDING");
        order.setPaymentStatus(payStatus);
        order.setTotalAmount(amt);
        order.setCreatedAt(LocalDateTime.now());
        customerOrderRepository.save(order);

        String qs = (tableToken != null && !tableToken.isBlank())
                ? "?table=" + tableToken + "&placed=" + code
                : "?placed=" + code;
        return new RedirectView("/menu" + qs);
    }

    private String normalizePhone(String raw) {
        if (raw == null) return "";
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.length() > 10 && digits.startsWith("91")) {
            digits = digits.substring(digits.length() - 10);
        }
        return digits;
    }

    private List<String> buildTableChoices() {
        Set<String> set = new LinkedHashSet<>();
        for (int i = 1; i <= 10; i++) {
            set.add("Table " + i);
        }
        for (CafeTable t : cafeTableRepository.findAll()) {
            try {
                Object val = t.getClass().getMethod("getTableNumber").invoke(t);
                if (val != null && !val.toString().isBlank()) {
                    String s = val.toString().trim();
                    if (!"DELIVERY".equalsIgnoreCase(s)) {
                        set.add(formatTableName(s));
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return new ArrayList<>(set);
    }

    private String formatTableName(String raw) {
        String s = raw.trim();
        if (s.matches("\\d+")) {
            return "Table " + s;
        }
        if (s.toUpperCase().startsWith("T") && s.substring(1).matches("\\d+")) {
            return "Table " + Integer.parseInt(s.substring(1));
        }
        return s;
    }

    private CafeTable findMatchingTable(String token) {
        String formatted = formatTableName(token);
        return cafeTableRepository.findAll().stream()
                .filter(t -> {
                    boolean qrMatch = token.equalsIgnoreCase(t.getQrCodeToken()) || formatted.equalsIgnoreCase(t.getQrCodeToken());
                    boolean numMatch = t.getTableNumber() != null
                            && (token.equalsIgnoreCase(t.getTableNumber()) || formatted.equalsIgnoreCase(t.getTableNumber()));
                    return qrMatch || numMatch;
                })
                .findFirst()
                .orElse(null);
    }

    private CafeTable resolveOrCreateTable(String label) {
        String cleanLabel = (label != null && !label.isBlank()) ? label.trim() : "Table 1";
        CafeTable matched = findMatchingTable(cleanLabel);
        if (matched != null) {
            return matched;
        }
        CafeTable created = new CafeTable();
        try {
            created.getClass().getMethod("setTableNumber", String.class).invoke(created, cleanLabel);
        } catch (Exception ignored) {
        }
        try {
            created.getClass().getMethod("setQrCodeToken", String.class).invoke(created, cleanLabel);
        } catch (Exception ignored) {
        }
        try {
            created.getClass().getMethod("setCapacity", Integer.class).invoke(created, 4);
        } catch (Exception ignored) {
        }
        try {
            created.getClass().getMethod("setStatus", String.class).invoke(created, "AVAILABLE");
        } catch (Exception ignored) {
        }
        return cafeTableRepository.save(created);
    }

    private String categoryEmoji(String name) {
        String n = name.toLowerCase();
        if (n.contains("burger")) return "🍔";
        if (n.contains("pizza")) return "🍕";
        if (n.contains("momo")) return "🥟";
        if (n.contains("coffee") || n.contains("tea") || n.contains("drink")) return "☕";
        if (n.contains("fries") || n.contains("snack")) return "🍟";
        if (n.contains("sandwich")) return "🥪";
        if (n.contains("dessert") || n.contains("cake")) return "🍰";
        return "🍽️";
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private String escJs(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("'", "\\'").replace("\"", "\\\"");
    }
}