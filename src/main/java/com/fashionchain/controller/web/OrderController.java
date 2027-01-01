package com.fashionchain.controller.web;

import com.fashionchain.dto.CartView;
import com.fashionchain.dto.CheckoutRequest;
import com.fashionchain.dto.ReturnForm;
import com.fashionchain.entity.Order;
import com.fashionchain.entity.Payment;
import com.fashionchain.entity.User;
import com.fashionchain.entity.UserAddress;
import com.fashionchain.entity.enums.DeliveryMethod;
import com.fashionchain.entity.enums.OrderStatus;
import com.fashionchain.entity.enums.PaymentMethod;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Đơn hàng của khách (chỉ CUSTOMER, SecurityConfig). */
@Controller
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final CartService cartService;
    private final UserService userService;
    private final AddressService addressService;
    private final VoucherService voucherService;
    private final ShippingService shippingService;
    private final PaymentService paymentService;
    private final ReturnService returnService;

    public OrderController(OrderService orderService, CartService cartService, UserService userService,
                           AddressService addressService, VoucherService voucherService,
                           ShippingService shippingService, PaymentService paymentService,
                           ReturnService returnService) {
        this.orderService = orderService;
        this.cartService = cartService;
        this.userService = userService;
        this.addressService = addressService;
        this.voucherService = voucherService;
        this.shippingService = shippingService;
        this.paymentService = paymentService;
        this.returnService = returnService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AppUserDetails me,
                       @RequestParam(required = false) OrderStatus status,
                       @RequestParam(required = false) String tab,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("orders", orderService.listForCustomer(me.id(), status, PageRequest.of(Math.max(page, 0), 10)));
        model.addAttribute("returns", returnService.listForCustomer(me.id()));
        model.addAttribute("activeStatus", status);
        model.addAttribute("activeTab", tab);
        model.addAttribute("orderStatuses", OrderStatus.values());
        return "order/list";
    }

    @PostMapping("/{id}/reorder")
    public String reorder(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id, RedirectAttributes redirect) {
        Order order = orderService.getForCustomer(me.id(), id);
        int added = 0;
        int skipped = 0;
        for (var item : order.getItems()) {
            if (item.getVariant() == null) {
                skipped++;
                continue;
            }
            try {
                cartService.addItem(me.id(), item.getVariant().getId(), item.getQuantity(), order.getBranch().getId());
                added++;
            } catch (BusinessException e) {
                try {
                    cartService.addItem(me.id(), item.getVariant().getId(), 1, null);
                    added++;
                } catch (BusinessException ex) {
                    skipped++;
                }
            }
        }
        if (added == 0) {
            redirect.addFlashAttribute("error", "Các sản phẩm trong đơn này hiện đã hết hàng hoặc ngừng kinh doanh.");
            return "redirect:/orders/" + id;
        }
        if (skipped > 0) {
            redirect.addFlashAttribute("toast", "Đã thêm " + added + " sản phẩm vào giỏ (" + skipped + " sản phẩm đã hết hàng).");
        }
        return "redirect:/cart?added";
    }

    @GetMapping("/checkout")
    public String checkoutForm(@AuthenticationPrincipal AppUserDetails me, Model model) {
        User user = userService.get(me.id());
        List<UserAddress> addresses = addressService.listForUser(me.id());
        CheckoutRequest form = new CheckoutRequest();
        if (!addresses.isEmpty()) {
            UserAddress def = addresses.get(0);
            form.setAddressId(def.getId());
            form.setShipName(def.getRecipientName());
            form.setShipPhone(def.getPhone());
            form.setShipAddress(def.getFullAddress());
        } else {
            form.setShipName(user.getFullName());
            form.setShipPhone(user.getPhone());
        }
        model.addAttribute("form", form);
        return checkoutView(me, model);
    }

    @PostMapping("/checkout")
    public String checkout(@AuthenticationPrincipal AppUserDetails me,
                           @Valid @ModelAttribute("form") CheckoutRequest form,
                           BindingResult binding, HttpServletRequest request, Model model) {
        if (binding.hasErrors()) {
            return checkoutView(me, model);
        }
        try {
            List<Order> orders = orderService.checkout(me.id(), form);
            if (form.getPaymentMethod() == PaymentMethod.VNPAY && !orders.isEmpty()) {
                List<Payment> payments = paymentService.listByOrder(orders.get(0).getId());
                if (!payments.isEmpty()) {
                    String redirectUrl = paymentService.buildRedirectUrl(payments.get(0), request.getRemoteAddr());
                    if (redirectUrl != null) {
                        return "redirect:" + redirectUrl;
                    }
                }
            }
            return orders.size() == 1 ? "redirect:/orders/" + orders.get(0).getId() + "?placed" : "redirect:/orders?placed";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return checkoutView(me, model);
        }
    }

    @GetMapping("/{id}")
    public String detail(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id, Model model) {
        Order order = orderService.getForCustomer(me.id(), id);
        model.addAttribute("order", order);
        model.addAttribute("history", orderService.statusHistory(id));
        model.addAttribute("payments", paymentService.listByOrder(id));
        List<com.fashionchain.entity.ReturnRequest> orderReturns = returnService.listForCustomer(me.id()).stream()
                .filter(r -> r.getOrder().getId().equals(id)).toList();
        model.addAttribute("orderReturns", orderReturns);
        model.addAttribute("returnableQty", returnService.remainingReturnableQty(order, orderReturns));
        if (!model.containsAttribute("returnForm")) {
            model.addAttribute("returnForm", new ReturnForm());
        }
        return "order/detail";
    }

    @PostMapping("/{id}/pay")
    public String pay(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id,
                      HttpServletRequest request, Model model) {
        try {
            Payment payment = paymentService.retry(orderService.getForCustomer(me.id(), id));
            return "redirect:" + paymentService.buildRedirectUrl(payment, request.getRemoteAddr());
        } catch (BusinessException e) {
            if (e.getStatus() != HttpStatus.BAD_REQUEST) throw e;
            model.addAttribute("error", e.getMessage());
            return detail(me, id, model);
        }
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long id, Model model) {
        try {
            orderService.cancelByCustomer(me.id(), id);
            return "redirect:/orders/" + id + "?saved";
        } catch (BusinessException e) {
            if (e.getStatus() != HttpStatus.BAD_REQUEST) throw e;
            model.addAttribute("error", e.getMessage());
            return detail(me, id, model);
        }
    }

    @PostMapping("/{id}/returns")
    public String submitReturn(@AuthenticationPrincipal AppUserDetails me,
                               @PathVariable Long id,
                               @Valid @ModelAttribute("returnForm") ReturnForm form,
                               BindingResult binding,
                               @RequestParam(required = false) MultipartFile proofImage,
                               RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("returnError", "Vui lòng điền đầy đủ thông tin đổi trả");
            return "redirect:/orders/" + id;
        }
        try {
            returnService.submit(me.id(), id, form, proofImage);
            redirect.addFlashAttribute("returnSaved", "Đã gửi yêu cầu đổi trả thành công. Cửa hàng sẽ phản hồi sớm nhất.");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("returnError", e.getMessage());
        }
        return "redirect:/orders/" + id;
    }

    private String checkoutView(AppUserDetails me, Model model) {
        CartView cart = cartService.view(me.id());
        if (cart.isEmpty()) {
            return "redirect:/cart";
        }
        model.addAttribute("cart", cart);
        model.addAttribute("addresses", addressService.listForUser(me.id()));
        model.addAttribute("vouchers", voucherService.listAvailable());
        model.addAttribute("deliveryMethods", DeliveryMethod.values());
        model.addAttribute("paymentMethods", PaymentMethod.values());
        model.addAttribute("shippingStandard", shippingService.getStandardFee());
        model.addAttribute("shippingExpress", shippingService.getExpressFee());
        model.addAttribute("shippingFreeThreshold", shippingService.getFreeThreshold());
        model.addAttribute("vnPayLive", paymentService.isVnPayLiveConfigured());
        return "order/checkout";
    }
}
