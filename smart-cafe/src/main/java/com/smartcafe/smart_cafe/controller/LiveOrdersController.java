package com.smartcafe.smart_cafe.controller;

import com.smartcafe.smart_cafe.entity.CustomerOrder;
import com.smartcafe.smart_cafe.repository.CustomerOrderRepository;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
public class LiveOrdersController {

    private final CustomerOrderRepository customerOrderRepository;

    public LiveOrdersController(CustomerOrderRepository customerOrderRepository) {
        this.customerOrderRepository = customerOrderRepository;
    }

    @GetMapping(value = "/admin/orders", produces = MediaType.TEXT_HTML_VALUE)
    public String ordersPage(@RequestParam(required = false) String status) {
        List<CustomerOrder> orders = customerOrderRepository.findAllByOrderByCreatedAtDesc();

        StringBuilder rows = new StringBuilder();
        for (CustomerOrder o : orders) {
            String ordNum = (o.getOrderNumber() != null && !o.getOrderNumber().isBlank())
                    ? o.getOrderNumber() : ("ORD-" + o.getId());
            String guest = (o.getCustomerName() != null && !o.getCustomerName().isBlank())
                    ? o.getCustomerName() : "Guest";
            String st = (o.getOrderStatus() != null && !o.getOrderStatus().isBlank())
                    ? o.getOrderStatus() : "PENDING";
            String pay = (o.getPaymentStatus() != null && !o.getPaymentStatus().isBlank())
                    ? o.getPaymentStatus() : "UNPAID";
            BigDecimal amt = (o.getTotalAmount() != null) ? o.getTotalAmount() : BigDecimal.ZERO;

            String notes = readOptionalString(o, "getNotes", "getOrderNotes", "getItemsSummary", "getSummary");
            String notesHtml = (notes != null && !notes.isBlank())
                    ? "<div class=\"items-note\">" + esc(notes) + "</div>"
                    : "<div class=\"items-note muted\">Standard café order</div>";

            String stClass = switch (st.toUpperCase()) {
                case "COMPLETED" -> "tag ok";
                case "PREPARING", "ACCEPTED" -> "tag prep";
                case "CANCELLED" -> "tag cancel";
                default -> "tag pend";
            };
            String payClass = "PAID".equalsIgnoreCase(pay) ? "tag ok" : "tag pend";

            rows.append("<tr>")
                    .append("<td data-l=\"Order\"><strong>").append(esc(ordNum)).append("</strong></td>")
                    .append("<td data-l=\"Guest &amp; Items\"><div class=\"g-name\">").append(esc(guest)).append("</div>").append(notesHtml).append("</td>")
                    .append("<td data-l=\"Status\"><span class=\"").append(stClass).append("\">").append(esc(st)).append("</span></td>")
                    .append("<td data-l=\"Payment\"><span class=\"").append(payClass).append("\">").append(esc(pay)).append("</span></td>")
                    .append("<td data-l=\"Amount\"><strong>₹").append(amt).append("</strong></td>")
                    .append("<td data-l=\"Actions\"><div class=\"act\">")
                    .append("<form method=\"post\" action=\"/admin/orders/").append(o.getId()).append("/status?val=PREPARING\"><button type=\"submit\" class=\"mini\">Preparing</button></form>")
                    .append("<form method=\"post\" action=\"/admin/orders/").append(o.getId()).append("/status?val=COMPLETED\"><button type=\"submit\" class=\"mini good\">Complete</button></form>")
                    .append("<form method=\"post\" action=\"/admin/orders/").append(o.getId()).append("/pay\"><button type=\"submit\" class=\"mini pay\">Mark Paid</button></form>")
                    .append("</div></td>")
                    .append("</tr>");
        }

        String banner = "";
        if ("updated".equals(status)) {
            banner = "<div class=\"msg ok-box\">Order updated!</div>";
        } else if ("test-added".equals(status)) {
            banner = "<div class=\"msg ok-box\">Test order created!</div>";
        } else if ("error".equals(status)) {
            banner = "<div class=\"msg err-box\">Order update nahi ho paya.</div>";
        }

        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"><title>Amagan Live Orders</title><style>"
                + ":root{--bg:#f5f0e8;--card:#fff;--ink:#1c1917;--mut:#78716c;--ln:#e7e2d8;--br:#b45309;}"
                + "*{box-sizing:border-box;}body{margin:0;font-family:'Segoe UI',Arial,sans-serif;background:var(--bg);color:var(--ink);padding:16px;}"
                + ".box{max-width:1100px;margin:0 auto;background:var(--card);border:1px solid var(--ln);border-radius:16px;padding:20px;box-shadow:0 6px 20px rgba(0,0,0,0.04);}"
                + ".top{display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:16px;}"
                + ".top h2{margin:0;font-size:24px;}.top small{display:block;font-size:12px;color:var(--mut);}"
                + ".top-btns{display:flex;gap:8px;flex-wrap:wrap;align-items:center;}"
                + ".back{text-decoration:none;background:#1c1917;color:#fff;padding:10px 14px;border-radius:10px;font-weight:600;font-size:13px;}"
                + ".test-btn{min-height:38px;padding:8px 13px;border-radius:10px;border:none;background:linear-gradient(135deg,#d97706,#b45309);color:#fff;font-weight:700;font-size:13px;cursor:pointer;}"
                + ".t-wrap{overflow-x:auto;border:1px solid var(--ln);border-radius:12px;}table{width:100%;border-collapse:collapse;}th,td{padding:11px 12px;border-bottom:1px solid var(--ln);text-align:left;font-size:14px;vertical-align:middle;}"
                + "th{background:#faf8f5;color:var(--mut);font-size:11px;text-transform:uppercase;}"
                + ".g-name{font-weight:700;}.items-note{font-size:12px;color:#44403c;margin-top:3px;}.items-note.muted{color:var(--mut);}"
                + ".tag{padding:4px 9px;border-radius:999px;font-size:11px;font-weight:700;}"
                + ".tag.ok{background:#dcfce7;color:#166534;}.tag.prep{background:#dbeafe;color:#1d4ed8;}.tag.pend{background:#fef3c7;color:#92400e;}.tag.cancel{background:#fee2e2;color:#991b1b;}"
                + ".act{display:flex;gap:5px;flex-wrap:wrap;}.act form{margin:0;}.mini{min-height:32px;padding:4px 9px;border-radius:8px;border:1px solid #d6d3d1;background:#fff;font-size:12px;font-weight:700;cursor:pointer;}"
                + ".mini.good{background:#ecfdf5;border-color:#86efac;color:#166534;}.mini.pay{background:#fffbeb;border-color:#fcd34d;color:#92400e;}"
                + ".msg{padding:10px 14px;border-radius:10px;margin-bottom:14px;font-weight:600;font-size:14px;}.ok-box{background:#dcfce7;color:#166534;}.err-box{background:#fee2e2;color:#991b1b;}"
                + "@media(max-width:780px){.t-wrap{border:none;overflow:visible;}table,thead,tbody,th,tr,td{display:block;width:100%;}thead{display:none;}tbody tr{background:#fff;border:1px solid var(--ln);border-radius:12px;padding:10px;margin-bottom:10px;}tbody tr td{display:flex;justify-content:space-between;align-items:center;border:none;padding:5px 2px;gap:8px;}tbody tr td:before{content:attr(data-l);font-size:12px;font-weight:700;color:var(--mut);}tbody tr td[data-l=\"Guest &amp; Items\"]{flex-direction:column;align-items:flex-start;}}"
                + "</style></head><body><div class=\"box\">"
                + "<div class=\"top\"><div><h2>Amagan Live Orders<small>Kitchen queue, items &amp; payment status</small></div>"
                + "<div class=\"top-btns\"><form method=\"post\" action=\"/admin/orders/test\" style=\"margin:0;\"><button type=\"submit\" class=\"test-btn\">+ Add Test Order</button></form><a class=\"back\" href=\"/\">&larr; Dashboard</a></div></div>"
                + banner
                + "<div class=\"t-wrap\"><table><thead><tr><th>Order</th><th>Guest &amp; Items</th><th>Status</th><th>Payment</th><th>Amount</th><th>Actions</th></tr></thead><tbody>"
                + (!rows.isEmpty() ? rows.toString() : "<tr><td colspan=\"6\">Abhi koi order nahi hai. Upar '+ Add Test Order' dabakar test karo.</td></tr>")
                + "</tbody></table></div></div></body></html>";
    }

    @PostMapping("/admin/orders/{id}/status")
    public RedirectView updateStatus(@PathVariable Long id, @RequestParam String val) {
        CustomerOrder order = customerOrderRepository.findById(id).orElse(null);
        if (order == null || val == null || val.isBlank()) {
            return new RedirectView("/admin/orders?status=error");
        }
        order.setOrderStatus(val.trim().toUpperCase());
        customerOrderRepository.save(order);
        return new RedirectView("/admin/orders?status=updated");
    }

    @PostMapping("/admin/orders/{id}/pay")
    public RedirectView markPaid(@PathVariable Long id) {
        CustomerOrder order = customerOrderRepository.findById(id).orElse(null);
        if (order == null) {
            return new RedirectView("/admin/orders?status=error");
        }
        order.setPaymentStatus("PAID");
        customerOrderRepository.save(order);
        return new RedirectView("/admin/orders?status=updated");
    }

    @PostMapping("/admin/orders/test")
    public RedirectView createTestOrder() {
        CustomerOrder order = new CustomerOrder();
        order.setOrderNumber("AMG-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        order.setCustomerName("Guest");
        order.setOrderStatus("PENDING");
        order.setPaymentStatus("UNPAID");
        order.setTotalAmount(BigDecimal.valueOf(240));
        order.setCreatedAt(LocalDateTime.now());
        customerOrderRepository.save(order);
        return new RedirectView("/admin/orders?status=test-added");
    }

    private String readOptionalString(Object target, String... methodNames) {
        for (String mName : methodNames) {
            try {
                Method m = target.getClass().getMethod(mName);
                Object val = m.invoke(target);
                if (val != null) {
                    return val.toString();
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}