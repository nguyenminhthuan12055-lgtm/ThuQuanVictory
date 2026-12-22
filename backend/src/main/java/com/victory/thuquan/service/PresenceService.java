package com.victory.thuquan.service;

import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Theo dõi người dùng đang hoạt động: mỗi yêu cầu API (và nhịp "ping" 60 giây của giao diện)
 * cập nhật thời điểm hoạt động cuối. Quá WINDOW không có hoạt động thì coi như đã rời đi.
 * Dữ liệu nằm trong bộ nhớ, khởi động lại backend thì tính lại từ đầu.
 */
@Service
public class PresenceService {
    public static final Duration WINDOW = Duration.ofMinutes(3);

    public record Presence(String username, String role, Instant lastSeen, String ip) {}

    private final Map<String, Presence> map = new ConcurrentHashMap<>();

    public void touch(String username, String role, String ip) {
        map.put(username, new Presence(username, role, Instant.now(), ip));
    }

    public void remove(String username) { map.remove(username); }

    public List<Presence> online() {
        Instant limit = Instant.now().minus(WINDOW);
        map.values().removeIf(p -> p.lastSeen().isBefore(limit));
        return map.values().stream().sorted(Comparator.comparing(Presence::lastSeen).reversed()).toList();
    }
}
