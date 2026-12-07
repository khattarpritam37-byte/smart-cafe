package com.smartcafe.smart_cafe.controller;

import com.smartcafe.smart_cafe.entity.CustomerOrder;
import com.smartcafe.smart_cafe.repository.CustomerOrderRepository;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@RestController
public class AdminKdsController {

    private final CustomerOrderRepository customerOrderRepository;

    public AdminKdsController(CustomerOrderRepository customerOrderRepository) {
        this.customerOrderRepository = customerOrderRepository;
    }

    @GetMapping(value = "/admin/kds", produces = MediaType.TEXT_HTML_VALUE)
    public String kitchenBoard() {
        List<CustomerOrder> all = customerOrderRepository.findAll();
        all.sort(Comparator.comparing(CustomerOrder::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));

        LocalDate today = LocalDate.now();
        BigDecimal todayCompletedSales = all.stream()
                .filter(o -> "COMPLETED".equalsIgnoreCase(o.getOrderStatus()))
                .filter(o -> {
                    LocalDateTime refTime = (o.getCompletedAt() != null) ? o.getCompletedAt() : o.getCreatedAt();
                    return refTime != null && refTime.toLocalDate().equals(today);
                })
                .map(o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long completedCount = all.stream().filter(o -> "COMPLETED".equalsIgnoreCase(o.getOrderStatus())).count();
        long pendingCount = all.stream().filter(o -> "PENDING".equalsIgnoreCase(o.getOrderStatus())).count();
        long preparingCount = all.stream().filter(o -> "PREPARING".equalsIgnoreCase(o.getOrderStatus())).count();
        long readyCount = all.stream().filter(o -> "READY".equalsIgnoreCase(o.getOrderStatus())).count();

        StringBuilder colNew = new StringBuilder();
        StringBuilder colPrep = new StringBuilder();
        StringBuilder colReady = new StringBuilder();

        for (CustomerOrder o : all) {
            String st = o.getOrderStatus() != null ? o.getOrderStatus().trim().toUpperCase() : "PENDING";
            if ("COMPLETED".equals(st) || "CANCELLED".equals(st)) continue;

            String code = o.getOrderNumber() != null ? o.getOrderNumber() : ("#" + o.getId());
            String tbl = extractTableLabel(o);
            String guest = (o.getCustomerName() != null && !o.getCustomerName().isBlank()) ? o.getCustomerName().trim() : "Guest";
            String details = o.getSpecialInstructions() != null ? o.getSpecialInstructions().trim() : "";

            String itemsText = "Standard Order";
            String noteText = "";
            for (String part : details.split("\\|")) {
                String p = part.trim();
                if (p.startsWith("Items:")) {
                    itemsText = p.substring("Items:".length()).trim();
                } else if (p.startsWith("Note:")) {
                    noteText = p.substring("Note:".length()).trim();
                }
            }

            long mins = (o.getCreatedAt() != null)
                    ? Math.max(0, Duration.between(o.getCreatedAt(), LocalDateTime.now()).toMinutes())
                    : 0;
            BigDecimal amt = o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO;

            StringBuilder itemBullets = new StringBuilder("<ul class=\"k-items\">");
            for (String it : itemsText.split(",")) {
                if (!it.isBlank()) {
                    itemBullets.append("<li>").append(esc(it.trim())).append("</li>");
                }
            }
            itemBullets.append("</ul>");

            String noteHtml = !noteText.isBlank()
                    ? "<div class=\"k-note\">📝 " + esc(noteText) + "</div>"
                    : "";

            String actionForm;
            if ("PENDING".equals(st)) {
                actionForm = "<form method=\"post\" action=\"/admin/kds/status\" class=\"k-acts\">"
                        + "<input type=\"hidden\" name=\"id\" value=\"" + o.getId() + "\">"
                        + "<button name=\"status\" value=\"PREPARING\" class=\"btn-amber\">▶ Start Preparing</button>"
                        + "<button name=\"status\" value=\"CANCELLED\" class=\"btn-cancel\">✕</button>"
                        + "</form>";
            } else if ("PREPARING".equals(st)) {
                actionForm = "<form method=\"post\" action=\"/admin/kds/status\" class=\"k-acts\">"
                        + "<input type=\"hidden\" name=\"id\" value=\"" + o.getId() + "\">"
                        + "<button name=\"status\" value=\"READY\" class=\"btn-green\">✓ Mark Ready</button>"
                        + "</form>";
            } else {
                actionForm = "<form method=\"post\" action=\"/admin/kds/status\" class=\"k-acts\">"
                        + "<input type=\"hidden\" name=\"id\" value=\"" + o.getId() + "\">"
                        + "<button name=\"status\" value=\"COMPLETED\" class=\"btn-blue\">✓ Mark Served &amp; Paid</button>"
                        + "</form>";
            }

            String cardHtml = "<div class=\"k-card\" data-q=\"" + esc((code + " " + tbl + " " + guest + " " + details).toLowerCase()) + "\">"
                    + "<div class=\"k-top\"><div><div class=\"k-tbl\">" + esc(tbl) + " &bull; " + esc(guest) + "</div><div class=\"k-id\">" + esc(code) + " &bull; ₹" + amt + "</div></div>"
                    + "<span class=\"k-time\">" + mins + "m</span></div>"
                    + itemBullets
                    + noteHtml
                    + actionForm
                    + "</div>";

            if ("PENDING".equals(st)) colNew.append(cardHtml);
            else if ("PREPARING".equals(st)) colPrep.append(cardHtml);
            else if ("READY".equals(st)) colReady.append(cardHtml);
        }

        if (colNew.length() == 0) colNew.append("<div class=\"empty\">No new orders</div>");
        if (colPrep.length() == 0) colPrep.append("<div class=\"empty\">Nothing preparing right now</div>");
        if (colReady.length() == 0) colReady.append("<div class=\"empty\">No orders waiting to serve</div>");

        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"><meta http-equiv=\"refresh\" content=\"20\"><title>Amagan Kitchen KDS</title><style>"
                + "*{box-sizing:border-box;}body{margin:0;font-family:'Segoe UI',Arial,sans-serif;background:#111827;color:#f9fafb;}"
                + ".topbar{background:#1f2937;border-bottom:1px solid #374151;padding:12px 16px;display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;}"
                + ".topbar h1{margin:0;font-size:17px;display:flex;align-items:center;gap:8px;}.sub{font-size:12px;color:#9ca3af;}"
                + ".nav-btns{display:flex;gap:8px;align-items:center;flex-wrap:wrap;}"
                + ".n-btn{text-decoration:none;background:#374151;color:#fff;padding:8px 12px;border-radius:8px;font-size:12px;font-weight:700;}"
                + ".n-btn.back{background:#16a34a;}.n-btn.pri{background:#4f46e5;}"
                + ".kpi-strip{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:10px;padding:12px 16px 0;}"
                + ".kpi{background:#1f2937;border:1px solid #374151;border-radius:12px;padding:10px 14px;}.kpi small{color:#9ca3af;font-size:11px;display:block;}.kpi strong{font-size:20px;color:#34d399;}"
                + ".toolbar{padding:12px 16px;display:flex;gap:10px;align-items:center;}"
                + ".k-search{flex:1;max-width:420px;background:#1f2937;border:1px solid #374151;color:#fff;padding:10px 12px;border-radius:9px;font-size:14px;}"
                + ".board{display:grid;grid-template-columns:repeat(3,1fr);gap:14px;padding:0 16px 24px;}"
                + ".col{background:#1f2937;border:1px solid #374151;border-radius:14px;padding:12px;min-height:60vh;}"
                + ".col-h{display:flex;justify-content:space-between;align-items:center;padding-bottom:10px;margin-bottom:10px;border-bottom:1px solid #374151;font-weight:800;font-size:14px;}"
                + ".dot{display:inline-block;width:9px;height:9px;border-radius:50%;margin-right:6px;}.d-red{background:#ef4444;}.d-amb{background:#f59e0b;}.d-grn{background:#10b981;}"
                + ".cnt{background:#374151;padding:2px 9px;border-radius:999px;font-size:12px;}"
                + ".k-card{background:#263042;border:1px solid #3b475e;border-radius:12px;padding:12px;margin-bottom:10px;}"
                + ".k-top{display:flex;justify-content:space-between;align-items:flex-start;gap:8px;}"
                + ".k-tbl{font-weight:800;font-size:14px;color:#fff;}.k-id{font-size:12px;font-weight:700;color:#fbbf24;margin-top:2px;}"
                + ".k-time{background:#dc2626;color:#fff;font-size:11px;font-weight:800;padding:3px 8px;border-radius:6px;}"
                + ".k-items{margin:9px 0;padding-left:18px;font-size:13px;color:#e5e7eb;line-height:1.5;}"
                + ".k-note{background:#374151;color:#fde68a;font-size:12px;padding:6px 8px;border-radius:7px;margin-bottom:8px;}"
                + ".k-acts{display:flex;gap:6px;}.k-acts button{border:none;border-radius:8px;padding:9px 10px;font-weight:800;font-size:12px;cursor:pointer;}"
                + ".btn-amber{flex:1;background:#d97706;color:#fff;}.btn-green{flex:1;background:#16a34a;color:#fff;}.btn-blue{flex:1;background:#2563eb;color:#fff;}.btn-cancel{background:#4b5563;color:#fca5a5;}"
                + ".empty{text-align:center;color:#6b7280;font-size:13px;padding:28px 10px;}"
                + "@media(max-width:860px){.board{grid-template-columns:1fr;}}"
                + "</style></head><body>"
                + "<header class=\"topbar\"><div><h1>👨‍🍳 Amagan Café — Kitchen Display (KDS)</h1><div class=\"sub\">Auto-refreshes every 20s &bull; Completed orders only count toward sales</div></div>"
                + "<div class=\"nav-btns\"><a class=\"n-btn back\" href=\"/admin/dashboard\">← Back to Dashboard</a><a class=\"n-btn pri\" href=\"/menu\">📱 QR Menu</a><a class=\"n-btn\" href=\"/admin/kds\">🔄 Refresh</a></div></header>"
                + "<section class=\"kpi-strip\">"
                + "<div class=\"kpi\"><small>Today's Completed Sales</small><strong>₹" + todayCompletedSales + "</strong></div>"
                + "<div class=\"kpi\"><small>Completed Orders</small><strong style=\"color:#60a5fa;\">" + completedCount + "</strong></div>"
                + "<div class=\"kpi\"><small>Active in Kitchen</small><strong style=\"color:#fbbf24;\">" + (pendingCount + preparingCount + readyCount) + "</strong></div>"
                + "</section>"
                + "<div class=\"toolbar\"><input id=\"kSearch\" class=\"k-search\" type=\"search\" placeholder=\"🔍 Search by Order ID, Table, Guest, or Item...\"></div>"
                + "<main class=\"board\">"
                + "<section class=\"col\"><div class=\"col-h\"><span><i class=\"dot d-red\"></i>Received / New Order</span><span class=\"cnt\">" + pendingCount + "</span></div>" + colNew + "</section>"
                + "<section class=\"col\"><div class=\"col-h\"><span><i class=\"dot d-amb\"></i>Preparing</span><span class=\"cnt\">" + preparingCount + "</span></div>" + colPrep + "</section>"
                + "<section class=\"col\"><div class=\"col-h\"><span><i class=\"dot d-grn\"></i>Ready to Serve</span><span class=\"cnt\">" + readyCount + "</span></div>" + colReady + "</section>"
                + "</main>"
                + "<script>"
                + "const ks=document.getElementById('kSearch'),kcards=Array.from(document.querySelectorAll('.k-card'));"
                + "ks.addEventListener('input',()=>{const q=(ks.value||'').toLowerCase().trim();kcards.forEach(c=>{c.style.display=(!q||(c.getAttribute('data-q')||'').includes(q))?'':'none';});});"
                + "</script></body></html>";
    }

    @PostMapping("/admin/kds/status")
    public RedirectView updateKdsStatus(@RequestParam Long id, @RequestParam String status) {
        customerOrderRepository.findById(id).ifPresent(order -> {
            String next = status != null ? status.trim().toUpperCase() : "PENDING";
            order.setOrderStatus(next);
            if ("COMPLETED".equals(next)) {
                order.setPaymentStatus("PAID");
                order.setCompletedAt(LocalDateTime.now());
            }
            customerOrderRepository.save(order);
        });
        return new RedirectView("/admin/kds");
    }

    private String extractTableLabel(CustomerOrder o) {
        try {
            if (o.getCafeTable() != null) {
                Object tblNum = o.getCafeTable().getClass().getMethod("getTableNumber").invoke(o.getCafeTable());
                if (tblNum != null && !tblNum.toString().isBlank()) {
                    return tblNum.toString();
                }
            }
        } catch (Exception ignored) {
        }
        return "Table";
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}