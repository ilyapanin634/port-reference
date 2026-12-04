package ru.port;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class Accounts {
    private final EntityManager database;
    private final PasswordEncoder passwords;

    Accounts(EntityManager database, PasswordEncoder passwords) {
        this.database = database;
        this.passwords = passwords;
    }

    Account find(String username) {
        return database.createQuery("from Account where username = :name", Account.class)
                .setParameter("name", username.strip().toLowerCase(Locale.ROOT))
                .getResultList().stream().findFirst().orElse(null);
    }

    @Transactional
    public void register(String username, String password) {
        create(username, password, "READER");
    }

    @Transactional
    public void seed(String username, String password, String role) {
        if (!password.isBlank() && find(username) == null) create(username, password, role);
    }

    private void create(String username, String password, String role) {
        String name = username.strip().toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z0-9._-]{3,40}")) {
            throw new FormException("Логин должен содержать 3–40 латинских букв, цифр или знаков . _ -");
        }
        if (password.length() < 8 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new FormException("Укажите пароль длиной от 8 символов и до 72 байт");
        }
        if (find(name) != null) throw new FormException("Этот логин уже занят");
        Account account = new Account();
        account.username = name;
        account.passwordHash = passwords.encode(password);
        account.role = role;
        database.persist(account);
    }

    List<Account> list() {
        return database.createQuery("from Account order by username", Account.class).getResultList();
    }

    long count() {
        return database.createQuery("select count(a) from Account a", Long.class).getSingleResult();
    }

    @Transactional
    public void changeRole(String actor, long id, String role) {
        if (!List.of("READER", "DISPATCHER", "ADMIN").contains(role)) {
            throw new FormException("Выберите допустимую роль");
        }
        List<Account> accounts = database.createQuery("from Account order by id", Account.class)
                .setLockMode(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE).getResultList();
        if (accounts.stream().noneMatch(a -> a.username.equals(actor) && a.role.equals("ADMIN"))) {
            throw new org.springframework.security.access.AccessDeniedException("Administrator required");
        }
        Account account = accounts.stream().filter(a -> a.id == id).findFirst().orElseThrow(MissingRecord::new);
        if (account.username.equals(actor)) throw new FormException("Свою роль изменить нельзя");
        account.role = role;
    }
}
