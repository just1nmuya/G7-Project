package com.bank.analysis;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.sql.*;

public class BankAnalysisApp extends JFrame {
    private DatabaseConnection dbConnection;
    private SimpleCSVUploader csvUploader;
    private ChartGenerator chartGenerator;
    private JTextArea resultArea;

    public BankAnalysisApp() {
        initializeApp();
        setupGUI();
    }

    private void initializeApp() {
        dbConnection = new DatabaseConnection();
        dbConnection.initializeDatabase();
        csvUploader = new SimpleCSVUploader(dbConnection);
        chartGenerator = new ChartGenerator(dbConnection);
    }

    private void setupGUI() {
        setTitle("Bank Transactions Analysis System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        // Create main panel with tabs
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Data Upload", createUploadPanel());
        tabbedPane.addTab("Analysis", createAnalysisPanel());
        tabbedPane.addTab("Results", createResultsPanel());

        add(tabbedPane);
    }

    private JPanel createUploadPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        // Database connection test
        JPanel dbPanel = new JPanel(new FlowLayout());
        JButton testDbBtn = new JButton("Test Database Connection");
        JButton checkDataBtn = new JButton("Check Data Status");
        JLabel dbStatus = new JLabel("Click to test connection");
        dbPanel.add(testDbBtn);
        dbPanel.add(checkDataBtn);
        dbPanel.add(dbStatus);

        // File upload buttons
        JPanel uploadPanel = new JPanel(new FlowLayout());
        JButton uploadAccountsBtn = new JButton("Upload Accounts CSV");
        JButton uploadTransactionsBtn = new JButton("Upload Transactions CSV");
        JButton clearDataBtn = new JButton("Clear All Data");
        uploadPanel.add(uploadAccountsBtn);
        uploadPanel.add(uploadTransactionsBtn);
        uploadPanel.add(clearDataBtn);

        // Results area
        resultArea = new JTextArea(20, 100);
        resultArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(resultArea);

        // Button actions
        testDbBtn.addActionListener(e -> {
            if (dbConnection.testConnection()) {
                dbStatus.setText(" Connected!");
                dbStatus.setForeground(Color.GREEN);
            } else {
                dbStatus.setText(" Failed!");
                dbStatus.setForeground(Color.RED);
            }
        });

        checkDataBtn.addActionListener(e -> {
            resultArea.setText(dbConnection.checkDataStatus());
        });

        uploadAccountsBtn.addActionListener(e -> uploadCSVFile("accounts"));
        uploadTransactionsBtn.addActionListener(e -> uploadCSVFile("transactions"));
        clearDataBtn.addActionListener(e -> clearDatabase());

        panel.add(dbPanel, BorderLayout.NORTH);
        panel.add(uploadPanel, BorderLayout.CENTER);
        panel.add(scrollPane, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createAnalysisPanel() {
        JPanel panel = new JPanel(new GridLayout(7, 1, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JButton analysis1Btn = new JButton("1. Total Deposits/Withdrawals Analysis + Chart");
        JButton analysis2Btn = new JButton("2. Negative Balance Analysis");
        JButton analysis3Btn = new JButton("3. Outlier Detection Analysis");
        JButton chart1Btn = new JButton(" Show Transaction Amounts Histogram");
        JButton chart2Btn = new JButton(" Show Top Accounts Bar Chart");
        JButton chart3Btn = new JButton(" Show Deposits vs Withdrawals Chart");
        JButton clearDataBtn = new JButton("Clear All Data");

        analysis1Btn.addActionListener(e -> runAnalysis1());
        analysis2Btn.addActionListener(e -> runAnalysis2());
        analysis3Btn.addActionListener(e -> runAnalysis3());
        chart1Btn.addActionListener(e -> chartGenerator.showTransactionHistogram());
        chart2Btn.addActionListener(e -> chartGenerator.showTopAccountsBarChart());
        chart3Btn.addActionListener(e -> chartGenerator.showDepositWithdrawalChart());
        clearDataBtn.addActionListener(e -> clearDatabase());

        panel.add(analysis1Btn);
        panel.add(analysis2Btn);
        panel.add(analysis3Btn);
        panel.add(chart1Btn);
        panel.add(chart2Btn);
        panel.add(chart3Btn);
        panel.add(clearDataBtn);

        return panel;
    }

    private JPanel createResultsPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        resultArea = new JTextArea(25, 100);
        resultArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(resultArea);

        panel.add(new JLabel("Analysis Results:"), BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private void uploadCSVFile(String type) {
        JFileChooser fileChooser = new JFileChooser();
        int result = fileChooser.showOpenDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            if (type.equals("accounts")) {
                csvUploader.uploadAccountsCSV(selectedFile, resultArea);
            } else {
                csvUploader.uploadTransactionsCSV(selectedFile, resultArea);
            }
        }
    }

    private void runAnalysis1() {
        StringBuilder output = new StringBuilder();
        output.append("=== ANALYSIS 1: TOTAL DEPOSITS AND WITHDRAWALS ANALYSIS ===\n\n");

        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            // Check data
            ResultSet check = stmt.executeQuery("SELECT COUNT(*) as count FROM transactions");
            check.next();
            if (check.getInt("count") == 0) {
                output.append(" No transaction data found. Please upload transactions CSV first.\n");
                resultArea.setText(output.toString());
                return;
            }

            // 1. Top 10 by volume
            output.append(" TOP 10 ACCOUNTS BY TRANSACTION VOLUME:\n");
            output.append("========================================\n");

            String sqlTopAccounts = "SELECT account_id, " +
                    "SUM(CASE WHEN type = 'Deposit' THEN amount ELSE 0 END) as total_deposits, " +
                    "SUM(CASE WHEN type = 'Withdrawal' THEN amount ELSE 0 END) as total_withdrawals, " +
                    "COUNT(*) as transaction_count, " +
                    "SUM(CASE WHEN type = 'Deposit' THEN amount ELSE -amount END) as net_flow " +
                    "FROM transactions " +
                    "GROUP BY account_id " +
                    "ORDER BY transaction_count DESC " +
                    "LIMIT 10";

            ResultSet rsTopAccounts = stmt.executeQuery(sqlTopAccounts);

            while (rsTopAccounts.next()) {
                String accountId = rsTopAccounts.getString("account_id");
                double deposits = rsTopAccounts.getDouble("total_deposits");
                double withdrawals = rsTopAccounts.getDouble("total_withdrawals");
                double net = rsTopAccounts.getDouble("net_flow");
                int count = rsTopAccounts.getInt("transaction_count");

                output.append(String.format("Account: %s\n", accountId));
                output.append(String.format("  Deposits: $%,.2f | Withdrawals: $%,.2f | Net: $%,.2f\n",
                        deposits, withdrawals, net));
                output.append(String.format("  Transaction Count: %d\n\n", count));
            }
            rsTopAccounts.close();

            // 2. Overall totals
            output.append(" OVERALL TOTALS:\n");
            output.append("================\n");

            String sqlOverall = "SELECT " +
                    "COUNT(*) as total_transactions, " +
                    "COUNT(DISTINCT account_id) as unique_accounts, " +
                    "SUM(CASE WHEN type = 'Deposit' THEN amount ELSE 0 END) as total_deposits, " +
                    "SUM(CASE WHEN type = 'Withdrawal' THEN amount ELSE 0 END) as total_withdrawals, " +
                    "AVG(amount) as avg_transaction_amount " +
                    "FROM transactions";

            ResultSet rsOverall = stmt.executeQuery(sqlOverall);
            rsOverall.next();

            int totalTransactions = rsOverall.getInt("total_transactions");
            int uniqueAccounts = rsOverall.getInt("unique_accounts");
            double allDeposits = rsOverall.getDouble("total_deposits");
            double allWithdrawals = rsOverall.getDouble("total_withdrawals");
            double avgTransaction = rsOverall.getDouble("avg_transaction_amount");
            double netFlow = allDeposits - allWithdrawals;

            output.append(String.format("Total Transactions: %,d\n", totalTransactions));
            output.append(String.format("Unique Accounts with Activity: %,d\n", uniqueAccounts));
            output.append(String.format("Total Deposits: $%,.2f\n", allDeposits));
            output.append(String.format("Total Withdrawals: $%,.2f\n", allWithdrawals));
            output.append(String.format("Net Cash Flow: $%,.2f\n", netFlow));
            output.append(String.format("Average Transaction Amount: $%,.2f\n\n", avgTransaction));

            // 3. Transaction type distribution
            output.append(" TRANSACTION TYPE DISTRIBUTION:\n");
            output.append("===============================\n");

            String sqlTypes = "SELECT type, COUNT(*) as count, SUM(amount) as total " +
                    "FROM transactions GROUP BY type";

            ResultSet rsTypes = stmt.executeQuery(sqlTypes);
            while (rsTypes.next()) {
                output.append(String.format("%s: %,d transactions totaling $%,.2f\n",
                        rsTypes.getString("type"),
                        rsTypes.getInt("count"),
                        rsTypes.getDouble("total")));
            }
            rsTypes.close();

            output.append("\n INTERPRETATION:\n");
            output.append("=================\n");

            if (netFlow > 0) {
                output.append("• The bank is experiencing NET POSITIVE cash flow\n");
                output.append("• More money is being deposited than withdrawn\n");
                output.append("• This indicates healthy account activity and potential growth\n");
            } else if (netFlow < 0) {
                output.append("• The bank is experiencing NET NEGATIVE cash flow\n");
                output.append("• More money is being withdrawn than deposited\n");
                output.append("• This may indicate customers are drawing down balances\n");
            } else {
                output.append("• The bank has BALANCED cash flow\n");
                output.append("• Deposits and withdrawals are exactly equal\n");
            }

            output.append(String.format("• Average transactions per active account: %.1f\n",
                    (double) totalTransactions / uniqueAccounts));
            output.append(String.format("• Deposit to withdrawal ratio: %.2f:1\n",
                    allDeposits / allWithdrawals));

            resultArea.setText(output.toString());

            // Show chart
            chartGenerator.showDepositWithdrawalChart();

        } catch (SQLException e) {
            resultArea.setText("Error in analysis 1: " + e.getMessage() + "\n");
            e.printStackTrace();
        }
    }

    private void runAnalysis2() {
        StringBuilder output = new StringBuilder();
        output.append("=== ANALYSIS 2: NEGATIVE BALANCE ANALYSIS ===\n\n");

        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            // Check data
            ResultSet check = stmt.executeQuery("SELECT COUNT(*) as count FROM accounts");
            check.next();
            if (check.getInt("count") == 0) {
                output.append(" No account data found. Please upload accounts CSV first.\n");
                resultArea.setText(output.toString());
                return;
            }

            // Fixed query to calculate current balance
            String sql = "SELECT a.account_id, a.first_name, a.last_name, " +
                    "a.balance as starting_balance, " +
                    "COALESCE(SUM(CASE WHEN t.type = 'Deposit' THEN t.amount ELSE -t.amount END), 0) as net_transactions, " +
                    "(a.balance + COALESCE(SUM(CASE WHEN t.type = 'Deposit' THEN t.amount ELSE -t.amount END), 0)) as current_balance " +
                    "FROM accounts a " +
                    "LEFT JOIN transactions t ON a.account_id = t.account_id " +
                    "GROUP BY a.account_id, a.first_name, a.last_name, a.balance " +
                    "HAVING (a.balance + COALESCE(SUM(CASE WHEN t.type = 'Deposit' THEN t.amount ELSE -t.amount END), 0)) < 0 " +
                    "ORDER BY current_balance ASC";

            ResultSet rs = stmt.executeQuery(sql);

            boolean foundNegative = false;
            int negativeCount = 0;
            double totalNegativeBalance = 0;

            output.append(" ACCOUNTS WITH NEGATIVE BALANCE:\n");
            output.append("=================================\n");

            while (rs.next()) {
                foundNegative = true;
                negativeCount++;
                double currentBalance = rs.getDouble("current_balance");
                totalNegativeBalance += currentBalance;

                output.append(String.format("Account: %s | Name: %s %s\n",
                        rs.getString("account_id"),
                        rs.getString("first_name"),
                        rs.getString("last_name")));
                output.append(String.format("  Starting Balance: $%,.2f\n", rs.getDouble("starting_balance")));
                output.append(String.format("  Net Transactions: $%,.2f\n", rs.getDouble("net_transactions")));
                output.append(String.format("  CURRENT BALANCE: $%,.2f \n\n", currentBalance));
            }

            if (!foundNegative) {
                output.append(" EXCELLENT! No accounts with negative balance found.\n\n");
            }

            // Get overall statistics
            ResultSet totalAccountsRs = stmt.executeQuery("SELECT COUNT(*) as total FROM accounts");
            totalAccountsRs.next();
            int totalAccounts = totalAccountsRs.getInt("total");

            ResultSet avgBalanceRs = stmt.executeQuery(
                    "SELECT AVG(balance) as avg_balance FROM accounts");
            avgBalanceRs.next();
            double avgStartingBalance = avgBalanceRs.getDouble("avg_balance");

            output.append(" OVERALL ACCOUNT STATISTICS:\n");
            output.append("=============================\n");
            output.append(String.format("Total Accounts: %,d\n", totalAccounts));
            output.append(String.format("Accounts with Negative Balance: %,d\n", negativeCount));
            output.append(String.format("Percentage of Negative Accounts: %.1f%%\n",
                    totalAccounts > 0 ? (negativeCount * 100.0) / totalAccounts : 0));
            output.append(String.format("Total Negative Balance Amount: $%,.2f\n", Math.abs(totalNegativeBalance)));
            output.append(String.format("Average Starting Balance: $%,.2f\n\n", avgStartingBalance));

            output.append(" INTERPRETATION:\n");
            output.append("=================\n");
            if (negativeCount == 0) {
                output.append("• EXCELLENT financial health across all accounts\n");
                output.append("• No overdraft or credit risk detected\n");
                output.append("• All customers maintain positive balances\n");
            } else {
                output.append("• " + negativeCount + " account(s) require attention\n");
                output.append("• Total credit risk: $" + String.format("%,.2f", Math.abs(totalNegativeBalance)) + "\n");
                output.append("• Recommended: Contact customers, review overdraft policies\n");
                output.append("• " + String.format("%.1f", (negativeCount * 100.0) / totalAccounts) + "% of accounts are problematic\n");
            }

            resultArea.setText(output.toString());

        } catch (SQLException e) {
            resultArea.setText("Error in analysis 2: " + e.getMessage() + "\n");
            e.printStackTrace();
        }
    }

    private void runAnalysis3() {
        StringBuilder output = new StringBuilder();
        output.append("=== ANALYSIS 3: OUTLIER TRANSACTION DETECTION ===\n\n");

        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            // Check data
            ResultSet check = stmt.executeQuery("SELECT COUNT(*) as count FROM transactions");
            check.next();
            if (check.getInt("count") == 0) {
                output.append(" No transaction data found. Please upload transactions CSV first.\n");
                resultArea.setText(output.toString());
                return;
            }

            // Get basic statistics
            ResultSet stats = stmt.executeQuery(
                    "SELECT COUNT(*) as total_count, " +
                            "AVG(amount) as avg_amount, " +
                            "MIN(amount) as min_amount, " +
                            "MAX(amount) as max_amount, " +
                            "STDDEV(amount) as std_dev " +
                            "FROM transactions");

            stats.next();
            int totalCount = stats.getInt("total_count");
            double avgAmount = stats.getDouble("avg_amount");
            double minAmount = stats.getDouble("min_amount");
            double maxAmount = stats.getDouble("max_amount");
            double stdDev = stats.getDouble("std_dev");

            // Get 90th percentile
            String percentileSql = "SELECT percentile_cont(0.9) WITHIN GROUP (ORDER BY amount) as p90 FROM transactions";
            ResultSet percentileRs = stmt.executeQuery(percentileSql);

            double p90 = 0;
            if (percentileRs.next()) {
                p90 = percentileRs.getDouble("p90");
            }
            percentileRs.close();

            output.append(" TRANSACTION STATISTICS:\n");
            output.append("=========================\n");
            output.append(String.format("Total Transactions: %,d\n", totalCount));
            output.append(String.format("Average Amount: $%,.2f\n", avgAmount));
            output.append(String.format("Minimum Amount: $%,.2f\n", minAmount));
            output.append(String.format("Maximum Amount: $%,.2f\n", maxAmount));
            output.append(String.format("Standard Deviation: $%,.2f\n", stdDev));
            output.append(String.format("90th Percentile: $%,.2f\n\n", p90));

            // Get outlier transactions - use prepared statement to avoid SQL injection
            String outlierSql = "SELECT transaction_id, account_id, date, type, amount " +
                    "FROM transactions " +
                    "WHERE amount > ? " +
                    "ORDER BY amount DESC";

            PreparedStatement pstmt = conn.prepareStatement(outlierSql);
            pstmt.setDouble(1, p90);
            ResultSet outlierRs = pstmt.executeQuery();

            int outlierCount = 0;
            double totalOutlierAmount = 0;

            output.append(" OUTLIER TRANSACTIONS (Above 90th Percentile):\n");
            output.append("================================================\n");

            while (outlierRs.next()) {
                outlierCount++;
                double amount = outlierRs.getDouble("amount");
                totalOutlierAmount += amount;

                output.append(String.format("%2d. ID: %s | Account: %s | Date: %s | Amount: $%,.2f | Type: %s\n",
                        outlierCount,
                        outlierRs.getString("transaction_id"),
                        outlierRs.getString("account_id"),
                        outlierRs.getString("date"),
                        amount,
                        outlierRs.getString("type")));
            }
            outlierRs.close();
            pstmt.close();

            output.append("\n OUTLIER ANALYSIS SUMMARY:\n");
            output.append("===========================\n");
            output.append(String.format("Total Outliers: %,d transactions\n", outlierCount));
            output.append(String.format("Percentage of Total: %.1f%%\n",
                    totalCount > 0 ? (outlierCount * 100.0) / totalCount : 0));
            output.append(String.format("Total Outlier Amount: $%,.2f\n", totalOutlierAmount));

            if (outlierCount > 0) {
                output.append(String.format("Average Outlier Amount: $%,.2f\n\n", totalOutlierAmount / outlierCount));
            } else {
                output.append("Average Outlier Amount: $0.00\n\n");
            }

            output.append(" INTERPRETATION:\n");
            output.append("=================\n");
            output.append("• " + outlierCount + " transactions (" +
                    String.format("%.1f", totalCount > 0 ? (outlierCount * 100.0) / totalCount : 0) +
                    "%) are considered outliers\n");
            output.append("• Outliers are transactions above the 90th percentile ($" +
                    String.format("%,.2f", p90) + ")\n");

            if (outlierCount > 0) {
                output.append("• These large transactions may indicate:\n");
                output.append("  - Business payments or large transfers\n");
                output.append("  - Potential fraudulent activity\n");
                output.append("  - Seasonal large deposits/withdrawals\n");
                output.append("• Recommended: Review these transactions for anomalies\n");
            } else {
                output.append("• Transaction amounts are relatively uniform\n");
                output.append("• No unusually large transactions detected\n");
            }

            resultArea.setText(output.toString());

            // Show a DIFFERENT chart for outlier analysis - show top accounts bar chart instead
            chartGenerator.showTopAccountsBarChart();

        } catch (SQLException e) {
            resultArea.setText("Error in analysis 3: " + e.getMessage() + "\n");
            e.printStackTrace();
        }
    }

    private void clearDatabase() {
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("DELETE FROM transactions");
            stmt.execute("DELETE FROM accounts");

            resultArea.setText(" All data cleared from database.\n\n" +
                    dbConnection.checkDataStatus());

        } catch (SQLException e) {
            resultArea.setText("Error clearing database: " + e.getMessage() + "\n");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new BankAnalysisApp().setVisible(true);
            }
        });
    }
}