package com.librarymanagement.models;

import java.time.LocalDate;

public class Employee {

    private String employeeID;
    private String userID;
    private String position;
    private LocalDate hireDate;
    private String employeeStatus;
    private LibraryUser libraryUser;

    public Employee() {
    }

    public Employee(String employeeID, String userID, String position, LocalDate hireDate) {
        this.employeeID = employeeID;
        this.userID = userID;
        this.position = position;
        this.hireDate = hireDate;
        this.employeeStatus = "Active";
    }

    public String getEmployeeID() {
        return employeeID;
    }

    public void setEmployeeID(String employeeID) {
        this.employeeID = employeeID;
    }

    public String getUserID() {
        return userID;
    }

    public void setUserID(String userID) {
        this.userID = userID;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public LocalDate getHireDate() {
        return hireDate;
    }

    public void setHireDate(LocalDate hireDate) {
        this.hireDate = hireDate;
    }

    public String getEmployeeStatus() {
        return employeeStatus;
    }

    public void setEmployeeStatus(String employeeStatus) {
        this.employeeStatus = employeeStatus;
    }

    public LibraryUser getLibraryUser() {
        return libraryUser;
    }

    public void setLibraryUser(LibraryUser libraryUser) {
        this.libraryUser = libraryUser;
    }
}
