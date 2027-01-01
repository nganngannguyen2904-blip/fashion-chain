package com.fashionchain;

import java.awt.Desktop;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;

// Đăng nhập do JWT tự xử lý, không cần user mặc định của Spring Security.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class FashionChainApplication {

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "false");
        SpringApplication app = new SpringApplication(FashionChainApplication.class);
        // Mặc định chạy profile demo + JWT secret cho máy cá nhân nếu chưa cấu hình biến môi trường / application-local.yml.
        Map<String, Object> defaults = new HashMap<>();
        defaults.put("spring.profiles.default", "demo");
        defaults.put("JWT_SECRET", "ZmFzaGlvbi1jaGFpbi1kZW1vLXNlY3JldC1rZXktMDEyMzQ1Njc4OWFiY2RlZmdoaWo=");
        app.setDefaultProperties(defaults);
        app.run(args);
    }

    // Tự mở trình duyệt khi server đã sẵn sàng. Tắt bằng app.open-browser=false.
    @EventListener(ApplicationReadyEvent.class)
    public void openBrowser(ApplicationReadyEvent event) {
        Environment env = event.getApplicationContext().getEnvironment();
        if (!env.getProperty("app.open-browser", Boolean.class, true)) {
            return;
        }
        String port = env.getProperty("local.server.port", env.getProperty("server.port", "8080"));
        String url = "http://localhost:" + port;
        System.out.println(">>> Đang mở trình duyệt: " + url);
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("win")) {
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
            } else if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
            } else {
                new ProcessBuilder("cmd", "/c", "start", "", url).start();
            }
        } catch (Exception e) {
            try {
                new ProcessBuilder("cmd", "/c", "start", "", url).start();
            } catch (Exception ignored) {
                System.out.println("Không mở được trình duyệt, hãy tự vào " + url);
            }
        }
    }
}
