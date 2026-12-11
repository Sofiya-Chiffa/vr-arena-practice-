package util;

import model.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Хранилище, работающее напрямую с базой данных PostgreSQL.
public class DatabaseStorage {

    // все сценарии.
    public List<Scenario> loadScenarios() throws SQLException {
        String sql = "SELECT scenario_id, title, duration_min, max_participants FROM scenario ORDER BY scenario_id";
        List<Scenario> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Scenario(
                        rs.getInt("scenario_id"),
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
                        rs.getInt("slot_id"),
                        rs.getDate("slot_date").toString(),
                        rs.getString("time_start"),
                        Slot.Status.valueOf(rs.getString("status"))));
            }
        }
        return list;
    }

    // все брони
    public List<Booking> loadBookings() throws SQLException {
        String sql = "SELECT booking_id, client_id, slot_id, scenario_id, participants_count "
                + "FROM booking WHERE status = 'ACTIVE'";
        List<Booking> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Booking(
                        rs.getInt("booking_id"),
                        rs.getInt("client_id"),
                        rs.getInt("slot_id"),
                        rs.getInt("scenario_id"),
                        rs.getInt("participants_count")));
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
                        rs.getInt("client_id"),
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
                        rs.getInt("employee_id"),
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
}
