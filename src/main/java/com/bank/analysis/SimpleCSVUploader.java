package com.bank.analysis;

import javax.swing.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.sql.Connection;
import java.sql.PreparedStatement;

public class SimpleCSVUploader {
    private DatabaseConnection dbConnection;

    public SimpleCSVUploader(DatabaseConnection dbConnection) {
        this.dbConnection = dbConnection;
    }

    public void uploadAccountsCSV(File file, JTextArea resultArea) {
        try (Connection conn = dbConnection.getConnection();
             BufferedReader br = new BufferedReader(new FileReader(file))) {

            String line = br.readLine();

            // Clear existing data first to avoid duplicates
            PreparedStatement clearStmt = conn.prepareStatement("DELETE FROM accounts");
            clearStmt.execute();
            clearStmt.close();

            String sql = "INSERT INTO accounts (account_id, first_name, last_name, balance) VALUES (?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql);

            int count = 0;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",");

                if (values.length >= 4) {
                    stmt.setString(1, values[0].trim());
                    stmt.setString(2, values[1].trim());
                    stmt.setString(3, values[2].trim());
                    stmt.setDouble(4, Double.parseDouble(values[3].trim()));

                    stmt.executeUpdate();
                    count++;
                }
            }

            stmt.close();

            resultArea.setText(" Successfully uploaded " + count + " accounts!\n\n" +
                    dbConnection.checkDataStatus());

        } catch (Exception e) {
            resultArea.setText(" Error uploading accounts: " + e.getMessage() + "\n");
            e.printStackTrace();
        }
    }

    public void uploadTransactionsCSV(File file, JTextArea resultArea) {
        try (Connection conn = dbConnection.getConnection();
             BufferedReader br = new BufferedReader(new FileReader(file))) {

            String line = br.readLine();

            // Clear existing data first to avoid duplicates
            PreparedStatement clearStmt = conn.prepareStatement("DELETE FROM transactions");
            clearStmt.execute();
            clearStmt.close();

            String sql = "INSERT INTO transactions (transaction_id, account_id, date, type, amount) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql);

            int count = 0;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",");

                if (values.length >= 5) {
                    stmt.setString(1, values[0].trim());
                    stmt.setString(2, values[1].trim());
                    stmt.setDate(3, java.sql.Date.valueOf(values[2].trim()));
                    stmt.setString(4, values[3].trim());
                    stmt.setDouble(5, Double.parseDouble(values[4].trim()));

                    stmt.executeUpdate();
                    count++;
                }
            }

            stmt.close();

            resultArea.setText(" Successfully uploaded " + count + " transactions!\n\n" +
                    dbConnection.checkDataStatus());

        } catch (Exception e) {
            resultArea.setText(" Error uploading transactions: " + e.getMessage() + "\n");
            e.printStackTrace();
        }
    }
}