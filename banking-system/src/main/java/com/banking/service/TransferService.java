package com.banking.service;

import com.banking.dto.TransferDto;
import com.banking.exception.AccountNotFoundException;
import com.banking.exception.BankingException;
import com.banking.exception.InsufficientFundsException;
import com.banking.model.Account;
import com.banking.model.Transaction;
import com.banking.model.User;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    /**
     * Выполняет денежный перевод между двумя счетами.
     *
     * Используется:
     * - @Transactional — гарантирует атомарность: либо оба счёта обновлены, либо ни один.
     * - Isolation.REPEATABLE_READ — защита от «грязного чтения» и неповторяемых чтений.
     * - Пессимистическая блокировка строк (findByIdWithLock) — предотвращает race condition
     *   при параллельных переводах с одного счёта.
     * - Упорядочение блокировок по id (min → max) — предотвращает дедлок.
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Transaction transfer(TransferDto dto, User initiator) {
        if (dto.getFromAccountId().equals(dto.getToAccountId())) {
            throw new BankingException("Нельзя переводить средства на тот же счёт");
        }

        // Блокируем счета в детерминированном порядке — защита от дедлока
        Long firstId  = Math.min(dto.getFromAccountId(), dto.getToAccountId());
        Long secondId = Math.max(dto.getFromAccountId(), dto.getToAccountId());

        Account first  = accountRepository.findByIdWithLock(firstId)
                .orElseThrow(() -> new AccountNotFoundException(firstId));
        Account second = accountRepository.findByIdWithLock(secondId)
                .orElseThrow(() -> new AccountNotFoundException(secondId));

        Account fromAccount = first.getId().equals(dto.getFromAccountId()) ? first : second;
        Account toAccount   = first.getId().equals(dto.getToAccountId())   ? first : second;

        // Бизнес-правила
        if (!fromAccount.isActive()) {
            throw new BankingException("Счёт-источник заблокирован или закрыт");
        }
        if (!toAccount.isActive()) {
            throw new BankingException("Счёт-получатель заблокирован или закрыт");
        }
        if (!fromAccount.getUser().getId().equals(initiator.getId())) {
            throw new BankingException("Нет прав для операции с данным счётом");
        }
        if (fromAccount.getBalance().compareTo(dto.getAmount()) < 0) {
            throw new InsufficientFundsException(
                    "Недостаточно средств. Баланс: " + fromAccount.getBalance()
                    + " " + fromAccount.getCurrency()
            );
        }

        // Выполняем перевод
        fromAccount.setBalance(fromAccount.getBalance().subtract(dto.getAmount()));
        toAccount.setBalance(toAccount.getBalance().add(dto.getAmount()));

        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);

        // Фиксируем транзакцию
        Transaction transaction = Transaction.builder()
                .fromAccount(fromAccount)
                .toAccount(toAccount)
                .amount(dto.getAmount())
                .type(Transaction.TransactionType.TRANSFER)
                .build();

        return transactionRepository.save(transaction);
    }

    /**
     * Пополнение счёта (депозит).
     */
    @Transactional
    public Transaction deposit(Long accountId, java.math.BigDecimal amount, User owner) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));

        if (!account.getUser().getId().equals(owner.getId())) {
            throw new BankingException("Нет прав для пополнения данного счёта");
        }
        if (!account.isActive()) {
            throw new BankingException("Счёт заблокирован или закрыт");
        }

        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .toAccount(account)
                .amount(amount)
                .type(Transaction.TransactionType.DEPOSIT)
                .build();

        return transactionRepository.save(transaction);
    }

    public List<Transaction> getHistory(Long accountId) {
        return transactionRepository.findAllByAccountId(accountId);
    }
}
