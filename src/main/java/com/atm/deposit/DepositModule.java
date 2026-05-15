package com.atm.deposit;

import com.atm.database.DatabaseModule;

public class DepositModule {

    private final DatabaseModule databaseModule;

    public DepositModule(DatabaseModule databaseModule) {
        this.databaseModule = databaseModule;
    }

    public void deposit(double amount) {

        double currentBalance = databaseModule.getAccount().getBalance();
        databaseModule.updateBalance(currentBalance + amount);
    }
}
