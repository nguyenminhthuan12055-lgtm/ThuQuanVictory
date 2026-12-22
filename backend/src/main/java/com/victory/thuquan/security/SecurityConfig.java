package com.victory.thuquan.security;

import com.victory.thuquan.repo.AppUserRepo;
import com.victory.thuquan.service.PresenceService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Phân quyền theo vai trò:
 *  ADMIN   : tài khoản, cấu hình + toàn bộ chức năng của MANAGER
 *  MANAGER : sách, thể loại, nhà cung cấp, nhập kho, thống kê, báo cáo + chức năng của STAFF
 *  STAFF   : bán hàng (tra cứu sách, lập hóa đơn), xem / in hóa đơn
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtService jwt, AppUserRepo users, PresenceService presence) throws Exception {
        http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/auth/login").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // Nhân viên bán hàng (STAFF) chỉ được: tra cứu sách, lập hóa đơn và xem / in hóa đơn của chính mình
                .requestMatchers("/api/books/search", "/api/auth/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/invoices").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/invoices/*").authenticated()
                .requestMatchers("/api/invoices/**", "/api/dashboard/**", "/api/returns/**").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers("/api/books/**", "/api/categories/**", "/api/suppliers/**", "/api/receipts/**",
                        "/api/reports/**", "/api/stats/**").hasAnyRole("ADMIN", "MANAGER")
                .anyRequest().authenticated())
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .addFilterBefore(new JwtAuthFilter(jwt, users, presence), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
}
