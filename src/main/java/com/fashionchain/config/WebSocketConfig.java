package com.fashionchain.config;

import com.fashionchain.websocket.StompAccessGuard;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * STOMP qua SockJS tại /ws. Handshake là request HTTP thường nên JwtAuthFilter đã xác thực bằng cookie
 * (SecurityConfig bắt buộc đăng nhập); Principal đó gắn với cả phiên WebSocket.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final StompAccessGuard accessGuard;

    public WebSocketConfig(StompAccessGuard accessGuard) {
        this.accessGuard = accessGuard;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Không đặt allowedOrigins: mặc định chỉ chấp nhận cùng origin, chặn trang lạ mở socket bằng cookie của người dùng.
        registry.addEndpoint("/ws").withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(accessGuard);
    }
}
