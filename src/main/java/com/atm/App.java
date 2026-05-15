package com.atm;

import com.atm.auth.LoginAuthModule;
import com.atm.database.DatabaseModule;
import com.atm.deposit.DepositModule;
import com.atm.receipt.ReceiptModule;
import com.atm.withdraw.WithdrawModule;

import java.util.Scanner;

public class App {

    public static void main(String[] args) {
        DatabaseModule database = new DatabaseModule();
        LoginAuthModule auth = new LoginAuthModule(database);
        WithdrawModule withdraw = new WithdrawModule(database);
        DepositModule deposit = new DepositModule(database);
        ReceiptModule receipt = new ReceiptModule();
        Scanner scanner = new Scanner(System.in);

        System.out.println("Welcome to ATM Machine System");
        System.out.print("Enter PIN: ");
        String pin = scanner.nextLine();

        if (!auth.verifyPin(pin)) {
            System.out.println("Invalid PIN. Exiting.");
            scanner.close();
            return;
        }

        System.out.println("Login successful!\n");

        while (true) {
            System.out.println("--- ATM Menu ---");
            System.out.println("1. Check Balance");
            System.out.println("2. Deposit");
            System.out.println("3. Withdraw");
            System.out.println("4. Exit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    System.out.println(receipt.printReceipt("Balance Inquiry", 0, database.getAccount().getBalance()));
                    break;

                case "2":
                    System.out.print("Enter deposit amount: ");
                    try {
                        double depAmount = Double.parseDouble(scanner.nextLine());
                        if (depAmount <= 0) {
                            System.out.println("Amount must be positive.");
                        } else {
                            deposit.deposit(depAmount);
                            System.out.println(receipt.printReceipt("Deposit", depAmount, database.getAccount().getBalance()));
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid amount.");
                    }
                    break;

                case "3":
                    System.out.print("Enter withdrawal amount: ");
                    try {
                        double wdAmount = Double.parseDouble(scanner.nextLine());
                        if (wdAmount <= 0) {
                            System.out.println("Amount must be positive.");
                        } else if (withdraw.withdraw(wdAmount)) {
                            System.out.println(receipt.printReceipt("Withdraw", wdAmount, database.getAccount().getBalance()));
                        } else {
                            System.out.println("Insufficient balance. Current balance: " + database.getAccount().getBalance());
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid amount.");
                    }
                    break;

                case "4":
                    System.out.println("Thank you for using ATM Machine System. Goodbye!");
                    scanner.close();
                    return;

                default:
                    System.out.println("Invalid option. Please choose 1-4.");
            }

            System.out.println();
        }
    }
}
