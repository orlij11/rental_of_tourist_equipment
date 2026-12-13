package ru.vsu.cs.repository.memory;

import ru.vsu.cs.domain.Client;
import ru.vsu.cs.id.IdProvider;
import ru.vsu.cs.repository.ClientRepository;
import ru.vsu.cs.validation.RecordVersion;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryClientRepository implements ClientRepository {
    private final Map<Long, Client> clients = new LinkedHashMap<>();
    private final IdProvider idProvider = new IdProvider();

    @Override
    public synchronized Client create(String fullName, String phone, String actor) {
        Client client = new Client(idProvider.nextId(), fullName, phone);
        clients.put(client.getId(), client);
        return client;
    }

    @Override
    public synchronized Optional<Client> update(long id, String fullName, String phone, String version, String actor) {
        Client current = clients.get(id);
        if (current == null) {
            return Optional.empty();
        }
        RecordVersion.requireCurrent(version, RecordVersion.of(current));
        Client replacement = new Client(id, fullName, phone);
        clients.put(id, replacement);
        return Optional.of(replacement);
    }

    @Override
    public synchronized Optional<Client> findById(long id) {
        return Optional.ofNullable(clients.get(id));
    }

    @Override
    public synchronized List<Client> findAll() {
        return new ArrayList<>(clients.values());
    }
}
