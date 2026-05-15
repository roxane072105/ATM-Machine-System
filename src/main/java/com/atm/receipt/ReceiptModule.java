package com.atm.receipt;

public class ReceiptModule {

    public String printReceipt(String transactionType, double amount, double balance) {

        return "Transaction: " + transactionType +
                "\nAmount: " + amount +
                "\nRemaining Balance: " + balance;
    }
}
