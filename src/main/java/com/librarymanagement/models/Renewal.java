package com.librarymanagement.models;

import java.time.LocalDate;

public class Renewal {

    private String renewalID;
    private String transactionID;
    private LocalDate renewalDate;
    private LocalDate newDueDate;

    public Renewal() {
    }

    public Renewal(String renewalID, String transactionID, LocalDate renewalDate, LocalDate newDueDate) {
        this.renewalID = renewalID;
        this.transactionID = transactionID;
        this.renewalDate = renewalDate;
        this.newDueDate = newDueDate;
    }

    public String getRenewalID() {
        return renewalID;
    }

    public void setRenewalID(String renewalID) {
        this.renewalID = renewalID;
    }

    public String getTransactionID() {
        return transactionID;
    }

    public void setTransactionID(String transactionID) {
        this.transactionID = transactionID;
    }

    public LocalDate getRenewalDate() {
        return renewalDate;
    }

    public void setRenewalDate(LocalDate renewalDate) {
        this.renewalDate = renewalDate;
    }

    public LocalDate getNewDueDate() {
        return newDueDate;
    }

    public void setNewDueDate(LocalDate newDueDate) {
        this.newDueDate = newDueDate;
    }
}
