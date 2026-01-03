package com.scholiq.dto;

public class FeeStatus {
    private String month;
    private boolean isPaid;
    private String paymentDetails; // Can include payment date, amount, etc.

    public FeeStatus(String month, boolean isPaid, String paymentDetails) {
        this.month = month;
        this.isPaid = isPaid;
        this.paymentDetails = paymentDetails;
    }

    public String getMonth() {
        return month;
    }

    public boolean isPaid() {
        return isPaid;
    }

    public String getPaymentDetails() {
        return paymentDetails;
    }
}
