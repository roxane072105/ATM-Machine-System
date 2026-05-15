package com.atm.auth;

import com.atm.database.DatabaseModule;

public class LoginAuthModule {

    private final DatabaseModule databaseModule;

    public LoginAuthModule(DatabaseModule databaseModule) {
        this.databaseModule = databaseModule;
    }

    public boolean verifyPin(String pin) {
        return databaseModule.getAccount().getPin().equals(pin);
    }
}
