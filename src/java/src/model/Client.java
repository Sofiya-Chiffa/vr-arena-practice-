package model;

// класс клиента
public class Client extends Person {
    private final int clientId;

    public Client(int clientId, String lastName, String firstName, String middleName, String phone, String email) {
        super(clientId, lastName, firstName, middleName, phone, email);
        this.clientId = clientId;
    }

    public int getClientId() { return clientId; }

    @Override
    public String getDisplayInfo() {
        return "Клиент: " + getLastName() + " " + getFirstName() + " (тел: " + getPhone() + ")";
    }
}