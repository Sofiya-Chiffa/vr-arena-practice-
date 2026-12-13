INSERT INTO client (last_name, first_name, middle_name, phone, email) VALUES
    ('Иванов',  'Иван',   'Иванович',  '+7 (999) 123-45-67', 'ivanov@mail.ru'),
    ('Петрова', 'Анна',   'Сергеевна', '+79997654321',        'a.petrova@mail.ru'),
    ('Сидоров', 'Павел',  'Олегович',  '+7 495 100-20-30',    'sidorov@yandex.ru');


INSERT INTO employee (last_name, first_name, middle_name, phone, email, position, salary) VALUES
    ('Смирнов', 'Алексей', 'Петрович',   '+79990000001', 'smirnov@arena.ru', 'INSTRUCTOR', 80000.00),
    ('Козлов',  'Дмитрий', 'Олегович',   '+79990000002', 'kozlov@arena.ru',  'TECHNICIAN', 70000.00),
    ('Орлова',  'Мария',   'Анатольевна','+79990000003', 'orlova@arena.ru',  'ADMIN',      90000.00);


INSERT INTO scenario (title, duration_min, max_participants) VALUES
    ('Космический рейс', 30, 6),
    ('Пиратский остров', 45, 4),
    ('Зомби-арена',      20, 8),
    ('test',            120, 6);


INSERT INTO equipment (serial_number, type, state) VALUES
    ('VR-000123', 'HEADSET',    'WORKING'),
    ('VR-000124', 'HEADSET',    'WORKING'),
    ('TRK-77',    'TRACKER',    'MAINTENANCE'),
    ('CTRL-551',  'CONTROLLER', 'WORKING');


INSERT INTO slot (slot_date, time_start, status) values
    (DATE '2026-12-10', TIME '10:00', 'BOOKED'),
    (DATE '2026-12-10', TIME '11:00', 'FREE'),
    (DATE '2026-12-10', TIME '12:00', 'FREE'),
    (DATE '2026-12-10', TIME '13:00', 'FREE'),
    (DATE '2026-12-11', TIME '14:00', 'BOOKED'),
    (DATE '2026-12-10', TIME '15:00', 'MAINTENANCE'),
    (DATE '2026-12-26', TIME '10:00', 'BOOKED'),
    (DATE '2026-12-26', TIME '11:00', 'BOOKED'),
    (DATE '2026-12-26', TIME '12:00', 'FREE'),
    (DATE '2026-12-26', TIME '13:00', 'FREE'),
    (DATE '2026-12-27', TIME '14:00', 'FREE'),
    (DATE '2026-12-26', TIME '15:00', 'MAINTENANCE');


INSERT INTO booking (client_id, slot_id, scenario_id, participants_count, status) VALUES
    ((SELECT client_id   FROM client   WHERE email = 'a.petrova@mail.ru'),
     (SELECT slot_id     FROM slot     WHERE slot_date = DATE '2026-12-11' AND time_start = TIME '14:00'),
     (SELECT scenario_id FROM scenario WHERE title = 'Пиратский остров'),
     3, 'CLOSED'),
    ((SELECT client_id   FROM client   WHERE email = 'ivanov@mail.ru'),
     (SELECT slot_id     FROM slot     WHERE slot_date = DATE '2026-12-26' AND time_start = TIME '10:00'),
     (SELECT scenario_id FROM scenario WHERE title = 'Космический рейс'),
     4, 'ACTIVE'),
    ((SELECT client_id   FROM client   WHERE email = 'sidorov@yandex.ru'),
     (SELECT slot_id     FROM slot     WHERE slot_date = DATE '2026-12-26' AND time_start = TIME '11:00'),
     (SELECT scenario_id FROM scenario WHERE title = 'Зомби-арена'),
     5, 'ACTIVE');


INSERT INTO session (booking_id, instructor_id, actual_start, actual_end, status) VALUES
    ((SELECT b.booking_id
        FROM booking b
        JOIN client c ON c.client_id = b.client_id
        JOIN slot   s ON s.slot_id   = b.slot_id
       WHERE c.email = 'a.petrova@mail.ru'
         AND s.slot_date = DATE '2026-12-11' AND s.time_start = TIME '14:00'),
     (SELECT employee_id FROM employee WHERE email = 'smirnov@arena.ru'),
     timestamptz '2026-12-11 14:05:00',
     timestamptz '2026-12-11 15:05:00',
     'COMPLETED');


INSERT INTO equipment_usage (session_id, equipment_id) VALUES
    ((SELECT session_id FROM session WHERE actual_start = timestamptz '2026-12-11 14:05:00'),
     (SELECT equipment_id FROM equipment WHERE serial_number = 'VR-000123')),
    ((SELECT session_id FROM session WHERE actual_start = timestamptz '2026-12-11 14:05:00'),
     (SELECT equipment_id FROM equipment WHERE serial_number = 'CTRL-551'));


