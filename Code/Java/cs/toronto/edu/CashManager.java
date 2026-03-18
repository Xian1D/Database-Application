package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class CashManager {

    // Based on pro_id, search for corresponding ca_id and current balance
    private Double getBalanceByPortfolio(int proId) {
        String sql =
                "SELECT ca.ca_id, ca.balance " +
                "FROM portfolios p " +
                "JOIN cash_account ca ON p.ca_id = ca.ca_id " +
                "WHERE p.pro_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, proId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    double balance = rs.getDouble("balance");
                    return balance;
                } else {
                    return null;
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in getBalanceByPortfolio: " + e.getMessage());
            return null;
        }
    }

    //check current balance for portfolio
    public void viewCashBalanceByPortfolio(int proId) {
        Double balance = getBalanceByPortfolio(proId);
        if (balance == null) {
            System.out.println("No cash account found for portfolio id = " + proId);
        } else {
            System.out.println("Cash balance for portfolio " + proId + " = " + balance);
        }
    }

    //deposit money to some portfolio's cash account
    public void depositToPortfolio(int proId, double amount) {
        if (amount <= 0) {
            System.out.println("Deposit amount must be positive.");
            return;
        }

        String selectSql =
                "SELECT ca.ca_id, ca.balance " +
                "FROM portfolios p " +
                "JOIN cash_account ca ON p.ca_id = ca.ca_id " +
                "WHERE p.pro_id = ?;";
        String updateSql =
                "UPDATE cash_account SET balance = balance + ? WHERE ca_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection()) {

            int caId;
            double oldBalance;

            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setInt(1, proId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("No cash account found for portfolio id = " + proId);
                        return;
                    }
                    caId = rs.getInt("ca_id");
                    oldBalance = rs.getDouble("balance");
                }
            }

            try (PreparedStatement ps2 = conn.prepareStatement(updateSql)) {
                ps2.setDouble(1, amount);
                ps2.setInt(2, caId);
                int affected = ps2.executeUpdate();
                if (affected > 0) {
                    double newBalance = oldBalance + amount;
                    System.out.println("Deposit success. Old balance = " + oldBalance +
                                       ", deposit = " + amount +
                                       ", new balance = " + newBalance);
                } else {
                    System.out.println("Deposit failed.");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in depositToPortfolio: " + e.getMessage());
        }
    }

    //Withdraw money from portfolio's cash account
    public void withdrawFromPortfolio(int proId, double amount) {
        if (amount <= 0) {
            System.out.println("Withdraw amount must be positive.");
            return;
        }

        String selectSql =
                "SELECT ca.ca_id, ca.balance " +
                "FROM portfolios p " +
                "JOIN cash_account ca ON p.ca_id = ca.ca_id " +
                "WHERE p.pro_id = ?;";
        String updateSql =
                "UPDATE cash_account SET balance = balance - ? WHERE ca_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection()) {

            int caId;
            double oldBalance;

            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setInt(1, proId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("No cash account found for portfolio id = " + proId);
                        return;
                    }
                    caId = rs.getInt("ca_id");
                    oldBalance = rs.getDouble("balance");
                }
            }

            if (oldBalance < amount) {
                System.out.println("Withdraw failed: insufficient balance. " +
                                   "Current balance = " + oldBalance +
                                   ", withdraw = " + amount);
                return;
            }

            try (PreparedStatement ps2 = conn.prepareStatement(updateSql)) {
                ps2.setDouble(1, amount);
                ps2.setInt(2, caId);
                int affected = ps2.executeUpdate();
                if (affected > 0) {
                    double newBalance = oldBalance - amount;
                    System.out.println("Withdraw success. Old balance = " + oldBalance +
                                       ", withdraw = " + amount +
                                       ", new balance = " + newBalance);
                } else {
                    System.out.println("Withdraw failed.");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in withdrawFromPortfolio: " + e.getMessage());
        }
    }
}