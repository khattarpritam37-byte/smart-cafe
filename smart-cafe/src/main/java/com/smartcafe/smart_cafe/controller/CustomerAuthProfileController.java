package com.smartcafe.smart_cafe.controller;

import com.smartcafe.smart_cafe.entity.CafeUser;
import com.smartcafe.smart_cafe.entity.CustomerOrder;
import com.smartcafe.smart_cafe.repository.CafeUserRepository;
import com.smartcafe.smart_cafe.repository.CustomerOrderRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@RestController
public class CustomerAuthProfileController {

    public static final String SESSION_USER_ID = "LOGGED_CAFE_USER_ID";
    public static final String SESSION_USER_NAME = "LOGGED_CAFE_USER_NAME";
    public static final String SESSION_USER_PHONE = "CUSTOMER_PHONE";
    public static final String SESSION_ROLE = "LOGGED_ROLE";

    private final CafeUserRepository cafeUserRepository;
    private final CustomerOrderRepository customerOrderRepository;

    @Value("${app.admin.email:admin@smartcafe.com}")
    private String adminEmail;

    @Value("${app.admin.password:admin123}")
    private String adminPassword;

    public CustomerAuthProfileController(CafeUserRepository cafeUserRepository,
                                         CustomerOrderRepository customerOrderRepository) {
        this.cafeUserRepository = cafeUserRepository;
        this.customerOrderRepository = customerOrderRepository;
    }

    @GetMapping(value = "/menu/auth", produces = MediaType.TEXT_HTML_VALUE)
    public String authPage(@RequestParam(required = false) String mode,
                           @RequestParam(required = false) String error,
                           @RequestParam(required = false) String table,
                           HttpSession session) {
        String tblParam = (table != null && !table.isBlank()) ? table.trim() : "";
        String menuTarget = "/menu" + (!tblParam.isBlank() ? "?table=" + esc(tblParam) : "");

        String role = (String) session.getAttribute(SESSION_ROLE);
        if ("ADMIN".equalsIgnoreCase(role)) {
            return "<script>location.href='/admin/dashboard';</script>";
        }
        if (session.getAttribute(SESSION_USER_ID) != null) {
            return "<script>location.href='" + menuTarget + "';</script>";
        }

        boolean isSignup = "signup".equalsIgnoreCase(mode);
        String errMsg = "";
        if ("invalid_login".equals(error)) {
            errMsg = "<div class=\"err\">⚠️ Email/Phone ya Password galat hai.</div>";
        } else if ("exists".equals(error)) {
            errMsg = "<div class=\"err\">⚠️ Is Email ya Phone number se account pehle se bana hai. Login karein.</div>";
        } else if ("missing".equals(error)) {
            errMsg = "<div class=\"err\">⚠️ Kripya sabhi zaroori fields sahi tarike se bharein.</div>";
        }

        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
                + "<title>Amagan Café — Login &amp; Signup</title><style>"
                + "*{box-sizing:border-box;}body{margin:0;font-family:'Segoe UI',Arial,sans-serif;background:#f5f1ea;color:#1c1917;min-height:100vh;}"
                + ".top{background:linear-gradient(135deg,#18110d,#3b2416);color:#fff;padding:16px;display:flex;justify-content:space-between;align-items:center;gap:10px;}"
                + ".top a{color:#fff;text-decoration:none;background:rgba(255,255,255,0.15);padding:7px 12px;border-radius:999px;font-size:12px;font-weight:700;}"
                + ".box{max-width:440px;margin:24px auto;background:#fff;border:1px solid #e7e5e4;border-radius:20px;padding:20px;box-shadow:0 10px 26px rgba(28,20,16,0.08);}"
                + ".tabs{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-bottom:16px;}"
                + ".tab{padding:10px;border-radius:12px;border:1.5px solid #d6d3d1;background:#fafaf9;font-weight:800;font-size:14px;cursor:pointer;}"
                + ".tab.act{border-color:#15803d;background:#f0fdf4;color:#14532d;}"
                + ".lbl{display:block;font-size:12px;font-weight:700;color:#44403c;margin:8px 0 4px;}"
                + ".in{width:100%;min-height:44px;padding:10px 12px;border-radius:11px;border:1px solid #d6d3d1;font-size:14px;}"
                + ".btn{width:100%;margin-top:14px;padding:12px;border:none;border-radius:999px;background:#15803d;color:#fff;font-size:15px;font-weight:800;cursor:pointer;}"
                + ".err{background:#fee2e2;color:#991b1b;padding:10px 12px;border-radius:10px;font-size:13px;font-weight:700;margin-bottom:12px;}"
                + ".hint{margin-top:12px;font-size:12px;color:#78716c;text-align:center;}"
                + "</style></head><body>"
                + "<header class=\"top\"><strong>☕ AMAGAN CAFÉ</strong><a href=\"" + menuTarget + "\">← Back to Menu</a></header>"
                + "<div class=\"box\">" + errMsg
                + "<div class=\"tabs\">"
                + "<button type=\"button\" id=\"tLogin\" class=\"tab " + (!isSignup ? "act" : "") + "\" onclick=\"sw('login')\">Login</button>"
                + "<button type=\"button\" id=\"tSignup\" class=\"tab " + (isSignup ? "act" : "") + "\" onclick=\"sw('signup')\">Signup</button>"
                + "</div>"

                + "<form id=\"fLogin\" method=\"post\" action=\"/menu/auth/login\" style=\"display:" + (!isSignup ? "block" : "none") + "\">"
                + "<input type=\"hidden\" name=\"table\" value=\"" + esc(tblParam) + "\">"
                + "<label class=\"lbl\">Email ya Phone Number *</label>"
                + "<input class=\"in\" type=\"text\" name=\"identifier\" placeholder=\"📧 Email ya 📱 Phone Number\" required>"
                + "<label class=\"lbl\">Password *</label>"
                + "<input class=\"in\" type=\"password\" name=\"password\" placeholder=\"🔒 Password\" required>"
                + "<button type=\"submit\" class=\"btn\">Login &amp; Go to Menu</button>"
                + "<div class=\"hint\">Admin login → Dashboard &bull; User login → Menu</div>"
                + "</form>"

                + "<form id=\"fSignup\" method=\"post\" action=\"/menu/auth/signup\" style=\"display:" + (isSignup ? "block" : "none") + "\">"
                + "<input type=\"hidden\" name=\"table\" value=\"" + esc(tblParam) + "\">"
                + "<label class=\"lbl\">Full Name *</label>"
                + "<input class=\"in\" type=\"text\" name=\"fullName\" placeholder=\"👤 Aapka Naam\" required>"
                + "<label class=\"lbl\">Email Address *</label>"
                + "<input class=\"in\" type=\"email\" name=\"email\" placeholder=\"📧 aap@example.com\" required>"
                + "<label class=\"lbl\">Phone Number (10 digits) *</label>"
                + "<input class=\"in\" type=\"tel\" name=\"phone\" placeholder=\"📱 9876543210\" required>"
                + "<label class=\"lbl\">Password *</label>"
                + "<input class=\"in\" type=\"password\" name=\"password\" minlength=\"4\" placeholder=\"🔒 Password banayein\" required>"
                + "<button type=\"submit\" class=\"btn\">Create Account &amp; Go to Menu</button>"
                + "</form>"
                + "</div>"
                + "<script>"
                + "function sw(m){"
                + "document.getElementById('fLogin').style.display=(m==='login')?'block':'none';"
                + "document.getElementById('fSignup').style.display=(m==='signup')?'block':'none';"
                + "document.getElementById('tLogin').classList.toggle('act',m==='login');"
                + "document.getElementById('tSignup').classList.toggle('act',m==='signup');}"
                + "</script></body></html>";
    }

    @PostMapping("/menu/auth/signup")
    public RedirectView signup(@RequestParam String fullName,
                               @RequestParam String email,
                               @RequestParam String phone,
                               @RequestParam String password,
                               @RequestParam(required = false) String table,
                               HttpSession session) {
        String nameClean = fullName != null ? fullName.trim() : "";
        String emailClean = email != null ? email.trim().toLowerCase() : "";
        String phoneClean = normalizePhone(phone);
        String passClean = password != null ? password.trim() : "";

        if (nameClean.isBlank() || emailClean.isBlank() || phoneClean.length() < 10 || passClean.isBlank()) {
            return new RedirectView("/menu/auth?mode=signup&error=missing");
        }
        if (emailClean.equalsIgnoreCase(adminEmail)
                || cafeUserRepository.findByEmailIgnoreCase(emailClean).isPresent()
                || cafeUserRepository.findByPhone(phoneClean).isPresent()) {
            return new RedirectView("/menu/auth?mode=signup&error=exists");
        }

        CafeUser user = new CafeUser();
        user.setFullName(nameClean);
        user.setEmail(emailClean);
        user.setPhone(phoneClean);
        user.setPassword(passClean);
        CafeUser saved = cafeUserRepository.save(user);

        setSessionUser(session, saved);
        return new RedirectView("/menu" + ((table != null && !table.isBlank()) ? "?table=" + table.trim() : ""));
    }

    @PostMapping("/menu/auth/login")
    public RedirectView login(@RequestParam String identifier,
                              @RequestParam String password,
                              @RequestParam(required = false) String table,
                              HttpSession session) {
        String idClean = identifier != null ? identifier.trim() : "";
        String passClean = password != null ? password.trim() : "";
        if (idClean.isBlank() || passClean.isBlank()) {
            return new RedirectView("/menu/auth?error=invalid_login");
        }

        if (idClean.equalsIgnoreCase(adminEmail) && passClean.equals(adminPassword)) {
            session.removeAttribute(SESSION_USER_ID);
            session.removeAttribute(SESSION_USER_NAME);
            session.removeAttribute(SESSION_USER_PHONE);
            session.setAttribute(SESSION_ROLE, "ADMIN");
            return new RedirectView("/admin/dashboard");
        }

        Optional<CafeUser> found = cafeUserRepository.findByEmailIgnoreCase(idClean);
        if (found.isEmpty()) {
            String ph = normalizePhone(idClean);
            if (ph.length() >= 10) {
                found = cafeUserRepository.findByPhone(ph);
            }
        }

        if (found.isEmpty() || !passClean.equals(found.get().getPassword())) {
            return new RedirectView("/menu/auth?error=invalid_login");
        }

        setSessionUser(session, found.get());
        return new RedirectView("/menu" + ((table != null && !table.isBlank()) ? "?table=" + table.trim() : ""));
    }

    @GetMapping(value = "/menu/profile", produces = MediaType.TEXT_HTML_VALUE)
    public String profilePage(@RequestParam(required = false) String saved,
                              @RequestParam(required = false) String table,
                              HttpSession session) {
        if ("ADMIN".equalsIgnoreCase((String) session.getAttribute(SESSION_ROLE))) {
            return "<script>location.href='/admin/dashboard';</script>";
        }

        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) {
            return "<script>location.href='/menu/auth';</script>";
        }

        Optional<CafeUser> opt = cafeUserRepository.findById(userId);
        if (opt.isEmpty()) {
            session.invalidate();
            return "<script>location.href='/menu/auth';</script>";
        }
        CafeUser user = opt.get();

        List<CustomerOrder> myOrders = new ArrayList<>();
        for (CustomerOrder o : customerOrderRepository.findAll()) {
            if (o.getCustomerPhone() != null && normalizePhone(o.getCustomerPhone()).equals(user.getPhone())) {
                myOrders.add(o);
            }
        }
        myOrders.sort(Comparator.comparing(CustomerOrder::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));

        StringBuilder ordersHtml = new StringBuilder();
        for (CustomerOrder o : myOrders) {
            String code = o.getOrderNumber() != null ? o.getOrderNumber() : ("#" + o.getId());
            ordersHtml.append("<div class=\"o-row\"><div><strong>").append(esc(code)).append("</strong> &bull; <span class=\"tag\">")
                    .append(esc(o.getOrderStatus())).append("</span><div class=\"sub\">").append(esc(o.getSpecialInstructions()))
                    .append("</div></div><strong>₹").append(o.getTotalAmount()).append("</strong></div>");
        }
        if (ordersHtml.length() == 0) {
            ordersHtml.append("<div class=\"sub\">Abhi is number par koi order nahi hai.</div>");
        }

        String tblParam = (table != null && !table.isBlank()) ? "?table=" + esc(table.trim()) : "";

        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
                + "<title>My Profile — Amagan Café</title><style>"
                + "*{box-sizing:border-box;}body{margin:0;font-family:'Segoe UI',Arial,sans-serif;background:#f5f1ea;color:#1c1917;padding-bottom:30px;}"
                + ".top{background:linear-gradient(135deg,#18110d,#3b2416);color:#fff;padding:16px;display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;}"
                + ".top-r{display:flex;gap:8px;align-items:center;}.top a,.top button{color:#fff;text-decoration:none;background:rgba(255,255,255,0.16);border:none;padding:7px 12px;border-radius:999px;font-size:12px;font-weight:700;cursor:pointer;}"
                + ".wrap{max-width:680px;margin:18px auto;padding:0 14px;}"
                + ".card{background:#fff;border:1px solid #e7e5e4;border-radius:18px;padding:18px;margin-bottom:14px;box-shadow:0 6px 18px rgba(28,20,16,0.05);}"
                + ".lbl{display:block;font-size:12px;font-weight:700;color:#44403c;margin:8px 0 4px;}"
                + ".in{width:100%;min-height:42px;padding:9px 12px;border-radius:10px;border:1px solid #d6d3d1;font-size:14px;}"
                + ".btn{margin-top:12px;padding:10px 18px;border:none;border-radius:999px;background:#15803d;color:#fff;font-weight:800;cursor:pointer;}"
                + ".ok{background:#dcfce7;color:#166534;padding:10px 12px;border-radius:10px;font-weight:700;font-size:13px;margin-bottom:12px;}"
                + ".o-row{display:flex;justify-content:space-between;gap:10px;padding:10px 0;border-bottom:1px solid #f5f5f4;}.tag{background:#dcfce7;color:#166534;padding:2px 7px;border-radius:999px;font-size:11px;font-weight:800;}.sub{font-size:12px;color:#78716c;margin-top:3px;}"
                + "</style></head><body>"
                + "<header class=\"top\"><strong>👤 " + esc(user.getFullName()) + "</strong>"
                + "<div class=\"top-r\"><a href=\"/menu" + tblParam + "\">🍽️ Order Menu</a><form method=\"post\" action=\"/menu/profile/logout\" style=\"margin:0;\"><button type=\"submit\">Logout</button></form></div></header>"
                + "<main class=\"wrap\">"
                + ("1".equals(saved) ? "<div class=\"ok\">✅ Profile update ho gaya!</div>" : "")
                + "<div class=\"card\"><h2 style=\"margin:0 0 8px;font-size:17px;\">Profile Details</h2>"
                + "<form method=\"post\" action=\"/menu/profile/update\">"
                + "<label class=\"lbl\">Full Name</label><input class=\"in\" type=\"text\" name=\"fullName\" value=\"" + esc(user.getFullName()) + "\" required>"
                + "<label class=\"lbl\">Email</label><input class=\"in\" type=\"email\" value=\"" + esc(user.getEmail()) + "\" disabled>"
                + "<label class=\"lbl\">Phone Number</label><input class=\"in\" type=\"text\" value=\"" + esc(user.getPhone()) + "\" disabled>"
                + "<label class=\"lbl\">Default Delivery Address</label><input class=\"in\" type=\"text\" name=\"defaultAddress\" value=\"" + esc(user.getDefaultAddress()) + "\" placeholder=\"🏠 House/Flat, Street, Area\">"
                + "<button type=\"submit\" class=\"btn\">Save Profile</button>"
                + "</form></div>"
                + "<div class=\"card\"><h2 style=\"margin:0 0 8px;font-size:17px;\">My Orders</h2>" + ordersHtml + "</div>"
                + "</main></body></html>";
    }

    @PostMapping("/menu/profile/update")
    public RedirectView updateProfile(@RequestParam String fullName,
                                      @RequestParam(required = false) String defaultAddress,
                                      HttpSession session) {
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        if (userId == null) {
            return new RedirectView("/menu/auth");
        }
        cafeUserRepository.findById(userId).ifPresent(u -> {
            if (fullName != null && !fullName.isBlank()) {
                u.setFullName(fullName.trim());
                session.setAttribute(SESSION_USER_NAME, u.getFullName());
            }
            u.setDefaultAddress(defaultAddress != null ? defaultAddress.trim() : "");
            cafeUserRepository.save(u);
        });
        return new RedirectView("/menu/profile?saved=1");
    }

    @PostMapping("/menu/profile/logout")
    public RedirectView logout(HttpSession session) {
        session.removeAttribute(SESSION_USER_ID);
        session.removeAttribute(SESSION_USER_NAME);
        session.removeAttribute(SESSION_USER_PHONE);
        session.removeAttribute(SESSION_ROLE);
        return new RedirectView("/menu/auth");
    }

    private void setSessionUser(HttpSession session, CafeUser user) {
        session.setAttribute(SESSION_ROLE, "USER");
        session.setAttribute(SESSION_USER_ID, user.getId());
        session.setAttribute(SESSION_USER_NAME, user.getFullName());
        session.setAttribute(SESSION_USER_PHONE, user.getPhone());
    }

    private String normalizePhone(String raw) {
        if (raw == null) return "";
        String d = raw.replaceAll("[^0-9]", "");
        if (d.length() > 10 && d.startsWith("91")) {
            d = d.substring(d.length() - 10);
        }
        return d;
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}