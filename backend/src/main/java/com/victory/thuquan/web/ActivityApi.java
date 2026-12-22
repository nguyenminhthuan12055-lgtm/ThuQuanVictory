package com.victory.thuquan.web;

import com.victory.thuquan.domain.AppUser;
import com.victory.thuquan.repo.AppUserRepo;
import com.victory.thuquan.service.ActivityLogService;
import com.victory.thuquan.service.PresenceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Chỉ ADMIN (cấu hình trong SecurityConfig: /api/admin/**). */
@RestController
@RequestMapping("/api/admin")
public class ActivityApi {
    public record OnlineUser(String username, String fullName, String role, String lastSeen, long secondsAgo, String ip) {}

    private final ActivityLogService activity;
    private final PresenceService presence;
    private final AppUserRepo users;

    public ActivityApi(ActivityLogService activity, PresenceService presence, AppUserRepo users) {
        this.activity = activity; this.presence = presence; this.users = users;
    }

    @GetMapping("/activity")
    public Map<String, Object> list(@RequestParam(required = false) String user,
                                    @RequestParam(required = false) String action,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                    @RequestParam(required = false) String q,
                                    @RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "50") int size) {
        return activity.query(user, action, from, to, q, page, size);
    }

    @GetMapping("/activity/summary")
    public List<Map<String, Object>> summary(@RequestParam(required = false) String user,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return activity.summary(user, from, to);
    }

    @GetMapping("/activity/actions")
    public List<String> actions() { return activity.actions(); }

    @GetMapping("/traffic")
    public Map<String, Object> traffic() {
        List<AppUser> all = users.findAll();
        Map<String, AppUser> byName = all.stream().collect(Collectors.toMap(AppUser::getUsername, Function.identity()));
        List<OnlineUser> online = presence.online().stream().map(p -> {
            AppUser u = byName.get(p.username());
            return new OnlineUser(p.username(), u == null ? p.username() : u.getFullName(), p.role(),
                    LocalDateTime.ofInstant(p.lastSeen(), ActivityLogService.VN).toString(),
                    Duration.between(p.lastSeen(), Instant.now()).getSeconds(), p.ip());
        }).toList();
        ActivityLogService.Traffic t = activity.traffic();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("onlineCount", online.size());
        out.put("totalAccounts", all.stream().filter(AppUser::isEnabled).count());
        out.put("windowMinutes", PresenceService.WINDOW.toMinutes());
        out.put("online", online);
        out.put("loginsToday", t.loginsToday()); out.put("usersToday", t.usersToday()); out.put("actionsToday", t.actionsToday());
        out.put("days", t.days());
        return out;
    }
}
