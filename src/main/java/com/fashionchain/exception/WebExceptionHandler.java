package com.fashionchain.exception;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

/** Lỗi nghiệp vụ ở trang Thymeleaf: hiện trang lỗi thân thiện với đúng mã HTTP. */
@ControllerAdvice(basePackages = "com.fashionchain.controller.web")
public class WebExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ModelAndView business(BusinessException e, HttpServletResponse response) {
        response.setStatus(e.getStatus().value());
        ModelAndView mv = new ModelAndView("error/general");
        mv.addObject("status", e.getStatus().value());
        mv.addObject("message", e.getMessage());
        return mv;
    }
}
