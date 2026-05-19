package com.banking.service;

import com.banking.dto.RegistrationDto;
import com.banking.exception.BankingException;
import com.banking.model.Account;
import com.banking.model.User;
import com.banking.repository.AccountRepository;
import com.banking.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private UserService userService;

    private RegistrationDto buildDto(String username, String password, String confirm) {
        RegistrationDto dto = new RegistrationDto();
        dto.setUsername(username);
        dto.setPassword(password);
        dto.setConfirmPassword(confirm);
        return dto;
    }

    @Test
    @DisplayName("Успешная регистрация: пользователь и счёт сохраняются")
    void register_success() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("$hashed$");
        when(userRepository.save(any())).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            // Симулируем генерацию id
            return User.builder().id(1L).username(u.getUsername())
                       .password(u.getPassword()).role(u.getRole()).build();
        });
        when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        User result = userService.register(buildDto("alice", "secret123", "secret123"));

        assertThat(result.getUsername()).isEqualTo("alice");
        assertThat(result.getRole()).isEqualTo(User.Role.USER);
        verify(passwordEncoder).encode("secret123");
        verify(accountRepository).save(argThat(a ->
                a.getCurrency().equals("RUB") &&
                a.getStatus() == Account.AccountStatus.ACTIVE
        ));
    }

    @Test
    @DisplayName("Дублирующийся username — выбрасывает BankingException")
    void register_duplicateUsername_throws() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() ->
                userService.register(buildDto("alice", "secret", "secret")))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("уже существует");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Несовпадение паролей — выбрасывает BankingException")
    void register_passwordMismatch_throws() {
        when(userRepository.existsByUsername("bob")).thenReturn(false);

        assertThatThrownBy(() ->
                userService.register(buildDto("bob", "pass1", "pass2")))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("не совпадают");
    }
}
