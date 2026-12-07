package com.smartcafe.smart_cafe.controller;

import com.smartcafe.smart_cafe.entity.Category;
import com.smartcafe.smart_cafe.entity.MenuItem;
import com.smartcafe.smart_cafe.repository.CafeTableRepository;
import com.smartcafe.smart_cafe.repository.CategoryRepository;
import com.smartcafe.smart_cafe.repository.CustomerOrderRepository;
import com.smartcafe.smart_cafe.repository.MenuItemRepository;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
public class AdminController {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".webp");

    private final CategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final CafeTableRepository cafeTableRepository;
    private final CustomerOrderRepository customerOrderRepository;

    public AdminController(CategoryRepository categoryRepository,
                           MenuItemRepository menuItemRepository,
                           CafeTableRepository cafeTableRepository,
                           CustomerOrderRepository customerOrderRepository) {
        this.categoryRepository = categoryRepository;
        this.menuItemRepository = menuItemRepository;
        this.cafeTableRepository = cafeTableRepository;
        this.customerOrderRepository = customerOrderRepository;
    }

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String adminDashboard(Authentication authentication,
                                 @RequestParam(defaultValue = "dashboard") String tab,
                                 @RequestParam(required = false) String status) {
        String adminName = (authentication != null) ? authentication.getName() : "Admin";

        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);

        BigDecimal todaySales = customerOrderRepository
                .findByCreatedAtBetweenOrderByCreatedAtDesc(startOfDay, endOfDay)
                .stream()
                .filter(o -> "PAID".equalsIgnoreCase(o.getPaymentStatus()))
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long pendingOrders = customerOrderRepository.findByOrderStatusOrderByCreatedAtDesc("PENDING").size();
        long menuItemsCount = menuItemRepository.count();
        long activeTablesCount = cafeTableRepository.findByActiveTrueOrderByTableNumberAsc().size();

        List<Category> categories = categoryRepository.findAllByOrderByDisplayOrderAscNameAsc();
        List<MenuItem> menuItems = menuItemRepository.findAll();

        String activeTab = switch (tab) {
            case "menu", "tables", "orders" -> tab;
            default -> "dashboard";
        };

        StringBuilder categoryOptions = new StringBuilder();
        StringBuilder filterCategoryOptions = new StringBuilder();
        for (Category c : categories) {
            String safeName = escapeHtml(c.getName());
            categoryOptions.append("<option value=\"").append(c.getId()).append("\">")
                    .append(safeName).append("</option>");
            filterCategoryOptions.append("<option value=\"").append(safeName.toLowerCase()).append("\">")
                    .append(safeName).append("</option>");
        }

        StringBuilder menuRows = new StringBuilder();
        for (MenuItem item : menuItems) {
            String itemName = item.getName() != null ? item.getName() : "";
            String catName = (item.getCategory() != null && item.getCategory().getName() != null)
                    ? item.getCategory().getName() : "General";
            String diet = item.getDietaryType() != null ? item.getDietaryType() : "VEG";

            String thumbHtml = (item.getImageUrl() != null && !item.getImageUrl().isBlank())
                    ? "<img class=\"thumb\" src=\"" + escapeHtml(item.getImageUrl()) + "\" alt=\"" + escapeHtml(itemName) + "\">"
                    : "<div class=\"thumb-placeholder\">No Img</div>";

            String badgeClass = "NON_VEG".equalsIgnoreCase(diet) ? "badge nonveg" : "badge veg";
            String searchBlob = escapeHtml((itemName + " " + catName + " " + diet).toLowerCase());

            menuRows.append("<tr class=\"menu-row\" data-search=\"").append(searchBlob).append("\">")
                    .append("<td data-label=\"Photo\">").append(thumbHtml).append("</td>")
                    .append("<td data-label=\"Dish\"><div class=\"dish-title\">").append(escapeHtml(itemName)).append("</div><div class=\"dish-sub\">Prep: ").append(item.getPrepTimeMinutes()).append(" mins</div></td>")
                    .append("<td data-label=\"Category\"><span class=\"cat-pill\">").append(escapeHtml(catName)).append("</span></td>")
                    .append("<td data-label=\"Price\"><strong class=\"price-tag\">₹").append(item.getFinalPrice()).append("</strong></td>")
                    .append("<td data-label=\"Type\"><span class=\"").append(badgeClass).append("\">").append(escapeHtml(diet)).append("</span></td>")
                    .append("</tr>");
        }

        String banner = "";
        if ("added".equals(status)) {
            banner = "<div class=\"alert\">Menu item and image saved successfully!</div>";
        } else if ("error".equals(status)) {
            banner = "<div class=\"alert err\">Please check item details or upload a valid PNG/JPG/WEBP image.</div>";
        }

        String rightPanelHtml;
        if ("menu".equals(activeTab)) {
            rightPanelHtml = "<div class=\"panel-header\">"
                    + "<div><h2>Menu &amp; Dish Studio</h2><p>Search dishes fast, filter by category, and add photos easily on phone or desktop.</p></div>"
                    + "<span class=\"pill-count\">" + menuItems.size() + " Items &bull; " + categories.size() + " Categories</span>"
                    + "</div>"
                    + banner
                    + "<div class=\"card\">"
                    + "<h3>Add Menu Item</h3>"
                    + "<form method=\"post\" action=\"/admin/menu-items\" enctype=\"multipart/form-data\">"
                    + "<div class=\"form-grid\">"
                    + "<input type=\"text\" name=\"name\" placeholder=\"Item Name (e.g. Peri Peri Fries)\" required>"
                    + "<select name=\"categoryId\" required>"
                    + "<option value=\"\">Select Category</option>"
                    + categoryOptions
                    + "</select>"
                    + "<input type=\"number\" step=\"0.01\" min=\"1\" name=\"price\" placeholder=\"Price (₹)\" required>"
                    + "<select name=\"dietaryType\">"
                    + "<option value=\"VEG\">VEG</option>"
                    + "<option value=\"NON_VEG\">NON_VEG</option>"
                    + "</select>"
                    + "<input type=\"file\" name=\"imageFile\" accept=\".png,.jpg,.jpeg,.webp,image/*\">"
                    + "<button type=\"submit\" class=\"btn-primary\">+ Save Item</button>"
                    + "</div>"
                    + "</form>"
                    + "</div>"
                    + "<div class=\"card\">"
                    + "<div class=\"toolbar\">"
                    + "<input id=\"menuSearch\" type=\"search\" class=\"search-input\" placeholder=\"Search dish name, category, veg/non-veg...\">"
                    + "<select id=\"categoryFilter\" class=\"filter-select\">"
                    + "<option value=\"\">All Categories</option>"
                    + filterCategoryOptions
                    + "</select>"
                    + "<select id=\"pageSizeSelect\" class=\"size-select\">"
                    + "<option value=\"10\" selected>10 / page</option>"
                    + "<option value=\"20\">20 / page</option>"
                    + "<option value=\"9999\">All Items</option>"
                    + "</select>"
                    + "</div>"
                    + "<div class=\"table-wrap\">"
                    + "<table>"
                    + "<thead><tr><th>Photo</th><th>Dish</th><th>Category</th><th>Price</th><th>Type</th></tr></thead>"
                    + "<tbody id=\"menuTableBody\">"
                    + (menuRows.length() > 0 ? menuRows.toString() : "<tr><td colspan='5'>No items added yet.</td></tr>")
                    + "</tbody>"
                    + "</table>"
                    + "</div>"
                    + "<div id=\"emptySearchMsg\" class=\"empty-state\" style=\"display:none;\">Koi matching item nahi mila. Search ya filter clear karke dekho.</div>"
                    + "<div class=\"pagination-bar\" id=\"paginationBar\">"
                    + "<span id=\"pageInfo\" class=\"muted\"></span>"
                    + "<div class=\"page-btns\">"
                    + "<button type=\"button\" id=\"prevPageBtn\" class=\"btn-secondary\">Prev</button>"
                    + "<button type=\"button\" id=\"nextPageBtn\" class=\"btn-secondary\">Next</button>"
                    + "</div>"
                    + "</div>"
                    + "</div>"
                    + "<script>"
                    + "(function(){"
                    + "const searchInput=document.getElementById('menuSearch');"
                    + "const catSelect=document.getElementById('categoryFilter');"
                    + "const sizeSelect=document.getElementById('pageSizeSelect');"
                    + "const rows=Array.from(document.querySelectorAll('#menuTableBody .menu-row'));"
                    + "const emptyMsg=document.getElementById('emptySearchMsg');"
                    + "const pageInfo=document.getElementById('pageInfo');"
                    + "const prevBtn=document.getElementById('prevPageBtn');"
                    + "const nextBtn=document.getElementById('nextPageBtn');"
                    + "let currentPage=1;"
                    + "function render(){"
                    + "const q=(searchInput.value||'').trim().toLowerCase();"
                    + "const cat=(catSelect.value||'').trim().toLowerCase();"
                    + "const pageSize=parseInt(sizeSelect.value,10)||10;"
                    + "const filtered=rows.filter(r=>{"
                    + "const blob=r.getAttribute('data-search')||'';"
                    + "const matchQ=!q||blob.includes(q);"
                    + "const matchCat=!cat||blob.includes(cat);"
                    + "return matchQ&&matchCat;"
                    + "});"
                    + "rows.forEach(r=>r.style.display='none');"
                    + "if(filtered.length===0){"
                    + "emptyMsg.style.display='block';"
                    + "pageInfo.textContent='Showing 0 items';"
                    + "prevBtn.disabled=true;nextBtn.disabled=true;"
                    + "return;"
                    + "}"
                    + "emptyMsg.style.display='none';"
                    + "const totalPages=Math.max(1,Math.ceil(filtered.length/pageSize));"
                    + "if(currentPage>totalPages)currentPage=totalPages;"
                    + "const start=(currentPage-1)*pageSize;"
                    + "const end=Math.min(start+pageSize,filtered.length);"
                    + "for(let i=start;i<end;i++){filtered[i].style.display='';}"
                    + "pageInfo.textContent='Showing '+(start+1)+'-'+end+' of '+filtered.length+' items (Page '+currentPage+'/'+totalPages+')';"
                    + "prevBtn.disabled=currentPage<=1;"
                    + "nextBtn.disabled=currentPage>=totalPages;"
                    + "}"
                    + "searchInput.addEventListener('input',()=>{currentPage=1;render();});"
                    + "catSelect.addEventListener('change',()=>{currentPage=1;render();});"
                    + "sizeSelect.addEventListener('change',()=>{currentPage=1;render();});"
                    + "prevBtn.addEventListener('click',()=>{if(currentPage>1){currentPage--;render();}});"
                    + "nextBtn.addEventListener('click',()=>{currentPage++;render();});"
                    + "render();"
                    + "})();"
                    + "</script>";
        } else if ("tables".equals(activeTab)) {
            rightPanelHtml = "<div class=\"panel-header\">"
                    + "<div><h2>QR Tables</h2><p>Manage café tables and generate QR menu links.</p></div>"
                    + "</div>"
                    + "<div class=\"card\">"
                    + "<h3>QR Tables Workspace</h3>"
                    + "<p class=\"muted\" style=\"margin-bottom:14px;\">Active Tables right now: <strong>" + activeTablesCount + "</strong></p>"
                    + "<a class=\"btn-primary\" style=\"display:inline-block;text-decoration:none;\" href=\"/admin/tables\">Open QR Tables Manager &rarr;</a>"
                    + "</div>";
        } else if ("orders".equals(activeTab)) {
            rightPanelHtml = "<div class=\"panel-header\">"
                    + "<div><h2>Live Orders</h2><p>Track incoming customer orders and kitchen preparation status.</p></div>"
                    + "</div>"
                    + "<div class=\"card\">"
                    + "<h3>Orders Queue</h3>"
                    + "<p class=\"muted\">Pending Orders right now: <strong>" + pendingOrders + "</strong></p>"
                    + "</div>";
        } else {
            rightPanelHtml = "<div class=\"hero-banner\">"
                    + "<div class=\"hero-text\">"
                    + "<span class=\"hero-tag\">AMAGAN CAFÉ &bull; SMART STUDIO</span>"
                    + "<h2>Overview Dashboard</h2>"
                    + "<p>Mobile-first control center for your menu, QR tables, and live kitchen orders.</p>"
                    + "</div>"
                    + "<div class=\"hero-badge\"><strong>20 Min</strong><span>Avg Prep Time</span></div>"
                    + "</div>"
                    + banner
                    + "<div class=\"stats-grid\">"
                    + "<div class=\"stat-card kpi-sales\"><div class=\"kpi-top\"><span>Today's Sales</span><span class=\"kpi-dot amber\"></span></div><strong>₹" + todaySales + "</strong><small>Paid orders today</small></div>"
                    + "<div class=\"stat-card kpi-orders\"><div class=\"kpi-top\"><span>Pending Orders</span><span class=\"kpi-dot rose\"></span></div><strong>" + pendingOrders + "</strong><small>Awaiting action</small></div>"
                    + "<div class=\"stat-card kpi-menu\"><div class=\"kpi-top\"><span>Menu Items</span><span class=\"kpi-dot emerald\"></span></div><strong>" + menuItemsCount + "</strong><small>" + categories.size() + " active categories</small></div>"
                    + "<div class=\"stat-card kpi-tables\"><div class=\"kpi-top\"><span>Active Tables</span><span class=\"kpi-dot sky\"></span></div><strong>" + activeTablesCount + "</strong><small>QR dining tables</small></div>"
                    + "</div>"
                    + "<div class=\"card quick-card\">"
                    + "<div class=\"quick-head\"><h3>Quick Actions</h3><span>Tap a module to get started</span></div>"
                    + "<div class=\"quick-grid\">"
                    + "<a class=\"quick-tile\" href=\"/?tab=menu\"><strong>Menu &amp; Image Studio</strong><span>Search dishes, add items &amp; upload photos</span></a>"
                    + "<a class=\"quick-tile\" href=\"/admin/tables\"><strong>QR Tables &amp; Codes</strong><span>Add tables &amp; print customer QR links</span></a>"
                    + "<a class=\"quick-tile\" href=\"/?tab=orders\"><strong>Live Orders Queue</strong><span>Monitor pending &amp; active café orders</span></a>"
                    + "</div>"
                    + "</div>";
        }

        String dashClass = "dashboard".equals(activeTab) ? "nav-link active" : "nav-link";
        String menuClass = "menu".equals(activeTab) ? "nav-link active" : "nav-link";
        String tablesClass = "tables".equals(activeTab) ? "nav-link active" : "nav-link";
        String ordersClass = "orders".equals(activeTab) ? "nav-link active" : "nav-link";

        return "<!DOCTYPE html>"
                + "<html lang=\"en\">"
                + "<head>"
                + "<meta charset=\"UTF-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
                + "<title>Amagan Smart Cafe</title>"
                + "<style>"
                + ":root{--bg:#f5f0e8;--sidebar:#171411;--sidebar-hover:#26211c;--sidebar-active:#d97706;--card:#ffffff;--text:#1c1917;--muted:#78716c;--border:#e7e2d8;--accent:#b45309;--accent-hover:#92400e;--soft:#faf8f5;}"
                + "*{box-sizing:border-box;}"
                + "body{margin:0;font-family:'Segoe UI',system-ui,-apple-system,Arial,sans-serif;background:var(--bg);color:var(--text);}"
                + ".app-shell{display:flex;min-height:100vh;}"
                + ".sidebar{width:250px;background:linear-gradient(180deg,#171411 0%,#221c17 100%);color:#fafaf9;padding:22px 16px;display:flex;flex-direction:column;justify-content:space-between;flex-shrink:0;box-shadow:4px 0 24px rgba(0,0,0,0.08);}"
                + ".brand{font-size:20px;font-weight:800;padding:6px 10px 18px 10px;border-bottom:1px solid #2e261f;margin-bottom:14px;}"
                + ".brand small{display:block;font-size:12px;font-weight:500;color:#fbbf24;margin-top:4px;}"
                + ".nav-list{display:flex;flex-direction:column;gap:6px;}"
                + ".nav-link{display:block;text-decoration:none;color:#d6d3d1;padding:11px 14px;border-radius:10px;font-weight:600;font-size:14px;transition:all 0.15s ease;}"
                + ".nav-link:hover{background:var(--sidebar-hover);color:#fff;transform:translateX(2px);}"
                + ".nav-link.active{background:linear-gradient(135deg,#d97706 0%,#b45309 100%);color:#fff;box-shadow:0 6px 16px rgba(217,119,6,0.28);}"
                + ".sidebar-footer{border-top:1px solid #2e261f;padding-top:14px;font-size:13px;color:#a8a29e;}"
                + ".logout-btn{display:inline-block;margin-top:10px;text-decoration:none;color:#fecaca;border:1px solid rgba(248,113,113,0.35);background:rgba(153,27,27,0.18);padding:8px 12px;border-radius:8px;font-size:13px;font-weight:600;}"
                + ".main-content{flex:1;padding:26px 32px;max-width:1240px;min-width:0;}"
                + ".hero-banner{background:linear-gradient(125deg,#1c1917 0%,#2d2218 60%,#45270c 100%);color:#fafaf9;border-radius:18px;padding:22px 24px;display:flex;justify-content:space-between;align-items:center;gap:16px;flex-wrap:wrap;margin-bottom:20px;box-shadow:0 10px 26px rgba(28,25,23,0.12);}"
                + ".hero-tag{display:inline-block;background:rgba(251,191,36,0.16);color:#fbbf24;border:1px solid rgba(251,191,36,0.35);padding:4px 10px;border-radius:999px;font-size:11px;font-weight:700;letter-spacing:0.5px;margin-bottom:8px;}"
                + ".hero-text h2{margin:0 0 6px 0;font-size:26px;font-weight:800;color:#fff;}"
                + ".hero-text p{margin:0;color:#d6d3d1;font-size:14px;}"
                + ".hero-badge{background:rgba(255,255,255,0.08);border:1px solid rgba(255,255,255,0.14);border-radius:14px;padding:12px 16px;text-align:center;min-width:118px;}"
                + ".hero-badge strong{display:block;font-size:20px;color:#fbbf24;font-weight:800;}"
                + ".hero-badge span{font-size:11px;color:#d6d3d1;}"
                + ".panel-header{display:flex;justify-content:space-between;align-items:flex-start;gap:14px;flex-wrap:wrap;margin-bottom:18px;}"
                + ".panel-header h2{margin:0 0 4px 0;font-size:26px;}"
                + ".panel-header p{margin:0;color:var(--muted);font-size:14px;}"
                + ".pill-count{background:#fffbeb;color:#92400e;border:1px solid #fde68a;padding:7px 13px;border-radius:999px;font-size:13px;font-weight:700;}"
                + ".stats-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(185px,1fr));gap:14px;margin-bottom:20px;}"
                + ".stat-card{background:var(--card);border:1px solid var(--border);border-radius:16px;padding:18px 20px;box-shadow:0 6px 20px rgba(28,25,23,0.04);transition:transform 0.15s ease;}"
                + ".stat-card:hover{transform:translateY(-2px);}"
                + ".kpi-top{display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;}"
                + ".kpi-top span{font-size:13px;color:var(--muted);font-weight:600;}"
                + ".kpi-dot{width:9px;height:9px;border-radius:999px;display:inline-block;}"
                + ".kpi-dot.amber{background:#d97706;}.kpi-dot.rose{background:#e11d48;}.kpi-dot.emerald{background:#059669;}.kpi-dot.sky{background:#0284c7;}"
                + ".stat-card strong{display:block;font-size:26px;font-weight:800;color:var(--text);margin-bottom:4px;}"
                + ".stat-card small{font-size:12px;color:var(--muted);}"
                + ".card{background:var(--card);border:1px solid var(--border);border-radius:16px;padding:20px 22px;margin-bottom:18px;box-shadow:0 6px 20px rgba(28,25,23,0.04);}"
                + ".card h3{margin:0 0 12px 0;font-size:17px;}"
                + ".quick-head{display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:14px;}"
                + ".quick-head span{font-size:12px;color:var(--muted);font-weight:600;}"
                + ".quick-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:12px;}"
                + ".quick-tile{display:block;text-decoration:none;background:var(--soft);border:1px solid var(--border);border-radius:14px;padding:15px 16px;color:var(--text);transition:all 0.15s ease;}"
                + ".quick-tile:hover{border-color:#d97706;background:#fffbeb;transform:translateY(-2px);}"
                + ".quick-tile strong{display:block;font-size:15px;font-weight:700;margin-bottom:4px;}"
                + ".quick-tile span{display:block;font-size:12px;color:var(--muted);}"
                + ".muted{color:var(--muted);margin:0;font-size:13px;}"
                + ".form-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:12px;align-items:center;}"
                + "input,select{width:100%;min-height:44px;padding:10px 12px;border-radius:10px;border:1px solid #d6d3d1;font-size:15px;background:#fff;}"
                + "input:focus,select:focus{outline:none;border-color:var(--accent);}"
                + ".toolbar{display:grid;grid-template-columns:1fr 220px 140px;gap:12px;margin-bottom:16px;}"
                + ".btn-primary{min-height:44px;padding:11px 16px;border-radius:10px;border:none;background:linear-gradient(135deg,#d97706 0%,#b45309 100%);color:#fff;font-weight:700;font-size:14px;cursor:pointer;}"
                + ".btn-primary:hover{background:linear-gradient(135deg,#b45309 0%,#92400e 100%);}"
                + ".btn-secondary{min-height:40px;padding:8px 14px;border-radius:9px;border:1px solid #d6d3d1;background:#fff;color:var(--text);font-weight:600;font-size:14px;cursor:pointer;}"
                + ".btn-secondary:hover:not(:disabled){background:#f5f5f4;}"
                + ".btn-secondary:disabled{opacity:0.45;cursor:not-allowed;}"
                + ".table-wrap{overflow-x:auto;border:1px solid var(--border);border-radius:12px;}"
                + "table{width:100%;border-collapse:collapse;background:#fff;}"
                + "th,td{text-align:left;padding:11px 14px;border-bottom:1px solid var(--border);font-size:14px;vertical-align:middle;}"
                + "tbody tr:hover{background:var(--soft);}"
                + "th{color:var(--muted);background:#fafaf9;font-size:12px;text-transform:uppercase;letter-spacing:0.4px;}"
                + ".dish-title{font-weight:700;color:var(--text);}"
                + ".dish-sub{font-size:12px;color:var(--muted);margin-top:2px;}"
                + ".cat-pill{background:#f5f5f4;color:#44403c;padding:4px 10px;border-radius:999px;font-size:12px;font-weight:600;display:inline-block;}"
                + ".price-tag{font-size:15px;color:#111827;}"
                + ".thumb{width:50px;height:50px;object-fit:cover;border-radius:9px;border:1px solid var(--border);display:block;}"
                + ".thumb-placeholder{width:50px;height:50px;border-radius:9px;background:#f5f5f4;color:var(--muted);font-size:11px;display:flex;align-items:center;justify-content:center;border:1px dashed #d6d3d1;}"
                + ".badge{padding:4px 9px;border-radius:999px;font-size:11px;font-weight:700;}"
                + ".badge.veg{background:#dcfce7;color:#166534;}"
                + ".badge.nonveg{background:#fee2e2;color:#991b1b;}"
                + ".empty-state{text-align:center;padding:24px 12px;color:var(--muted);font-size:14px;}"
                + ".pagination-bar{display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;margin-top:14px;}"
                + ".page-btns{display:flex;gap:8px;}"
                + ".alert{background:#dcfce7;color:#166534;padding:11px 15px;border-radius:10px;margin-bottom:16px;font-weight:600;font-size:14px;}"
                + ".alert.err{background:#fee2e2;color:#991b1b;}"
                + "@media(max-width:860px){.toolbar{grid-template-columns:1fr;}}"
                + "@media(max-width:780px){"
                + ".app-shell{flex-direction:column;}"
                + ".sidebar{width:100%;padding:14px;gap:12px;}"
                + ".brand{padding:0 0 10px 0;margin-bottom:8px;font-size:18px;}"
                + ".nav-list{flex-direction:row;overflow-x:auto;gap:8px;padding-bottom:4px;}"
                + ".nav-link{white-space:nowrap;padding:9px 13px;font-size:13px;}"
                + ".sidebar-footer{display:flex;justify-content:space-between;align-items:center;padding-top:10px;}"
                + ".logout-btn{margin-top:0;}"
                + ".main-content{padding:16px 12px;}"
                + ".hero-text h2{font-size:21px;}"
                + ".panel-header h2{font-size:21px;}"
                + ".stats-grid{grid-template-columns:1fr 1fr;gap:10px;}"
                + ".card{padding:14px;border-radius:12px;}"
                + ".table-wrap{border:none;background:transparent;overflow:visible;}"
                + "table,thead,tbody,th,tr,td{display:block;width:100%;}"
                + "thead{display:none;}"
                + "tbody tr.menu-row{background:#fff;border:1px solid var(--border);border-radius:12px;padding:12px;margin-bottom:10px;box-shadow:0 2px 8px rgba(28,25,23,0.04);}"
                + "tbody tr.menu-row td{display:flex;justify-content:space-between;align-items:center;border:none;padding:5px 2px;}"
                + "tbody tr.menu-row td:before{content:attr(data-label);font-size:12px;font-weight:700;color:var(--muted);}"
                + "tbody tr.menu-row td[data-label=\"Dish\"]{flex-direction:column;align-items:flex-start;}"
                + "tbody tr.menu-row td[data-label=\"Dish\"]:before{margin-bottom:2px;}"
                + "}"
                + "</style>"
                + "</head>"
                + "<body>"
                + "<div class=\"app-shell\">"
                + "<aside class=\"sidebar\">"
                + "<div>"
                + "<div class=\"brand\">Amagan Café<small>Smart Mobile Studio</small></div>"
                + "<nav class=\"nav-list\">"
                + "<a class=\"" + dashClass + "\" href=\"/?tab=dashboard\">Dashboard</a>"
                + "<a class=\"" + menuClass + "\" href=\"/?tab=menu\">Menu &amp; Image</a>"
                + "<a class=\"" + tablesClass + "\" href=\"/?tab=tables\">QR Tables</a>"
                + "<a class=\"" + ordersClass + "\" href=\"/?tab=orders\">Live Orders</a>"
                + "</nav>"
                + "</div>"
                + "<div class=\"sidebar-footer\">"
                + "<span>Admin: <strong>" + escapeHtml(adminName) + "</strong></span>"
                + "<a class=\"logout-btn\" href=\"/logout\">Logout</a>"
                + "</div>"
                + "</aside>"
                + "<main class=\"main-content\">"
                + rightPanelHtml
                + "</main>"
                + "</div>"
                + "</body>"
                + "</html>";
    }

    @PostMapping(value = "/admin/menu-items", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public RedirectView addMenuItem(@RequestParam String name,
                                    @RequestParam Long categoryId,
                                    @RequestParam BigDecimal price,
                                    @RequestParam(defaultValue = "VEG") String dietaryType,
                                    @RequestParam(required = false) MultipartFile imageFile) {
        if (name == null || name.isBlank() || price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            return new RedirectView("/?tab=menu&status=error");
        }
        Category category = categoryRepository.findById(categoryId).orElse(null);
        if (category == null) {
            return new RedirectView("/?tab=menu&status=error");
        }

        String savedImageUrl = null;
        if (imageFile != null && !imageFile.isEmpty()) {
            String ext = extractAllowedExtension(imageFile.getOriginalFilename());
            if (ext == null) {
                return new RedirectView("/?tab=menu&status=error");
            }
            try {
                Path uploadDir = Paths.get("uploads", "menu-images");
                Files.createDirectories(uploadDir);
                String fileName = UUID.randomUUID() + ext;
                Path targetPath = uploadDir.resolve(fileName);
                Files.copy(imageFile.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
                savedImageUrl = "/uploads/menu-images/" + fileName;
            } catch (IOException e) {
                return new RedirectView("/?tab=menu&status=error");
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

        return new RedirectView("/?tab=menu&status=added");
    }

    private String extractAllowedExtension(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return null;
        }
        String ext = originalFilename.substring(originalFilename.lastIndexOf('.')).toLowerCase();
        return ALLOWED_EXTENSIONS.contains(ext) ? ext : null;
    }

    private String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}