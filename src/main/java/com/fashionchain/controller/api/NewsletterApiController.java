package com.fashionchain.controller.api;

import com.fashionchain.service.NewsletterService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/newsletter")
public class NewsletterApiController {

    private final NewsletterService newsletterService;

    public NewsletterApiController(NewsletterService newsletterService) {
        this.newsletterService = newsletterService;
    }

    @PostMapping("/subscribe")
    public Map<String, Object> subscribe(@RequestBody SubscribeRequest request) {
        String message = newsletterService.subscribe(request == null ? null : request.email());
        return Map.of("ok", true, "message", message);
    }

    public record SubscribeRequest(String email) {}
}
