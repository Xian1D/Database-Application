package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * 简单“未来价格预测”管理器：
 * - 从数据库读取某个 symbol 的历史收盘价（stock_daily + stock_added_by_user）
 * - 根据平均日收益率做一个非常简单的预测
 * - 在命令行里打印“未来几天的预测 + 星号小图”
 *
 * 注意：只是为了满足 project 要求，不追求预测准确度。
 */
public class ForecastManager {

    private final PortfolioManager portfolioManager = new PortfolioManager();

    //Predicting the future prices
    public void showFuturePricesForHoldingInteractive(int portfolioId, Scanner in) {

        List<String[]> holdings = portfolioManager.getHoldings(portfolioId);
        if (holdings == null || holdings.isEmpty()) {
            System.out.println("No holdings for this portfolio. Buy some stocks first.");
            return;
        }

        System.out.println();
        System.out.println("=== Current Holdings for portfolio " + portfolioId + " ===");
        for (int i = 0; i < holdings.size(); i++) {
            String[] h = holdings.get(i);
            String symbol = h[0];
            int shares = 0;
            try {
                shares = Integer.parseInt(h[1]);
            } catch (NumberFormatException e) {}
            System.out.printf("%d) %s  (shares=%d)%n", i + 1, symbol, shares);
        }
        System.out.println("0) Cancel");

        System.out.print("Select a stock by number (or 0 to cancel): ");
        int choice;
        try {
            choice = Integer.parseInt(in.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Invalid input. Cancelled.");
            return;
        }

        if (choice == 0) {
            System.out.println("Cancelled.");
            return;
        }
        if (choice < 1 || choice > holdings.size()) {
            System.out.println("Invalid choice.");
            return;
        }

        String symbol = holdings.get(choice - 1)[0];

        System.out.println();
        System.out.println("Select future prediction horizon:");
        System.out.println("1. 7 days");
        System.out.println("2. 30 days");
        System.out.println("3. 90 days");
        System.out.println("4. Custom days (1-365)");
        System.out.print("Choose [1-4]: ");

        int horizonDays;
        try {
            int mode = Integer.parseInt(in.nextLine().trim());
            switch (mode) {
                case 1:
                    horizonDays = 7;
                    break;
                case 2:
                    horizonDays = 30;
                    break;
                case 3:
                    horizonDays = 90;
                    break;
                case 4:
                    System.out.print("Enter number of future days (1-365): ");
                    horizonDays = Integer.parseInt(in.nextLine().trim());
                    if (horizonDays < 1 || horizonDays > 365) {
                        System.out.println("Days out of range. Cancelled.");
                        return;
                    }
                    break;
                default:
                    System.out.println("Invalid choice. Cancelled.");
                    return;
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid input. Cancelled.");
            return;
        }

        System.out.println();
        predictAndPrint(symbol, horizonDays);
    }

    //Based on symbol's history, use it to predict and print the table
    private void predictAndPrint(String symbol, int days) {
        List<LocalDate> dates = new ArrayList<LocalDate>();
        List<Double> closes = new ArrayList<Double>();

        String sql =
                "SELECT time_stamp AS d, close " +
                "FROM stock_daily " +
                "WHERE symbol = ? " +
                "UNION ALL " +
                "SELECT time_stamp AS d, close " +
                "FROM stock_added_by_user " +
                "WHERE symbol = ? " +
                "ORDER BY d;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, symbol);
            ps.setString(2, symbol);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate d = rs.getDate("d").toLocalDate();
                    double c = rs.getDouble("close");
                    dates.add(d);
                    closes.add(c);
                }
            }

        } catch (SQLException e) {
            System.err.println("Error reading history for " + symbol + ": " + e.getMessage());
            return;
        }

        if (closes.size() < 2) {
            System.out.println("Not enough historical data to predict future prices for " + symbol + ".");
            return;
        }

        double sumReturn = 0.0;
        int countReturn = 0;
        for (int i = 1; i < closes.size(); i++) {
            double prev = closes.get(i - 1);
            double curr = closes.get(i);
            if (prev > 0.0) {
                double r = curr / prev - 1.0;
                sumReturn += r;
                countReturn++;
            }
        }

        if (countReturn == 0) {
            System.out.println("Cannot compute returns for " + symbol + ".");
            return;
        }

        double avgReturn = sumReturn / countReturn;
        double lastClose = closes.get(closes.size() - 1);
        LocalDate lastDate = dates.get(dates.size() - 1);

        List<LocalDate> futureDates = new ArrayList<LocalDate>();
        List<Double> futurePrices = new ArrayList<Double>();

        double price = lastClose;
        for (int i = 0; i < days; i++) {
            price = price * (1.0 + avgReturn);
            LocalDate d = lastDate.plusDays(i + 1);
            futureDates.add(d);
            futurePrices.add(price);
        }

        double min = futurePrices.get(0);
        double max = futurePrices.get(0);
        for (int i = 1; i < futurePrices.size(); i++) {
            double v = futurePrices.get(i);
            if (v < min) min = v;
            if (v > max) max = v;
        }
        double range = max - min;
        int maxStars = 40;

        System.out.println("=== Future Price Prediction for " + symbol + " ===");
        System.out.println("Using simple average daily return model.");
        System.out.println("date        | predicted_close | chart");
        System.out.println("------------+-----------------+------------------------------------------");

        for (int i = 0; i < futureDates.size(); i++) {
            LocalDate d = futureDates.get(i);
            double v = futurePrices.get(i);

            int stars = 0;
            if (range > 0.0) {
                stars = (int) Math.round((v - min) / range * maxStars);
            }
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < stars; k++) {
                sb.append('*');
            }

            System.out.printf("%s | %15.4f | %s%n", d.toString(), v, sb.toString());
        }
    }
}