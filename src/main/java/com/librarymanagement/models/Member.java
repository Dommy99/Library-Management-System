package com.librarymanagement.models;

import java.time.LocalDate;

public class Member {

    private String memberID;
    private String userID;
    private int maxBooksAllowed;
    private LibraryUser libraryUser;
    private LocalDate registrationDate;
    private String membershipStatus;

    public Member() {
    }

    public Member(String memberID, String userID, int maxBooksAllowed,
                  LocalDate registrationDate, String membershipStatus) {
        this.memberID = memberID;
        this.userID = userID;
        this.maxBooksAllowed = maxBooksAllowed;
        this.registrationDate = registrationDate;
        this.membershipStatus = membershipStatus;
    }

    public String getMemberID() {
        return memberID;
    }

    public void setMemberID(String memberID) {
        this.memberID = memberID;
    }

    public String getUserID() {
        return userID;
    }

    public void setUserID(String userID) {
        this.userID = userID;
    }

    public int getMaxBooksAllowed() {
        return maxBooksAllowed;
    }

    public void setMaxBooksAllowed(int maxBooksAllowed) {
        this.maxBooksAllowed = maxBooksAllowed;
    }

    public LocalDate getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDate registrationDate) {
        this.registrationDate = registrationDate;
    }

    public String getMembershipStatus() {
        return membershipStatus;
    }

    public void setMembershipStatus(String membershipStatus) {
        this.membershipStatus = membershipStatus;
    }

    public LibraryUser getLibraryUser() {
        return libraryUser;
    }

    public void setLibraryUser(LibraryUser libraryUser) {
        this.libraryUser = libraryUser;
    }
}
