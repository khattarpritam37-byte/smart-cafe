package com.smartcafe.smart_cafe.controller;

import com.smartcafe.smart_cafe.entity.AdminUser;
import com.smartcafe.smart_cafe.repository.AdminUserRepository;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.view.RedirectView;

@Controller
public class AuthPageController {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthPageController(AdminUserRepository adminUserRepository,
                              PasswordEncoder passwordEncoder) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping(value = "/auth", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public String authPage(@RequestParam(required = false) String error,
                           @RequestParam(required = false) String logout,
                           @RequestParam(required = false) String signup) {
        String alertHtml = "";
        if (error != null) {
            alertHtml = "<div class=\"msg err\">Invalid username ya password. Dobara try karo.</div>";
        } else if (logout != null) {
            alertHtml = "<div class=\"msg ok\">Aap successfully logout ho gaye hain.</div>";
        } else if ("success".equals(signup)) {
            alertHtml = "<div class=\"msg ok\">Account ban gaya! Ab username aur password se login karo.</div>";
        } else if ("exists".equals(signup)) {
            alertHtml = "<div class=\"msg err\">Yeh username pehle se exist karta hai. Dusra username try karo.</div>";
        }

        return "<!DOCTYPE html>"
                + "<html lang=\"en\">"
                + "<head>"
                + "<meta charset=\"UTF-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
                + "<title>Smart Café • Login &amp; Signup</title>"
                + "<style>"
                + "*{box-sizing:border-box;}"
                + "body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;padding:20px;font-family:'Segoe UI',system-ui,sans-serif;background:linear-gradient(135deg,#171411 0%,#2d2015 55%,#45270c 100%);color:#1c1917;}"
                + ".box{width:100%;max-width:430px;background:#fff;border-radius:18px;padding:28px;box-shadow:0 20px 50px rgba(0,0,0,0.28);}"
                + ".brand{text-align:center;margin-bottom:20px;}"
                + ".brand h1{margin:0;font-size:24px;color:#171411;}"
                + ".brand p{margin:4px 0 0;font-size:13px;color:#78716c;}"
                + ".tabs{display:grid;grid-template-columns:1fr 1fr;gap:8px;background:#f5f0e8;padding:5px;border-radius:12px;margin-bottom:18px;}"
                + ".tab-btn{border:none;background:transparent;padding:10px;border-radius:9px;font-weight:700;font-size:14px;cursor:pointer;color:#57534e;}"
                + ".tab-btn.active{background:#d97706;color:#fff;}"
                + ".form-panel{display:none;}"
                + ".form-panel.active{display:block;}"
                + ".field{margin-bottom:13px;}"
                + ".field label{display:block;font-size:12px;font-weight:700;color:#44403c;margin-bottom:5px;}"
                + ".field input{width:100%;height:42px;padding:0 12px;border:1px solid #d6d3d1;border-radius:10px;font-size:14px;}"
                + ".field input:focus{outline:none;border-color:#d97706;}"
                + ".submit-btn{width:100%;height:44px;border:none;border-radius:10px;background:linear-gradient(135deg,#d97706,#b45309);color:#fff;font-weight:700;font-size:15px;cursor:pointer;margin-top:4px;}"
                + ".msg{padding:10px 12px;border-radius:10px;font-size:13px;font-weight:600;margin-bottom:14px;}"
                + ".msg.err{background:#fee2e2;color:#991b1b;}"
                + ".msg.ok{background:#dcfce7;color:#166534;}"
                + ".hint{margin-top:14px;font-size:12px;color:#78716c;text-align:center;}"
                + "</style>"
                + "</head>"
                + "<body>"
                + "<div class=\"box\">"
                + "<div class=\"brand\"><h1>Smart Café</h1><p>Admin &amp; Staff Access</p></div>"
                + alertHtml
                + "<div class=\"tabs\">"
                + "<button type=\"button\" id=\"loginTab\" class=\"tab-btn active\" onclick=\"switchTab('login')\">Login</button>"
                + "<button type=\"button\" id=\"signupTab\" class=\"tab-btn\" onclick=\"switchTab('signup')\">Sign Up</button>"
                + "</div>"
                + "<div id=\"loginPanel\" class=\"form-panel active\">"
                + "<form method=\"post\" action=\"/login\">"
                + "<div class=\"field\"><label>Username</label><input type=\"text\" name=\"username\" required placeholder=\"Enter username\"></div>"
                + "<div class=\"field\"><label>Password</label><input type=\"password\" name=\"password\" required placeholder=\"Enter password\"></div>"
                + "<button type=\"submit\" class=\"submit-btn\">Sign In</button>"
                + "</form>"
                + "<div class=\"hint\">Default demo: <strong>admin</strong> / <strong>admin123</strong></div>"
                + "</div>"
                + "<div id=\"signupPanel\" class=\"form-panel\">"
                + "<form method=\"post\" action=\"/signup\">"
                + "<div class=\"field\"><label>Full Name</label><input type=\"text\" name=\"fullName\" required placeholder=\"Your name\"></div>"
                + "<div class=\"field\"><label>Username</label><input type=\"text\" name=\"username\" required placeholder=\"Choose username\"></div>"
                + "<div class=\"field\"><label>Email</label><input type=\"email\" name=\"email\" placeholder=\"you@example.com\"></div>"
                + "<div class=\"field\"><label>Password</label><input type=\"password\" name=\"password\" required minlength=\"4\" placeholder=\"Create password\"></div>"
                + "<button type=\"submit\" class=\"submit-btn\">Create Account</button>"
                + "</form>"
                + "</div>"
                + "</div>"
                + "<script>"
                + "function switchTab(mode){"
                + "const isLogin = mode === 'login';"
                + "document.getElementById('loginTab').classList.toggle('active', isLogin);"
                + "document.getElementById('signupTab').classList.toggle('active', !isLogin);"
                + "document.getElementById('loginPanel').classList.toggle('active', isLogin);"
                + "document.getElementById('signupPanel').classList.toggle('active', !isLogin);"
                + "}"
                + ("exists".equals(signup) ? "switchTab('signup');" : "")
                + "</script>"
                + "</body>"
                + "</html>";
    }

    @PostMapping("/signup")
    public RedirectView handleSignup(@RequestParam String fullName,
                                     @RequestParam String username,
                                     @RequestParam(required = false) String email,
                                     @RequestParam String password) {
        String cleanUsername = username == null ? "" : username.trim();
        if (cleanUsername.isEmpty() || password == null || password.isBlank()) {
            return new RedirectView("/auth?signup=error");
        }
        if (adminUserRepository.findByUsername(cleanUsername).isPresent()) {
            return new RedirectView("/auth?signup=exists");
        }

        AdminUser user = new AdminUser();
        user.setFullName(fullName != null && !fullName.isBlank() ? fullName.trim() : cleanUsername);
        user.setUsername(cleanUsername);
        user.setEmail(email != null && !email.isBlank() ? email.trim() : cleanUsername + "@smartcafe.local");
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setCafeName("Smart Cafe");
        user.setRole("ROLE_ADMIN");
        user.setActive(true);
        adminUserRepository.save(user);

        return new RedirectView("/auth?signup=success");
    }
}