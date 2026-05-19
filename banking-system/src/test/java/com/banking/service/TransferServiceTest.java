package com.banking.service;

import com.banking.dto.TransferDto;
import com.banking.exception.BankingException;
import com.banking.exception.InsufficientFundsException;
import com.banking.model.Account;
import com.banking.model.Transaction;
import com.banking.model.User;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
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
class TransferServiceTest {

    @Mock private AccountRepository accountRepository;
    @Mock private TransactionRepository transactionRepository;

    @InjectMocks private TransferService transferService;

    private User user;
    private Account fromAccount;
    private Account toAccount;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L).username("alice").role(User.Role.USER).build();

        fromAccount = Account.builder()
                .id(1L).user(user)
                .balance(new BigDecimal("1000.00"))
                .currency("RUB")
                .status(Account.AccountStatus.ACTIVE)
                .build();

        User recipient = User.builder()
                .id(2L).username("bob").role(User.Role.USER).build();

        toAccount = Account.builder()
                .id(2L).user(recipient)
                .balance(new BigDecimal("500.00"))
                .currency("RUB")
                .status(Account.AccountStatus.ACTIVE)
                .build();
    }

    // --- Вспомогательный метод: настройка моков с блокировкой ---
    private void mockAccounts() {
        // Блокировки берутся в порядке min→max по id
        when(accountRepository.findByIdWithLock(1L)).thenReturn(Optional.of(fromAccount));
        when(accountRepository.findByIdWithLock(2L)).thenReturn(Optional.of(toAccount));
        when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Успешный перевод: балансы обновляются, транзакция сохраняется")
    void transfer_success() {
        mockAccounts();
        TransferDto dto = new TransferDto();
        dto.setFromAccountId(1L);
        dto.setToAccountId(2L);
        dto.setAmount(new BigDecimal("300.00"));

        Transaction tx = transferService.transfer(dto, user);

        assertThat(fromAccount.getBalance()).isEqualByComparingTo("700.00");
        assertThat(toAccount.getBalance()).isEqualByComparingTo("800.00");
        assertThat(tx.getAmount()).isEqualByComparingTo("300.00");
        assertThat(tx.getType()).isEqualTo(Transaction.TransactionType.TRANSFER);

        verify(accountRepository, times(2)).save(any(Account.class));
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Недостаточно средств — выбрасывает InsufficientFundsException")
    void transfer_insufficientFunds() {
        mockAccounts();
        TransferDto dto = new TransferDto();
        dto.setFromAccountId(1L);
        dto.setToAccountId(2L);
        dto.setAmount(new BigDecimal("9999.00")); // больше баланса

        assertThatThrownBy(() -> transferService.transfer(dto, user))
                .isInstanceOf(InsufficientFundsException.class)
                .hasMessageContaining("Недостаточно средств");

        // Балансы не должны были измениться
        assertThat(fromAccount.getBalance()).isEqualByComparingTo("1000.00");
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Перевод на тот же счёт запрещён")
    void transfer_sameAccount_throws() {
        TransferDto dto = new TransferDto();
        dto.setFromAccountId(1L);
        dto.setToAccountId(1L);
        dto.setAmount(new BigDecimal("100.00"));

        assertThatThrownBy(() -> transferService.transfer(dto, user))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("тот же счёт");
    }

    @Test
    @DisplayName("Перевод с заблокированного счёта запрещён")
    void transfer_fromBlockedAccount_throws() {
        fromAccount.setStatus(Account.AccountStatus.BLOCKED);
        mockAccounts();

        TransferDto dto = new TransferDto();
        dto.setFromAccountId(1L);
        dto.setToAccountId(2L);
        dto.setAmount(new BigDecimal("100.00"));

        assertThatThrownBy(() -> transferService.transfer(dto, user))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("заблокирован");
    }

    @Test
    @DisplayName("Перевод на заблокированный счёт запрещён")
    void transfer_toBlockedAccount_throws() {
        toAccount.setStatus(Account.AccountStatus.BLOCKED);
        mockAccounts();

        TransferDto dto = new TransferDto();
        dto.setFromAccountId(1L);
        dto.setToAccountId(2L);
        dto.setAmount(new BigDecimal("100.00"));

        assertThatThrownBy(() -> transferService.transfer(dto, user))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("получатель");
    }

    @Test
    @DisplayName("Попытка перевода с чужого счёта — выбрасывает BankingException")
    void transfer_notOwner_throws() {
        User otherUser = User.builder().id(99L).username("hacker").role(User.Role.USER).build();
        mockAccounts();

        TransferDto dto = new TransferDto();
        dto.setFromAccountId(1L);
        dto.setToAccountId(2L);
        dto.setAmount(new BigDecimal("100.00"));

        assertThatThrownBy(() -> transferService.transfer(dto, otherUser))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("прав");
    }

    @Test
    @DisplayName("Перевод нулевой суммы — Mockito не вызывается (логика DTO валидирует)")
    void transfer_fullBalance_leavesZero() {
        mockAccounts();
        TransferDto dto = new TransferDto();
        dto.setFromAccountId(1L);
        dto.setToAccountId(2L);
        dto.setAmount(new BigDecimal("1000.00")); // весь баланс

        transferService.transfer(dto, user);

        assertThat(fromAccount.getBalance()).isEqualByComparingTo("0.00");
        assertThat(toAccount.getBalance()).isEqualByComparingTo("1500.00");
    }
}
