# VR-арена (КТ4): объектно-ориентированная реализация с базой данных

Программа автоматизирует сеансовое обслуживание на арене виртуальной реальности:
поиск свободных слотов, проверку заявки, бронирование и закрытие брони с
фиксацией проведённого сеанса.

Реализация — объектно-ориентированная, на Java. Предметная область смоделирована
классами-сущностями в пакете `model`, операции над ними — сервисами в пакете
`util`, а доступ к PostgreSQL инкапсулирован в `DatabaseStorage` и `DBConnection`.
Программа работает **только с базой данных**.

## Требования

- **JDK 21** или новее — `java --version` и `javac --version` должны совпадать.
- **PostgreSQL 14+** (рекомендуется 17 или 18).
- **JDBC-драйвер** `postgresql-42.7.4.jar` — лежит в папке `lib/`.
  Менеджеры пакетов Maven/Gradle не используются, сборка — стандартным `javac`.


# Подготовка базы данных

## 1. Установить и запустить PostgreSQL

Если PostgreSQL ещё не установлен — скачайте установщик с
https://www.postgresql.org/download/windows/ (версия 16 или 17). При установке
задайте пароль суперпользователя `postgres` — он понадобится ниже.

Проверьте, что служба запущена: Windows - `services.msc` - служба `PostgreSQL`
должна быть в статусе «Выполняется».

## 2. Найти `psql` и при необходимости добавить его в PATH

На Windows `psql` часто не попадает в PATH. Проверьте:
```powershell
psql --version
```
Если получаете `psql : Имя "psql" не распознано...`, найдите исполняемый файл:
```powershell
Get-ChildItem -Path "C:\Program Files\PostgreSQL" -Recurse -Filter psql.exe -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName
```
Появится путь вида `C:\Program Files\PostgreSQL\17\bin\psql.exe`. Далее либо
запускайте `psql` по полному пути через `& "...\psql.exe"`, либо один раз
добавьте папку `bin` в PATH текущей сессии:
```powershell
$env:PATH += ";C:\Program Files\PostgreSQL\17\bin"
```

## 3. Создать базу `vr_arena`

```powershell
psql -U postgres -c "CREATE DATABASE vr_arena"
```
`psql` спросит пароль пользователя `postgres`.

Если база уже существует и вы хотите перезалить её с нуля:
```powershell
psql -U postgres -c "DROP DATABASE IF EXISTS vr_arena;"
psql -U postgres -c "CREATE DATABASE vr_arena;"
```

## 4. Загрузить схему и демонстрационные данные

> **Важно: кодировка.** Файлы `schema.sql` и `seed.sql` сохранены в UTF-8.
> На Windows `psql` по умолчанию использует кодировку WIN1251, и при загрузке
> кириллицы возникнет ошибка
> `для символа с последовательностью байт 0x98 из кодировки "WIN1251" нет эквивалента в "UTF8"`,
> а следом — каскад `значение NULL в столбце "client_id" ... NOT NULL`
> (таблица `client` не загрузится, и подзапросы в `booking` вернут NULL).
>
> Поэтому **перед загрузкой** задайте переменную `PGCLIENTENCODING` в том же
> окне PowerShell:

```powershell
$env:PGCLIENTENCODING="UTF8"
```

Затем перейдите в папку `db` и загрузите скрипты:
```powershell
cd C:\Users\Sofiya\PycharmProjects\vr-arena-practice\db
psql -U postgres -d vr_arena -f schema.sql
psql -U postgres -d vr_arena -f seed.sql
```
В выводе `schema.sql` — последовательность `CREATE TABLE` / `CREATE INDEX`
без ошибок; в выводе `seed.sql` — строки `INSERT 0 n`.

## 5. Проверить, что данные загрузились

```powershell
psql -U postgres -d vr_arena -c "SELECT (SELECT count(*) FROM client) AS clients, (SELECT count(*) FROM booking) AS bookings, (SELECT count(*) FROM session) AS sessions;"
```
Ожидаемый результат (по `seed.sql`):
```
 clients | bookings | sessions
---------+----------+----------
       3 |        3 |        1
```

## 6. Задать параметры подключения программе

Программа читает подключение из переменных окружения, чтобы не хранить пароль
в исходниках. Значения по умолчанию (см. `DBConnection.java`):
`jdbc:postgresql://localhost:5432/vr_arena`, пользователь `postgres`,
пароль `postgres`. Если ваши значения совпадают с умолчаниями — переменные
можно не задавать (кроме пароля, если он не `postgres`).

**PowerShell** (в том окне, откуда запускаете `java`):
```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/vr_arena"
$env:DB_USER="postgres"
$env:DB_PASSWORD="ваш_пароль"
```
**cmd:**
```cmd
set DB_URL=jdbc:postgresql://localhost:5432/vr_arena
set DB_USER=postgres
set DB_PASSWORD=ваш_пароль
```
Переменные действуют только в текущем окне терминала. Чтобы задать их
постоянно (PowerShell, один раз):
```powershell
[Environment]::SetEnvironmentVariable("DB_URL","jdbc:postgresql://localhost:5432/vr_arena","User")
[Environment]::SetEnvironmentVariable("DB_USER","postgres","User")
[Environment]::SetEnvironmentVariable("DB_PASSWORD","ваш_пароль","User")
[Environment]::SetEnvironmentVariable("PGCLIENTENCODING","UTF8","User")
```
и перезапустите PowerShell.

# Компиляция

Откройте терминал в папке `src\java` (где лежит `ConsoleApp.java`):
```powershell
cd C:\Users\Sofiya\PycharmProjects\vr-arena-practice\src\java
```

Компилируйте один раз и после каждого изменения `.java`-файлов:

**PowerShell:**
```powershell
javac -d out (Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName })
```
**Git Bash / Linux / macOS** (из папки `src/java`):
```bash
javac -d out $(find . -name "*.java")
```
Скомпилированные `.class` появятся в папке `out/`. JDBC-драйвер компилировать
не нужно — он подключается при запуске через classpath.

# Запуск

Все команды выполняются из папки `src\java`. Разделитель в classpath:
**`;`** в PowerShell/cmd, **`:`** в Linux/macOS/Git Bash.

Общий вид:
```
java -cp "out;lib\postgresql-42.7.4.jar" ConsoleApp <команда> [аргументы]
```

## Команды

| Команда | Аргументы | Назначение |
|---|---|---|
| `slots` | `<дата>` | свободные слоты на дату (только будущие) |
| `check` | — | проверка демо-заявки (сценарий 1, слот 3, 4 участника) |
| `book` | `[email] [дата] [время] [сценарий] [участники]` | создание брони (транзакция) |
| `close` | `[email] [дата] [время] [email_инструктора]` | закрыть бронь и создать сеанс (транзакция) |

Дата — `YYYY-MM-DD`, время — `HH:MM`. Название сценария берётся в кавычки,
если содержит пробелы (`"Космический рейс"`). У `book` и `close` есть значения
по умолчанию, поэтому их можно вызывать без аргументов.

Без аргументов программа выводит справку:
```powershell
java -cp "out;lib\postgresql-42.7.4.jar" ConsoleApp
```

## Примеры (PowerShell)

**Свободные слоты на дату:**
```powershell
java -cp "out;lib\postgresql-42.7.4.jar" ConsoleApp slots 2026-12-26
```
```
Свободные слоты на 2026-12-26:
  9  12:00
  10  13:00
```

**Проверка заявки** (демо: сценарий 1 «Космический рейс», слот 3, 4 участника,
телефон `+7 999 123-45-67`). Проверяет существование сценария и слота,
свободность слота, отсутствие пересечений с активными бронями и вместимость:
```powershell
java -cp "out;lib\postgresql-42.7.4.jar" ConsoleApp check
```
```
Заявка корректна
```

**Создание брони** (транзакция: `INSERT booking` + `UPDATE slot → BOOKED`).
Без аргументов используются значения по умолчанию:
```powershell
java -cp "out;lib\postgresql-42.7.4.jar" ConsoleApp book
```
```
Бронь создана в базе
 Бронь 4 (клиент 1, слот 9, статус ACTIVE)
```
С явными аргументами:
```powershell
java -cp "out;lib\postgresql-42.7.4.jar" ConsoleApp book ivanov@mail.ru 2026-12-26 12:00 "Космический рейс" 3
```

**Закрытие брони и создание сеанса** (транзакция: `UPDATE booking → CLOSED` +
`INSERT session`). Время начала сеанса — `now()`, окончания — `now() + 1 час`:
```powershell
java -cp "out;lib\postgresql-42.7.4.jar" ConsoleApp close
```
```
Сеанс проведён, услуга оказана
 Сеанс 2 (2026-12-11 10:38 - 2026-12-11 11:38)
```
(в выводе будут текущие дата и время.) С явными аргументами:
```powershell
java -cp "out;lib\postgresql-42.7.4.jar" ConsoleApp close ivanov@mail.ru 2026-12-26 12:00 smirnov@arena.ru
```

# Решение частых проблем

| Симптом | Причина / исправление |
|---|---|
| `javac: command not found` | Установлен JRE, а не JDK. Поставьте JDK 21. |
| `psql : Имя "psql" не распознано` | `psql` не в PATH. Запускайте по полному пути `& "C:\Program Files\PostgreSQL\17\bin\psql.exe" ...` или добавьте папку `bin` в PATH (раздел 2). |
| `база данных "vr_arena" не существует` | Сначала `CREATE DATABASE vr_arena` (раздел 3). |
| `для символа ... 0x98 ... WIN1251 ... нет эквивалента в UTF8` | Не задана `$env:PGCLIENTENCODING="UTF8"` перед загрузкой `seed.sql`. Задайте и перезалейте базу с нуля (DROP + CREATE, разделы 3–4). |
| `значение NULL в столбце "client_id" ... NOT NULL` при загрузке `seed.sql` | Следствие ошибки кодировки: таблица `client` не загрузилась, подзапросы в `booking` вернули NULL. Чинится тем же — `PGCLIENTENCODING=UTF8` + перезаливка. |
| `Ошибка базы данных: пароль ... не прошёл проверку` | Не задан `DB_PASSWORD` в текущем окне PowerShell. Задайте (раздел 6) и запускайте `java` в том же окне. |
| `Драйвер PostgreSQL JDBC не найден` | jar не в classpath. Проверьте путь `lib\postgresql-42.7.4.jar` и разделитель (`;` для PowerShell, `:` для bash). |
| `Connection to localhost:5432 refused` | Не запущен PostgreSQL, или не заданы `DB_URL`/`DB_USER`/`DB_PASSWORD`. Проверьте службу и переменные в текущем окне. |
| `relation "..." does not exist` | Не загружены `schema.sql`/`seed.sql` в базу `vr_arena`. |
| `Ошибка базы данных: ... null value in column "client_id" ...` при `book` | Неверный email клиента (или даты/времени слота, или названия сценария): подзапрос вернул NULL, и INSERT нарушает NOT NULL. Проверьте аргументы. |
| `На <дата> свободных слотов нет.` | На эту дату нет будущих свободных слотов — `SlotService` отбрасывает слоты в прошлом относительно текущего времени. Используйте будущую дату (в `seed.sql` есть слоты на 2026-12-26 и 2026-12-27). |
| Вопросики `????` вместо русских букв в выводе `java` | Кодировка консоли. В PowerShell: `chcp 65001`. |
