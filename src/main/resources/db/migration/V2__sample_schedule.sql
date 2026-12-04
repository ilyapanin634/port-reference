insert into vessel (name, code, kind, flag) values
('Северный ветер', 'DEMO-01', 'Контейнеровоз', 'Россия'),
('Балтийский рейс', 'DEMO-02', 'Паром', 'Россия'),
('Атлас', 'DEMO-03', 'Балкер', 'Казахстан');

insert into berth (name, terminal, purpose) values
('П-01', 'Северный терминал', 'Контейнерные суда'),
('П-02', 'Пассажирский терминал', 'Паромы'),
('П-03', 'Грузовой терминал', 'Навалочные грузы');

insert into port_call (vessel_id, berth_id, planned_arrival, planned_departure, arrived_at, moored_at, departed_at) values
(1, 1, timestamp '2026-12-01 09:00:00', timestamp '2026-12-01 17:00:00', timestamp '2026-12-01 09:00:00', timestamp '2026-12-01 09:20:00', timestamp '2026-12-01 16:50:00'),
(2, 2, timestamp '2026-12-02 10:00:00', timestamp '2026-12-02 16:00:00', timestamp '2026-12-02 10:00:00', timestamp '2026-12-02 10:40:00', timestamp '2026-12-02 16:00:00'),
(1, 1, timestamp '2026-12-09 08:00:00', timestamp '2026-12-09 16:00:00', null, null, null),
(3, 3, timestamp '2026-12-10 12:00:00', timestamp '2026-12-11 08:00:00', null, null, null);
