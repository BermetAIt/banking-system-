package com.banking.service;

import com.banking.exception.AccountNotFoundException;
import com.banking.exception.BankingException;
import com.banking.model.Account;
import com.banking.model.User;
import com.banking.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;

    public List<Account> getAccountsByUser(User user) {
        return accountRepository.findByUser(user);
    }

    public Account getAccountById(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }

    /**
     * Создание дополнительного счёта для пользователя.
     */
    @Transactional
    public Account createAccount(User user, String currency) {
        Account account = Account.builder()
                .user(user)
                .balance(java.math.BigDecimal.ZERO)
                .currency(currency.toUpperCase())
                .status(Account.AccountStatus.ACTIVE)
                .build();
        return accountRepository.save(account);
    }

    /**
     * Блокировка/разблокировка счёта (ADMIN).
     */
    @Transactional
    public Account toggleBlock(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));

        if (account.getStatus() == Account.AccountStatus.ACTIVE) {
            account.setStatus(Account.AccountStatus.BLOCKED);
        } else if (account.getStatus() == Account.AccountStatus.BLOCKED) {
            account.setStatus(Account.AccountStatus.ACTIVE);
        } else {
            throw new BankingException("Нельзя изменить статус закрытого счёта");
        }
        return accountRepository.save(account);
    }

    /**
     * Проверяет, принадлежит ли счёт данному пользователю.
     */
    public boolean belongsTo(Account account, User user) {
        return account.getUser().getId().equals(user.getId());
    }
}
