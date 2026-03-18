package cs.toronto.edu;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StockListStatsManager {

    //Print statistics infomation for stock list
    public void printStatsForStockList(int slId, LocalDate startDate, LocalDate endDate) {
        List<String> symbols = getSymbolsForStockList(slId);
        if (symbols.isEmpty()) {
            System.out.println("This stock list has no items.");
            return;
        }

        System.out.println("=== Stock List Statistics (sl_id=" + slId + ") ===");
        System.out.println("Time range: " + startDate + " ~ " + endDate);
        System.out.println();

        String inClause = buildInClause(symbols.size()); // (?, ?, ?)

        String sql =
            "WITH base_prices AS ( " +
            "    SELECT symbol, time_stamp::date AS time_stamp, close " +
            "    FROM ( " +
            "        SELECT symbol, time_stamp, close FROM Stock_daily " +
            "        UNION ALL " +
            "        SELECT symbol, time_stamp, close FROM Stock_added_by_user " +
            "    ) allp " +
            "    WHERE symbol IN (" + inClause + ") " +
            "      AND time_stamp BETWEEN ? AND ? " +
            "), sorted AS ( " +
            "    SELECT symbol, time_stamp, close, " +
            "           LAG(close) OVER (PARTITION BY symbol ORDER BY time_stamp) AS prev_close " +
            "    FROM base_prices " +
            "), returns AS ( " +
            "    SELECT symbol, time_stamp, " +
            "           CASE WHEN prev_close IS NULL OR prev_close = 0 THEN NULL " +
            "                ELSE (close - prev_close) / prev_close END AS ret " +
            "    FROM sorted " +
            "    WHERE prev_close IS NOT NULL AND prev_close <> 0 " +
            "), stats AS ( " +
            "    SELECT symbol, AVG(ret) AS avg_ret, STDDEV_SAMP(ret) AS std_ret " +
            "    FROM returns " +
            "    GROUP BY symbol " +
            "), mkt AS ( " +
            "    SELECT time_stamp, AVG(ret) AS mkt_ret " +
            "    FROM returns " +
            "    GROUP BY time_stamp " +
            "), joined AS ( " +
            "    SELECT r.symbol, r.ret, m.mkt_ret " +
            "    FROM returns r " +
            "    JOIN mkt m USING (time_stamp) " +
            "), beta AS ( " +
            "    SELECT symbol, " +
            "           CASE WHEN VAR_SAMP(mkt_ret) = 0 THEN NULL " +
            "                ELSE COVAR_SAMP(ret, mkt_ret) / VAR_SAMP(mkt_ret) END AS beta " +
            "    FROM joined " +
            "    GROUP BY symbol " +
            ") " +
            "SELECT s.symbol, s.avg_ret, s.std_ret, " +
            "       CASE WHEN s.avg_ret = 0 OR s.avg_ret IS NULL THEN NULL " +
            "            ELSE s.std_ret / s.avg_ret END AS cv, " +
            "       b.beta " +
            "FROM stats s " +
            "LEFT JOIN beta b USING (symbol) " +
            "ORDER BY s.symbol;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int idx = 1;
            for (String sym : symbols) {
                ps.setString(idx++, sym);
            }
            ps.setDate(idx++, Date.valueOf(startDate));
            ps.setDate(idx, Date.valueOf(endDate));

            try (ResultSet rs = ps.executeQuery()) {
                System.out.printf("%-8s %-12s %-12s %-12s %-12s%n",
                        "Symbol", "AvgReturn", "StdDev", "CV", "Beta");
                while (rs.next()) {
                    String sym = rs.getString("symbol");
                    Double avg = getNullableDouble(rs, "avg_ret");
                    Double std = getNullableDouble(rs, "std_ret");
                    Double cv  = getNullableDouble(rs, "cv");
                    Double beta= getNullableDouble(rs, "beta");

                    System.out.printf(
                        "%-8s %-12s %-12s %-12s %-12s%n",
                        sym,
                        formatNullable(avg),
                        formatNullable(std),
                        formatNullable(cv),
                        formatNullable(beta)
                    );
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in printStatsForStockList: " + e.getMessage());
        }
    }

    //Print Cov, Cor Matrix for stock list
    public void printCovCorrMatrixForStockList(int slId, LocalDate startDate, LocalDate endDate) {
        List<String> symbols = getSymbolsForStockList(slId);
        if (symbols.isEmpty()) {
            System.out.println("This stock list has no items.");
            return;
        }

        System.out.println("=== Covariance / Correlation Matrix for Stock List " + slId + " ===");
        System.out.println("Time range: " + startDate + " ~ " + endDate);
        System.out.println();

        String inClause = buildInClause(symbols.size());

        String sql =
            "WITH base_prices AS ( " +
            "    SELECT symbol, time_stamp::date AS time_stamp, close " +
            "    FROM ( " +
            "        SELECT symbol, time_stamp, close FROM Stock_daily " +
            "        UNION ALL " +
            "        SELECT symbol, time_stamp, close FROM Stock_added_by_user " +
            "    ) allp " +
            "    WHERE symbol IN (" + inClause + ") " +
            "      AND time_stamp BETWEEN ? AND ? " +
            "), sorted AS ( " +
            "    SELECT symbol, time_stamp, close, " +
            "           LAG(close) OVER (PARTITION BY symbol ORDER BY time_stamp) AS prev_close " +
            "    FROM base_prices " +
            "), returns AS ( " +
            "    SELECT symbol, time_stamp, " +
            "           CASE WHEN prev_close IS NULL OR prev_close = 0 THEN NULL " +
            "                ELSE (close - prev_close) / prev_close END AS ret " +
            "    FROM sorted " +
            "    WHERE prev_close IS NOT NULL AND prev_close <> 0 " +
            "), pairs AS ( " +
            "    SELECT a.symbol AS sym_i, b.symbol AS sym_j, " +
            "           COVAR_SAMP(ra.ret, rb.ret) AS cov, " +
            "           CORR(ra.ret, rb.ret) AS corr " +
            "    FROM returns ra " +
            "    JOIN returns rb ON ra.time_stamp = rb.time_stamp " +
            "    JOIN (SELECT DISTINCT symbol FROM returns) a ON a.symbol = ra.symbol " +
            "    JOIN (SELECT DISTINCT symbol FROM returns) b ON b.symbol = rb.symbol " +
            "    WHERE a.symbol <= b.symbol " +
            "    GROUP BY a.symbol, b.symbol " +
            ") " +
            "SELECT sym_i, sym_j, cov, corr " +
            "FROM pairs " +
            "ORDER BY sym_i, sym_j;";

        Map<String, Map<String, Double>> covMatrix = new LinkedHashMap<>();
        Map<String, Map<String, Double>> corrMatrix = new LinkedHashMap<>();
        for (String sym : symbols) {
            covMatrix.put(sym, new LinkedHashMap<>());
            corrMatrix.put(sym, new LinkedHashMap<>());
            for (String sym2 : symbols) {
                covMatrix.get(sym).put(sym2, null);
                corrMatrix.get(sym).put(sym2, null);
            }
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int idx = 1;
            for (String sym : symbols) {
                ps.setString(idx++, sym);
            }
            ps.setDate(idx++, Date.valueOf(startDate));
            ps.setDate(idx, Date.valueOf(endDate));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String i = rs.getString("sym_i");
                    String j = rs.getString("sym_j");
                    Double cov = getNullableDouble(rs, "cov");
                    Double corr = getNullableDouble(rs, "corr");

                    covMatrix.get(i).put(j, cov);
                    covMatrix.get(j).put(i, cov);

                    corrMatrix.get(i).put(j, corr);
                    corrMatrix.get(j).put(i, corr);
                }
            }

            System.out.println("Covariance matrix (rows/cols are symbols in same order):");
            printMatrix(symbols, covMatrix);

            System.out.println();
            System.out.println("Correlation matrix:");
            printMatrix(symbols, corrMatrix);

        } catch (SQLException e) {
            System.err.println("Error in printCovCorrMatrixForStockList: " + e.getMessage());
        }
    }

    private List<String> getSymbolsForStockList(int slId) {
        List<String> symbols = new ArrayList<>();
        String sql = "SELECT DISTINCT symbol FROM List_Items WHERE sl_id = ? ORDER BY symbol;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, slId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    symbols.add(rs.getString("symbol"));
                }
            }
        } catch (SQLException e) {
            System.err.println("Error in getSymbolsForStockList: " + e.getMessage());
        }
        return symbols;
    }

    private String buildInClause(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append(", ");
            sb.append("?");
        }
        return sb.toString();
    }

    private Double getNullableDouble(ResultSet rs, String col) throws SQLException {
        double v = rs.getDouble(col);
        if (rs.wasNull()) return null;
        return v;
    }

    private String formatNullable(Double v) {
        if (v == null) return "NULL";
        return String.format("%.6f", v);
    }

    private void printMatrix(List<String> symbols, Map<String, Map<String, Double>> matrix) {
        System.out.printf("%-8s", "");
        for (String s : symbols) {
            System.out.printf(" %-8s", s);
        }
        System.out.println();

        for (String i : symbols) {
            System.out.printf("%-8s", i);
            for (String j : symbols) {
                Double val = matrix.get(i).get(j);
                if (val == null) {
                    System.out.printf(" %-8s", "NULL");
                } else {
                    System.out.printf(" %-8.4f", val);
                }
            }
            System.out.println();
        }
    }
}