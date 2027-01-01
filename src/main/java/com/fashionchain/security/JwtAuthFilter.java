package com.fashionchain.security;

import com.fashionchain.dto.AuthTokens;
import com.fashionchain.exception.InvalidTokenException;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.service.AuthService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Đọc JWT từ header "Authorization: Bearer" (API) hoặc cookie ACCESS_TOKEN (Thymeleaf).
 * Với cookie: access hết hạn mà còn refresh cookie thì tự làm mới, người dùng không bị đăng xuất.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final List<String> STATIC_PREFIXES = List.of("/css/", "/js/", "/images/", "/favicon.ico");

    private final JwtService jwtService;
    private final AuthService authService;
    private final AuthCookies authCookies;
    private final UserRepository userRepository;

    public JwtAuthFilter(JwtService jwtService, AuthService authService, AuthCookies authCookies,
                         UserRepository userRepository) {
        this.jwtService = jwtService;
        this.authService = authService;
        this.authCookies = authCookies;
        this.userRepository = userRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return STATIC_PREFIXES.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        String bearer = header != null && header.startsWith("Bearer ") ? header.substring(7) : null;

        AppUserDetails user = parseOrNull(bearer != null ? bearer : AuthCookies.read(request, AuthCookies.ACCESS));
        if (user == null && bearer == null && !isAuthEndpoint(request)) {
            user = silentRefresh(request, response);
        }
        if (user != null && userRepository.existsByIdAndEnabledTrue(user.id())) {
            var auth = new UsernamePasswordAuthenticationToken(user, null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name())));
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        chain.doFilter(request, response);
    }

    private AppUserDetails silentRefresh(HttpServletRequest request, HttpServletResponse response) {
        String refresh = AuthCookies.read(request, AuthCookies.REFRESH);
        if (refresh == null) {
            return null;
        }
        try {
            AuthTokens tokens = authService.refresh(refresh);
            authCookies.write(response, tokens);
            return jwtService.parse(tokens.accessToken());
        } catch (InvalidTokenException e) {
            // shortcut: không xóa cookie ở đây vì 2 request song song có thể cùng refresh và request thua
            // sẽ xóa mất cookie mới của request thắng; cookie hỏng sẽ hết hạn hoặc bị ghi đè khi đăng nhập lại.
            return null;
        }
    }

    /** Login/register/refresh/logout tự xử lý token, không tự refresh (tránh tạo token mới ngay trước khi logout). */
    private static boolean isAuthEndpoint(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/auth/") || path.startsWith("/api/auth/");
    }

    private AppUserDetails parseOrNull(String token) {
        if (token == null) {
            return null;
        }
        try {
            return jwtService.parse(token);
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}
