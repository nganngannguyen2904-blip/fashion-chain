package com.fashionchain.config;

import com.fashionchain.security.JwtAuthFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Filter chỉ chạy trong chuỗi Spring Security, không đăng ký thêm lần nữa làm servlet filter. */
    @Bean
    public FilterRegistrationBean<JwtAuthFilter> jwtFilterRegistration(JwtAuthFilter filter) {
        FilterRegistrationBean<JwtAuthFilter> reg = new FilterRegistrationBean<>(filter);
        reg.setEnabled(false);
        return reg;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthFilter jwtAuthFilter) throws Exception {
        // Request mang Bearer token không gửi cookie tự động nên không bị CSRF; request dùng cookie thì phải có CSRF token.
        RequestMatcher bearerRequest = req -> {
            String h = req.getHeader("Authorization");
            return h != null && h.startsWith("Bearer ");
        };

        http
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(c -> c.requestCache(new NullRequestCache()))
            .csrf(c -> c
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                // JWT mỗi request không phải "đăng nhập mới": không xoay CSRF token (nếu xoay, fetch() chạy nền làm hỏng form đang mở).
                .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy())
                .ignoringRequestMatchers(antMatcher("/api/auth/**"))
                // SockJS gửi POST không kèm CSRF header; WebSocketConfig chỉ nhận cùng origin và cookie là SameSite=Lax.
                .ignoringRequestMatchers(antMatcher("/ws/**"))
                .ignoringRequestMatchers(bearerRequest))
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/home", "/products", "/products/*", "/lookbook/**", "/about", "/auth/**", "/error", "/stores/**",
                        "/discover", "/compare/**", "/stylist",
                        "/css/**", "/js/**", "/images/**", "/videos/**", "/uploads/**", "/favicon.ico",
                        "/api/products/suggest", "/api/products/*/quick-view", "/api/newsletter/subscribe").permitAll()
                .requestMatchers("/api/auth/login", "/api/auth/register",
                        "/api/auth/refresh", "/api/auth/logout").permitAll()
                .requestMatchers("/payments/vnpay/return", "/payments/vnpay/ipn").permitAll()
                .requestMatchers("/admin/branches/new", "/admin/branches/*/edit", "/admin/branches/*/active",
                        "/admin/users/**", "/admin/categories/**",
                        "/admin/products/**", "/admin/vouchers/**", "/admin/reviews/**",
                        "/admin/customers/**", "/admin/campaigns/**", "/admin/lookbooks/**").hasRole("ADMIN")
                .requestMatchers("/admin/regions/**", "/admin/branches", "/admin/branches/*").hasAnyRole("ADMIN", "REGION_MANAGER")
                .requestMatchers("/admin/staff/**", "/admin/transfers/**").hasAnyRole("ADMIN", "REGION_MANAGER", "BRANCH_MANAGER")
                .requestMatchers("/admin/**").hasAnyRole("ADMIN", "REGION_MANAGER", "BRANCH_MANAGER", "STAFF")
                .requestMatchers("/cart/**").access((auth, ctx) -> {
                    var authObj = auth.get();
                    boolean isGuest = authObj == null || !authObj.isAuthenticated()
                            || authObj.getAuthorities().stream().anyMatch(g -> "ROLE_ANONYMOUS".equals(g.getAuthority()));
                    boolean isCustomer = authObj != null && authObj.getAuthorities().stream()
                            .anyMatch(g -> "ROLE_CUSTOMER".equals(g.getAuthority()));
                    return new org.springframework.security.authorization.AuthorizationDecision(isGuest || isCustomer);
                })
                .requestMatchers("/orders/**", "/wishlist/**", "/returns/**",
                        "/outfits/**", "/wardrobe/**", "/circle/**",
                        "/stylist/book", "/stylist/*/cancel",
                        "/discover/personalization", "/discover/history/**",
                        "/products/*/reviews", "/products/*/fit-feedback", "/products/*/questions",
                        "/api/cart/**", "/api/orders/**", "/api/chat/**", "/api/wishlist/**",
                        "/api/vouchers/**", "/api/addresses/**", "/chat/**").hasRole("CUSTOMER")
                .anyRequest().authenticated())
            .exceptionHandling(e -> e
                .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), antMatcher("/api/**"))
                .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), antMatcher("/ws/**"))
                .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/auth/login"), AnyRequestMatcher.INSTANCE))
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
