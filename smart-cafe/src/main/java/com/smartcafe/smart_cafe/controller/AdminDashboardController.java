package com.smartcafe.smart_cafe.controller;

import com.smartcafe.smart_cafe.entity.CustomerOrder;
import com.smartcafe.smart_cafe.repository.CafeTableRepository;
import com.smartcafe.smart_cafe.repository.CategoryRepository;
import com.smartcafe.smart_cafe.repository.CustomerOrderRepository;
import com.smartcafe.smart_cafe.repository.MenuItemRepository;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class AdminDashboardController {

    private final CustomerOrderRepository customerOrderRepository;
    private final MenuItemRepository menuItemRepository;
    private final CategoryRepository categoryRepository;
    private final CafeTableRepository cafeTableRepository;

    public AdminDashboardController(CustomerOrderRepository customerOrderRepository,
                                    MenuItemRepository menuItemRepository,
                                    CategoryRepository categoryRepository,
                                    CafeTableRepository cafeTableRepository) {
        this.customerOrderRepository = customerOrderRepository;
        this.menuItemRepository = menuItemRepository;
        this.categoryRepository = categoryRepository;
        this.cafeTableRepository = cafeTableRepository;
    }

    @GetMapping(value = "/admin/dashboard", produces = MediaType.TEXT_HTML_VALUE)
    public String adminDashboard() {
        List<CustomerOrder> orders = customerOrderRepository.findAll();
        orders.sort(Comparator.comparing(CustomerOrder::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));

        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);

        BigDecimal todaySales = BigDecimal.ZERO;
        BigDecimal monthlySales = BigDecimal.ZERO;
        long completedCount = 0;
        long pendingCount = 0;
        long preparingCount = 0;
        long readyCount = 0;

        Map<LocalDate, BigDecimal> weekSales = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            weekSales.put(today.minusDays(i), BigDecimal.ZERO);
        }

        StringBuilder liveKitchenHtml = new StringBuilder();
        int activeShown = 0;

        for (CustomerOrder o : orders) {
            String st = o.getOrderStatus() != null ? o.getOrderStatus().trim().toUpperCase() : "PENDING";
            BigDecimal amt = o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO;
            LocalDate dt = o.getCreatedAt() != null ? o.getCreatedAt().toLocalDate() : null;
            String code = o.getOrderNumber() != null ? o.getOrderNumber() : ("#" + o.getId());
            String info = o.getCustomerName() != null ? o.getCustomerName() : "Walk-in";

            if ("COMPLETED".equals(st)) {
                completedCount++;
                if (dt != null) {
                    if (dt.equals(today)) {
                        todaySales = todaySales.add(amt);
                    }
                    if (!dt.isBefore(monthStart) && !dt.isAfter(today)) {
                        monthlySales = monthlySales.add(amt);
                    }
                    if (weekSales.containsKey(dt)) {
                        weekSales.put(dt, weekSales.get(dt).add(amt));
                    }
                }
            } else if ("PENDING".equals(st)) {
                pendingCount++;
            } else if ("PREPARING".equals(st)) {
                preparingCount++;
            } else if ("READY".equals(st)) {
                readyCount++;
            }

            if (("PENDING".equals(st) || "PREPARING".equals(st) || "READY".equals(st)) && activeShown < 5) {
                activeShown++;
                liveKitchenHtml.append("<div class=\"q-item\">")
                        .append("<div><strong>").append(esc(code)).append("</strong> &bull; <span class=\"badge st-").append(esc(st.toLowerCase())).append("\">").append(esc(st)).append("</span>")
                        .append("<div class=\"q-sub\">").append(esc(info)).append("</div></div>")
                        .append("<strong>₹").append(amt).append("</strong>")
                        .append("</div>");
            }
        }

        if (liveKitchenHtml.length() == 0) {
            liveKitchenHtml.append("<div class=\"empty-td\">Abhi koi active order kitchen mein nahi hai.</div>");
        }

        BigDecimal maxVal = weekSales.values().stream().max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
        if (maxVal.compareTo(BigDecimal.ZERO) <= 0) {
            maxVal = BigDecimal.ONE;
        }

        StringBuilder bars = new StringBuilder();
        DateTimeFormatter dow = DateTimeFormatter.ofPattern("EEE");
        for (Map.Entry<LocalDate, BigDecimal> entry : weekSales.entrySet()) {
            int pct = entry.getValue()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(maxVal, 0, RoundingMode.HALF_UP)
                    .intValue();
            if (entry.getValue().compareTo(BigDecimal.ZERO) > 0 && pct < 12) {
                pct = 12;
            }
            bars.append("<div class=\"b-col\">")
                    .append("<span class=\"b-amt\">₹").append(entry.getValue()).append("</span>")
                    .append("<div class=\"b-track\"><div class=\"b-fill\" style=\"height:").append(pct).append("%;\"></div></div>")
                    .append("<span class=\"b-day\">").append(entry.getKey().format(dow)).append("</span>")
                    .append("</div>");
        }

        StringBuilder rows = new StringBuilder();
        int count = 0;
        for (CustomerOrder o : orders) {
            if (count >= 8) break;
            count++;
            String code = o.getOrderNumber() != null ? o.getOrderNumber() : ("#" + o.getId());
            String info = o.getCustomerName() != null ? o.getCustomerName() : "Walk-in";
            String st = o.getOrderStatus() != null ? o.getOrderStatus().trim().toUpperCase() : "PENDING";
            BigDecimal amt = o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO;

            rows.append("<tr>")
                    .append("<td><strong>").append(esc(code)).append("</strong></td>")
                    .append("<td>").append(esc(info)).append("</td>")
                    .append("<td><span class=\"badge st-").append(esc(st.toLowerCase())).append("\">").append(esc(st)).append("</span></td>")
                    .append("<td class=\"num\">₹").append(amt).append("</td>")
                    .append("</tr>");
        }
        if (rows.length() == 0) {
            rows.append("<tr><td colspan=\"4\" class=\"empty-td\">Abhi koi order nahi hai. /menu se order place karke check karein.</td></tr>");
        }

        String dateLabel = today.format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
        long totalProducts = menuItemRepository.count();

        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"><title>Amagan Café — Smart Café Hub</title><style>"
                + "*{box-sizing:border-box;}body{margin:0;font-family:'Segoe UI',Arial,sans-serif;background:#f4f5f7;color:#111827;}"
                + ".top{background:#111827;color:#fff;padding:16px 20px;display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;}"
                + ".top h1{margin:0;font-size:20px;}.top p{margin:3px 0 0;font-size:12px;color:#9ca3af;}"
                + ".btns{display:flex;gap:8px;flex-wrap:wrap;align-items:center;}.btns a,.btns button.logout-btn{text-decoration:none;color:#fff;padding:8px 13px;border-radius:8px;font-size:12px;font-weight:700;background:#374151;border:none;cursor:pointer;}"
                + ".btns a.kds{background:#16a34a;}.btns a.menu{background:#2563eb;}.btns button.logout-btn{background:#dc2626;}"
                + ".btns button.logout-btn:hover{background:#b91c1c;}"
                + ".nav-strip{background:#1f2937;padding:8px 20px;display:flex;gap:8px;overflow-x:auto;border-top:1px solid #374151;}"
                + ".nav-strip a{text-decoration:none;color:#e5e7eb;background:#111827;padding:6px 11px;border-radius:7px;font-size:12px;font-weight:700;white-space:nowrap;}"
                + ".nav-strip a.act{background:#16a34a;color:#fff;}"
                + ".wrap{max-width:1120px;margin:0 auto;padding:16px;}"
                + ".grid-2x2{display:grid;grid-template-columns:repeat(2,1fr);gap:12px;margin-bottom:14px;}"
                + ".card{background:#fff;border:1px solid #e5e7eb;border-radius:14px;padding:16px;box-shadow:0 2px 6px rgba(0,0,0,0.03);}"
                + ".card small{color:#6b7280;font-size:12px;font-weight:600;display:block;}.card strong{font-size:26px;display:block;margin:6px 0 2px;color:#15803d;}.card span{font-size:12px;color:#6b7280;}"
                + ".rule-box{background:#ecfdf5;border:1px solid #86efac;color:#14532d;border-radius:12px;padding:11px 14px;font-size:13px;font-weight:600;margin-bottom:14px;}"
                + ".sec-grid{display:grid;grid-template-columns:1.1fr 0.9fr;gap:14px;margin-bottom:14px;}"
                + ".card h2{margin:0 0 12px;font-size:15px;}"
                + ".bars{display:flex;align-items:flex-end;gap:8px;height:170px;padding-top:20px;}"
                + ".b-col{flex:1;display:flex;flex-direction:column;align-items:center;height:100%;}"
                + ".b-amt{font-size:10px;font-weight:700;color:#374151;margin-bottom:4px;}"
                + ".b-track{flex:1;width:100%;max-width:34px;background:#f3f4f6;border-radius:8px 8px 0 0;display:flex;align-items:flex-end;overflow:hidden;}"
                + ".b-fill{width:100%;background:#16a34a;border-radius:6px 6px 0 0;}"
                + ".b-day{font-size:11px;font-weight:700;color:#6b7280;margin-top:6px;}"
                + ".q-item{display:flex;justify-content:space-between;align-items:center;gap:10px;padding:9px 0;border-bottom:1px solid #f3f4f6;font-size:13px;}.q-item:last-child{border-bottom:none;}.q-sub{font-size:11px;color:#6b7280;margin-top:2px;}"
                + ".kv{display:flex;justify-content:space-between;padding:8px 0;border-bottom:1px solid #f3f4f6;font-size:13px;}.kv:last-child{border-bottom:none;}"
                + "table{width:100%;border-collapse:collapse;font-size:13px;}th,td{padding:9px 8px;border-bottom:1px solid #f3f4f6;text-align:left;}th{color:#6b7280;font-size:12px;}td.num{text-align:right;font-weight:800;}"
                + ".empty-td{text-align:center;color:#6b7280;padding:18px;font-size:13px;}"
                + ".badge{padding:3px 8px;border-radius:999px;font-size:11px;font-weight:700;}"
                + ".st-completed{background:#dcfce7;color:#166534;}.st-preparing{background:#fef3c7;color:#92400e;}.st-ready{background:#dbeafe;color:#1e40af;}.st-pending{background:#fee2e2;color:#991b1b;}.st-cancelled{background:#f3f4f6;color:#4b5563;}"
                + "@media(max-width:760px){.grid-2x2,.sec-grid{grid-template-columns:1fr;}}"
                + "</style></head><body>"
                + "<header class=\"top\"><div><h1>☕ Amagan Café — Smart Café Hub</h1><p>Welcome Admin &bull; " + esc(dateLabel) + "</p></div>"
                + "<div class=\"btns\"><a class=\"kds\" href=\"/admin/kds\">👨‍🍳 Kitchen KDS</a><a class=\"menu\" href=\"/menu\">📱 QR Menu</a><a href=\"/admin/dashboard\">🔄 Refresh</a>"
                + "<form method=\"post\" action=\"/logout\" style=\"margin:0;\"><button type=\"submit\" class=\"logout-btn\">🚪 Logout</button></form></div></header>"
                + "<nav class=\"nav-strip\">"
                + "<a class=\"act\" href=\"/admin/dashboard\">📊 Dashboard</a>"
                + "<a href=\"/admin/kds\">🛒 Order Management (KDS)</a>"
                + "<a href=\"/menu\">🍽️ Customer Menu</a>"
                + "<a href=\"/menu?table=T04\">📱 Table T04 QR</a>"
                + "<a href=\"/admin/dashboard#live-kitchen\">🔥 Live Queue (" + (pendingCount + preparingCount + readyCount) + ")</a>"
                + "<a href=\"/admin/dashboard#recent-orders\">🧾 Recent Orders</a>"
                + "<a href=\"/admin/menu#add-product\">➕ Add products</a>"
                + "<a href=\"/admin/menu#all-products\">📦 all products (" + totalProducts + ")</a>"
                + "</nav>"
                + "<main class=\"wrap\">"
                + "<div class=\"rule-box\">💡 Rule: Sirf <strong>COMPLETED</strong> orders ka amount Today's Sales aur Monthly Sales mein count hota hai.</div>"
                + "<section class=\"grid-2x2\">"
                + "<div class=\"card\"><small>Today's Sales</small><strong>₹" + todaySales + "</strong><span>Today's completed orders</span></div>"
                + "<div class=\"card\"><small>Monthly Sales</small><strong>₹" + monthlySales + "</strong><span>This month's completed orders</span></div>"
                + "<div class=\"card\"><small>Completed Orders</small><strong style=\"color:#2563eb;\">" + completedCount + "</strong><span>Served &amp; completed</span></div>"
                + "<div class=\"card\"><small>Pending Orders</small><strong style=\"color:#d97706;\">" + pendingCount + "</strong><span>Awaiting kitchen start</span></div>"
                + "</section>"
                + "<section class=\"sec-grid\">"
                + "<div class=\"card\"><h2>📈 Last 7 Days Completed Sales</h2><div class=\"bars\">" + bars + "</div></div>"
                + "<div class=\"card\" id=\"live-kitchen\"><h2>🔥 Live Kitchen Orders</h2>" + liveKitchenHtml
                + "<div style=\"margin-top:10px;\">"
                + "<div class=\"kv\"><span>Preparing / Ready</span><strong>" + preparingCount + " / " + readyCount + "</strong></div>"
                + "<div class=\"kv\"><span>Menu / Categories / Tables</span><strong>" + totalProducts + " / " + categoryRepository.count() + " / " + cafeTableRepository.count() + "</strong></div>"
                + "</div></div>"
                + "</section>"
                + "<section class=\"card\" id=\"recent-orders\"><h2>🧾 Recent Orders</h2>"
                + "<table><thead><tr><th>Order ID</th><th>Table / Guest &amp; Items</th><th>Status</th><th style=\"text-align:right;\">Amount</th></tr></thead><tbody>"
                + rows + "</tbody></table></section>"
                + "</main></body></html>";
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}