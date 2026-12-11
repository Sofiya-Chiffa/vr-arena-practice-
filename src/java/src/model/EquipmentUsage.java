package model;

// класс использования оборудования в сеансах
public class EquipmentUsage {
    private final int equipmentId;
    private final int sessionId;

    public EquipmentUsage(int equipmentId, int sessionId) {
        this.equipmentId = equipmentId;
        this.sessionId = sessionId;
    }

    public int getEquipmentId() {
        return equipmentId;
    }

    public int getSessionId() {
        return sessionId;
    }
}