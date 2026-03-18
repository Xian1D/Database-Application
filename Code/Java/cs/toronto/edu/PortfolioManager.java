package cs.toronto.edu;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PortfolioManager {

    public static class SimpleHolding {
        public final String symbol;
        public final int shares;

        public SimpleHolding(String symbol, int shares) {
            this.symbol = symbol;
            this.shares = shares;
        }
    }

    public void showPortfolios(int userId) {
        listUserPortfolios(userId);
    }

    //Create a new portfolio
    public int createPortfolio(int userId, String name) {
        String sqlCreateCash =
            "INSERT INTO cash_account(balance, owner) VALUES (0, ?) RETURNING ca_id;";
        String sqlCreatePortfolio =
            "INSERT INTO portfolios(user_id, pro_name, ca_id) VALUES (?, ?, ?) RETURNING pro_id;";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            int caId;
            try (PreparedStatement ps = conn.prepareStatement(sqlCreateCash)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        System.out.println("Failed to create cash account.");
                        return -1;
                    }
                    caId = rs.getInt("ca_id");
                }
            }

            int proId;
            try (PreparedStatement ps = conn.prepareStatement(sqlCreatePortfolio)) {
                ps.setInt(1, userId);
                ps.setString(2, name);
                ps.setInt(3, caId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        System.out.println("Failed to create portfolio.");
                        return -1;
                    }
                    proId = rs.getInt("pro_id");
                }
            }

            conn.commit();
            System.out.println("Created portfolio '" + name + "' with pro_id=" + proId);
            return proId;
        } catch (SQLException e) {
            System.err.println("Error in createPortfolio: " + e.getMessage());
            return -1;
        }
    }

    //List all portfolios for current user
    public void listUserPortfolios(int userId) {
        String sql =
            "SELECT pro_id, pro_name, ca_id " +
            "FROM portfolios WHERE user_id = ? ORDER BY pro_id;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("=== Your Portfolios ===");
                boolean any = false;
                while (rs.next()) {
                    any = true;
                    int proId = rs.getInt("pro_id");
                    String name = rs.getString("pro_name");
                    int caId = rs.getInt("ca_id");
                    System.out.printf("pro_id=%d | name=%s | ca_id=%d%n",
                            proId, name, caId);
                }
                if (!any) {
                    System.out.println("(No portfolios yet.)");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error in listUserPortfolios: " + e.getMessage());
        }
    }

    //Deposit money to cash account
    public boolean depositCash(int proId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            System.out.println("Deposit amount must be positive.");
            return false;
        }

        String sql =
            "UPDATE cash_account ca " +
            "SET balance = balance + ? " +
            "FROM portfolios p " +
            "WHERE p.ca_id = ca.ca_id AND p.pro_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setBigDecimal(1, amount);
            ps.setInt(2, proId);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("Deposited " + amount + " into portfolio " + proId);
                return true;
            } else {
                System.out.println("Portfolio not found.");
                return false;
            }
        } catch (SQLException e) {
            System.err.println("Error in depositCash: " + e.getMessage());
            return false;
        }
    }

    //Withdraw money from cash account
    public boolean withdrawCash(int proId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            System.out.println("Withdraw amount must be positive.");
            return false;
        }

        String sqlGet =
            "SELECT ca.balance " +
            "FROM portfolios p JOIN cash_account ca ON p.ca_id = ca.ca_id " +
            "WHERE p.pro_id = ?;";
        String sqlUpdate =
            "UPDATE cash_account ca " +
            "SET balance = balance - ? " +
            "FROM portfolios p " +
            "WHERE p.ca_id = ca.ca_id AND p.pro_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            BigDecimal balance;
            try (PreparedStatement ps = conn.prepareStatement(sqlGet)) {
                ps.setInt(1, proId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        System.out.println("Portfolio not found.");
                        return false;
                    }
                    balance = rs.getBigDecimal("balance");
                }
            }

            if (balance.compareTo(amount) < 0) {
                conn.rollback();
                System.out.println("Insufficient cash. Current balance=" + balance);
                return false;
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                ps.setBigDecimal(1, amount);
                ps.setInt(2, proId);
                ps.executeUpdate();
            }

            conn.commit();
            System.out.println("Withdrew " + amount + " from portfolio " + proId);
            return true;
        } catch (SQLException e) {
            System.err.println("Error in withdrawCash: " + e.getMessage());
            return false;
        }
    }

    //Check current balance
    public BigDecimal getCashBalance(int proId) {
        String sql =
            "SELECT ca.balance " +
            "FROM portfolios p JOIN cash_account ca ON p.ca_id = ca.ca_id " +
            "WHERE p.pro_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, proId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("balance");
                } else {
                    System.out.println("Portfolio not found.");
                    return null;
                }
            }
        } catch (SQLException e) {
            System.err.println("Error in getCashBalance: " + e.getMessage());
            return null;
        }
    }

    public List<SimpleHolding> getHoldingsAsObjects(int proId) {
        String sql =
            "SELECT symbol, shares " +
            "FROM stock_holdings " +
            "WHERE pro_id = ? " +
            "ORDER BY symbol;";

        List<SimpleHolding> list = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, proId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String symbol = rs.getString("symbol");
                    int shares = rs.getInt("shares");
                    list.add(new SimpleHolding(symbol, shares));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error in getHoldingsAsObjects: " + e.getMessage());
        }

        return list;
    }

    public List<String[]> getHoldings(int proId) {
        List<SimpleHolding> objs = getHoldingsAsObjects(proId);
        List<String[]> result = new ArrayList<>();
        for (SimpleHolding h : objs) {
            result.add(new String[]{ h.symbol, String.valueOf(h.shares) });
        }
        return result;
    }

   // Showing a summary for portfolio
    public void showPortfolioSummary(int proId) {
        String sqlPortfolio =
            "SELECT pro_id, pro_name, ca.ca_id, ca.balance " +
            "FROM portfolios p " +
            "JOIN cash_account ca ON p.ca_id = ca.ca_id " +
            "WHERE p.pro_id = ?;";

        String sqlLastClose =
            "SELECT close FROM (" +
            "  SELECT time_stamp, close, symbol FROM stock_daily " +
            "  UNION ALL " +
            "  SELECT time_stamp, close, symbol FROM stock_added_by_user" +
            ") AS all_data " +
            "WHERE symbol = ? " +
            "ORDER BY time_stamp DESC " +
            "LIMIT 1;";

        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement psPort = conn.prepareStatement(sqlPortfolio);
            PreparedStatement psPrice = conn.prepareStatement(sqlLastClose)) {

            psPort.setInt(1, proId);
            try (ResultSet rsPort = psPort.executeQuery()) {
                if (!rsPort.next()) {
                    System.out.println("Portfolio not found.");
                    return;
                }
                String name = rsPort.getString("pro_name");
                BigDecimal cash = rsPort.getBigDecimal("balance");

                System.out.println("\n=== Portfolio Summary ===");
                System.out.println("pro_id   : " + proId);
                System.out.println("name     : " + name);
                System.out.println("cash     : " + cash);

                List<SimpleHolding> holdings = getHoldingsAsObjects(proId);
                System.out.println("\nHoldings:");
                System.out.println("Symbol  Shares  LastClose  MarketValue");

                BigDecimal totalStockValue = BigDecimal.ZERO;

                for (SimpleHolding h : holdings) {
                    psPrice.setString(1, h.symbol);
                    BigDecimal lastClose = BigDecimal.ZERO;
                    try (ResultSet rsPrice = psPrice.executeQuery()) {
                        if (rsPrice.next()) {
                            lastClose = rsPrice.getBigDecimal("close");
                        }
                    }
                    BigDecimal mv = lastClose.multiply(BigDecimal.valueOf(h.shares));
                    totalStockValue = totalStockValue.add(mv);

                    System.out.printf("%-7s %-7d %-9s %-11s%n",
                            h.symbol, h.shares, lastClose, mv);
                }

                System.out.println("\nTotal stock market value : " + totalStockValue);
                System.out.println("Total portfolio value    : " +
                        cash.add(totalStockValue) + " (cash + stocks)");

                // ===== ASCII VISUALIZATION =====
                System.out.println("\n--- ASCII Allocation Chart (by shares) ---");

                int totalShares = 0;
                for (SimpleHolding h : holdings) {
                    totalShares += h.shares;
                }

                if (totalShares == 0) {
                    System.out.println("(No holdings to visualize.)");
                } else {
                    for (SimpleHolding h : holdings) {
                        double percent = (h.shares * 100.0) / totalShares;
                        printBar(h.symbol, percent);
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in showPortfolioSummary: " + e.getMessage());
        }
    }



    //Delete portfolio
    public boolean deletePortfolio(int userId, int proId) {
        String checkSql = "SELECT user_id, ca_id FROM Portfolios WHERE pro_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement psCheck = conn.prepareStatement(checkSql)) {

            psCheck.setInt(1, proId);

            int owner = -1;
            int caId = -1;

            try (ResultSet rs = psCheck.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("Portfolio does not exist.");
                    return false;
                }
                owner = rs.getInt("user_id");
                caId = rs.getInt("ca_id");
            }

            if (owner != userId) {
                System.out.println("You do not own this portfolio.");
                return false;
            }

            conn.setAutoCommit(false);

            try {
                try (PreparedStatement psH = conn.prepareStatement(
                        "DELETE FROM Stock_holdings WHERE pro_id = ?")) {
                    psH.setInt(1, proId);
                    psH.executeUpdate();
                }

                try (PreparedStatement psT = conn.prepareStatement(
                        "DELETE FROM Transaction WHERE pro_id = ?")) {
                    psT.setInt(1, proId);
                    psT.executeUpdate();
                }

                try (PreparedStatement psP = conn.prepareStatement(
                        "DELETE FROM Portfolios WHERE pro_id = ?")) {
                    psP.setInt(1, proId);
                    psP.executeUpdate();
                }

                try (PreparedStatement psC = conn.prepareStatement(
                        "DELETE FROM Cash_account WHERE ca_id = ?")) {
                    psC.setInt(1, caId);
                    psC.executeUpdate();
                }

                conn.commit();
                System.out.println("Portfolio " + proId + " deleted successfully.");
                return true;

            } catch (SQLException e) {
                conn.rollback();
                System.err.println("Error deleting portfolio: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.err.println("Error: " + e.getMessage());
            return false;
        }
    }







    //Transfer money between different cash account
    public boolean transferCash(int userId, int fromProId, int toProId, double amount) {
        if (fromProId == toProId) {
            System.out.println("Cannot transfer to the same portfolio.");
            return false;
        }

        if (amount <= 0) {
            System.out.println("Amount must be positive.");
            return false;
        }

        String sqlCheckOwner =
                "SELECT pro_id, ca_id FROM Portfolios WHERE user_id = ? AND pro_id IN (?, ?);";

        int fromCaId = -1;
        int toCaId = -1;

        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(sqlCheckOwner)) {

            ps.setInt(1, userId);
            ps.setInt(2, fromProId);
            ps.setInt(3, toProId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int pid = rs.getInt("pro_id");
                    int ca = rs.getInt("ca_id");

                    if (pid == fromProId) fromCaId = ca;
                    if (pid == toProId) toCaId = ca;
                }
            }

            if (fromCaId == -1 || toCaId == -1) {
                System.out.println("You must own BOTH portfolios.");
                return false;
            }

            String sqlBalance = "SELECT balance FROM Cash_account WHERE ca_id = ?;";
            double fromBalance = 0;

            try (PreparedStatement psBal = conn.prepareStatement(sqlBalance)) {
                psBal.setInt(1, fromCaId);
                try (ResultSet rs = psBal.executeQuery()) {
                    if (rs.next()) {
                        fromBalance = rs.getDouble("balance");
                    }
                }
            }

            if (fromBalance < amount) {
                System.out.println("Insufficient funds in source portfolio.");
                return false;
            }

            conn.setAutoCommit(false);

            String sqlUpdate = "UPDATE Cash_account SET balance = balance + ? WHERE ca_id = ?;";

            try (PreparedStatement psUpd = conn.prepareStatement(sqlUpdate)) {

                psUpd.setDouble(1, -amount);
                psUpd.setInt(2, fromCaId);
                psUpd.executeUpdate();

                psUpd.setDouble(1, amount);
                psUpd.setInt(2, toCaId);
                psUpd.executeUpdate();

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }

            System.out.printf("Transferred %.2f from portfolio %d → portfolio %d.\n",
                    amount, fromProId, toProId);
            return true;

        } catch (SQLException e) {
            System.err.println("Error in transferCash: " + e.getMessage());
            return false;
        }
    }





    private void printBar(String label, double percent) {
        int barLength = (int) Math.round(percent / 2.0); 
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < barLength; i++) {
            bar.append('#');
        }
        System.out.printf("%-10s | %-30s | %5.1f%%%n",
                label, bar.toString(), percent);
    }

        

}