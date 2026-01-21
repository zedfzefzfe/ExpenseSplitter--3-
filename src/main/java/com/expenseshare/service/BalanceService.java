package com.expenseshare.service;

import com.expenseshare.dao.ExpenseDAO;
import com.expenseshare.dao.GroupDAO;
import com.expenseshare.model.Expense;
import com.expenseshare.model.ExpenseSplit;
import com.expenseshare.model.SettlementTransaction;
import com.expenseshare.model.User;
import com.expenseshare.util.DatabaseException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Service to calculate balances and simplify debts within a group.
 */
public class BalanceService {

    private final ExpenseDAO expenseDAO;
    private final GroupDAO groupDAO;

    public BalanceService() {
        this.expenseDAO = new ExpenseDAO();
        this.groupDAO = new GroupDAO();
    }

    /**
     * Calculates the net balance for each user in the group.
     * Positive balance = user is owed money.
     * Negative balance = user owes money.
     * This method assumes all amounts are already converted to the group's base
     * currency
     * (which is true for 'convertedAmount' in Expense).
     *
     * @param groupId The group ID
     * @return Map of UserId -> Net Balance
     * @throws DatabaseException if data fetching fails
     */
    public Map<Integer, BigDecimal> calculateNetBalances(int groupId) throws DatabaseException {
        Map<Integer, BigDecimal> balances = new HashMap<>();

        // Initialize members with 0 balance
        List<User> members = groupDAO.getGroupMembers(groupId);
        for (User member : members) {
            balances.put(member.getId(), BigDecimal.ZERO);
        }

        List<Expense> expenses = expenseDAO.getExpensesByGroup(groupId);

        for (Expense expense : expenses) {
            // Payer gets +Amount
            int payerId = expense.getPaidBy();
            BigDecimal totalAmount = expense.getConvertedAmount();

            // Assuming convertedAmount is what matters for group balance (base currency)
            balances.put(payerId, balances.getOrDefault(payerId, BigDecimal.ZERO).add(totalAmount));

            List<ExpenseSplit> splits = expenseDAO.getSplitsByExpenseId(expense.getId());
            for (ExpenseSplit split : splits) {
                // Splitter gets -Share
                int userId = split.getUserId();
                // We need to verify if the split amount is in base currency or original
                // currency.
                // The schema stores share_amount. Usually splits should sum up to the total
                // amount.
                // If the expense was in USD and group in EUR, expense.amount is USD,
                // expense.convertedAmount is EUR.
                // The splits should probably be proportional.
                // For simplicity, let's assume the splits in DB are stored in ORIGINAL currency
                // for record keeping,
                // but we need to convert them to Base Currency for balance calculation.
                // OR, we simply calculate the percentage of the split vs total, and apply that
                // to convertedAmount.

                BigDecimal splitAmountOriginal = split.getShareAmount();
                BigDecimal totalAmountOriginal = expense.getAmount();

                if (totalAmountOriginal.compareTo(BigDecimal.ZERO) != 0) {
                    // Calculation: (Split / Total) * ConvertedTotal
                    BigDecimal shareInBaseCurrency = splitAmountOriginal
                            .divide(totalAmountOriginal, 10, RoundingMode.HALF_UP)
                            .multiply(totalAmount);

                    balances.put(userId, balances.getOrDefault(userId, BigDecimal.ZERO).subtract(shareInBaseCurrency));
                }
            }
        }

        // Subtract Settlements (Payer is the one paying BACK, so they get +Balance
        // towards 0, Payee gets -Balance towards 0)
        // Wait, if Payer pays back, their balance was negative (owing).
        // Adding 'amount' to their balance makes it closer to 0 (or positive if they
        // overpaid).
        // Payee's balance was positive (owed). Subtracting 'amount' makes it closer to
        // 0.
        List<SettlementTransaction> settlements = expenseDAO.getSettlementsByGroup(groupId);
        for (SettlementTransaction st : settlements) {
            int payerId = st.getFromUserId();
            int payeeId = st.getToUserId();
            BigDecimal amount = st.getAmount();

            // Payer gets +Amount (less debt)
            balances.put(payerId, balances.getOrDefault(payerId, BigDecimal.ZERO).add(amount));
            // Payee gets -Amount (less credit)
            balances.put(payeeId, balances.getOrDefault(payeeId, BigDecimal.ZERO).subtract(amount));
        }

        return balances;
    }

    /**
     * Generates a list of simplified transactions to settle debts.
     * Implementation of debt simplification (Greedy Algorithm).
     * 
     * @param groupId      The group ID
     * @param currencyCode The currency code for the results (Group Base Currency)
     * @return List of transactions (Who pays Whom)
     * @throws DatabaseException
     */
    public List<SettlementTransaction> calculateSettlements(int groupId, String currencyCode) throws DatabaseException {
        Map<Integer, BigDecimal> netBalances = calculateNetBalances(groupId);
        List<SettlementTransaction> transactions = new ArrayList<>();

        // Separate into Debtors (-) and Creditors (+)
        // We use PriorityQueues to greedy match max debtor with max creditor
        // But for small groups, simple sorting is fine.

        // Lists of Map.Entry for sorting
        List<Map.Entry<Integer, BigDecimal>> debtors = new ArrayList<>();
        List<Map.Entry<Integer, BigDecimal>> creditors = new ArrayList<>();

        for (Map.Entry<Integer, BigDecimal> entry : netBalances.entrySet()) {
            BigDecimal amount = entry.getValue();
            // Using a threshold for zero comparison to avoid floating point issues (though
            // using BigDecimal handles it better)
            if (amount.compareTo(new BigDecimal("-0.01")) < 0) {
                debtors.add(entry);
            } else if (amount.compareTo(new BigDecimal("0.01")) > 0) {
                creditors.add(entry);
            }
        }

        // Sort by magnitude (descending) to match biggest debts first (heuristic)
        debtors.sort((a, b) -> a.getValue().compareTo(b.getValue())); // Ascending (since negative), so most negative
                                                                      // first
        creditors.sort((a, b) -> b.getValue().compareTo(a.getValue())); // Descending, so most positive first

        int i = 0; // debtor index
        int j = 0; // creditor index

        while (i < debtors.size() && j < creditors.size()) {
            Map.Entry<Integer, BigDecimal> debtor = debtors.get(i);
            Map.Entry<Integer, BigDecimal> creditor = creditors.get(j);

            BigDecimal debtorAmount = debtor.getValue().abs(); // Convert to positive for calculation
            BigDecimal creditorAmount = creditor.getValue();

            BigDecimal amountToSettle = debtorAmount.min(creditorAmount);

            // Create Transaction
            transactions.add(new SettlementTransaction(debtor.getKey(), creditor.getKey(),
                    amountToSettle.setScale(2, RoundingMode.HALF_UP), currencyCode));

            // Adjust remaining balances
            BigDecimal remainingDebtor = debtorAmount.subtract(amountToSettle);
            BigDecimal remainingCreditor = creditorAmount.subtract(amountToSettle);

            if (remainingDebtor.compareTo(new BigDecimal("0.01")) < 0) {
                i++; // Debtor cleared
            } else {
                // Determine the new value (still negative)
                debtors.set(i, new AbstractMap.SimpleEntry<>(debtor.getKey(), remainingDebtor.negate()));
            }

            if (remainingCreditor.compareTo(new BigDecimal("0.01")) < 0) {
                j++; // Creditor cleared
            } else {
                creditors.set(j, new AbstractMap.SimpleEntry<>(creditor.getKey(), remainingCreditor));
            }
        }

        return transactions;
    }
}
