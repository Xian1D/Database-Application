package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;

public class StockDataManager {

    //Add stock
    public void addStockAndDaily(
            String symbol,
            String companyName,
            Date date,
            double open,
            double high,
            double low,
            double close,
            int volume
    ) {
        if (symbol == null || symbol.isEmpty()) {
            System.out.println("Symbol cannot be empty.");
            return;
        }
        if (companyName == null || companyName.isEmpty()) {
            System.out.println("Company name cannot be empty.");
            return;
        }
        if (date == null) {
            System.out.println("Date cannot be null.");
            return;
        }

        String upsertStockSql =
                "INSERT INTO stock(symbol, company_name) " +
                "VALUES(?, ?) " +
                "ON CONFLICT (symbol) DO UPDATE " +
                "SET company_name = EXCLUDED.company_name;";

        String upsertDailySql =
                "INSERT INTO stock_added_by_user(symbol, time_stamp, open, high, low, close, volume) " +
                "VALUES(?, ?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT (symbol, time_stamp) DO UPDATE SET " +
                "open = EXCLUDED.open, " +
                "high = EXCLUDED.high, " +
                "low = EXCLUDED.low, " +
                "close = EXCLUDED.close, " +
                "volume = EXCLUDED.volume;";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(upsertStockSql)) {
                ps.setString(1, symbol);
                ps.setString(2, companyName);
                ps.executeUpdate();
            }

            try (PreparedStatement ps2 = conn.prepareStatement(upsertDailySql)) {
                ps2.setString(1, symbol);
                ps2.setDate(2, date);
                ps2.setDouble(3, open);
                ps2.setDouble(4, high);
                ps2.setDouble(5, low);
                ps2.setDouble(6, close);
                ps2.setInt(7, volume);
                ps2.executeUpdate();
            }

            conn.commit();
            System.out.println("Stock & daily info saved for symbol=" + symbol + ", date=" + date);

        } catch (SQLException e) {
            System.err.println("Error in addStockAndDaily: " + e.getMessage());
        }
    }

    //Delete daily information added by user for stock
    public void deleteUserDaily(String symbol, Date date) {
        String sql = "DELETE FROM stock_added_by_user WHERE symbol = ? AND time_stamp = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, symbol);
            ps.setDate(2, date);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                System.out.println("Deleted " + affected + " user daily row(s) for " + symbol + " at " + date);
            } else {
                System.out.println("No user daily row found for " + symbol + " at " + date);
            }

        } catch (SQLException e) {
            System.err.println("Error in deleteUserDaily: " + e.getMessage());
        }
    }

    //Delete stock
    public void deleteStock(String symbol) {
        String deleteUserDailySql = "DELETE FROM stock_added_by_user WHERE symbol = ?;";
        String deleteStockSql     = "DELETE FROM stock WHERE symbol = ?;";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement ps1 = conn.prepareStatement(deleteUserDailySql)) {
                ps1.setString(1, symbol);
                ps1.executeUpdate();
            }

            int affectedStock;
            try (PreparedStatement ps2 = conn.prepareStatement(deleteStockSql)) {
                ps2.setString(1, symbol);
                affectedStock = ps2.executeUpdate();
            }

            conn.commit();

            if (affectedStock > 0) {
                System.out.println("Stock " + symbol + " deleted (and its user-added daily rows).");
            } else {
                System.out.println("No such stock symbol found in stock table: " + symbol);
            }

        } catch (SQLException e) {
            System.err.println("Error in deleteStock: " + e.getMessage());
        }
    }

    //Showing infomations for a stock
    public void viewStock(String symbol) {
        if (symbol == null || symbol.isEmpty()) {
            System.out.println("Symbol cannot be empty.");
            return;
        }

        String stockSql =
                "SELECT symbol, company_name FROM stock WHERE symbol = ?;";

        String dailySql =
                "SELECT time_stamp, open, high, low, close, volume " +
                "FROM stock_daily " +
                "WHERE symbol = ? " +
                "ORDER BY time_stamp DESC " +
                "LIMIT 5;";

        String userDailySql =
                "SELECT time_stamp, open, high, low, close, volume " +
                "FROM stock_added_by_user " +
                "WHERE symbol = ? " +
                "ORDER BY time_stamp DESC " +
                "LIMIT 5;";

        try (Connection conn = DatabaseConnection.getConnection()) {

            try (PreparedStatement ps = conn.prepareStatement(stockSql)) {
                ps.setString(1, symbol);
                try (ResultSet rs = ps.executeQuery()) {
                    System.out.println("\n=== Stock Basic Info ===");
                    if (rs.next()) {
                        String sym = rs.getString("symbol");
                        String name = rs.getString("company_name");
                        System.out.println("symbol       : " + sym);
                        System.out.println("company_name : " + name);
                    } else {
                        System.out.println("No basic info for symbol: " + symbol);
                    }
                }
            }

            try (PreparedStatement ps2 = conn.prepareStatement(dailySql)) {
                ps2.setString(1, symbol);
                try (ResultSet rs2 = ps2.executeQuery()) {
                    System.out.println("\n=== Recent historical data from stock_daily ===");
                    boolean any = false;
                    while (rs2.next()) {
                        any = true;
                        System.out.println(
                            rs2.getDate("time_stamp") +
                            " | O=" + rs2.getDouble("open") +
                            " H=" + rs2.getDouble("high") +
                            " L=" + rs2.getDouble("low") +
                            " C=" + rs2.getDouble("close") +
                            " V=" + rs2.getInt("volume")
                        );
                    }
                    if (!any) {
                        System.out.println("No rows in stock_daily for this symbol (or not imported).");
                    }
                }
            }

            try (PreparedStatement ps3 = conn.prepareStatement(userDailySql)) {
                ps3.setString(1, symbol);
                try (ResultSet rs3 = ps3.executeQuery()) {
                    System.out.println("\n=== Recent user-added data from stock_added_by_user ===");
                    boolean any = false;
                    while (rs3.next()) {
                        any = true;
                        System.out.println(
                            rs3.getDate("time_stamp") +
                            " | O=" + rs3.getDouble("open") +
                            " H=" + rs3.getDouble("high") +
                            " L=" + rs3.getDouble("low") +
                            " C=" + rs3.getDouble("close") +
                            " V=" + rs3.getInt("volume")
                        );
                    }
                    if (!any) {
                        System.out.println("No user-added rows for this symbol yet.");
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in viewStock: " + e.getMessage());
        }
    }

    //Update stock info, mainly company name
    public void updateCompanyName(String symbol, String newName) {
        if (symbol == null || symbol.isEmpty()) {
            System.out.println("Symbol cannot be empty.");
            return;
        }
        if (newName == null || newName.isEmpty()) {
            System.out.println("New company name cannot be empty.");
            return;
        }

        String sql = "UPDATE stock SET company_name = ? WHERE symbol = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, newName);
            ps.setString(2, symbol);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                System.out.println("Company name updated for " + symbol);
            } else {
                System.out.println("No such symbol in stock table: " + symbol);
            }

        } catch (SQLException e) {
            System.err.println("Error in updateCompanyName: " + e.getMessage());
        }
    }

    //View all stocks
    public void viewAllStocks() {
        String sql = "SELECT symbol, company_name FROM stock ORDER BY symbol;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n=== All stocks in stock table ===");
            boolean any = false;
            while (rs.next()) {
                any = true;
                String symbol = rs.getString("symbol");
                String name = rs.getString("company_name");
                System.out.println(symbol + " : " + name);
            }
            if (!any) {
                System.out.println("No stocks found.");
            }

        } catch (SQLException e) {
            System.err.println("Error in viewAllStocks: " + e.getMessage());
        }
    }
}