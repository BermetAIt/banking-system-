package com.banking.service;

import com.banking.exception.AccountNotFoundException;
import com.banking.exception.BankingException;
import com.banking.model.Account;
import com.banking.model.User;
import com.banking.repository.AccountRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock private AccountRepository accountRepository;
    @InjectMocks private AccountService accountService;

    private Account buildAccount(Long id, Account.AccountStatus status) {
        User user = User.builder().id(1L).username("alice").build();
        return Account.builder()
                .id(id).user(user)
                .balance(BigDecimal.TEN)
                .currency("RUB")
                .status(status)
                .build();
    }

    @Test
    @DisplayName("Блокировка активного счёта → BLOCKED")
    void toggleBlock_activeToBlocked() {
        Account account = buildAccount(1L, Account.AccountStatus.ACTIVE);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Account result = accountService.toggleBlock(1L);

        assertThat(result.getStatus()).isEqualTo(Account.AccountStatus.BLOCKED);
    }

    @Test
    @DisplayName("Разблокировка заблокированного счёта → ACTIVE")
    void toggleBlock_blockedToActive() {
        Account account = buildAccount(1L, Account.AccountStatus.BLOCKED);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
        when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Account result = accountService.toggleBlock(1L);

        assertThat(result.getStatus()).isEqualTo(Account.AccountStatus.ACTIVE);
    }

    @Test
    @DisplayName("Попытка изменить статус CLOSED счёта → исключение")
    void toggleBlock_closedAccount_throws() {
        Account account = buildAccount(1L, Account.AccountStatus.CLOSED);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.toggleBlock(1L))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("закрытого счёта");
    }

    @Test
    @DisplayName("Счёт не найден → AccountNotFoundException")
    void getAccountById_notFound() {
        when(accountRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccountById(99L))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    @DisplayName("Создание счёта: currency приводится к верхнему регистру")
    void createAccount_currencyUpperCase() {
        User user = User.builder().id(1L).username("alice").build();
        when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Account result = accountService.createAccount(user, "usd");

        assertThat(result.getCurrency()).isEqualTo("USD");
        assertThat(result.getStatus()).isEqualTo(Account.AccountStatus.ACTIVE);
        assertThat(result.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
