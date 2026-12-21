// Помещает класс в пакет ru.port, где находятся компоненты приложения.
package ru.port;

// Подключает jakarta.persistence.* для использования в этом файле.
import jakarta.persistence.*;
// Подключает java.time.LocalDateTime для использования в этом файле.
import java.time.LocalDateTime;

// Регистрирует класс как сущность, которую JPA хранит в базе.
@Entity
// Связывает сущность с таблицей port_call.
@Table(name = "port_call")
// Описывает судозаход и его этапы.
public class PortCall {
    // Помечает поле как первичный ключ сущности.
    @Id
    // Поручает базе выдавать идентификатор при вставке записи.
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    // Хранит идентификатор записи.
    public Long id;

    // Объявляет обязательную связь: несколько судозаходов могут ссылаться на одну запись справочника.
    @ManyToOne(optional = false)
    // Хранит судно.
    public Vessel vessel;
    // Объявляет обязательную связь: несколько судозаходов могут ссылаться на одну запись справочника.
    @ManyToOne(optional = false)
    // Хранит причал.
    public Berth berth;
    // Хранит плановое время прибытия.
    public LocalDateTime plannedArrival;
    // Хранит плановое время отхода.
    public LocalDateTime plannedDeparture;
    // Хранит фактическое время прибытия.
    public LocalDateTime arrivedAt;
    // Хранит фактическое время швартовки.
    public LocalDateTime mooredAt;
    // Хранит фактическое время отхода.
    public LocalDateTime departedAt;

    // Определяет статус судозахода по последней фактической отметке.
    public String getStatus() {
        // При наличии отметки «фактическое время отхода» возвращает статус DEPARTED.
        if (departedAt != null) return "DEPARTED";
        // При наличии отметки «фактическое время швартовки» возвращает статус MOORED.
        if (mooredAt != null) return "MOORED";
        // При наличии отметки «фактическое время прибытия» возвращает статус ARRIVED.
        if (arrivedAt != null) return "ARRIVED";
        // Возвращает код состояния EXPECTED.
        return "EXPECTED";
    // Завершает текущую конструкцию.
    }

    // Преобразует код статуса в подпись для интерфейса.
    public String getStatusLabel() {
        // Выбирает русскую подпись по текущему коду статуса.
        return switch (getStatus()) {
            // Показывает «Ушло» для статуса DEPARTED.
            case "DEPARTED" -> "Ушло";
            // Показывает «У причала» для статуса MOORED.
            case "MOORED" -> "У причала";
            // Показывает «Прибыло» для статуса ARRIVED.
            case "ARRIVED" -> "Прибыло";
            // Показывает «Ожидается» для оставшегося статуса.
            default -> "Ожидается";
        // Завершает текущую конструкцию.
        };
    // Завершает текущую конструкцию.
    }
// Завершает текущую конструкцию.
}
