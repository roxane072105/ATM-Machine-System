package com.atm.database;

import com.atm.model.Account;

public class DatabaseModule {

    private Account account;

    public DatabaseModule() {
        account = new Account("1234", 5000.00);
    }

    public Account getAccount() {
        return account;
    }

    public void updateBalance(double newBalance) {
        account.setBalance(newBalance);
    }
}
