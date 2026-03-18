package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.time.LocalDate;
import java.util.*;

public class PortfolioStatsManager {

    //Print statistics for current portfolio
    public void printStatsForPortfolio(int proId, LocalDate start, LocalDate end) throws SQLException {
        Map<String, double[]> returnsMap = loadReturnsForPortfolio(proId, start, end);

        if (returnsMap.isEmpty()) {
            System.out.println("No price/return data for this portfolio in the given interval.");
            return;
        }

        int minLen = Integer.MAX_VALUE;
        for (double[] arr : returnsMap.values()) {
            if (arr.length < minLen) {
                minLen = arr.length;
            }
        }
        if (minLen < 1) {
            System.out.println("Not enough return observations to compute statistics.");
            return;
        }

        double[] marketReturns = new double[minLen];
        Arrays.fill(marketReturns, 0.0);

        int stockCount = returnsMap.size();
        for (double[] arr : returnsMap.values()) {
            for (int i = 0; i < minLen; i++) {
                marketReturns[i] += arr[i];
            }
        }
        for (int i = 0; i < minLen; i++) {
            marketReturns[i] /= stockCount;
        }

        double marketMean = mean(marketReturns);
        double marketVar = variance(marketReturns, marketMean);

        System.out.printf("%-8s %-12s %-12s %-12s %-12s%n",
                "Symbol", "AvgReturn", "StdDev", "CV", "Beta");

        for (Map.Entry<String, double[]> e : returnsMap.entrySet()) {
            String symbol = e.getKey();
            double[] r = e.getValue();
            int len = Math.min(minLen, r.length);
            if (len < 2) {
                System.out.printf("%-8s %-12s %-12s %-12s %-12s%n",
                        symbol, "N/A", "N/A", "N/A", "N/A");
                continue;
            }

            double[] rAligned = Arrays.copyOf(r, len);
            double[] mAligned = Arrays.copyOf(marketReturns, len);

            double mean = mean(rAligned);
            double var = variance(rAligned, mean);
            double std = Math.sqrt(Math.max(var, 0.0));
            double cv;
            if (Math.abs(mean) < 1e-12) {
                cv = Double.NaN;
            } else {
                cv = std / Math.abs(mean);
            }

            double cov = covariance(rAligned, mAligned, mean, marketMean);
            double beta;
            if (marketVar < 1e-12) {
                beta = Double.NaN;
            } else {
                beta = cov / marketVar;
            }

            System.out.printf("%-8s %-12.6f %-12.6f %-12.6f %-12.6f%n",
                    symbol, mean, std, cv, beta);
        }
    }

    //Print Cov and Cor Matrix
    public void printCovCorrMatrixForPortfolio(int proId, LocalDate start, LocalDate end) throws SQLException {
        Map<String, double[]> returnsMap = loadReturnsForPortfolio(proId, start, end);

        if (returnsMap.isEmpty()) {
            System.out.println("No return data for covariance/correlation matrix.");
            return;
        }

        List<String> symbols = new ArrayList<>(returnsMap.keySet());
        Collections.sort(symbols);

        int n = symbols.size();

        int minLen = Integer.MAX_VALUE;
        for (String s : symbols) {
            double[] arr = returnsMap.get(s);
            if (arr.length < minLen) {
                minLen = arr.length;
            }
        }
        if (minLen < 2) {
            System.out.println("Not enough return observations to compute covariance/correlation.");
            return;
        }

        double[][] R = new double[n][minLen];
        double[] means = new double[n];
        for (int i = 0; i < n; i++) {
            double[] arr = returnsMap.get(symbols.get(i));
            double[] r = Arrays.copyOf(arr, minLen);
            R[i] = r;
            means[i] = mean(r);
        }

        double[][] cov = new double[n][n];
        double[][] corr = new double[n][n];
        double[] vars = new double[n];
        double[] stds = new double[n];

        for (int i = 0; i < n; i++) {
            vars[i] = variance(R[i], means[i]);
            stds[i] = Math.sqrt(Math.max(vars[i], 0.0));
        }

        for (int i = 0; i < n; i++) {
            for (int j = i; j < n; j++) {
                double c = covariance(R[i], R[j], means[i], means[j]);
                cov[i][j] = c;
                cov[j][i] = c;

                double denom = stds[i] * stds[j];
                double corrVal;
                if (denom < 1e-12) {
                    corrVal = Double.NaN;
                } else {
                    corrVal = c / denom;
                }
                corr[i][j] = corrVal;
                corr[j][i] = corrVal;
            }
        }

        System.out.println("Covariance matrix (rows/cols are symbols in same order):");
        printMatrix(symbols, cov);

        System.out.println();
        System.out.println("Correlation matrix:");
        printMatrix(symbols, corr);
    }

    private Map<String, double[]> loadReturnsForPortfolio(int proId, LocalDate start, LocalDate end) throws SQLException {
        Map<String, double[]> result = new LinkedHashMap<>();

        try (Connection conn = DatabaseConnection.getConnection()) {
            List<String> symbols = new ArrayList<>();
            String sqlSymbols =
                    "SELECT DISTINCT symbol " +
                    "FROM stock_holdings " +
                    "WHERE pro_id = ? " +
                    "ORDER BY symbol";
            try (PreparedStatement ps = conn.prepareStatement(sqlSymbols)) {
                ps.setInt(1, proId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String sym = rs.getString("symbol");
                        if (sym != null && !sym.isEmpty()) {
                            symbols.add(sym);
                        }
                    }
                }
            }

            if (symbols.isEmpty()) {
                return result;
            }

            String sqlPrices =
                    "SELECT time_stamp, close " +
                    "FROM (" +
                    "   SELECT time_stamp, close, symbol FROM stock_daily " +
                    "   UNION ALL " +
                    "   SELECT time_stamp, close, symbol FROM stock_added_by_user" +
                    ") AS s " +
                    "WHERE symbol = ? AND time_stamp BETWEEN ? AND ? " +
                    "ORDER BY time_stamp";

            for (String sym : symbols) {
                Map<LocalDate, Double> priceByDate = new TreeMap<>();
                try (PreparedStatement ps = conn.prepareStatement(sqlPrices)) {
                    ps.setString(1, sym);
                    ps.setDate(2, Date.valueOf(start));
                    ps.setDate(3, Date.valueOf(end));
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            LocalDate d = rs.getDate("time_stamp").toLocalDate();
                            double close = rs.getDouble("close");
                            // 若同一天有多条数据，后面的覆盖前面的
                            priceByDate.put(d, close);
                        }
                    }
                }

                if (priceByDate.size() < 2) {
                    continue;
                }

                List<Double> returns = new ArrayList<>();
                Double prevPrice = null;
                for (Map.Entry<LocalDate, Double> e : priceByDate.entrySet()) {
                    double p = e.getValue();
                    if (prevPrice != null && prevPrice > 0.0) {
                        double r = (p - prevPrice) / prevPrice;
                        returns.add(r);
                    }
                    prevPrice = p;
                }

                if (!returns.isEmpty()) {
                    double[] arr = new double[returns.size()];
                    for (int i = 0; i < returns.size(); i++) {
                        arr[i] = returns.get(i);
                    }
                    result.put(sym, arr);
                }
            }
        }

        return result;
    }

    private double mean(double[] x) {
        if (x == null || x.length == 0) return Double.NaN;
        double sum = 0.0;
        for (double v : x) sum += v;
        return sum / x.length;
    }

    private double variance(double[] x, double mean) {
        if (x == null || x.length < 2) return Double.NaN;
        double sumSq = 0.0;
        for (double v : x) {
            double diff = v - mean;
            sumSq += diff * diff;
        }
        return sumSq / (x.length - 1);
    }

    private double covariance(double[] x, double[] y, double meanX, double meanY) {
        int n = Math.min(x.length, y.length);
        if (n < 2) return Double.NaN;
        double sum = 0.0;
        for (int i = 0; i < n; i++) {
            sum += (x[i] - meanX) * (y[i] - meanY);
        }
        return sum / (n - 1);
    }

    private void printMatrix(List<String> symbols, double[][] m) {
        int n = symbols.size();
        System.out.print(String.format("%-8s", ""));
        for (int j = 0; j < n; j++) {
            System.out.print(String.format("%-10s", symbols.get(j)));
        }
        System.out.println();
        for (int i = 0; i < n; i++) {
            System.out.print(String.format("%-8s", symbols.get(i)));
            for (int j = 0; j < n; j++) {
                double v = m[i][j];
                if (Double.isNaN(v)) {
                    System.out.print(String.format("%-10s", "NaN"));
                } else {
                    System.out.print(String.format("%-10.4f", v));
                }
            }
            System.out.println();
        }
    }
}