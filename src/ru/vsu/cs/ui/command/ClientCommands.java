package ru.vsu.cs.ui.command;

import ru.vsu.cs.domain.Client;
import ru.vsu.cs.service.ClientService;
import ru.vsu.cs.ui.ConsoleHelper;

import java.util.List;

public final class ClientCommands {
    private final ConsoleHelper console;
    private final ClientService clientService;

    public ClientCommands(ConsoleHelper console, ClientService clientService) {
        this.console = console;
        this.clientService = clientService;
    }

    public List<Command> commands() {
        return List.of(
                new Command("client-add", "Добавить клиента", this::addClient),
                new Command("client-list", "Показать клиентов", this::showClients)
        );
    }

    private void addClient() {
        String fullName = console.readString("ФИО клиента: ");
        String phone = console.readString("Телефон: ");

        Client client = clientService.addClient(fullName, phone);
        console.printLine("Клиент добавлен. ID: " + client.getId());
    }

    private void showClients() {
        List<Client> clients = clientService.getAllClients();

        if (clients.isEmpty()) {
            console.printLine("Клиентов пока нет.");
            return;
        }

        console.printLine("ID | ФИО | Телефон");
        for (Client client : clients) {
            console.printLine(client.getId() + " | " + client.getFullName()
                    + " | " + client.getPhone());
        }
    }
}
