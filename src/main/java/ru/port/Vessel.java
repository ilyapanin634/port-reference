// Помещает класс в пакет ru.port, где находятся компоненты приложения.
package ru.port;

// Подключает jakarta.persistence.* для использования в этом файле.
import jakarta.persistence.*;

// Регистрирует класс как сущность, которую JPA хранит в базе.
@Entity
// Связывает сущность с таблицей vessel.
@Table(name = "vessel")
// Описывает запись справочника судов.
public class Vessel {
    // Помечает поле как первичный ключ сущности.
    @Id
    // Поручает базе выдавать идентификатор при вставке записи.
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    // Хранит идентификатор записи.
    public Long id;

    // Хранит название.
    public String name;
    // Хранит код судна.
    public String code;
    // Хранит тип судна.
    public String kind;
    // Хранит флаг судна.
    public String flag;

// Завершает текущую конструкцию.
}
