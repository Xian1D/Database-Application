package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class StockHistoryManager {

    //Print history infomation for stock
    public void printHistory(String symbol, LocalDate startDate, LocalDate endDate) {

        if (symbol == null || symbol.isEmpty()) {
            System.out.println("Symbol cannot be empty.");
            return;
        }
        if (startDate == null || endDate == null) {
            System.out.println("Start / end date cannot be null.");
            return;
        }
        if (endDate.isBefore(startDate)) {
            System.out.println("End date cannot be before start date.");
            return;
        }

        String sql =
            "SELECT time_stamp, close " +
            "FROM (" +
            "   SELECT time_stamp, close, symbol FROM stock_daily " +
            "   UNION ALL " +
            "   SELECT time_stamp, close, symbol FROM stock_added_by_user" +
            ") AS all_data " +
            "WHERE symbol = ? AND time_stamp BETWEEN ? AND ? " +
            "ORDER BY time_stamp;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, symbol);
            ps.setObject(2, startDate);
            ps.setObject(3, endDate);

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\n=== Historical Prices for " + symbol + " ===");
                System.out.println("date        | close");
                System.out.println("------------+----------");

                boolean any = false;

                while (rs.next()) {
                    LocalDate date = rs.getObject("time_stamp", LocalDate.class);
                    double close = rs.getDouble("close");
                    any = true;
                    System.out.printf("%s | %.4f%n", date, close);
                }

                if (!any) {
                    System.out.println("(No price data for this symbol in the given interval.)");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in printHistory: " + e.getMessage());
        }
    }
}