package com.banking.exception;

public class AccountNotFoundException extends BankingException {
    public AccountNotFoundException(Long id) {
        super("Счёт не найден: id=" + id);
    }
}
