package com.expenseshare.util;

import com.expenseshare.service.AuthService;
import com.expenseshare.service.BalanceService;
import com.expenseshare.service.CurrencyService;

/**
 * Singleton registry for services.
 */
public class ServiceLocator {
    private static ServiceLocator instance;

    private final AuthService authService;
    private final BalanceService balanceService;
    private final CurrencyService currencyService;

    private ServiceLocator() {
        this.authService = new AuthService();
        this.balanceService = new BalanceService();
        this.currencyService = new CurrencyService();
    }

    public static synchronized ServiceLocator getInstance() {
        if (instance == null) {
            instance = new ServiceLocator();
        }
        return instance;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public BalanceService getBalanceService() {
        return balanceService;
    }

    public CurrencyService getCurrencyService() {
        return currencyService;
    }
}
