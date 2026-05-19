package com.banking.service;

import com.banking.dto.RegistrationDto;
import com.banking.exception.BankingException;
import com.banking.model.Account;
import com.banking.model.User;
import com.banking.repository.AccountRepository;
import com.banking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Регистрация нового пользователя с автоматическим созданием счёта.
     */
    @Transactional
    public User register(RegistrationDto dto) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new BankingException("Пользователь с именем «" + dto.getUsername() + "» уже существует");
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BankingException("Пароли не совпадают");
        }

        User user = User.builder()
                .username(dto.getUsername())
                .password(passwordEncoder.encode(dto.getPassword()))
                .role(User.Role.USER)
                .build();

        userRepository.save(user);

        // Автоматически создаём рублёвый счёт
        Account account = Account.builder()
                .user(user)
                .balance(BigDecimal.ZERO)
                .currency("RUB")
                .status(Account.AccountStatus.ACTIVE)
                .build();

        accountRepository.save(account);

        return user;
    }

    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new BankingException("Пользователь не найден"));
    }
}
