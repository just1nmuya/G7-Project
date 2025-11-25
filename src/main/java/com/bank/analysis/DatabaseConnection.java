package com.bank.analysis;

import java.sql.*;

public class DatabaseConnection {
    private static final String URL = "jdbc:postgresql://localhost:5433/postgres";
    private static final String USERNAME = "postgres";
    private static final String PASSWORD = "group7";

    private Connection connection;

    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(URL, USERNAME, PASSWORD);
            System.out.println(" Connected to database successfully!");
        }
        return connection;
    }

    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("Database connection closed.");
            }
        } catch (SQLException e) {
            System.err.println("Error closing connection: " + e.getMessage());
        }
    }

    public boolean testConnection() {
        try {
            getConnection();
            return true;
        } catch (SQLException e) {
            System.err.println(" Connection failed: " + e.getMessage());
            return false;
        }
    }

    public String checkDataStatus() {
        StringBuilder status = new StringBuilder();
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            ResultSet accounts = stmt.executeQuery("SELECT COUNT(*) as count FROM accounts");
            accounts.next();
            int accountCount = accounts.getInt("count");

            ResultSet transactions = stmt.executeQuery("SELECT COUNT(*) as count FROM transactions");
            transactions.next();
            int transactionCount = transactions.getInt("count");

            status.append(" DATABASE STATUS:\n");
            status.append("   Accounts: ").append(accountCount).append(" records\n");
            status.append("   Transactions: ").append(transactionCount).append(" records\n");

            if (transactionCount > 0) {
                ResultSet types = stmt.executeQuery(
                        "SELECT type, COUNT(*) as count FROM transactions GROUP BY type");
                status.append("   Transaction Types:\n");
                while (types.next()) {
                    status.append("     - ").append(types.getString("type"))
                            .append(": ").append(types.getInt("count")).append("\n");
                }
            }

        } catch (SQLException e) {
            status.append("Error checking data: ").append(e.getMessage());
        }
        return status.toString();
    }

    public void initializeDatabase() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            // Create accounts table
            String createAccountsTable = "CREATE TABLE IF NOT EXISTS accounts (" +
                    "account_id VARCHAR(10) PRIMARY KEY, " +
                    "first_name VARCHAR(50), " +
                    "last_name VARCHAR(50), " +
                    "balance NUMERIC(15,2)" +
                    ")";
            stmt.execute(createAccountsTable);

            // Create transactions table
            String createTransactionsTable = "CREATE TABLE IF NOT EXISTS transactions (" +
                    "transaction_id VARCHAR(20) PRIMARY KEY, " +
                    "account_id VARCHAR(10) REFERENCES accounts(account_id), " +
                    "date DATE, " +
                    "type VARCHAR(20), " +
                    "amount NUMERIC(15,2)" +
                    ")";
            stmt.execute(createTransactionsTable);

            System.out.println("Database tables initialized successfully.");

        } catch (SQLException e) {
            System.err.println("Error initializing database: " + e.getMessage());
            e.printStackTrace();
        }
    }
}