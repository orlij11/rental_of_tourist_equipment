package ru.vsu.cs.domain;

import java.time.LocalDate;

public class Rental {
    private final long id;
    private final Client client;
    private final Equipment equipment;
    private final LocalDate issueDate;
    private final LocalDate plannedReturnDate;

    private LocalDate actualReturnDate;
    private RentalStatus status;

    public Rental(long id, Client client, Equipment equipment,
                  LocalDate issueDate, LocalDate plannedReturnDate) {
        this(id, client, equipment, issueDate, plannedReturnDate, null, RentalStatus.ACTIVE);
    }

    private Rental(long id, Client client, Equipment equipment, LocalDate issueDate,
                   LocalDate plannedReturnDate, LocalDate actualReturnDate, RentalStatus status) {
        this.id = id;
        this.client = client;
        this.equipment = equipment;
        this.issueDate = issueDate;
        this.plannedReturnDate = plannedReturnDate;
        this.actualReturnDate = actualReturnDate;
        this.status = status;
    }

    public static Rental restore(long id, Client client, Equipment equipment, LocalDate issueDate,
                                 LocalDate plannedReturnDate, LocalDate actualReturnDate, RentalStatus status) {
        return new Rental(id, client, equipment, issueDate, plannedReturnDate, actualReturnDate, status);
    }

    public long getId() {
        return id;
    }

    public Client getClient() {
        return client;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public LocalDate getPlannedReturnDate() {
        return plannedReturnDate;
    }

    public LocalDate getActualReturnDate() {
        return actualReturnDate;
    }

    public RentalStatus getStatus() {
        return status;
    }

    public void markAsReturned(LocalDate returnDate) {
        this.actualReturnDate = returnDate;
        this.status = RentalStatus.RETURNED;
    }
}
