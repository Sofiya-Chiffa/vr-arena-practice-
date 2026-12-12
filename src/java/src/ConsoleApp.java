import model.*;
import util.*;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

// Консольный интерфейс
public class ConsoleApp {

    private final DatabaseStorage db;
    private final SlotService slotService;
    private final BookingService bookingService;
    private final SessionService sessionService;

    public ConsoleApp() {
        this.db = new DatabaseStorage();
        this.slotService = new SlotService();
        this.bookingService = new BookingService();
        this.sessionService = new SessionService();
    }

    public static void main(String[] args) {
        java.util.List<String> rest = new java.util.ArrayList<>();
        for (String a : args) {
            rest.add(a);
        }
        String[] cmdArgs = rest.toArray(new String[0]);
        if (cmdArgs.length < 1) {
            System.out.println("Использование: java ConsoleApp {slots|check|book|close} ...");
            return;
        }
        new ConsoleApp().run(cmdArgs);
    }

    private void run(String[] args) {
        String cmd = args[0];
        try {
            switch (cmd) {
                case "slots" -> cmdSlots(args.length > 1 ? args[1] : LocalDateTime.now().toLocalDate().toString());
                case "check" -> cmdCheck(args);
                case "book" -> cmdBook(args);
                case "close" -> cmdClose(args);
                default -> System.out.println("Неизвестная команда: " + cmd);
            }
        } catch (SQLException e) {
            System.out.println("Ошибка базы данных: " + e.getMessage());
        }
    }

    // свободные слоты
    private void cmdSlots(String targetDate) throws SQLException {
        List<Slot> free;
        free = slotService.findFreeSlots(targetDate);
        if (free.isEmpty()) {
            System.out.println("На " + targetDate + " свободных слотов нет.");
            return;
        }
        System.out.println("Свободные слоты на " + targetDate + ":");
        for (Slot s : free) {
            System.out.println("  " + s.getSlotId() + "  " + s.getTimeStart());
        }
    }

    // валидация заявки
    private void cmdCheck(String[] args) throws SQLException {
        int scenarioId   = args.length > 1 ? Integer.parseInt(args[1]) : 1;
        int slotId       = args.length > 2 ? Integer.parseInt(args[2]) : 3;
        int participants = args.length > 3 ? Integer.parseInt(args[3]) : 4;
        String phone     = args.length > 4 ? args[4] : "+7 999 123-45-67";
        List<Scenario> scenarios = db.loadScenarios();
        List<Slot> slots = db.loadSlots();
        List<Booking> bookings = db.loadBookings();
        String msg = Validator.validateRequest(
                scenarioId, slotId, participants, phone,
                scenarios, slots, bookings);
        System.out.println(msg);
    }


    // бронирование
    private void cmdBook(String[] args) throws SQLException {
        String clientEmail  = args.length > 1 ? args[1] : "ivanov@mail.ru";
        String slotDate     = args.length > 2 ? args[2] : "2026-12-26";
        String slotTime     = args.length > 3 ? args[3] : "12:00";
        String scenario     = args.length > 4 ? args[4] : "Космический рейс";
        int participants    = args.length > 5 ? Integer.parseInt(args[5]) : 3;
        Booking booking = bookingService.createBooking(clientEmail, slotDate, slotTime, scenario, participants);
        System.out.println("Бронь создана в базе");
        System.out.println(" " + booking.describe());
        return;
    }

    // закрытие брони
    private void cmdClose(String[] args) throws SQLException {
        String clientEmail    = args.length > 1 ? args[1] : "ivanov@mail.ru";
        String slotDate       = args.length > 2 ? args[2] : "2026-12-26";
        String slotTime       = args.length > 3 ? args[3] : "12:00";
        String instructorEmail= args.length > 4 ? args[4] : "smirnov@arena.ru";
        Session session = sessionService.closeBookingAndCreateSession(clientEmail, slotDate, slotTime, instructorEmail);
        System.out.println("Сеанс проведён, услуга оказана");
        System.out.println(" Сеанс " + session.getSessionId()
                + " (" + session.getActualStart() + " - " + session.getActualEnd() + ")");
        return;
    }

}
