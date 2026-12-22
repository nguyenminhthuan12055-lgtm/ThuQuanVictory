package com.victory.thuquan.web;

import com.victory.thuquan.domain.AppUser;
import com.victory.thuquan.repo.AppUserRepo;
import com.victory.thuquan.security.ClientIp;
import com.victory.thuquan.security.JwtService;
import com.victory.thuquan.service.ActivityLogService;
import com.victory.thuquan.service.PresenceService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthApi {
    public record LoginRequest(String username, String password) {}
    public record UserInfo(String username, String fullName, String role) {
        static UserInfo of(AppUser u) { return new UserInfo(u.getUsername(), u.getFullName(), u.getRole().name()); }
    }

    private final AppUserRepo users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final PresenceService presence;
    private final ActivityLogService activity;

    public AuthApi(AppUserRepo users, PasswordEncoder encoder, JwtService jwt,
                   PresenceService presence, ActivityLogService activity) {
        this.users = users; this.encoder = encoder; this.jwt = jwt; this.presence = presence; this.activity = activity;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest req, HttpServletRequest http) {
        String name = req.username() == null ? "" : req.username().trim();
        Optional<AppUser> user = users.findByUsername(name);
        boolean passOk = user.isPresent() && req.password() != null && encoder.matches(req.password(), user.get().getPasswordHash());

        if (user.isEmpty() || !passOk || !user.get().isEnabled()) {
            String why = user.isEmpty() ? "tên đăng nhập không tồn tại" : !passOk ? "sai mật khẩu" : "tài khoản đã bị khóa";
            activity.logAs(name, user.map(u -> u.getRole().name()).orElse(""), ActivityLogService.LOGIN_FAIL,
                    "Đăng nhập không thành công (" + why + ")");
            return ResponseEntity.status(401).body(Map.of("message", "Sai tên đăng nhập hoặc mật khẩu"));
        }
        AppUser u = user.get();
        activity.logAs(u.getUsername(), u.getRole().name(), ActivityLogService.LOGIN, "Đăng nhập thành công");
        presence.touch(u.getUsername(), u.getRole().name(), ClientIp.of(http));
        Map<String, Object> out = Map.of("token", jwt.create(u.getUsername(), u.getRole().name()), "user", UserInfo.of(u));
        return ResponseEntity.ok(out);
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(Principal p) {
        activity.log(ActivityLogService.LOGOUT, "Đăng xuất");
        presence.remove(p.getName());
        return Map.of("ok", true);
    }

    /** Giao diện gọi mỗi 60 giây để báo "vẫn đang mở trang" (việc ghi nhận nằm trong JwtAuthFilter). */
    @PostMapping("/ping")
    public Map<String, Object> ping() { return Map.of("ok", true); }

    @GetMapping("/me")
    public UserInfo me(Principal p) {
        return UserInfo.of(users.findByUsername(p.getName()).orElseThrow());
    }
}
