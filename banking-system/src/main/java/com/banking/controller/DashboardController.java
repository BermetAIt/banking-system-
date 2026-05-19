package com.banking.controller;

import com.banking.model.Account;
import com.banking.model.User;
import com.banking.service.AccountService;
import com.banking.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final UserService userService;
    private final AccountService accountService;

    @GetMapping("/dashboard")
    public String dashboard(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        User user = userService.findByUsername(userDetails.getUsername());
        List<Account> accounts = accountService.getAccountsByUser(user);

        model.addAttribute("user", user);
        model.addAttribute("accounts", accounts);
        return "dashboard";
    }

    @PostMapping("/accounts/create")
    public String createAccount(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "RUB") String currency,
            RedirectAttributes redirectAttributes) {

        User user = userService.findByUsername(userDetails.getUsername());
        accountService.createAccount(user, currency);
        redirectAttributes.addFlashAttribute("successMessage",
                "Счёт в валюте " + currency + " успешно создан");
        return "redirect:/dashboard";
    }
}
