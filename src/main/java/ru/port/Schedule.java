package ru.port;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class Schedule {
    private final EntityManager database;

    Schedule(EntityManager database) {
        this.database = database;
    }

    List<Vessel> vessels() {
        return database.createQuery("from Vessel order by name, id", Vessel.class).getResultList();
    }

    List<Berth> berths() {
        return database.createQuery("from Berth order by name, id", Berth.class).getResultList();
    }

    Vessel vessel(long id) { return require(Vessel.class, id); }
    Berth berth(long id) { return require(Berth.class, id); }

    PortCall call(long id) {
        return database.createQuery("""
                from PortCall c join fetch c.vessel join fetch c.berth where c.id = :id
                """, PortCall.class).setParameter("id", id).getResultList().stream()
                .findFirst().orElseThrow(MissingRecord::new);
    }

    List<PortCall> calls() {
        return database.createQuery("""
                from PortCall c join fetch c.vessel join fetch c.berth order by c.plannedArrival, c.id
                """, PortCall.class).getResultList();
    }

    @Transactional
    public void saveVessel(Long id, String name, String code, String kind, String flag) {
        Vessel vessel = id == null ? new Vessel() : vessel(id);
        vessel.name = required(name, 100, "название судна");
        vessel.code = required(code, 40, "идентификатор судна").toUpperCase(Locale.ROOT);
        vessel.kind = required(kind, 80, "тип судна");
        vessel.flag = required(flag, 80, "флаг");
        if (id == null) database.persist(vessel);
        database.flush();
    }

    @Transactional
    public void saveBerth(Long id, String name, String terminal, String purpose) {
        Berth berth = id == null ? new Berth() : berth(id);
        berth.name = required(name, 80, "номер причала");
        berth.terminal = required(terminal, 100, "терминал");
        berth.purpose = required(purpose, 100, "назначение");
        if (id == null) database.persist(berth);
        database.flush();
    }

    @Transactional
    public void saveCall(Long id, long vesselId, long berthId, LocalDateTime start, LocalDateTime end,
                         LocalDateTime arrived, LocalDateTime moored, LocalDateTime departed) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new FormException("Плановый отход должен быть позже планового прибытия");
        }
        checkOrder(arrived, moored, "Швартовка возможна только после отметки о прибытии");
        checkOrder(moored, departed, "Отход возможен только после отметки о швартовке");
        Vessel vessel = vessel(vesselId);
        PortCall call = id == null ? new PortCall() : require(PortCall.class, id, LockModeType.PESSIMISTIC_WRITE);
        Berth berth = require(Berth.class, berthId, LockModeType.PESSIMISTIC_WRITE);
        long conflicts = database.createQuery("""
                select count(c) from PortCall c where c.berth.id = :berth
                and c.id <> :id and c.plannedArrival < :end and c.plannedDeparture > :start
                """, Long.class).setParameter("berth", berthId).setParameter("id", id == null ? -1L : id)
                .setParameter("start", start).setParameter("end", end).getSingleResult();
        if (conflicts > 0) throw new FormException("Причал уже занят в этот период. Выберите другое время или причал");
        call.vessel = vessel;
        call.berth = berth;
        call.plannedArrival = start;
        call.plannedDeparture = end;
        call.arrivedAt = arrived;
        call.mooredAt = moored;
        call.departedAt = departed;
        if (id == null) database.persist(call);
        database.flush();
    }

    @Transactional
    public void delete(Class<?> type, long id) {
        database.remove(require(type, id));
        database.flush();
    }

    private <T> T require(Class<T> type, long id) {
        return require(type, id, LockModeType.NONE);
    }

    private <T> T require(Class<T> type, long id, LockModeType lock) {
        T record = database.find(type, id, lock);
        if (record == null) throw new MissingRecord();
        return record;
    }

    private static String required(String value, int limit, String field) {
        String clean = value.strip();
        if (clean.isBlank() || clean.length() > limit) {
            throw new FormException("Проверьте поле «" + field + "». Допустимо от 1 до " + limit + " символов");
        }
        return clean;
    }

    private static void checkOrder(LocalDateTime first, LocalDateTime second, String message) {
        if (second != null && (first == null || second.isBefore(first))) throw new FormException(message);
    }
}
