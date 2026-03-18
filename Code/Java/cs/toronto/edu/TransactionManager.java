package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;

public class TransactionManager {

    //Record a transaction
    public void recordTransaction(int proId, String type, String symbol,
                              int shares, BigDecimal price) {

        type = type.toUpperCase(Locale.ROOT);

        if (!"BUY".equals(type) && !"SELL".equals(type)) {
            System.out.println("Invalid type, must be BUY or SELL.");
            return;
        }
        if (shares <= 0) {
            System.out.println("Shares must be a positive integer.");
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            int caId;
            BigDecimal balance;

            String sqlCash =
                "SELECT p.ca_id, c.balance " +
                "FROM Portfolios p " +
                "JOIN Cash_account c ON p.ca_id = c.ca_id " +
                "WHERE p.pro_id = ? " +
                "FOR UPDATE";

            try (PreparedStatement ps = conn.prepareStatement(sqlCash)) {
                ps.setInt(1, proId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("Portfolio not found for pro_id = " + proId);
                        conn.rollback();
                        return;
                    }
                    caId = rs.getInt("ca_id");
                    balance = rs.getBigDecimal("balance");
                    if (balance == null) {
                        balance = BigDecimal.ZERO;
                    }
                }
            }

            BigDecimal total = price.multiply(BigDecimal.valueOf(shares));
            BigDecimal cashChange;

            if ("BUY".equals(type)) {
                if (balance.compareTo(total) < 0) {
                    System.out.println("Insufficient cash: have " + balance + ", need " + total);
                    conn.rollback();
                    return;
                }
                cashChange = total.negate();
            } else {
                int currentShares = 0;

                String sqlHold =
                        "SELECT shares " +
                        "FROM Stock_holdings " +
                        "WHERE pro_id = ? AND symbol = ? " +
                        "FOR UPDATE";

                try (PreparedStatement ps = conn.prepareStatement(sqlHold)) {
                    ps.setInt(1, proId);
                    ps.setString(2, symbol);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            currentShares = rs.getInt("shares");
                        }
                    }
                }

                if (currentShares < shares) {
                    System.out.println("Insufficient shares: have " + currentShares +
                            ", trying to sell " + shares);
                    conn.rollback();
                    return;
                }

                cashChange = total; 
            }

            String sqlInsertTrans =
                    "INSERT INTO Transaction " +
                    "(pro_id, type, symbol, shares, price, time_stamp, cash_change) " +
                    "VALUES (?, ?, ?, ?, ?, now(), ?)";

            try (PreparedStatement ps = conn.prepareStatement(sqlInsertTrans)) {
                ps.setInt(1, proId);
                ps.setString(2, type);
                ps.setString(3, symbol);
                ps.setInt(4, shares);
                ps.setBigDecimal(5, price);
                ps.setBigDecimal(6, cashChange);
                ps.executeUpdate();
            }

            String sqlUpdateCash =
                    "UPDATE Cash_account " +
                    "SET balance = balance + ? " +
                    "WHERE ca_id = ?";

            try (PreparedStatement ps = conn.prepareStatement(sqlUpdateCash)) {
                ps.setBigDecimal(1, cashChange);
                ps.setInt(2, caId);
                ps.executeUpdate();
            }

            int deltaShares = "BUY".equals(type) ? shares : -shares;

            String sqlUpsertHolding =
                    "INSERT INTO Stock_holdings (pro_id, symbol, shares) " +
                    "VALUES (?, ?, ?) " +
                    "ON CONFLICT (pro_id, symbol) " +
                    "DO UPDATE SET shares = Stock_holdings.shares + EXCLUDED.shares";

            try (PreparedStatement ps = conn.prepareStatement(sqlUpsertHolding)) {
                ps.setInt(1, proId);
                ps.setString(2, symbol);
                ps.setInt(3, deltaShares);
                ps.executeUpdate();
            }

            String sqlDeleteZero =
                    "DELETE FROM Stock_holdings " +
                    "WHERE pro_id = ? AND symbol = ? AND shares <= 0";

            try (PreparedStatement ps = conn.prepareStatement(sqlDeleteZero)) {
                ps.setInt(1, proId);
                ps.setString(2, symbol);
                ps.executeUpdate();
            }

            conn.commit();
            System.out.println("Transaction recorded successfully.");

        } catch (SQLException e) {
            System.err.println("Error in recordTransaction: " + e.getMessage());
        }
    }



    //Show all transactions for portfolio
    public void showTransactions(int proId) {
        String sql =
            "SELECT trans_id, time_stamp, type, symbol, shares, price, cash_change " +
            "FROM transaction " +
            "WHERE pro_id = ? " +
            "ORDER BY time_stamp, trans_id;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, proId);

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\n=== Transactions of portfolio " + proId + " ===");
                boolean any = false;
                while (rs.next()) {
                    any = true;
                    int id = rs.getInt("trans_id");
                    Timestamp ts = rs.getTimestamp("time_stamp");
                    String type = rs.getString("type");
                    String symbol = rs.getString("symbol");
                    int shares = rs.getInt("shares");
                    BigDecimal price = rs.getBigDecimal("price");
                    BigDecimal cash = rs.getBigDecimal("cash_change");

                    System.out.printf("#%d | %s | %s | %s | shares=%d | price=%s | cash_change=%s%n",
                            id,
                            ts != null ? ts.toString() : "NULL",
                            type,
                            symbol,
                            shares,
                            price != null ? price.toPlainString() : "NULL",
                            cash != null ? cash.toPlainString() : "NULL");
                }

                if (!any) {
                    System.out.println("(No transactions for this portfolio.)");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in showTransactions: " + e.getMessage());
        }
    }

    //Calculate the current shared from the transactions
    private int getCurrentSharesFromTransactions(Connection conn, int proId, String symbol) {
        String sql =
            "SELECT COALESCE(SUM(CASE " +
            "           WHEN type = 'BUY'  THEN shares " +
            "           WHEN type = 'SELL' THEN -shares " +
            "           ELSE 0 END), 0) AS total_shares " +
            "FROM transaction " +
            "WHERE pro_id = ? AND symbol = ?;";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, proId);
            ps.setString(2, symbol);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("total_shares");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error in getCurrentSharesFromTransactions: " + e.getMessage());
        }
        return 0;
    }

    //Add a transaction record
    private int insertTransactionRow(Connection conn, int proId, String type, String symbol,
                                     int shares, BigDecimal price, BigDecimal cashChange) throws SQLException {

        String sql = "INSERT INTO transaction " +
                     "(pro_id, type, symbol, shares, price, time_stamp, cash_change) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                     "RETURNING trans_id;";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, proId);
            ps.setString(2, type.toUpperCase());
            ps.setString(3, symbol.toUpperCase());
            ps.setInt(4, shares);
            ps.setBigDecimal(5, price);
            ps.setTimestamp(6, Timestamp.from(Instant.now()));
            ps.setBigDecimal(7, cashChange);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("trans_id");
                }
            }
        }

        return -1;
    }

    //Update balance for cash account
    private boolean updateCashAccount(Connection conn, int proId, BigDecimal cashChange) throws SQLException {
        String sel = "SELECT ca_id FROM portfolios WHERE pro_id = ?;";
        Integer caId = null;

        try (PreparedStatement ps = conn.prepareStatement(sel)) {
            ps.setInt(1, proId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    caId = rs.getInt("ca_id");
                }
            }
        }

        if (caId == null) {
            System.out.println("No cash account found for portfolio " + proId);
            return false;
        }

        String upd = "UPDATE cash_account SET balance = balance + ? WHERE ca_id = ?;";
        try (PreparedStatement ps = conn.prepareStatement(upd)) {
            ps.setBigDecimal(1, cashChange);
            ps.setInt(2, caId);
            int rows = ps.executeUpdate();
            return rows == 1;
        }
    }

    //Update the holdings from transactions
    private boolean refreshHoldingFromTransactions(Connection conn, int proId, String symbol) throws SQLException {
        int totalShares = getCurrentSharesFromTransactions(conn, proId, symbol);

        if (totalShares <= 0) {
            String del = "DELETE FROM stock_holdings WHERE pro_id = ? AND symbol = ?;";
            try (PreparedStatement ps = conn.prepareStatement(del)) {
                ps.setInt(1, proId);
                ps.setString(2, symbol);
                ps.executeUpdate();
            }
            return true;
        }

        String upd = "UPDATE stock_holdings SET shares = ? WHERE pro_id = ? AND symbol = ?;";
        try (PreparedStatement ps = conn.prepareStatement(upd)) {
            ps.setInt(1, totalShares);
            ps.setInt(2, proId);
            ps.setString(3, symbol);
            int rows = ps.executeUpdate();
            if (rows == 1) {
                return true;
            }
        }

        String ins = "INSERT INTO stock_holdings (pro_id, symbol, shares) VALUES (?, ?, ?);";
        try (PreparedStatement ps = conn.prepareStatement(ins)) {
            ps.setInt(1, proId);
            ps.setString(2, symbol);
            ps.setInt(3, totalShares);
            int rows = ps.executeUpdate();
            return rows == 1;
        }
    }
}