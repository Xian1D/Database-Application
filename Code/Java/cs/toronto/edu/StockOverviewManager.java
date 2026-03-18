package cs.toronto.edu;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class StockOverviewManager {

    //Show latest price for all stocks
    public void showLatestForAllSymbols() {
        String sql =
            "WITH all_prices AS ( " +
            "   SELECT symbol, time_stamp, close FROM Stock_daily " +
            "   UNION ALL " +
            "   SELECT symbol, time_stamp, close FROM Stock_added_by_user " +
            "), latest AS ( " +
            "   SELECT DISTINCT ON (symbol) symbol, time_stamp, close " +
            "   FROM all_prices " +
            "   ORDER BY symbol, time_stamp DESC " +
            ") " +
            "SELECT symbol, time_stamp, close " +
            "FROM latest " +
            "ORDER BY symbol";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("=== Latest price for ALL symbols ===");
            System.out.printf("%-8s %-12s %-10s%n", "SYMBOL", "DATE", "CLOSE");
            System.out.println("----------------------------------------");

            boolean any = false;
            while (rs.next()) {
                any = true;
                String symbol = rs.getString("symbol");
                Date d = rs.getDate("time_stamp");
                double close = rs.getDouble("close");

                System.out.printf("%-8s %-12s %-10.4f%n",
                        symbol,
                        (d != null ? d.toString() : "NULL"),
                        close);
            }

            if (!any) {
                System.out.println("(No price data in database yet.)");
            }

        } catch (SQLException e) {
            System.err.println("Error in showLatestForAllSymbols: " + e.getMessage());
        }
    }

    //Show all daily prices for symbol in some time interval
    public void showHistoryForAllSymbols(LocalDate start, LocalDate end) {
        String sql =
            "WITH all_prices AS ( " +
            "   SELECT symbol, time_stamp, close FROM Stock_daily " +
            "   UNION ALL " +
            "   SELECT symbol, time_stamp, close FROM Stock_added_by_user " +
            ") " +
            "SELECT symbol, time_stamp, close " +
            "FROM all_prices " +
            "WHERE time_stamp BETWEEN ? AND ? " +
            "ORDER BY symbol, time_stamp";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(start));
            ps.setDate(2, Date.valueOf(end));

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("=== Historical prices for ALL symbols ===");
                System.out.printf("%-8s %-12s %-10s%n", "SYMBOL", "DATE", "CLOSE");
                System.out.println("----------------------------------------");

                boolean any = false;
                while (rs.next()) {
                    any = true;
                    String symbol = rs.getString("symbol");
                    Date d = rs.getDate("time_stamp");
                    double close = rs.getDouble("close");

                    System.out.printf("%-8s %-12s %-10.4f%n",
                            symbol,
                            (d != null ? d.toString() : "NULL"),
                            close);
                }

                if (!any) {
                    System.out.println("(No price data in given interval.)");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in showHistoryForAllSymbols: " + e.getMessage());
        }
    }
}