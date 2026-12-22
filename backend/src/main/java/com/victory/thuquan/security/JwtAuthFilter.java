package com.victory.thuquan.security;

import com.victory.thuquan.domain.AppUser;
import com.victory.thuquan.repo.AppUserRepo;
import com.victory.thuquan.service.PresenceService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;

/** Đọc header "Authorization: Bearer <token>", kiểm tra token và tài khoản còn hoạt động. */
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final AppUserRepo users;
    private final PresenceService presence;

    public JwtAuthFilter(JwtService jwt, AppUserRepo users, PresenceService presence) {
        this.jwt = jwt; this.users = users; this.presence = presence;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                String username = jwt.username(header.substring(7));
                users.findByUsername(username).filter(AppUser::isEnabled).ifPresent(u -> {
                    var auth = new UsernamePasswordAuthenticationToken(u.getUsername(), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                    presence.touch(u.getUsername(), u.getRole().name(), ClientIp.of(req));   // ghi nhận đang hoạt động
                });
            } catch (Exception ignored) {
                // token sai hoặc hết hạn: coi như chưa đăng nhập
            }
        }
        chain.doFilter(req, res);
    }
}
