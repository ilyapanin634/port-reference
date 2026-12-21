// Помещает класс в пакет ru.port, где находятся компоненты приложения.
package ru.port;

// Подключает jakarta.persistence.* для использования в этом файле.
import jakarta.persistence.*;

// Регистрирует класс как сущность, которую JPA хранит в базе.
@Entity
// Связывает сущность с таблицей app_user.
@Table(name = "app_user")
// Описывает хранимую учётную запись пользователя.
public class Account {
    // Помечает поле как первичный ключ сущности.
    @Id
    // Поручает базе выдавать идентификатор при вставке записи.
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    // Хранит идентификатор записи.
    public Long id;

    // Хранит логин.
    public String username;
    // Хранит хеш пароля.
    public String passwordHash;
    // Хранит роль пользователя.
    public String role;

// Завершает текущую конструкцию.
}
