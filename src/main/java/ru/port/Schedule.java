// Помещает класс в пакет ru.port, где находятся компоненты приложения.
package ru.port;

// Подключает jakarta.persistence.EntityManager для использования в этом файле.
import jakarta.persistence.EntityManager;
// Подключает jakarta.persistence.LockModeType для использования в этом файле.
import jakarta.persistence.LockModeType;
// Подключает java.time.* для использования в этом файле.
import java.time.*;
// Подключает java.util.* для использования в этом файле.
import java.util.*;
// Подключает org.springframework.stereotype.Repository для использования в этом файле.
import org.springframework.stereotype.Repository;
// Подключает org.springframework.transaction.annotation.Transactional для использования в этом файле.
import org.springframework.transaction.annotation.Transactional;

// Регистрирует репозиторий как компонент Spring для работы с базой.
@Repository
// Объединяет операции с расписанием и справочниками.
class Schedule {
    // Хранит ссылка на менеджер JPA для запросов к базе.
    private final EntityManager database;

    // Принимает зависимости или данные для инициализации объекта.
    Schedule(EntityManager database) {
        // Сохраняет в объекте ссылка на менеджер JPA для запросов к базе для дальнейших вызовов.
        this.database = database;
    // Завершает текущую конструкцию.
    }

    // Готовит список судов.
    List<Vessel> vessels() {
        // Формирует запрос JPA «from Vessel order by name, id» для выборки данных.
        return database.createQuery("from Vessel order by name, id", Vessel.class).getResultList();
    // Завершает текущую конструкцию.
    }

    // Готовит список причалов.
    List<Berth> berths() {
        // Формирует запрос JPA «from Berth order by name, id» для выборки данных.
        return database.createQuery("from Berth order by name, id", Berth.class).getResultList();
    // Завершает текущую конструкцию.
    }

    // Получает судно по идентификатору.
    Vessel vessel(long id) { return require(Vessel.class, id); }
    // Получает причал по идентификатору.
    Berth berth(long id) { return require(Berth.class, id); }

    // Загружает судозаход с данными судна и причала.
    PortCall call(long id) {
        // Передаёт многострочный запрос в JPA для выборки данных.
        // Текст запроса ниже загружает судозаход по идентификатору вместе с судном и причалом.
        return database.createQuery("""
                from PortCall c join fetch c.vessel join fetch c.berth where c.id = :id
                """, PortCall.class).setParameter("id", id).getResultList().stream() // Закрывает текст запроса и выполняет выборку с переданным идентификатором.
                // Берёт первую найденную запись или сообщает о её отсутствии.
                .findFirst().orElseThrow(MissingRecord::new);
    // Завершает текущую конструкцию.
    }

    // Загружает расписание с данными судов и причалов.
    List<PortCall> calls() {
        // Передаёт многострочный запрос в JPA для выборки данных.
        // Текст запроса ниже загружает судозаходы вместе с судном и причалом в порядке прибытия и идентификатора.
        return database.createQuery("""
                from PortCall c join fetch c.vessel join fetch c.berth order by c.plannedArrival, c.id
                """, PortCall.class).getResultList(); // Закрывает текст запроса и выполняет выборку.
    // Завершает текущую конструкцию.
    }

    // Объединяет изменения метода в транзакцию базы данных.
    @Transactional
    // Проверяет поля судна и сохраняет запись.
    public void saveVessel(Long id, String name, String code, String kind, String flag) {
        // Создаёт новый объект Vessel без идентификатора либо загружает существующую запись.
        Vessel vessel = id == null ? new Vessel() : vessel(id);
        // Записывает название в объект vessel после проверки обязательности и допустимой длины.
        vessel.name = required(name, 100, "название судна");
        // Проверяет обязательность и длину кода судна и сохраняет его в верхнем регистре.
        vessel.code = required(code, 40, "идентификатор судна").toUpperCase(Locale.ROOT);
        // Записывает тип судна в объект vessel после проверки обязательности и допустимой длины.
        vessel.kind = required(kind, 80, "тип судна");
        // Записывает флаг судна в объект vessel после проверки обязательности и допустимой длины.
        vessel.flag = required(flag, 80, "флаг");
        // Регистрирует новую запись в JPA для вставки в базу.
        if (id == null) database.persist(vessel);
        // Отправляет накопленные изменения в базу, чтобы сразу обнаружить нарушение ограничений.
        database.flush();
    // Завершает текущую конструкцию.
    }

    // Объединяет изменения метода в транзакцию базы данных.
    @Transactional
    // Проверяет поля причала и сохраняет запись.
    public void saveBerth(Long id, String name, String terminal, String purpose) {
        // Создаёт новый объект Berth без идентификатора либо загружает существующую запись.
        Berth berth = id == null ? new Berth() : berth(id);
        // Записывает название в объект berth после проверки обязательности и допустимой длины.
        berth.name = required(name, 80, "номер причала");
        // Записывает терминал в объект berth после проверки обязательности и допустимой длины.
        berth.terminal = required(terminal, 100, "терминал");
        // Записывает назначение причала в объект berth после проверки обязательности и допустимой длины.
        berth.purpose = required(purpose, 100, "назначение");
        // Регистрирует новую запись в JPA для вставки в базу.
        if (id == null) database.persist(berth);
        // Отправляет накопленные изменения в базу, чтобы сразу обнаружить нарушение ограничений.
        database.flush();
    // Завершает текущую конструкцию.
    }

    // Объединяет изменения метода в транзакцию базы данных.
    @Transactional
    // Принимает данные судозахода для проверки и сохранения.
    public void saveCall(Long id, long vesselId, long berthId, LocalDateTime start, LocalDateTime end,
                         // Продолжает объявление параметров метода и задаёт данные, необходимые для обработки.
                         LocalDateTime arrived, LocalDateTime moored, LocalDateTime departed) {
        // Проверяет наличие границ интервала и то, что прибытие предшествует отходу.
        if (start == null || end == null || !start.isBefore(end)) {
            // Останавливает операцию с сообщением «Плановый отход должен быть позже планового прибытия».
            throw new FormException("Плановый отход должен быть позже планового прибытия");
        // Завершает текущую конструкцию.
        }
        // Проверяет, что швартовка отмечена после прибытия.
        checkOrder(arrived, moored, "Швартовка возможна только после отметки о прибытии");
        // Проверяет, что отход отмечен после швартовки.
        checkOrder(moored, departed, "Отход возможен только после отметки о швартовке");
        // Загружает судно по идентификатору для дальнейшей обработки.
        Vessel vessel = vessel(vesselId);
        // Создаёт новый судозаход или загружает существующий с блокировкой записи.
        PortCall call = id == null ? new PortCall() : require(PortCall.class, id, LockModeType.PESSIMISTIC_WRITE);
        // Берёт блокировку записи для согласованного изменения в параллельных транзакциях.
        Berth berth = require(Berth.class, berthId, LockModeType.PESSIMISTIC_WRITE);
        // Передаёт многострочный запрос в JPA для выборки данных.
        // Текст запроса ниже считает записи выбранного причала. Условия следующей строки исключают текущую запись и проверяют пересечение интервалов.
        long conflicts = database.createQuery("""
                select count(c) from PortCall c where c.berth.id = :berth
                and c.id <> :id and c.plannedArrival < :end and c.plannedDeparture > :start
                """, Long.class).setParameter("berth", berthId).setParameter("id", id == null ? -1L : id) // Передаёт причал и исключает редактируемую запись из подсчёта.
                // Передаёт границы планового интервала и получает число конфликтов.
                .setParameter("start", start).setParameter("end", end).getSingleResult();
        // Отклоняет сохранение при пересечении с другой записью расписания.
        if (conflicts > 0) throw new FormException("Причал уже занят в этот период. Выберите другое время или причал");
        // Записывает судно в объект call.
        call.vessel = vessel;
        // Записывает причал в объект call.
        call.berth = berth;
        // Записывает плановое время прибытия в объект call.
        call.plannedArrival = start;
        // Записывает плановое время отхода в объект call.
        call.plannedDeparture = end;
        // Записывает фактическое время прибытия в объект call.
        call.arrivedAt = arrived;
        // Записывает фактическое время швартовки в объект call.
        call.mooredAt = moored;
        // Записывает фактическое время отхода в объект call.
        call.departedAt = departed;
        // Регистрирует новую запись в JPA для вставки в базу.
        if (id == null) database.persist(call);
        // Отправляет накопленные изменения в базу, чтобы сразу обнаружить нарушение ограничений.
        database.flush();
    // Завершает текущую конструкцию.
    }

    // Объединяет изменения метода в транзакцию базы данных.
    @Transactional
    // Удаляет запись указанного типа по идентификатору.
    public void delete(Class<?> type, long id) {
        // Помечает найденную запись на удаление в текущей транзакции.
        database.remove(require(type, id));
        // Отправляет накопленные изменения в базу, чтобы сразу обнаружить нарушение ограничений.
        database.flush();
    // Завершает текущую конструкцию.
    }

    // Получает обязательную запись по типу и идентификатору.
    private <T> T require(Class<T> type, long id) {
        // Получает обязательную запись по типу и идентификатору.
        return require(type, id, LockModeType.NONE);
    // Завершает текущую конструкцию.
    }

    // Получает обязательную запись по типу и идентификатору.
    private <T> T require(Class<T> type, long id, LockModeType lock) {
        // Ищет сущность по первичному ключу с заданным режимом блокировки.
        T record = database.find(type, id, lock);
        // Сообщает об отсутствии запрошенной записи.
        if (record == null) throw new MissingRecord();
        // Хранит значение «record».
        return record;
    // Завершает текущую конструкцию.
    }

    // Проверяет непустое поле и допустимую длину строки.
    private static String required(String value, int limit, String field) {
        // Убирает крайние пробелы перед проверкой обязательного поля.
        String clean = value.strip();
        // Отклоняет пустое поле и значение длиннее допустимого предела.
        if (clean.isBlank() || clean.length() > limit) {
            // Останавливает операцию с сообщением «Проверьте поле «».
            throw new FormException("Проверьте поле «" + field + "». Допустимо от 1 до " + limit + " символов");
        // Завершает текущую конструкцию.
        }
        // Хранит значение «clean».
        return clean;
    // Завершает текущую конструкцию.
    }

    // Проверяет хронологический порядок двух событий.
    private static void checkOrder(LocalDateTime first, LocalDateTime second, String message) {
        // Требует предшествующую отметку времени для заполненного второго события.
        if (second != null && (first == null || second.isBefore(first))) throw new FormException(message);
    // Завершает текущую конструкцию.
    }
// Завершает текущую конструкцию.
}
