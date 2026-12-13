package ru.vsu.cs.repository.memory;

import ru.vsu.cs.domain.Client;
import ru.vsu.cs.domain.Equipment;
import ru.vsu.cs.domain.Rental;
import ru.vsu.cs.domain.RentalStatus;
import ru.vsu.cs.id.IdProvider;
import ru.vsu.cs.repository.RentalRepository;
import ru.vsu.cs.validation.RentalValidator;
import ru.vsu.cs.validation.RecordVersion;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class InMemoryRentalRepository implements RentalRepository {
    private final Map<Long, Rental> rentalsById = new LinkedHashMap<>();
    private final IdProvider idProvider = new IdProvider();

    @Override
    public synchronized Rental create(Client client, Equipment equipment, LocalDate issueDate,
                                      LocalDate plannedReturnDate, String actor) {
        List<Rental> history = findByEquipmentId(equipment.getId());
        boolean hasActiveRental = history.stream().anyMatch(rental -> rental.getStatus() == RentalStatus.ACTIVE);
        LocalDate lastReturnDate = history.stream()
                .map(Rental::getActualReturnDate)
                .filter(Objects::nonNull)
                .max(LocalDate::compareTo)
                .orElse(null);
        RentalValidator.validateAvailability(hasActiveRental, lastReturnDate, issueDate);

        Rental rental = new Rental(idProvider.nextId(), client, equipment, issueDate, plannedReturnDate);
        rentalsById.put(rental.getId(), rental);
        return rental;
    }

    @Override
    public synchronized Optional<Rental> markAsReturned(long id, LocalDate actualReturnDate, String actor) {
        Optional<Rental> rental = findById(id);
        rental.ifPresent(value -> {
            RentalValidator.validateReturn(value, actualReturnDate);
            value.markAsReturned(actualReturnDate);
        });
        return rental;
    }

    @Override
    public synchronized boolean updatePlannedReturn(long id, LocalDate plannedReturnDate, String version, String actor) {
        Rental current = rentalsById.get(id);
        if (current == null) {
            return false;
        }
        RecordVersion.requireCurrent(version, RecordVersion.of(current));
        RentalValidator.validateIssueDates(current.getIssueDate(), plannedReturnDate);
        rentalsById.put(id, Rental.restore(id, current.getClient(), current.getEquipment(), current.getIssueDate(),
                plannedReturnDate, current.getActualReturnDate(), current.getStatus()));
        return true;
    }

    @Override
    public synchronized Optional<Rental> findById(long id) {
        return Optional.ofNullable(rentalsById.get(id));
    }

    @Override
    public synchronized List<Rental> findAll() {
        return new ArrayList<>(rentalsById.values());
    }

    @Override
    public synchronized List<Rental> findByEquipmentId(long equipmentId) {
        List<Rental> result = new ArrayList<>();

        for (Rental rental : rentalsById.values()) {
            if (rental.getEquipment().getId() == equipmentId) {
                result.add(rental);
            }
        }

        return result;
    }
}
