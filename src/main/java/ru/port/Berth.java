// Помещает класс в пакет ru.port, где находятся компоненты приложения.
package ru.port;

// Подключает jakarta.persistence.* для использования в этом файле.
import jakarta.persistence.*;

// Регистрирует класс как сущность, которую JPA хранит в базе.
@Entity
// Связывает сущность с таблицей berth.
@Table(name = "berth")
// Описывает запись справочника причалов.
public class Berth {
    // Помечает поле как первичный ключ сущности.
    @Id
    // Поручает базе выдавать идентификатор при вставке записи.
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    // Хранит идентификатор записи.
    public Long id;

    // Хранит название.
    public String name;
    // Хранит терминал.
    public String terminal;
    // Хранит назначение причала.
    public String purpose;

// Завершает текущую конструкцию.
}
