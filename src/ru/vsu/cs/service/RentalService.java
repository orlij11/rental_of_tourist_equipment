package ru.vsu.cs.service;

import ru.vsu.cs.domain.Client;
import ru.vsu.cs.domain.Equipment;
import ru.vsu.cs.domain.Rental;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;
import ru.vsu.cs.repository.RentalRepository;
import ru.vsu.cs.validation.RentalValidator;

import java.time.LocalDate;
import java.util.List;

public class RentalService {
    private final RentalRepository rentalRepository;
    private final ClientService clientService;
    private final EquipmentService equipmentService;

    public RentalService(RentalRepository rentalRepository,
                         ClientService clientService,
                         EquipmentService equipmentService) {
        this.rentalRepository = rentalRepository;
        this.clientService = clientService;
        this.equipmentService = equipmentService;
    }

    public Rental createRental(long clientId, long equipmentId,
                               LocalDate issueDate, LocalDate plannedReturnDate) {
        RentalValidator.validateIssueDates(issueDate, plannedReturnDate);

        Client client = clientService.getClientById(clientId);
        Equipment equipment = equipmentService.getEquipmentById(equipmentId);
        return rentalRepository.create(client, equipment, issueDate, plannedReturnDate);
    }

    public Rental returnEquipment(long rentalId, LocalDate actualReturnDate) {
        return rentalRepository.markAsReturned(rentalId, actualReturnDate)
                .orElseThrow(() -> rentalNotFound(rentalId));
    }

    public List<Rental> getAllRentals() {
        return rentalRepository.findAll();
    }

    public Rental getRentalById(long id) {
        return rentalRepository.findById(id).orElseThrow(() -> rentalNotFound(id));
    }

    private AppException rentalNotFound(long id) {
        return new AppException(ErrorCode.NOT_FOUND, "Выдача с ID " + id + " не найдена");
    }
}
