# Banking System — Инструкция по запуску

## Технологический стек
- Java 17, Spring Boot 3.2
- Spring Security, Spring Data JPA, Hibernate
- MySQL 8, Thymeleaf
- Тесты: JUnit 5, Mockito, AssertJ (H2 in-memory)

---

## 1. Требования

| Инструмент | Версия    |
|------------|-----------|
| JDK        | 17+       |
| Maven      | 3.8+      |
| MySQL      | 8.0+      |

---

## 2. Настройка базы данных

```sql
-- Создание БД и пользователя (выполнить в MySQL)
CREATE DATABASE banking_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'banking_user'@'localhost' IDENTIFIED BY 'yourpassword';
GRANT ALL PRIVILEGES ON banking_db.* TO 'banking_user'@'localhost';
FLUSH PRIVILEGES;
```

Таблицы создаются автоматически при первом запуске (`ddl-auto=update`).

---

## 3. Конфигурация

Отредактируйте `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/banking_db?...
spring.datasource.username=banking_user
spring.datasource.password=yourpassword
```

---

## 4. Запуск приложения

```bash
# Клонировать / распаковать проект, затем:
cd banking-system

# Запуск
mvn spring-boot:run

# Или собрать jar и запустить
mvn clean package -DskipTests
java -jar target/banking-system-1.0.0.jar
```

Приложение запустится на `http://localhost:8080`

---

## 5. Запуск тестов

```bash
# Все тесты (используют H2 in-memory, MySQL не нужен)
mvn test

# Только конкретный класс
mvn test -Dtest=TransferServiceTest
```

---

## 6. Создание администратора

После первого запуска вручную обновите роль в БД:

```sql
UPDATE users SET role = 'ADMIN' WHERE username = 'admin';
```

Или зарегистрируйтесь и сразу выполните этот запрос.

---

## 7. Структура проекта

```
banking-system/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/banking/
    │   │   ├── BankingApplication.java
    │   │   ├── config/
    │   │   │   └── SecurityConfig.java          # Spring Security
    │   │   ├── controller/
    │   │   │   ├── AuthController.java          # /register, /login
    │   │   │   ├── DashboardController.java     # /dashboard
    │   │   │   ├── TransferController.java      # /transfer, /transfer/history
    │   │   │   └── AdminController.java         # /admin
    │   │   ├── model/
    │   │   │   ├── User.java
    │   │   │   ├── Account.java
    │   │   │   └── Transaction.java
    │   │   ├── repository/
    │   │   │   ├── UserRepository.java
    │   │   │   ├── AccountRepository.java       # с пессимистической блокировкой
    │   │   │   └── TransactionRepository.java
    │   │   ├── service/
    │   │   │   ├── UserService.java             # регистрация
    │   │   │   ├── AccountService.java          # управление счетами
    │   │   │   ├── TransferService.java         # переводы + история
    │   │   │   └── CustomUserDetailsService.java
    │   │   ├── dto/
    │   │   │   ├── RegistrationDto.java
    │   │   │   └── TransferDto.java
    │   │   └── exception/
    │   │       ├── BankingException.java
    │   │       ├── InsufficientFundsException.java
    │   │       ├── AccountNotFoundException.java
    │   │       └── GlobalExceptionHandler.java
    │   └── resources/
    │       ├── application.properties
    │       └── templates/
    │           ├── auth/{login,register}.html
    │           ├── dashboard.html
    │           ├── transfer/{form,history}.html
    │           ├── admin/panel.html
    │           └── error/banking-error.html
    └── test/
        ├── java/com/banking/service/
        │   ├── TransferServiceTest.java         # 6 тестов
        │   ├── UserServiceTest.java             # 3 теста
        │   └── AccountServiceTest.java          # 5 тестов
        └── resources/
            └── application-test.properties     # H2 конфиг
```

---

## 8. Ключевые технические решения

### Атомарность переводов
- `@Transactional(isolation = Isolation.REPEATABLE_READ)` — транзакция с изоляцией
- Пессимистическая блокировка строк (`PESSIMISTIC_WRITE`) через `findByIdWithLock`
- Детерминированный порядок блокировок (min id → max id) предотвращает дедлок

### Безопасность
- Пароли хешируются BCrypt
- Роли USER / ADMIN с ограничением доступа через `@PreAuthorize`
- Проверка владельца счёта перед переводом

### Обработка ошибок
- Иерархия кастомных исключений (`BankingException` → `InsufficientFundsException` и др.)
- `GlobalExceptionHandler` перехватывает и показывает страницу ошибки
