package util;

import model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Хранилище, работающее напрямую с базой данных PostgreSQL.
public class DatabaseStorage {

    private static String clientId(int id) {
        return String.format("C%04d", id);
    }

    private static String employeeId(int id) {
        return String.format("E%04d", id);
    }

    private static String slotId(int id) {
        return String.format("SL%04d", id);
    }

    private static String scenarioId(int id) {
        return String.format("SC%02d", id);
    }

    private static String bookingId(int id) {
        return String.format("B%04d", id);
    }

    private static String sessionId(int id) {
        return String.format("S%04d", id);
    }

    // все сценарии.
    public List<Scenario> loadScenarios() throws SQLException {
        String sql = "SELECT scenario_id, title, duration_min, max_participants FROM scenario ORDER BY scenario_id";
        List<Scenario> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Scenario(
                        scenarioId(rs.getInt("scenario_id")),
                        rs.getString("title"),
                        rs.getInt("duration_min"),
                        rs.getInt("max_participants")));
            }
        }
        return list;
    }

    // все слоты расписания.
    public List<Slot> loadSlots() throws SQLException {
        String sql = "SELECT slot_id, slot_date, to_char(time_start, 'HH24:MI') AS time_start, status "
                + "FROM slot ORDER BY slot_date, time_start";
        List<Slot> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Slot(
                        slotId(rs.getInt("slot_id")),
                        rs.getDate("slot_date").toString(),
                        rs.getString("time_start"),
                        Slot.Status.valueOf(rs.getString("status"))));
            }
        }
        return list;
    }

    // все клиенты
    public List<Client> loadClients() throws SQLException {
        String sql = "SELECT client_id, last_name, first_name, middle_name, phone, email FROM client ORDER BY client_id";
        List<Client> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Client(
                        clientId(rs.getInt("client_id")),
                        rs.getString("last_name"),
                        rs.getString("first_name"),
                        rs.getString("middle_name"),
                        rs.getString("phone"),
                        rs.getString("email")));
            }
        }
        return list;
    }

    // все сотрудники
    public List<Employee> loadEmployees() throws SQLException {
        String sql = "SELECT employee_id, last_name, first_name, middle_name, phone, email, position, salary "
                + "FROM employee ORDER BY employee_id";
        List<Employee> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Employee(
                        employeeId(rs.getInt("employee_id")),
                        rs.getString("last_name"),
                        rs.getString("first_name"),
                        rs.getString("middle_name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        Employee.Role.valueOf(rs.getString("position")),
                        rs.getFloat("salary")));
            }
        }
        return list;
    }

    // Свободные слоты на дату
    public List<Slot> findFreeSlots(String date) throws SQLException {
        String sql = "SELECT slot_id, slot_date, to_char(time_start, 'HH24:MI') AS time_start, status "
                + "FROM slot "
                + "WHERE slot_date = ? AND status = 'FREE' "
                + "  AND (slot_date, time_start) > (current_date, current_time) "
                + "ORDER BY time_start";
        List<Slot> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Slot(
                            slotId(rs.getInt("slot_id")),
                            rs.getDate("slot_date").toString(),
                            rs.getString("time_start"),
                            Slot.Status.valueOf(rs.getString("status"))));
                }
            }
        }
        return list;
    }


    // Проверка вместимости сценария под количество участников
    public String checkScenarioCapacity(String scenarioTitle, int requested) throws SQLException {
        String sql = "SELECT scenario_id, title, max_participants, "
                + "       (? <= max_participants) AS can_host "
                + "FROM scenario WHERE title = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, requested);
            ps.setString(2, scenarioTitle);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return "Сценарий '" + scenarioTitle + "' не найден";
                }
                int max = rs.getInt("max_participants");
                boolean can = rs.getBoolean("can_host");
                return "Сценарий '" + rs.getString("title") + "': максимум " + max
                        + ", запрошено " + requested
                        + " -> " + (can ? "можно провести" : "превышена вместимость");
            }
        }
    }

    // Создание брони
    public Booking createBooking(String clientEmail, String slotDate, String slotTime,
                                 String scenarioTitle, int participants) throws SQLException {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String insert = "INSERT INTO booking (client_id, slot_id, scenario_id, participants_count, status) "
                    + "VALUES ("
                    + "  (SELECT client_id   FROM client   WHERE email = ?), "
                    + "  (SELECT slot_id     FROM slot     WHERE slot_date = ? AND time_start = ?), "
                    + "  (SELECT scenario_id FROM scenario WHERE title = ?), "
                    + "  ?, 'ACTIVE')";
            int inserted;
            try (PreparedStatement ps = conn.prepareStatement(insert)) {
                ps.setString(1, clientEmail);
                ps.setDate(2, java.sql.Date.valueOf(slotDate));
                ps.setTime(3, java.sql.Time.valueOf(slotTime + ":00"));
                ps.setString(4, scenarioTitle);
                ps.setInt(5, participants);
                inserted = ps.executeUpdate();
            }
            if (inserted == 0) {
                conn.rollback();
                throw new SQLException("Бронь не создана: проверьте email клиента, дату/время слота и название сценария");
            }

            String updSlot = "UPDATE slot SET status = 'BOOKED' "
                    + "WHERE slot_date = ? AND time_start = ?";
            try (PreparedStatement ps = conn.prepareStatement(updSlot)) {
                ps.setDate(1, java.sql.Date.valueOf(slotDate));
                ps.setTime(2, java.sql.Time.valueOf(slotTime + ":00"));
                ps.executeUpdate();
            }

            conn.commit();

            // Проверка результата — читаем созданную бронь
            return fetchBookingBySlot(conn, slotDate, slotTime);
        } catch (SQLException e) {
            if (conn != null) try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
            throw e;
        } finally {
            if (conn != null) try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }

    // получить бронь по слоту
    private Booking fetchBookingBySlot(Connection conn, String slotDate, String slotTime) throws SQLException {
        String sql = "SELECT booking_id, slot_id, client_id, scenario_id, participants_count, status "
                + "FROM booking "
                + "WHERE slot_id = (SELECT slot_id FROM slot WHERE slot_date = ? AND time_start = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(slotDate));
            ps.setTime(2, java.sql.Time.valueOf(slotTime + ":00"));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Booking b = new Booking(
                            bookingId(rs.getInt("booking_id")),
                            clientId(rs.getInt("client_id")),
                            slotId(rs.getInt("slot_id")),
                            scenarioId(rs.getInt("scenario_id")),
                            rs.getInt("participants_count"));
                    b.setStatus(Booking.Status.valueOf(rs.getString("status")));
                    return b;
                }
            }
        }
        throw new SQLException("Созданная бронь не найдена");
    }

    // Закрытие брони и создание сеанса
    public Session closeBookingAndCreateSession(String clientEmail, String slotDate,
                                                String slotTime, String instructorEmail) throws SQLException {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            String upd = "UPDATE booking SET status = 'CLOSED' "
                    + "WHERE status = 'ACTIVE' "
                    + "  AND client_id = (SELECT client_id FROM client WHERE email = ?) "
                    + "  AND slot_id   = (SELECT slot_id   FROM slot   WHERE slot_date = ? AND time_start = ?)";
            try (PreparedStatement ps = conn.prepareStatement(upd)) {
                ps.setString(1, clientEmail);
                ps.setDate(2, java.sql.Date.valueOf(slotDate));
                ps.setTime(3, java.sql.Time.valueOf(slotTime + ":00"));
                int n = ps.executeUpdate();
                if (n == 0) {
                    conn.rollback();
                    throw new SQLException("Активная бронь не найдена для указанного клиента и слота");
                }
            }

            String ins = "INSERT INTO session (booking_id, instructor_id, actual_start, actual_end, status) "
                    + "SELECT b.booking_id, "
                    + "       (SELECT employee_id FROM employee WHERE email = ?), "
                    + "       now(), now() + interval '1 hour', 'COMPLETED' "
                    + "FROM booking b "
                    + "WHERE b.slot_id = (SELECT slot_id FROM slot WHERE slot_date = ? AND time_start = ?) "
                    + "  AND b.status = 'CLOSED'";
            try (PreparedStatement ps = conn.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, instructorEmail);
                ps.setDate(2, java.sql.Date.valueOf(slotDate));
                ps.setTime(3, java.sql.Time.valueOf(slotTime + ":00"));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        int sid = keys.getInt(1);
                        conn.commit();
                        return fetchSessionById(conn, sid);
                    }
                }
            }
            conn.rollback();
            throw new SQLException("Сеанс не создан");
        } catch (SQLException e) {
            if (conn != null) try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
            throw e;
        } finally {
            if (conn != null) try {
                conn.setAutoCommit(true);
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }

    private Session fetchSessionById(Connection conn, int sid) throws SQLException {
        String sql = "SELECT session_id, booking_id, instructor_id, "
                + "       to_char(actual_start, 'YYYY-MM-DD HH24:MI') AS actual_start, "
                + "       to_char(actual_end,   'YYYY-MM-DD HH24:MI') AS actual_end, status "
                + "FROM session WHERE session_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Session(
                            sessionId(rs.getInt("session_id")),
                            bookingId(rs.getInt("booking_id")),
                            employeeId(rs.getInt("instructor_id")),
                            rs.getString("actual_start"),
                            rs.getString("actual_end"),
                            rs.getString("status"));
                }
            }
        }
        throw new SQLException("Созданный сеанс не найден");
    }

}
