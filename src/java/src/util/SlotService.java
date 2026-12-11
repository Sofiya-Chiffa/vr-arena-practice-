package util;

import model.Slot;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// поиск свободных слотов на дату
public class SlotService {

//    public List<Slot> findFreeSlots(List<Slot> slots, String targetDate, LocalDateTime now) {
//        List<Slot> result = new ArrayList<>();
//        for (Slot slot : slots) {
//            if (!slot.getDate().equals(targetDate)) continue;
//            if (!slot.isAvailable()) continue;
//            if (!slot.startDateTime().isAfter(now)) continue;
//            result.add(slot);
//        }
//        result.sort(Comparator.comparing(Slot::getTimeStart));
//        return result;
//    }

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
                            rs.getInt("slot_id"),
                            rs.getDate("slot_date").toString(),
                            rs.getString("time_start"),
                            Slot.Status.valueOf(rs.getString("status"))));
                }
            }
        }
        return list;
    }
}