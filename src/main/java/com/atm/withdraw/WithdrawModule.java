package com.atm.withdraw;

import com.atm.database.DatabaseModule;

public class WithdrawModule {

    private final DatabaseModule databaseModule;

    public WithdrawModule(DatabaseModule databaseModule) {
        this.databaseModule = databaseModule;
    }

    public boolean withdraw(double amount) {

        double currentBalance = databaseModule.getAccount().getBalance();

        if (amount <= currentBalance) {
            databaseModule.updateBalance(currentBalance - amount);
            return true;
        }

        return false;
    }
}
