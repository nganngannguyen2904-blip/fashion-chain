package com.fashionchain.controller.web;

import com.fashionchain.dto.AuthTokens;
import com.fashionchain.dto.LoginRequest;
import com.fashionchain.dto.RegisterRequest;
import com.fashionchain.entity.enums.Role;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AuthCookies;
import com.fashionchain.security.GuestCartCookie;
import com.fashionchain.security.JwtService;
import com.fashionchain.service.AuthService;
import com.fashionchain.service.CartService;
import com.fashionchain.service.OtpMailService;
import com.fashionchain.service.PasswordResetService;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriUtils;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final AuthCookies authCookies;
    private final CartService cartService;
    private final PasswordResetService passwordResetService;
    private final OtpMailService otpMailService;
    private final Environment env;

    public AuthController(AuthService authService, JwtService jwtService, AuthCookies authCookies,
                          CartService cartService, PasswordResetService passwordResetService,
                          OtpMailService otpMailService, Environment env) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.authCookies = authCookies;
        this.cartService = cartService;
        this.passwordResetService = passwordResetService;
        this.otpMailService = otpMailService;
        this.env = env;
    }

    @GetMapping("/login")
    public String loginForm(@RequestParam(required = false) String next, Model model) {
        model.addAttribute("next", safeNext(next));
        model.addAttribute("form", new LoginRequest());
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(@Valid @ModelAttribute("form") LoginRequest form, BindingResult binding,
                        @RequestParam(required = false) String next,
                        HttpServletRequest request, HttpServletResponse response, Model model) {
        next = safeNext(next);
        model.addAttribute("next", next);
        if (binding.hasErrors()) {
            return "auth/login";
        }
        try {
            AuthTokens tokens = authService.login(form);
            authCookies.write(response, tokens);
            var principal = jwtService.parse(tokens.accessToken());
            Role role = principal.role();
            if (role == Role.CUSTOMER) {
                var guestLines = GuestCartCookie.read(request);
                if (!guestLines.isEmpty()) {
                    cartService.mergeGuestCart(principal.id(), guestLines);
                    GuestCartCookie.clear(response);
                }
            }
            return "redirect:" + (role != Role.CUSTOMER ? "/admin" : next != null ? next : "/");
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/login";
        }
    }

    @GetMapping("/register")
    public String registerForm(@RequestParam(required = false) String next, Model model) {
        model.addAttribute("next", safeNext(next));
        model.addAttribute("form", new RegisterRequest());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterRequest form, BindingResult binding,
                           @RequestParam(required = false) String next, Model model) {
        next = safeNext(next);
        model.addAttribute("next", next);
        if (binding.hasErrors()) {
            return "auth/register";
        }
        try {
            authService.register(form);
            return "redirect:/auth/login?registered" + (next == null ? "" : "&next=" + UriUtils.encode(next, StandardCharsets.UTF_8));
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/register";
        }
    }

    /** Chỉ nhận đường dẫn nội bộ, tránh bị lợi dụng để chuyển khách sang trang lạ sau khi đăng nhập. */
    static String safeNext(String next) {
        return next != null && next.matches("/(?![/\\\\])[^\\\\{}\\p{Cntrl}]*") ? next : null;
    }

    @GetMapping("/forgot-password")
    public String forgotForm(Model model) {
        model.addAttribute("smtpConfigured", otpMailService.isConfigured());
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotSubmit(@RequestParam String email, Model model) {
        model.addAttribute("email", email);
        model.addAttribute("smtpConfigured", otpMailService.isConfigured());
        try {
            passwordResetService.requestOtp(email);
            return "redirect:/auth/reset-password?sent=true&email=" + UriUtils.encode(email.trim(), StandardCharsets.UTF_8);
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/forgot-password";
        }
    }

    @GetMapping("/reset-password")
    public String resetForm(@RequestParam(required = false) String email,
                            @RequestParam(required = false) Boolean sent,
                            @RequestParam(required = false) String token,
                            Model model) {
        model.addAttribute("email", email);
        model.addAttribute("sent", Boolean.TRUE.equals(sent));
        model.addAttribute("token", token);
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetSubmit(@RequestParam(required = false) String email,
                              @RequestParam(required = false) String otp,
                              @RequestParam(required = false) String token,
                              @RequestParam String newPassword,
                              @RequestParam String confirmPassword, Model model) {
        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("email", email);
            model.addAttribute("otp", otp);
            model.addAttribute("token", token);
            model.addAttribute("error", "Xác nhận mật khẩu không khớp");
            return "auth/reset-password";
        }
        try {
            if (token != null && !token.isBlank()) {
                passwordResetService.resetPassword(token, newPassword);
            } else {
                passwordResetService.resetPasswordWithOtp(email, otp, newPassword);
            }
            return "redirect:/auth/login?reset";
        } catch (BusinessException e) {
            model.addAttribute("email", email);
            model.addAttribute("otp", otp);
            model.addAttribute("token", token);
            model.addAttribute("error", e.getMessage());
            return "auth/reset-password";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(AuthCookies.read(request, AuthCookies.REFRESH));
        authCookies.clear(response);
        return "redirect:/";
    }
}
