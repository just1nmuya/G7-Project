package com.bank.analysis;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.statistics.HistogramDataset;
import org.jfree.data.statistics.HistogramType;

import javax.swing.*;
import java.awt.*;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ChartGenerator {
    private DatabaseConnection dbConnection;

    public ChartGenerator(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    public void showTransactionHistogram() {
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            // Get all transaction amounts
            ResultSet rs = stmt.executeQuery("SELECT amount FROM transactions");
            List<Double> amounts = new ArrayList<>();

            while (rs.next()) {
                amounts.add(rs.getDouble("amount"));
            }

            if (amounts.isEmpty()) {
                JOptionPane.showMessageDialog(null, "No transaction data available for histogram.");
                return;
            }

            // Convert to array for histogram
            double[] values = new double[amounts.size()];
            for (int i = 0; i < amounts.size(); i++) {
                values[i] = amounts.get(i);
            }

            // Create histogram dataset
            HistogramDataset dataset = new HistogramDataset();
            dataset.setType(HistogramType.FREQUENCY);
            dataset.addSeries("Transaction Amounts", values, 20); // 20 bins

            // Create chart
            JFreeChart chart = ChartFactory.createHistogram(
                    "Transaction Amounts Distribution",
                    "Amount ($)",
                    "Frequency",
                    dataset,
                    PlotOrientation.VERTICAL,
                    true,
                    true,
                    false
            );

            // Customize chart
            chart.setBackgroundPaint(Color.WHITE);

            // Display chart
            displayChart(chart, "Transaction Amounts Histogram");

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error creating histogram: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void showTopAccountsBarChart() {
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            // Get top accounts by transaction volume (count)
            String sql = "SELECT a.account_id, a.first_name, a.last_name, " +
                    "COUNT(t.transaction_id) as transaction_count " +
                    "FROM accounts a " +
                    "JOIN transactions t ON a.account_id = t.account_id " +
                    "GROUP BY a.account_id, a.first_name, a.last_name " +
                    "ORDER BY transaction_count DESC " +
                    "LIMIT 10";

            ResultSet rs = stmt.executeQuery(sql);
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();

            while (rs.next()) {
                String accountLabel = rs.getString("account_id") + " - " +
                        rs.getString("first_name") + " " +
                        rs.getString("last_name");
                dataset.addValue(rs.getInt("transaction_count"), "Transaction Count", accountLabel);
            }

            if (dataset.getRowCount() == 0) {
                JOptionPane.showMessageDialog(null, "No transaction data available for bar chart.");
                return;
            }

            // Create chart
            JFreeChart chart = ChartFactory.createBarChart(
                    "Top 10 Accounts by Transaction Volume",
                    "Account",
                    "Number of Transactions",
                    dataset,
                    PlotOrientation.VERTICAL,
                    true,
                    true,
                    false
            );

            // Customize chart
            chart.setBackgroundPaint(Color.WHITE);

            // Display chart
            displayChart(chart, "Top Accounts Bar Chart");

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error creating bar chart: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void showDepositWithdrawalChart() {
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            // Fixed SQL query - don't use aliases in ORDER BY
            String sql = "SELECT account_id, " +
                    "SUM(CASE WHEN type = 'Deposit' THEN amount ELSE 0 END) as deposits, " +
                    "SUM(CASE WHEN type = 'Withdrawal' THEN amount ELSE 0 END) as withdrawals " +
                    "FROM transactions " +
                    "GROUP BY account_id " +
                    "ORDER BY (SUM(CASE WHEN type = 'Deposit' THEN amount ELSE 0 END) + " +
                    "SUM(CASE WHEN type = 'Withdrawal' THEN amount ELSE 0 END)) DESC " +
                    "LIMIT 10";

            ResultSet rs = stmt.executeQuery(sql);
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();

            while (rs.next()) {
                String accountId = rs.getString("account_id");
                dataset.addValue(rs.getDouble("deposits"), "Deposits", accountId);
                dataset.addValue(rs.getDouble("withdrawals"), "Withdrawals", accountId);
            }

            if (dataset.getRowCount() == 0) {
                JOptionPane.showMessageDialog(null, "No transaction data available for deposit/withdrawal chart.");
                return;
            }

            // Create chart
            JFreeChart chart = ChartFactory.createBarChart(
                    "Deposits vs Withdrawals by Account (Top 10)",
                    "Account ID",
                    "Amount ($)",
                    dataset,
                    PlotOrientation.VERTICAL,
                    true,
                    true,
                    false
            );

            chart.setBackgroundPaint(Color.WHITE);
            displayChart(chart, "Deposits vs Withdrawals");

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error creating deposit/withdrawal chart: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void displayChart(JFreeChart chart, String title) {
        JFrame chartFrame = new JFrame(title);
        chartFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        chartFrame.setSize(1000, 700);
        chartFrame.setLocationRelativeTo(null);

        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(1000, 700));
        chartPanel.setMouseWheelEnabled(true);

        chartFrame.setContentPane(chartPanel);
        chartFrame.pack();
        chartFrame.setVisible(true);
    }
}