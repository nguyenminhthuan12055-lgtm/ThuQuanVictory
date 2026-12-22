package com.victory.thuquan.web;

import com.victory.thuquan.domain.AppUser;
import com.victory.thuquan.domain.Role;
import com.victory.thuquan.repo.AppUserRepo;
import com.victory.thuquan.service.ActivityLogService;
import com.victory.thuquan.service.SettingService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Chỉ ADMIN: quản lý tài khoản và cấu hình. */
@RestController
@RequestMapping("/api/admin")
public class AdminApi {
    public record UserDto(Long id, String username, String fullName, String role, boolean enabled) {
        static UserDto of(AppUser u) { return new UserDto(u.getId(), u.getUsername(), u.getFullName(), u.getRole().name(), u.isEnabled()); }
    }
    public record UserRequest(String username, String fullName, String role, Boolean enabled, String password) {}

    private final AppUserRepo users;
    private final PasswordEncoder encoder;
    private final SettingService settings;
    private final ActivityLogService activity;

    public AdminApi(AppUserRepo users, PasswordEncoder encoder, SettingService settings, ActivityLogService activity) {
        this.users = users; this.encoder = encoder; this.settings = settings; this.activity = activity;
    }

    @GetMapping("/users")
    public List<UserDto> users() { return users.findAll().stream().map(UserDto::of).toList(); }

    @PostMapping("/users")
    public UserDto create(@RequestBody UserRequest r) {
        String username = r.username() == null ? "" : r.username().trim();
        if (username.isEmpty() || r.password() == null || r.password().length() < 6)
            throw new IllegalArgumentException("Cần tên đăng nhập và mật khẩu từ 6 ký tự");
        if (users.findByUsername(username).isPresent()) throw new IllegalArgumentException("Tên đăng nhập đã tồn tại");
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setFullName(r.fullName() == null || r.fullName().isBlank() ? username : r.fullName().trim());
        u.setRole(Role.valueOf(r.role()));
        u.setPasswordHash(encoder.encode(r.password()));
        u = users.save(u);
        activity.log(ActivityLogService.USER_CREATE, "Tạo tài khoản " + u.getUsername() + " (" + u.getFullName() + ", vai trò " + u.getRole().getLabel() + ")");
        return UserDto.of(u);
    }

    @PutMapping("/users/{id}")
    public UserDto update(@PathVariable Long id, @RequestBody UserRequest r, Principal me) {
        AppUser u = users.findById(id).orElseThrow();
        boolean self = u.getUsername().equals(me.getName());
        String oldName = u.getFullName();
        Role oldRole = u.getRole();
        boolean oldEnabled = u.isEnabled();

        if (r.fullName() != null && !r.fullName().isBlank()) u.setFullName(r.fullName().trim());
        if (!self) {   // không tự khóa hoặc tự hạ quyền chính mình
            if (r.role() != null) u.setRole(Role.valueOf(r.role()));
            if (r.enabled() != null) u.setEnabled(r.enabled());
        }
        boolean pwChanged = r.password() != null && !r.password().isBlank();
        if (pwChanged) {
            if (r.password().length() < 6) throw new IllegalArgumentException("Mật khẩu tối thiểu 6 ký tự");
            u.setPasswordHash(encoder.encode(r.password()));
        }
        u = users.save(u);

        List<String> c = new ArrayList<>();
        if (!oldName.equals(u.getFullName())) c.add("Họ tên: \"" + oldName + "\" → \"" + u.getFullName() + "\"");
        if (oldRole != u.getRole()) c.add("Vai trò: " + oldRole.getLabel() + " → " + u.getRole().getLabel());
        if (oldEnabled != u.isEnabled()) c.add(u.isEnabled() ? "Mở khóa tài khoản" : "Khóa tài khoản");
        if (pwChanged) c.add("Đặt lại mật khẩu");
        activity.log(ActivityLogService.USER_UPDATE, "Tài khoản " + u.getUsername() + ": " + (c.isEmpty() ? "không có thay đổi" : String.join("; ", c)));
        return UserDto.of(u);
    }

    @GetMapping("/settings")
    public Map<String, Object> settings() {
        Map<String, String> labels = new LinkedHashMap<>();
        SettingService.DEFS.forEach((k, v) -> labels.put(k, v[0]));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("values", settings.all());
        out.put("labels", labels);
        return out;
    }

    @PutMapping("/settings")
    public Map<String, Object> saveSettings(@RequestBody Map<String, String> values) {
        Map<String, String> before = settings.all();
        settings.save(values);
        Map<String, String> after = settings.all();
        List<String> c = new ArrayList<>();
        after.forEach((k, v) -> {
            if (!v.equals(before.get(k))) c.add(SettingService.DEFS.get(k)[0] + ": \"" + before.get(k) + "\" → \"" + v + "\"");
        });
        activity.log(ActivityLogService.SETTINGS_UPDATE, c.isEmpty() ? "Lưu cấu hình (không có thay đổi)" : String.join("; ", c));
        return Map.of("ok", true);
    }
}
