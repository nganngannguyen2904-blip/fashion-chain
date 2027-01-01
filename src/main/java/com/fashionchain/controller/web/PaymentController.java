package com.fashionchain.controller.web;

import com.fashionchain.entity.Payment;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.PaymentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** Trang mô phỏng cổng thanh toán VNPay (chỉ hiển thị khi chưa cấu hình credential sandbox). */
    @GetMapping("/demo/{ref}")
    public String demoPage(@AuthenticationPrincipal AppUserDetails me, @PathVariable String ref, Model model) {
        Payment payment = paymentService.getByRef(ref);
        if (!payment.getOrder().getUser().getId().equals(me.id())) {
            return "redirect:/orders";
        }
        model.addAttribute("payment", payment);
        model.addAttribute("vnPayLive", paymentService.isVnPayLiveConfigured());
        return "order/payment-demo";
    }

    @PostMapping("/demo/{ref}")
    public String demoConfirm(@AuthenticationPrincipal AppUserDetails me,
                              @PathVariable String ref,
                              @RequestParam boolean approve) {
        Payment p = paymentService.confirmDemoPayment(me.id(), ref, approve);
        return "redirect:/orders/" + p.getOrder().getId() + (approve ? "?paid" : "?payFailed");
    }

    /** Callback Return URL của VNPay (xác minh chữ ký HMAC-SHA512). */
    @GetMapping("/vnpay/return")
    public String vnPayReturn(@RequestParam Map<String, String> params, Model model) {
        try {
            Payment p = paymentService.handleVnPayCallback(params);
            return "redirect:/orders/" + p.getOrder().getId() + (p.getStatus().name().equals("PAID") ? "?paid" : "?payFailed");
        } catch (BusinessException e) {
            model.addAttribute("status", 400);
            model.addAttribute("title", "Xác minh thanh toán thất bại");
            model.addAttribute("message", e.getMessage());
            return "error/general";
        }
    }

    /** IPN callback từ server VNPay. */
    @GetMapping("/vnpay/ipn")
    @ResponseBody
    public Map<String, String> vnPayIpn(@RequestParam Map<String, String> params) {
        try {
            paymentService.handleVnPayCallback(params);
            return Map.of("RspCode", "00", "Message", "Confirm Success");
        } catch (BusinessException e) {
            return Map.of("RspCode", "97", "Message", e.getMessage());
        }
    }
}
