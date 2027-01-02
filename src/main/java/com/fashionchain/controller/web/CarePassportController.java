package com.fashionchain.controller.web;

import com.fashionchain.entity.Order;
import com.fashionchain.entity.OrderItem;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.CarePassportService;
import com.fashionchain.service.OrderService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
public class CarePassportController {

    private final OrderService orderService;
    private final CarePassportService carePassportService;

    public CarePassportController(OrderService orderService, CarePassportService carePassportService) {
        this.orderService = orderService;
        this.carePassportService = carePassportService;
    }

    @GetMapping("/orders/{id}/care-passport")
    public String passport(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id, Model model) {
        Order order = orderService.getForCustomer(me.id(), id);
        Map<Long, String[]> careLinesByItem = new LinkedHashMap<>();
        for (OrderItem item : order.getItems()) {
            String snap = StringUtils.hasText(item.getCareSnapshot())
                    ? item.getCareSnapshot()
                    : carePassportService.buildSnapshot(item.getVariant() != null ? item.getVariant().getProduct() : null);
            careLinesByItem.put(item.getId(), snap != null ? snap.split("\n") : new String[0]);
        }
        model.addAttribute("order", order);
        model.addAttribute("careLinesByItem", careLinesByItem);
        return "experience/care-passport";
    }
}
