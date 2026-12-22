package com.victory.thuquan.security;

import jakarta.servlet.http.HttpServletRequest;

public final class ClientIp {
    private ClientIp() {}

    public static String of(HttpServletRequest r) {
        String h = r.getHeader("X-Real-IP");
        if (h == null || h.isBlank()) {
            String xf = r.getHeader("X-Forwarded-For");
            if (xf != null && !xf.isBlank()) h = xf.split(",")[0];
        }
        return (h == null || h.isBlank()) ? r.getRemoteAddr() : h.trim();
    }
}
