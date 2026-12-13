package ru.vsu.cs.repository;

import ru.vsu.cs.domain.Client;

import java.util.List;
import java.util.Optional;

public interface ClientRepository {
    default Client create(String fullName, String phone) {
        return create(fullName, phone, "console");
    }

    Client create(String fullName, String phone, String actor);

    Optional<Client> update(long id, String fullName, String phone, String version, String actor);

    Optional<Client> findById(long id);

    List<Client> findAll();
}
