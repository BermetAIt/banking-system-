package com.banking.exception;

/**
 * Базовое исключение приложения
 */
public class BankingException extends RuntimeException {
    public BankingException(String message) {
        super(message);
    }
}
