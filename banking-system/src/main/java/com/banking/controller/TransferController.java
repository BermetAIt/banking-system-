package com.banking.controller;

import com.banking.dto.TransferDto;
import com.banking.dto.DepositDto;
import com.banking.exception.BankingException;
import com.banking.model.Account;
import com.banking.model.Transaction;
import com.banking.model.User;
import com.banking.service.AccountService;
import com.banking.service.TransferService;
import com.banking.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/transfer")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;
    private final UserService userService;
    private final AccountService accountService;

    @GetMapping
    public String transferPage(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        User user = userService.findByUsername(userDetails.getUsername());
        List<Account> accounts = accountService.getAccountsByUser(user);

        model.addAttribute("transferDto", new TransferDto());
        model.addAttribute("depositDto", new DepositDto());
        model.addAttribute("accounts", accounts);
        return "transfer/form";
    }

    @PostMapping
    public String doTransfer(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @ModelAttribute("transferDto") TransferDto dto,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        User user = userService.findByUsername(userDetails.getUsername());

        if (bindingResult.hasErrors()) {
            model.addAttribute("depositDto", new DepositDto());
            model.addAttribute("accounts", accountService.getAccountsByUser(user));
            return "transfer/form";
        }

        try {
            transferService.transfer(dto, user);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Перевод на сумму " + dto.getAmount() + " выполнен успешно");
            return "redirect:/dashboard";
        } catch (BankingException e) {
            model.addAttribute("depositDto", new DepositDto());
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("accounts", accountService.getAccountsByUser(user));
            return "transfer/form";
        }
    }

    @PostMapping("/deposit")
    public String doDeposit(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @ModelAttribute("depositDto") DepositDto dto,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        User user = userService.findByUsername(userDetails.getUsername());

        if (bindingResult.hasErrors()) {
            model.addAttribute("transferDto", new TransferDto());
            model.addAttribute("accounts", accountService.getAccountsByUser(user));
            return "transfer/form";
        }

        try {
            transferService.deposit(dto.getAccountId(), dto.getAmount(), user);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Пополнение на сумму " + dto.getAmount() + " выполнено успешно");
            return "redirect:/dashboard";
        } catch (BankingException e) {
            model.addAttribute("transferDto", new TransferDto());
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("accounts", accountService.getAccountsByUser(user));
            return "transfer/form";
        }
    }

    @GetMapping("/history/{accountId}")
    public String history(
            @PathVariable Long accountId,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        User user = userService.findByUsername(userDetails.getUsername());
        Account account = accountService.getAccountById(accountId);

        // Проверка доступа: только свои счета (или ADMIN)
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin && !accountService.belongsTo(account, user)) {
            return "redirect:/dashboard";
        }

        List<Transaction> transactions = transferService.getHistory(accountId);

        model.addAttribute("account", account);
        model.addAttribute("transactions", transactions);
        model.addAttribute("currentAccountId", accountId);
        return "transfer/history";
    }
}
