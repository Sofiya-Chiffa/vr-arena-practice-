-- Поиск свободных слотов на дату
SELECT  slot_id,
        slot_date,
        to_char(time_start, 'HH24:MI') AS time_start,
        status
FROM    slot
WHERE   slot_date = DATE '2026-12-26'
    AND status    = 'FREE'
    AND (slot_date, time_start) > (current_date, current_time)
ORDER BY time_start;


-- Полное расписание на дату
SELECT  slot_id,
        to_char(time_start, 'HH24:MI') AS time_start,
        status
FROM    slot
WHERE   slot_date = DATE '2026-12-26'
ORDER BY time_start;


-- Проверка пересечения желаемого времени с существующими бронями
SELECT  b.booking_id,
        b.slot_id,
        s.slot_date,
        s.time_start,
        sc.duration_min,
        s.time_start + make_interval(mins => sc.duration_min + 15) as time_end,
        sc.title,
        b.status
FROM    booking b
JOIN    slot  s  ON s.slot_id   = b.slot_id
JOIN    scenario sc ON sc.scenario_id = b.scenario_id
WHERE   b.status = 'ACTIVE'
    AND s.slot_date = DATE '2026-12-26'
ORDER BY s.time_start;


-- Проверка вместимости сценария под количество участников
SELECT  scenario_id,
        title,
        max_participants,
        3 AS requested_participants,
        (3 <= max_participants) AS can_host
FROM    scenario
ORDER BY scenario_id;


-- Создание брони
BEGIN;
	INSERT INTO booking (client_id, slot_id, scenario_id,
                     participants_count, status)
	VALUES (
		(SELECT client_id   FROM client   WHERE email = 'ivanov@mail.ru'),
		(SELECT slot_id     FROM slot     WHERE slot_date = DATE '2026-12-10' AND time_start = TIME '12:00'),
		(SELECT scenario_id FROM scenario WHERE title = 'Космический рейс'),
		3, 'ACTIVE');
 	
	UPDATE slot SET status = 'BOOKED'
	WHERE slot_date = DATE '2026-12-10' AND time_start = TIME '12:00';
COMMIT;

-- Проверка результата бронирования
SELECT  slot_id, slot_date, to_char(time_start,'HH24:MI') AS time_start, status
FROM    slot
WHERE   slot_date = DATE '2026-12-10' AND time_start = TIME '12:00';

SELECT	booking_id, slot_id, scenario_id, participants_count, status
FROM	booking
WHERE	slot_id = (SELECT slot_id FROM slot WHERE slot_date = DATE '2026-12-10' AND time_start = TIME '12:00');



-- Закрытие брони и создание сеанса
BEGIN;
	UPDATE booking SET status = 'CLOSED'
	WHERE status = 'ACTIVE'
	  AND client_id = (SELECT client_id FROM client WHERE email = 'ivanov@mail.ru')
	  AND slot_id   = (SELECT slot_id   FROM slot WHERE slot_date = DATE '2026-12-10' AND time_start = TIME '12:00');
	
	INSERT INTO session (booking_id, instructor_id, actual_start, actual_end, status)
	SELECT b.booking_id,
		(SELECT employee_id FROM employee WHERE email = 'smirnov@arena.ru'),
		now(), now() + interval '1 hour', 'COMPLETED'
	FROM booking b
	WHERE b.slot_id = (SELECT slot_id FROM slot WHERE slot_date = DATE '2026-12-10' AND time_start = TIME '12:00')
		AND b.status = 'CLOSED';
COMMIT;

-- Проверка
SELECT	booking_id, slot_id, scenario_id, participants_count, status
FROM	booking
WHERE	slot_id = (SELECT slot_id FROM slot WHERE slot_date = DATE '2026-12-10' AND time_start = TIME '12:00');

select * from session;



