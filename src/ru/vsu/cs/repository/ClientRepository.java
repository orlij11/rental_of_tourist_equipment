package ru.vsu.cs.repository;

import ru.vsu.cs.domain.Client;

import java.util.List;
import java.util.Optional;

public interface ClientRepository {
    Client create(String fullName, String phone);

    Optional<Client> findById(long id);

    List<Client> findAll();
}
