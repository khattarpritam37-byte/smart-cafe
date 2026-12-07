package com.smartcafe.smart_cafe.controller;

import com.smartcafe.smart_cafe.entity.CafeTable;
import com.smartcafe.smart_cafe.repository.CafeTableRepository;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import java.util.List;
import java.util.UUID;

@RestController
public class TableQrController {

    private final CafeTableRepository cafeTableRepository;

    public TableQrController(CafeTableRepository cafeTableRepository) {
        this.cafeTableRepository = cafeTableRepository;
    }

    @GetMapping(value = "/admin/tables", produces = MediaType.TEXT_HTML_VALUE)
    public String tablesPage(@RequestParam(required = false) String status) {
        List<CafeTable> tables = cafeTableRepository.findByActiveTrueOrderByTableNumberAsc();

        StringBuilder rows = new StringBuilder();
        for (CafeTable t : tables) {
            String token = t.getQrCodeToken() != null ? t.getQrCodeToken() : "";
            String link = "/menu?table=" + esc(token);
            String st = t.getStatus() != null ? t.getStatus() : "AVAILABLE";
            String nextSt = "OCCUPIED".equalsIgnoreCase(st) ? "AVAILABLE" : "OCCUPIED";

            rows.append("<tr>")
                    .append("<td><strong>").append(esc(t.getTableNumber())).append("</strong></td>")
                    .append("<td>").append(t.getSeatingCapacity()).append("</td>")
                    .append("<td>").append(esc(st)).append("</td>")
                    .append("<td><code>").append(esc(token)).append("</code></td>")
                    .append("<td><a href=\"").append(link).append("\">").append(link).append("</a></td>")
                    .append("<td><form method=\"post\" action=\"/admin/tables/").append(t.getId()).append("/toggle\"><button type=\"submit\">Set ").append(nextSt).append("</button></form></td>")
                    .append("</tr>");
        }

        String msg = "";
        if ("added".equals(status)) {
            msg = "<p style=\"color:green;font-weight:bold;\">Table added!</p>";
        } else if ("updated".equals(status)) {
            msg = "<p style=\"color:green;font-weight:bold;\">Status updated!</p>";
        } else if ("error".equals(status)) {
            msg = "<p style=\"color:red;font-weight:bold;\">Invalid or duplicate table!</p>";
        }

        return "<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"><title>QR Tables</title>"
                + "<style>body{font-family:Arial,sans-serif;background:#f5f0e8;margin:0;padding:16px;}.box{max-width:960px;margin:auto;background:#fff;padding:18px;border-radius:12px;}form.add{display:flex;gap:8px;flex-wrap:wrap;margin-bottom:16px;}input,select,button{padding:9px 12px;border-radius:8px;border:1px solid #ccc;}button{background:#b45309;color:#fff;border:none;font-weight:bold;cursor:pointer;}table{width:100%;border-collapse:collapse;}th,td{padding:9px;border-bottom:1px solid #eee;text-align:left;font-size:14px;}</style>"
                + "</head><body><div class=\"box\">"
                + "<div style=\"display:flex;justify-content:space-between;align-items:center;\"><h2>Amagan QR Tables</h2><a href=\"/\">Dashboard</a></div>"
                + msg
                + "<form class=\"add\" method=\"post\" action=\"/admin/tables\">"
                + "<input type=\"text\" name=\"tableNumber\" placeholder=\"Table No (T1)\" required>"
                + "<input type=\"number\" min=\"1\" max=\"20\" name=\"seatingCapacity\" placeholder=\"Seats\" required>"
                + "<select name=\"status\"><option value=\"AVAILABLE\">AVAILABLE</option><option value=\"OCCUPIED\">OCCUPIED</option><option value=\"RESERVED\">RESERVED</option></select>"
                + "<button type=\"submit\">+ Add Table</button>"
                + "</form>"
                + "<table><thead><tr><th>Table</th><th>Seats</th><th>Status</th><th>Token</th><th>Menu Link</th><th>Action</th></tr></thead><tbody>"
                + (rows.length() > 0 ? rows : "<tr><td colspan=\"6\">No tables yet.</td></tr>")
                + "</tbody></table></div></body></html>";
    }

    @PostMapping("/admin/tables")
    public RedirectView createTable(@RequestParam String tableNumber,
                                    @RequestParam int seatingCapacity,
                                    @RequestParam(defaultValue = "AVAILABLE") String status) {
        if (tableNumber == null || tableNumber.isBlank() || seatingCapacity <= 0) {
            return new RedirectView("/admin/tables?status=error");
        }
        String cleanNo = tableNumber.trim().toUpperCase();
        boolean exists = cafeTableRepository.findAll().stream()
                .anyMatch(t -> t.getTableNumber() != null && t.getTableNumber().equalsIgnoreCase(cleanNo));
        if (exists) {
            return new RedirectView("/admin/tables?status=error");
        }

        CafeTable table = new CafeTable();
        table.setTableNumber(cleanNo);
        table.setSeatingCapacity(seatingCapacity);
        table.setStatus(status);
        table.setQrCodeToken("TBL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        table.setActive(true);
        cafeTableRepository.save(table);

        return new RedirectView("/admin/tables?status=added");
    }

    @PostMapping("/admin/tables/{id}/toggle")
    public RedirectView toggleStatus(@PathVariable Long id) {
        CafeTable table = cafeTableRepository.findById(id).orElse(null);
        if (table == null) {
            return new RedirectView("/admin/tables?status=error");
        }
        String next = "OCCUPIED".equalsIgnoreCase(table.getStatus()) ? "AVAILABLE" : "OCCUPIED";
        table.setStatus(next);
        cafeTableRepository.save(table);
        return new RedirectView("/admin/tables?status=updated");
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}