package com.librarymanagement.models;

public class BookCopy {

    private String bookCopyID;
    private String bookID;
    private String barcode;
    private String availabilityStatus;

    public BookCopy() {
    }

    public BookCopy(String bookCopyID, String bookID, String barcode, String availabilityStatus) {
        this.bookCopyID = bookCopyID;
        this.bookID = bookID;
        this.barcode = barcode;
        this.availabilityStatus = availabilityStatus;
    }

    public String getBookCopyID() {
        return bookCopyID;
    }

    public void setBookCopyID(String bookCopyID) {
        this.bookCopyID = bookCopyID;
    }

    public String getBookID() {
        return bookID;
    }

    public void setBookID(String bookID) {
        this.bookID = bookID;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public String getAvailabilityStatus() {
        return availabilityStatus;
    }

    public void setAvailabilityStatus(String availabilityStatus) {
        this.availabilityStatus = availabilityStatus;
    }
}
