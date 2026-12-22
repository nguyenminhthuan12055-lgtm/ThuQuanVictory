package com.victory.thuquan.service;

import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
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
