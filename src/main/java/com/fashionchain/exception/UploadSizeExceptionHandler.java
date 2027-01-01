package com.fashionchain.exception;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

/** File quá lớn bị chặn trước khi vào controller nên cần advice toàn cục (không giới hạn package). */
@ControllerAdvice
public class UploadSizeExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView tooLarge(HttpServletResponse response) {
        response.setStatus(413);
        ModelAndView mv = new ModelAndView("error/general");
        mv.addObject("status", 413);
        mv.addObject("message", "Ảnh tối đa 5MB");
        return mv;
    }
}
