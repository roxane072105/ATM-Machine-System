package com.atm.integration;

import com.atm.auth.LoginAuthModule;
import com.atm.database.DatabaseModule;
import com.atm.deposit.DepositModule;
import com.atm.receipt.ReceiptModule;
import com.atm.withdraw.WithdrawModule;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ATMIntegrationTest {

    private DatabaseModule databaseModule;
    private LoginAuthModule authModule;
    private WithdrawModule withdrawModule;
    private DepositModule depositModule;
    private ReceiptModule receiptModule;

    @BeforeEach
    void setUp() {
        databaseModule = new DatabaseModule();
        authModule = new LoginAuthModule(databaseModule);
        withdrawModule = new WithdrawModule(databaseModule);
        depositModule = new DepositModule(databaseModule);
        receiptModule = new ReceiptModule();
    }

    @Test
    void testCompleteATMTransaction() {

        boolean loginResult = authModule.verifyPin("1234");
        Assertions.assertTrue(loginResult);

        depositModule.deposit(1000);
        Assertions.assertEquals(6000, databaseModule.getAccount().getBalance());

        boolean withdrawResult = withdrawModule.withdraw(500);
        Assertions.assertTrue(withdrawResult);

        Assertions.assertEquals(5500, databaseModule.getAccount().getBalance());

        String receipt = receiptModule.printReceipt(
                "Withdraw",
                500,
                databaseModule.getAccount().getBalance()
        );

        Assertions.assertTrue(receipt.contains("Withdraw"));
    }
}
