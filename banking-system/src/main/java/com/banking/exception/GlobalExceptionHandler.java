package com.banking.exception;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.ui.Model;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BankingException.class)
    public String handleBankingException(BankingException e, Model model) {
        model.addAttribute("errorMessage", e.getMessage());
        return "error/banking-error";
    }

    @ExceptionHandler(Exception.class)
    public String handleGenericException(Exception e, Model model) {
        model.addAttribute("errorMessage", "Произошла непредвиденная ошибка: " + e.getMessage());
        return "error/banking-error";
    }
}
