package com.librarymanagement.models;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Fine {

    private String fineID;
    private String transactionID;
    private BigDecimal fineAmount;
    private int daysOverdue;
    private LocalDate dateCalculated;
    private LocalDate datePaid;
    private String fineStatus;

    public Fine() {
    }

    public Fine(String fineID, String transactionID, BigDecimal fineAmount,
                int daysOverdue, LocalDate dateCalculated,
                LocalDate datePaid, String fineStatus) {
        this.fineID = fineID;
        this.transactionID = transactionID;
        this.fineAmount = fineAmount;
        this.daysOverdue = daysOverdue;
        this.dateCalculated = dateCalculated;
        this.datePaid = datePaid;
        this.fineStatus = fineStatus;
    }

    public String getFineID() {
        return fineID;
    }

    public void setFineID(String fineID) {
        this.fineID = fineID;
    }

    public String getTransactionID() {
        return transactionID;
    }

    public void setTransactionID(String transactionID) {
        this.transactionID = transactionID;
    }

    public BigDecimal getFineAmount() {
        return fineAmount;
    }

    public void setFineAmount(BigDecimal fineAmount) {
        this.fineAmount = fineAmount;
    }

    public int getDaysOverdue() {
        return daysOverdue;
    }

    public void setDaysOverdue(int daysOverdue) {
        this.daysOverdue = daysOverdue;
    }

    public LocalDate getDateCalculated() {
        return dateCalculated;
    }

    public void setDateCalculated(LocalDate dateCalculated) {
        this.dateCalculated = dateCalculated;
    }

    public LocalDate getDatePaid() {
        return datePaid;
    }

    public void setDatePaid(LocalDate datePaid) {
        this.datePaid = datePaid;
    }

    public String getFineStatus() {
        return fineStatus;
    }

    public void setFineStatus(String fineStatus) {
        this.fineStatus = fineStatus;
    }
}
