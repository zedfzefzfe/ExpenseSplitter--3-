package com.expenseshare.dao;

import com.expenseshare.model.Category;
import com.expenseshare.model.CategorySpending;
import com.expenseshare.model.Expense;
import com.expenseshare.model.ExpenseSplit;
import com.expenseshare.model.SettlementTransaction;
import com.expenseshare.util.DBConnection;
import com.expenseshare.util.DatabaseException;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Expense operations.
 */
public class ExpenseDAO {

    /**
     * Adds a new expense along with its splits.
     * Starts a transaction to ensure atomicity.
     * 
     * @param expense The expense details
     * @param splits  List of splits for this expense
     * @return The created Expense with ID
     * @throws DatabaseException if an error occurs
     */
    public Expense addExpense(Expense expense, List<ExpenseSplit> splits) throws DatabaseException {
        String expenseSql = "INSERT INTO expenses (group_id, title, amount, currency, converted_amount, paid_by, category_id, expense_date, is_recurring) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String splitSql = "INSERT INTO expense_splits (expense_id, user_id, share_amount) VALUES (?, ?, ?)";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Start Transaction

            // 1. Insert Expense
            try (PreparedStatement stmt = conn.prepareStatement(expenseSql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, expense.getGroupId());
                stmt.setString(2, expense.getTitle());
                stmt.setBigDecimal(3, expense.getAmount());
                stmt.setString(4, expense.getCurrency());
                stmt.setBigDecimal(5, expense.getConvertedAmount());
                stmt.setInt(6, expense.getPaidBy());
                if (expense.getCategoryId() != null) {
                    stmt.setInt(7, expense.getCategoryId());
                } else {
                    stmt.setNull(7, Types.INTEGER);
                }
                stmt.setDate(8, expense.getExpenseDate());
                stmt.setBoolean(9, expense.isRecurring());

                int affectedRows = stmt.executeUpdate();
                if (affectedRows == 0) {
                    throw new DatabaseException("Creating expense failed, no rows affected.");
                }

                try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        expense.setId(generatedKeys.getInt(1));
                    } else {
                        throw new DatabaseException("Creating expense failed, no ID obtained.");
                    }
                }
            }

            // 2. Insert Splits
            try (PreparedStatement stmt = conn.prepareStatement(splitSql)) {
                for (ExpenseSplit split : splits) {
                    stmt.setInt(1, expense.getId());
                    stmt.setInt(2, split.getUserId());
                    stmt.setBigDecimal(3, split.getShareAmount());
                    stmt.addBatch();
                }
                stmt.executeBatch();
            }

            conn.commit(); // Commit Transaction
            return expense;

        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            throw new DatabaseException("Error adding expense with splits", e);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Get all expenses for a group.
     * 
     * @param groupId The group ID
     * @return List of Expenses
     * @throws DatabaseException if an error occurs
     */
    public List<Expense> getExpensesByGroup(int groupId) throws DatabaseException {
        List<Expense> expenses = new ArrayList<>();
        String sql = "SELECT * FROM expenses WHERE group_id = ? ORDER BY expense_date DESC, created_at DESC";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, groupId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Expense e = new Expense();
                    e.setId(rs.getInt("id"));
                    e.setGroupId(rs.getInt("group_id"));
                    e.setTitle(rs.getString("title"));
                    e.setAmount(rs.getBigDecimal("amount"));
                    e.setCurrency(rs.getString("currency"));
                    e.setConvertedAmount(rs.getBigDecimal("converted_amount"));
                    e.setPaidBy(rs.getInt("paid_by"));
                    e.setCategoryId(rs.getObject("category_id") != null ? rs.getInt("category_id") : null);
                    e.setExpenseDate(rs.getDate("expense_date"));
                    e.setRecurring(rs.getBoolean("is_recurring"));
                    e.setCreatedAt(rs.getTimestamp("created_at"));
                    expenses.add(e);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching expenses", e);
        }
        return expenses;
    }

    /**
     * Get splits for a specific expense.
     * 
     * @param expenseId The expense ID
     * @return List of ExpenseSplit
     * @throws DatabaseException if an error occurs
     */
    public List<ExpenseSplit> getSplitsByExpenseId(int expenseId) throws DatabaseException {
        List<ExpenseSplit> splits = new ArrayList<>();
        String sql = "SELECT * FROM expense_splits WHERE expense_id = ?";

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, expenseId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ExpenseSplit split = new ExpenseSplit();
                    split.setId(rs.getInt("id"));
                    split.setExpenseId(rs.getInt("expense_id"));
                    split.setUserId(rs.getInt("user_id"));
                    split.setShareAmount(rs.getBigDecimal("share_amount"));
                    splits.add(split);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching expense splits", e);
        }
        return splits;
    }

    public void addSettlement(int groupId, int payerId, int payeeId, BigDecimal amount, String currency)
            throws DatabaseException {
        String sql = "INSERT INTO settlements (group_id, payer_id, payee_id, amount, currency) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            stmt.setInt(2, payerId);
            stmt.setInt(3, payeeId);
            stmt.setBigDecimal(4, amount);
            stmt.setString(5, currency);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Error adding settlement", e);
        }
    }

    public List<SettlementTransaction> getSettlementsByGroup(int groupId) throws DatabaseException {
        List<SettlementTransaction> settlements = new ArrayList<>();
        String sql = "SELECT * FROM settlements WHERE group_id = ?";
        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, groupId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    settlements.add(new SettlementTransaction(
                            rs.getInt("payer_id"),
                            rs.getInt("payee_id"),
                            rs.getBigDecimal("amount"),
                            rs.getString("currency")));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching settlements", e);
        }
        return settlements;
    }

    public List<Category> getCategories() throws DatabaseException {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT id, name, color, icon_literal FROM categories";
        try (Connection conn = DBConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Category c = new Category();
                c.setId(rs.getInt("id"));
                c.setName(rs.getString("name"));
                c.setColor(rs.getString("color"));
                c.setIconLiteral(rs.getString("icon_literal"));
                categories.add(c);
            }
        } catch (SQLException e) {
            System.err.println("Error fetching categories: " + e.getMessage());
            // If table missing, we might want to propagate or handle.
            // For now, assume empty list means just empty table, exception means something
            // else.
            throw new DatabaseException("Error fetching categories", e);
        }

        // Self-healing: if empty, insert defaults
        if (categories.isEmpty()) {
            System.out.println("No categories found. Inserting defaults...");
            return insertDefaultCategories();
        }

        return categories;
    }

    private List<Category> insertDefaultCategories() throws DatabaseException {
        String sql = "INSERT INTO categories (name, icon_literal, color) VALUES (?, ?, ?)";
        Object[][] defaults = {
                { "Food & Dining", "fas-utensils", "#FF6B6B" },
                { "Transportation", "fas-car", "#4ECDC4" },
                { "Shopping", "fas-shopping-bag", "#95E1D3" },
                { "Entertainment", "fas-film", "#FFA07A" },
                { "Utilities", "fas-bolt", "#DDA15E" },
                { "Healthcare", "fas-heartbeat", "#BC6C25" },
                { "Other", "fas-ellipsis-h", "#9B9B9B" }
        };

        List<Category> generated = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            conn.setAutoCommit(false);
            for (Object[] cat : defaults) {
                stmt.setString(1, (String) cat[0]);
                stmt.setString(2, (String) cat[1]);
                stmt.setString(3, (String) cat[2]);
                stmt.addBatch();
            }
            stmt.executeBatch();

            // Commit first to ensure IDs are generated and visible
            conn.commit();
            conn.setAutoCommit(true);

            // Construct returned list (we could fetch IDs but for now just returning
            // objects is fine for UI display,
            // though for saving we need IDs. Fetching again is safer.)
            // Let's try fetching one more time, but NO recursion.
            return fetchCategoriesSimple(conn);

        } catch (SQLException e) {
            e.printStackTrace(); // Log error
            // Fallback: return dummy list so UI doesn't break, though saving will fail if
            // no IDs
            for (Object[] d : defaults) {
                Category c = new Category();
                c.setName((String) d[0]);
                c.setIconLiteral((String) d[1]);
                c.setColor((String) d[2]);
                generated.add(c);
            }
            return generated;
        }
    }

    private List<Category> fetchCategoriesSimple(Connection conn) throws SQLException {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT id, name, color, icon_literal FROM categories";
        try (Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Category c = new Category();
                c.setId(rs.getInt("id"));
                c.setName(rs.getString("name"));
                c.setColor(rs.getString("color"));
                c.setIconLiteral(rs.getString("icon_literal"));
                categories.add(c);
            }
        }
        return categories;
    }

    public List<CategorySpending> getSpendingByCategory(int userId, LocalDate startDate, LocalDate endDate,
            Integer groupId, String searchQuery, Double minAmount, Double maxAmount)
            throws DatabaseException {
        List<CategorySpending> spending = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT " +
                        "    c.name as category_name, " +
                        "    c.color as category_color, " +
                        "    c.icon_literal, " +
                        "    SUM(e.converted_amount) as total_amount, " +
                        "    COUNT(e.id) as transaction_count, " +
                        "    (SUM(e.converted_amount) * 100.0 / " +
                        "        (SELECT SUM(converted_amount) FROM expenses " +
                        "         WHERE paid_by = ? AND expense_date >= ? AND expense_date <= ?");

        if (groupId != null)
            sql.append(" AND group_id = ?");
        if (searchQuery != null && !searchQuery.isEmpty())
            sql.append(" AND title LIKE ?");
        if (minAmount != null)
            sql.append(" AND converted_amount >= ?");
        if (maxAmount != null)
            sql.append(" AND converted_amount <= ?");

        sql.append(") ) as percentage " +
                "FROM expenses e " +
                "JOIN categories c ON e.category_id = c.id " +
                "WHERE e.paid_by = ? " +
                "  AND e.expense_date >= ? " +
                "  AND e.expense_date <= ? ");

        if (groupId != null)
            sql.append(" AND e.group_id = ?");
        if (searchQuery != null && !searchQuery.isEmpty())
            sql.append(" AND e.title LIKE ?");
        if (minAmount != null)
            sql.append(" AND e.converted_amount >= ?");
        if (maxAmount != null)
            sql.append(" AND e.converted_amount <= ?");

        sql.append("GROUP BY c.id, c.name, c.color, c.icon_literal " +
                "ORDER BY total_amount DESC");

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            int paramIdx = 1;
            Date start = Date.valueOf(startDate);
            Date end = Date.valueOf(endDate);

            // Subquery params
            stmt.setInt(paramIdx++, userId);
            stmt.setDate(paramIdx++, start);
            stmt.setDate(paramIdx++, end);
            if (groupId != null)
                stmt.setInt(paramIdx++, groupId);
            if (searchQuery != null && !searchQuery.isEmpty())
                stmt.setString(paramIdx++, "%" + searchQuery + "%");
            if (minAmount != null)
                stmt.setDouble(paramIdx++, minAmount);
            if (maxAmount != null)
                stmt.setDouble(paramIdx++, maxAmount);

            // Outer query params
            stmt.setInt(paramIdx++, userId);
            stmt.setDate(paramIdx++, start);
            stmt.setDate(paramIdx++, end);
            if (groupId != null)
                stmt.setInt(paramIdx++, groupId);
            if (searchQuery != null && !searchQuery.isEmpty())
                stmt.setString(paramIdx++, "%" + searchQuery + "%");
            if (minAmount != null)
                stmt.setDouble(paramIdx++, minAmount);
            if (maxAmount != null)
                stmt.setDouble(paramIdx++, maxAmount);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    CategorySpending cs = new CategorySpending();
                    cs.setCategoryName(rs.getString("category_name"));
                    cs.setCategoryColor(rs.getString("category_color"));
                    cs.setIconLiteral(rs.getString("icon_literal"));
                    cs.setTotalAmount(rs.getDouble("total_amount"));
                    cs.setTransactionCount(rs.getInt("transaction_count"));
                    cs.setPercentage(rs.getDouble("percentage"));
                    spending.add(cs);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching category spending", e);
        }
        return spending;
    }

    public List<RecentActivity> getRecentActivity(int userId, int limit) throws DatabaseException {
        List<RecentActivity> activities = new ArrayList<>();
        // Fetch expenses
        String expenseSql = "SELECT title, converted_amount as amount, currency, expense_date as activity_date, 'EXPENSE' as type "
                +
                "FROM expenses WHERE paid_by = ? " +
                "ORDER BY created_at DESC LIMIT ?";

        // Fetch settlements
        String settlementSql = "SELECT 'Settlement' as title, amount, currency, settled_at as activity_date, 'SETTLEMENT' as type "
                +
                "FROM settlements WHERE payer_id = ? OR payee_id = ? " +
                "ORDER BY settled_at DESC LIMIT ?";

        try (Connection conn = DBConnection.getConnection()) {
            // Expenses
            try (PreparedStatement stmt = conn.prepareStatement(expenseSql)) {
                stmt.setInt(1, userId);
                stmt.setInt(2, limit);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        activities.add(new RecentActivity(
                                rs.getString("title"),
                                rs.getBigDecimal("amount"),
                                rs.getString("currency"),
                                rs.getTimestamp("activity_date"),
                                rs.getString("type")));
                    }
                }
            }
            // Settlements
            try (PreparedStatement stmt = conn.prepareStatement(settlementSql)) {
                stmt.setInt(1, userId);
                stmt.setInt(2, userId);
                stmt.setInt(3, limit);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        activities.add(new RecentActivity(
                                rs.getString("title"),
                                rs.getBigDecimal("amount"),
                                rs.getString("currency"),
                                rs.getTimestamp("activity_date"),
                                rs.getString("type")));
                    }
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching recent activity", e);
        }

        // Sort combined list
        activities.sort((a, b) -> b.date.compareTo(a.date));
        if (activities.size() > limit) {
            return activities.subList(0, limit);
        }
        return activities;
    }

    public static class RecentActivity {
        public String title;
        public BigDecimal amount;
        public String currency;
        public java.sql.Timestamp date;
        public String type;

        public RecentActivity(String title, BigDecimal amount, String currency, java.sql.Timestamp date, String type) {
            this.title = title;
            this.amount = amount;
            this.currency = currency;
            this.date = date;
            this.type = type;
        }
    }

    public java.util.Map<LocalDate, Double> getDailySpending(int userId, LocalDate startDate, LocalDate endDate,
            Integer categoryId, Integer groupId, String searchQuery, Double minAmount, Double maxAmount)
            throws DatabaseException {
        java.util.Map<LocalDate, Double> dailyData = new java.util.TreeMap<>();
        // Initialize range with 0
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            dailyData.put(date, 0.0);
        }

        StringBuilder sql = new StringBuilder("SELECT expense_date, SUM(converted_amount) as total " +
                "FROM expenses " +
                "WHERE paid_by = ? AND expense_date >= ? AND expense_date <= ? ");

        if (categoryId != null)
            sql.append(" AND category_id = ?");
        if (groupId != null)
            sql.append(" AND group_id = ?");
        if (searchQuery != null && !searchQuery.isEmpty())
            sql.append(" AND title LIKE ?");
        if (minAmount != null)
            sql.append(" AND converted_amount >= ?");
        if (maxAmount != null)
            sql.append(" AND converted_amount <= ?");

        sql.append(" GROUP BY expense_date");

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            int paramIdx = 1;
            stmt.setInt(paramIdx++, userId);
            stmt.setDate(paramIdx++, Date.valueOf(startDate));
            stmt.setDate(paramIdx++, Date.valueOf(endDate));

            if (categoryId != null)
                stmt.setInt(paramIdx++, categoryId);
            if (groupId != null)
                stmt.setInt(paramIdx++, groupId);
            if (searchQuery != null && !searchQuery.isEmpty())
                stmt.setString(paramIdx++, "%" + searchQuery + "%");
            if (minAmount != null)
                stmt.setDouble(paramIdx++, minAmount);
            if (maxAmount != null)
                stmt.setDouble(paramIdx++, maxAmount);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    LocalDate date = rs.getDate("expense_date").toLocalDate();
                    dailyData.put(date, rs.getDouble("total"));
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching daily spending", e);
        }
        return dailyData;
    }

    public List<Expense> getTopExpenses(int userId, LocalDate startDate, LocalDate endDate, int limit,
            Integer categoryId, Integer groupId, String searchQuery, Double minAmount, Double maxAmount)
            throws DatabaseException {
        List<Expense> expenses = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT * FROM expenses WHERE paid_by = ? AND expense_date >= ? AND expense_date <= ? ");

        if (categoryId != null)
            sql.append(" AND category_id = ?");
        if (groupId != null)
            sql.append(" AND group_id = ?");
        if (searchQuery != null && !searchQuery.isEmpty())
            sql.append(" AND title LIKE ?");
        if (minAmount != null)
            sql.append(" AND converted_amount >= ?");
        if (maxAmount != null)
            sql.append(" AND converted_amount <= ?");

        sql.append(" ORDER BY converted_amount DESC LIMIT ?");

        try (Connection conn = DBConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            int paramIdx = 1;
            stmt.setInt(paramIdx++, userId);
            stmt.setDate(paramIdx++, Date.valueOf(startDate));
            stmt.setDate(paramIdx++, Date.valueOf(endDate));

            if (categoryId != null)
                stmt.setInt(paramIdx++, categoryId);
            if (groupId != null)
                stmt.setInt(paramIdx++, groupId);
            if (searchQuery != null && !searchQuery.isEmpty())
                stmt.setString(paramIdx++, "%" + searchQuery + "%");
            if (minAmount != null)
                stmt.setDouble(paramIdx++, minAmount);
            if (maxAmount != null)
                stmt.setDouble(paramIdx++, maxAmount);

            stmt.setInt(paramIdx++, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Expense e = new Expense();
                    e.setId(rs.getInt("id"));
                    e.setGroupId(rs.getInt("group_id"));
                    e.setTitle(rs.getString("title"));
                    e.setAmount(rs.getBigDecimal("amount"));
                    e.setCurrency(rs.getString("currency"));
                    e.setConvertedAmount(rs.getBigDecimal("converted_amount"));
                    e.setPaidBy(rs.getInt("paid_by"));
                    e.setCategoryId(rs.getObject("category_id") != null ? rs.getInt("category_id") : null);
                    e.setExpenseDate(rs.getDate("expense_date"));
                    expenses.add(e);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error fetching top expenses", e);
        }
        return expenses;
    }
}
