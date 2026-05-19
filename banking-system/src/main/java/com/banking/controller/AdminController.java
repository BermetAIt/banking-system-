package com.banking.controller;

import com.banking.repository.UserRepository;
import com.banking.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserRepository userRepository;
    private final AccountService accountService;

    @GetMapping
    public String adminPanel(Model model) {
        model.addAttribute("users", userRepository.findAll());
        return "admin/panel";
    }

    @PostMapping("/accounts/{id}/toggle-block")
    public String toggleBlock(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            accountService.toggleBlock(id);
            redirectAttributes.addFlashAttribute("successMessage", "Статус счёта изменён");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin";
    }
}
