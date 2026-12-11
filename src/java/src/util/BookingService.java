package util;

import model.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// операция бронирования:
public class BookingService {

    public BookingService() {
    }

//   public Booking bookSlot(String clientId, String slotId, String scenarioId, int participants) {
//       Client client = storage.getClient(clientId);
//       if (client == null) throw new IllegalArgumentException("Клиент не найден");
//       Slot slot = storage.getSlots().stream()
//               .filter(s -> s.getSlotId().equals(slotId))
//               .findFirst().orElse(null);
//       if (slot == null) throw new IllegalArgumentException("Слот не найден");
//       slot.book();
//       String bookingId = String.format("B%04d", storage.getBookings().size() + 1);
//       Booking booking = new Booking(bookingId, clientId, slotId, scenarioId, participants);
//       storage.getBookings().add(booking);
//       return booking;
//   }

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
                            rs.getInt("booking_id"),
                            rs.getInt("client_id"),
                            rs.getInt("slot_id"),
                            rs.getInt("scenario_id"),
                            rs.getInt("participants_count"));
                    b.setStatus(Booking.Status.valueOf(rs.getString("status")));
                    return b;
                }
            }
        }
        throw new SQLException("Созданная бронь не найдена");
    }
}