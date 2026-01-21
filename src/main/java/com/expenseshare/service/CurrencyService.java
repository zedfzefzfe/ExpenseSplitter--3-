package com.expenseshare.service;

import com.expenseshare.util.DBConnection;
import com.expenseshare.util.DatabaseException;
import com.expenseshare.model.Currency;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Service to handle currency operations.
 */
public class CurrencyService {

    /**
     * Converts an amount from one currency to another.
     * 
     * @param toCode   Target currency code
     * @param fromCode Source currency code
     * @param amount   Amount to convert
     * @return Converted amount
     * @throws DatabaseException
     */
    public BigDecimal convert(BigDecimal amount, String fromCode, String toCode) throws DatabaseException {
        if (fromCode.equals(toCode)) {
            return amount;
        }

        // Logic: Convert From -> EUR (Base) -> To
        // Assuming we store rates relative to EUR (or we have direct pairs)
        // Rate table: from_currency, to_currency, rate

        BigDecimal rate = getExchangeRate(fromCode, toCode);
        return amount.multiply(rate);
    }

    /**
     * Get exchange rate from database.
     */
    public BigDecimal getExchangeRate(String fromCode, String toCode) throws DatabaseException {
        if (fromCode.equals(toCode))
            return BigDecimal.ONE;

        String sql = "SELECT rate FROM exchange_rates WHERE from_currency = ? AND to_currency = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, fromCode);
            stmt.setString(2, toCode);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("rate");
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching exchange rate", e);
        }

        // Fallback: Try inverse
        String sqlInverse = "SELECT rate FROM exchange_rates WHERE from_currency = ? AND to_currency = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sqlInverse)) {

            stmt.setString(1, toCode);
            stmt.setString(2, fromCode);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    BigDecimal inverseRate = rs.getBigDecimal("rate");
                    return BigDecimal.ONE.divide(inverseRate, 10, java.math.RoundingMode.HALF_UP);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching inverse exchange rate", e);
        }

        throw new DatabaseException("Exchange rate not found for " + fromCode + " -> " + toCode);
    }

    public List<Currency> getAllCurrencies() throws DatabaseException {
        List<Currency> currencies = new ArrayList<>();
        String sql = "SELECT * FROM currencies";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                currencies.add(new Currency(rs.getString("code"), rs.getString("name"), rs.getString("symbol")));
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error loading currencies", e);
        }
        return currencies;
    }
}
