package util;

import model.Booking;
import model.Session;

import java.sql.*;
import java.time.LocalDateTime;

// операция закрытия брони
public class SessionService {

    public SessionService() {
    }

//    public Session closeBooking(String bookingId, String instructorId, LocalDateTime now, String status) {
//        Booking booking = storage.getBookings().stream()
//                .filter(b -> b.getBookingId().equals(bookingId))
//                .findFirst().orElse(null);
//        if (booking == null) throw new IllegalArgumentException("Бронь не найдена");
//
//        booking.close();
//
//        String sessionId = String.format("S%04d", storage.getSessions().size() + 1);
//        Session session = new Session(
//                sessionId, bookingId, instructorId,
//                DateTimeUtil.format(now),
//                DateTimeUtil.format(now.plusMinutes(60)),
//                status
//        );
//        storage.getSessions().add(session);
//        return session;
//    }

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
                            rs.getInt("session_id"),
                            rs.getInt("booking_id"),
                            rs.getInt("instructor_id"),
                            rs.getString("actual_start"),
                            rs.getString("actual_end"),
                            rs.getString("status"));
                }
            }
        }
        throw new SQLException("Созданный сеанс не найден");
    }
}