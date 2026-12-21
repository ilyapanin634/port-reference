// Помещает класс в пакет ru.port, где находятся компоненты приложения.
package ru.port;

// Подключает jakarta.persistence.EntityManager для использования в этом файле.
import jakarta.persistence.EntityManager;
// Подключает java.util.List для использования в этом файле.
import java.util.List;
// Подключает java.util.Locale для использования в этом файле.
import java.util.Locale;
// Подключает org.springframework.security.crypto.password.PasswordEncoder для использования в этом файле.
import org.springframework.security.crypto.password.PasswordEncoder;
// Подключает org.springframework.stereotype.Repository для использования в этом файле.
import org.springframework.stereotype.Repository;
// Подключает org.springframework.transaction.annotation.Transactional для использования в этом файле.
import org.springframework.transaction.annotation.Transactional;

// Регистрирует репозиторий как компонент Spring для работы с базой.
@Repository
// Объединяет запросы и изменения учётных записей.
class Accounts {
    // Хранит ссылка на менеджер JPA для запросов к базе.
    private final EntityManager database;
    // Хранит кодировщик паролей для подготовки хеша.
    private final PasswordEncoder passwords;

    // Принимает зависимости или данные для инициализации объекта.
    Accounts(EntityManager database, PasswordEncoder passwords) {
        // Сохраняет в объекте ссылка на менеджер JPA для запросов к базе для дальнейших вызовов.
        this.database = database;
        // Сохраняет в объекте кодировщик паролей для подготовки хеша для дальнейших вызовов.
        this.passwords = passwords;
    // Завершает текущую конструкцию.
    }

    // Ищет учётную запись по нормализованному логину.
    Account find(String username) {
        // Формирует запрос JPA «from Account where username = :name» для выборки данных.
        return database.createQuery("from Account where username = :name", Account.class)
                // Передаёт в запрос логин без крайних пробелов и в нижнем регистре.
                .setParameter("name", username.strip().toLowerCase(Locale.ROOT))
                // Возвращает первый результат поиска или null при отсутствии записи.
                .getResultList().stream().findFirst().orElse(null);
    // Завершает текущую конструкцию.
    }

    // Объединяет изменения метода в транзакцию базы данных.
    @Transactional
    // Регистрирует учётную запись с правами читателя.
    public void register(String username, String password) {
        // Создаёт учётную запись с начальной ролью читателя.
        create(username, password, "READER");
    // Завершает текущую конструкцию.
    }

    // Объединяет изменения метода в транзакцию базы данных.
    @Transactional
    // Создаёт начальную учётную запись при наличии пароля.
    public void seed(String username, String password, String role) {
        // Создаёт начальную учётную запись при заданном пароле и свободном логине.
        if (!password.isBlank() && find(username) == null) create(username, password, role);
    // Завершает текущую конструкцию.
    }

    // Проверяет данные и сохраняет новую учётную запись.
    private void create(String username, String password, String role) {
        // Нормализует логин, удаляя крайние пробелы и переводя буквы в нижний регистр.
        String name = username.strip().toLowerCase(Locale.ROOT);
        // Проверяет допустимые символы и длину логина.
        if (!name.matches("[a-z0-9._-]{3,40}")) {
            // Останавливает операцию с сообщением «Логин должен содержать 3–40 латинских букв, цифр или знаков . _ -».
            throw new FormException("Логин должен содержать 3–40 латинских букв, цифр или знаков . _ -");
        // Завершает текущую конструкцию.
        }
        // Проверяет минимальную длину пароля и максимальный размер в байтах для BCrypt.
        if (password.length() < 8 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            // Останавливает операцию с сообщением «Укажите пароль длиной от 8 символов и до 72 байт».
            throw new FormException("Укажите пароль длиной от 8 символов и до 72 байт");
        // Завершает текущую конструкцию.
        }
        // Отклоняет регистрацию, если такой логин уже занят.
        if (find(name) != null) throw new FormException("Этот логин уже занят");
        // Создаёт объект Account для заполнения данными в следующих строках.
        Account account = new Account();
        // Записывает логин в объект account.
        account.username = name;
        // Записывает хеш пароля в объект account после хеширования введённого пароля.
        account.passwordHash = passwords.encode(password);
        // Записывает роль пользователя в объект account.
        account.role = role;
        // Регистрирует новую запись в JPA для вставки в базу.
        database.persist(account);
    // Завершает текущую конструкцию.
    }

    // Загружает список пользователей.
    List<Account> list() {
        // Формирует запрос JPA «from Account order by username» для выборки данных.
        return database.createQuery("from Account order by username", Account.class).getResultList();
    // Завершает текущую конструкцию.
    }

    // Подсчитывает пользователей в базе.
    long count() {
        // Получает единственное значение агрегатного запроса.
        return database.createQuery("select count(a) from Account a", Long.class).getSingleResult();
    // Завершает текущую конструкцию.
    }

    // Объединяет изменения метода в транзакцию базы данных.
    @Transactional
    // Проверяет полномочия администратора и меняет роль пользователя.
    public void changeRole(String actor, long id, String role) {
        // Разрешает назначать только одну из предусмотренных ролей.
        if (!List.of("READER", "DISPATCHER", "ADMIN").contains(role)) {
            // Останавливает операцию с сообщением «Выберите допустимую роль».
            throw new FormException("Выберите допустимую роль");
        // Завершает текущую конструкцию.
        }
        // Формирует запрос JPA «from Account order by id» для выборки данных.
        List<Account> accounts = database.createQuery("from Account order by id", Account.class)
                // Загружает список пользователей с блокировкой записей до завершения транзакции.
                .setLockMode(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE).getResultList();
        // Проверяет отсутствие подходящей роли среди полномочий или учётных записей.
        if (accounts.stream().noneMatch(a -> a.username.equals(actor) && a.role.equals("ADMIN"))) {
            // Прерывает изменение роли и сообщает, что операция требует прав администратора.
            throw new org.springframework.security.access.AccessDeniedException("Administrator required");
        // Завершает текущую конструкцию.
        }
        // Находит пользователя с выбранным идентификатором среди загруженных записей.
        Account account = accounts.stream().filter(a -> a.id == id).findFirst().orElseThrow(MissingRecord::new);
        // Запрещает администратору менять собственную роль.
        if (account.username.equals(actor)) throw new FormException("Свою роль изменить нельзя");
        // Записывает роль пользователя в объект account.
        account.role = role;
    // Завершает текущую конструкцию.
    }
// Завершает текущую конструкцию.
}
