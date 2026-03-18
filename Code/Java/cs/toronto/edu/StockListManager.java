package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class StockListManager {

    //Create a new stock list
    public int createStockList(int userId, String visibility) {
        if (visibility == null || visibility.isEmpty()) {
            visibility = "private";
        }

        String sql = "INSERT INTO stock_list(user_id, visibility, num_shared) " +
                     "VALUES (?, ?, 0) RETURNING sl_id;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setString(2, visibility);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int slId = rs.getInt("sl_id");
                    System.out.println("Created stock list: sl_id=" + slId + ", visibility=" + visibility);
                    return slId;
                } else {
                    System.out.println("Failed to create stock list (no id returned).");
                    return -1;
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in createStockList: " + e.getMessage());
            return -1;
        }
    }

    //Check all stock lists for current user
    public void viewMyLists(int userId) {
        String sql = "SELECT sl_id, visibility, num_shared " +
                     "FROM stock_list " +
                     "WHERE user_id = ? " +
                     "ORDER BY sl_id;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\n=== Your Stock Lists ===");
                boolean any = false;
                while (rs.next()) {
                    any = true;
                    int slId = rs.getInt("sl_id");
                    String vis = rs.getString("visibility");
                    int numShared = rs.getInt("num_shared");
                    System.out.println("sl_id=" + slId +
                            " | visibility=" + vis +
                            " | num_shared=" + numShared);
                }
                if (!any) {
                    System.out.println("You have no stock lists yet.");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in viewMyLists: " + e.getMessage());
        }
    }

    //Chech whether the stock list is owned by current user
    public boolean userOwnsList(int userId, int slId) {
        String sql = "SELECT 1 FROM stock_list WHERE sl_id = ? AND user_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, slId);
            ps.setInt(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            System.err.println("Error in userOwnsList: " + e.getMessage());
            return false;
        }
    }

    //Adding a stock(symbol) to stock list
    public boolean addSymbolToList(int userId, int slId, String symbol) {
        if (symbol == null || symbol.isEmpty()) {
            System.out.println("Symbol cannot be empty.");
            return false;
        }

        if (!userOwnsList(userId, slId)) {
            System.out.println("You do not own list sl_id=" + slId + ", cannot modify.");
            return false;
        }

        String sql = "INSERT INTO list_items(sl_id, symbol) " +
                     "VALUES (?, ?) " +
                     "ON CONFLICT(sl_id, symbol) DO NOTHING;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, slId);
            ps.setString(2, symbol);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                System.out.println("Symbol " + symbol + " added to list " + slId);
                return true;
            } else {
                System.out.println("Symbol " + symbol + " already in list " + slId);
                return false;
            }

        } catch (SQLException e) {
            System.err.println("Error in addSymbolToList: " + e.getMessage());
            return false;
        }
    }

    //Removing a stock(symbol) from stock list
    public boolean removeSymbolFromList(int userId, int slId, String symbol) {
        if (symbol == null || symbol.isEmpty()) {
            System.out.println("Symbol cannot be empty.");
            return false;
        }

        if (!userOwnsList(userId, slId)) {
            System.out.println("You do not own list sl_id=" + slId + ", cannot modify.");
            return false;
        }

        String sql = "DELETE FROM list_items WHERE sl_id = ? AND symbol = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, slId);
            ps.setString(2, symbol);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                System.out.println("Removed symbol " + symbol + " from list " + slId);
                return true;
            } else {
                System.out.println("Symbol " + symbol + " is not in list " + slId);
                return false;
            }

        } catch (SQLException e) {
            System.err.println("Error in removeSymbolFromList: " + e.getMessage());
            return false;
        }
    }

    //Showing more infomation of the stock list
    public void viewListDetails(int userId, int slId) {
        if (!userOwnsList(userId, slId)) {
            System.out.println("You do not own list sl_id=" + slId + ", or it does not exist.");
            return;
        }

        String listSql =
                "SELECT sl_id, visibility, num_shared " +
                "FROM stock_list WHERE sl_id = ?;";

        String itemsSql =
                "SELECT li.symbol, s.company_name " +
                "FROM list_items li " +
                "LEFT JOIN stock s ON li.symbol = s.symbol " +
                "WHERE li.sl_id = ? " +
                "ORDER BY li.symbol;";

        try (Connection conn = DatabaseConnection.getConnection()) {

            try (PreparedStatement ps = conn.prepareStatement(listSql)) {
                ps.setInt(1, slId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        System.out.println("\n=== Stock List Info ===");
                        System.out.println("sl_id      : " + rs.getInt("sl_id"));
                        System.out.println("visibility : " + rs.getString("visibility"));
                        System.out.println("num_shared : " + rs.getInt("num_shared"));
                    } else {
                        System.out.println("List not found.");
                        return;
                    }
                }
            }

            try (PreparedStatement ps2 = conn.prepareStatement(itemsSql)) {
                ps2.setInt(1, slId);
                try (ResultSet rs2 = ps2.executeQuery()) {
                    System.out.println("\n=== Items in this list ===");
                    boolean any = false;
                    while (rs2.next()) {
                        any = true;
                        String symbol = rs2.getString("symbol");
                        String company = rs2.getString("company_name");
                        if (company == null) company = "(no company_name in stock table)";
                        System.out.println(symbol + " : " + company);
                    }
                    if (!any) {
                        System.out.println("This list is currently empty.");
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in viewListDetails: " + e.getMessage());
        }
    }





    //Make the stock list to private/public/only for friends
    public void shareStockListInteractive(int currentUserId, java.util.Scanner scanner) {
        System.out.println("=== Share a Stock List ===");

        String sqlMyLists =
            "SELECT sl.sl_id, sl.visibility, sl.num_shared " +
            "FROM Stock_List sl " +
            "WHERE sl.user_id = ? " +
            "ORDER BY sl.sl_id;";

        try (java.sql.Connection conn = DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sqlMyLists)) {

            ps.setInt(1, currentUserId);

            try (java.sql.ResultSet rs = ps.executeQuery()) {
                System.out.println("Your stock lists:");
                boolean hasAny = false;
                while (rs.next()) {
                    hasAny = true;
                    int slId = rs.getInt("sl_id");
                    String vis = rs.getString("visibility");
                    int numShared = rs.getInt("num_shared");
                    System.out.printf("sl_id=%d | visibility=%s | num_shared=%d%n",
                            slId, vis, numShared);
                }

                if (!hasAny) {
                    System.out.println("You don't have any stock lists to share.");
                    return;
                }
            }
        } catch (java.sql.SQLException e) {
            System.err.println("Error listing your stock lists: " + e.getMessage());
            return;
        }

        System.out.print("Enter sl_id of the list you want to modify (0 to cancel): ");
        int slId;
        try {
            slId = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Invalid id.");
            return;
        }
        if (slId == 0) {
            return;
        }

        String sqlCheckOwner =
            "SELECT sl_id FROM Stock_List WHERE sl_id = ? AND user_id = ?;";

        try (java.sql.Connection conn = DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sqlCheckOwner)) {

            ps.setInt(1, slId);
            ps.setInt(2, currentUserId);

            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("You are not the owner of this stock list.");
                    return;
                }
            }
        } catch (java.sql.SQLException e) {
            System.err.println("Error checking owner: " + e.getMessage());
            return;
        }

        System.out.println("Share options:");
        System.out.println("1. Make PRIVATE (only you can see; remove all shared users)");
        System.out.println("2. Make PUBLIC (everyone can see)");
        System.out.println("3. Share with ONE friend (keep list private/shared)");
        System.out.print("Choose [1-3]: ");

        int option;
        try {
            option = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Invalid choice.");
            return;
        }

        switch (option) {
            case 1:
                makeListPrivate(slId);
                break;
            case 2:
                makeListPublic(slId);
                break;
            case 3:
                shareListWithFriend(currentUserId, slId, scanner);
                break;
            default:
                System.out.println("Invalid choice.");
        }
    }

    //Set the stock list to private
    private void makeListPrivate(int slId) {
        String sql =
            "UPDATE Stock_List SET visibility = 'private', num_shared = 0 WHERE sl_id = ?; " +
            "DELETE FROM Shared_list WHERE sl_id = ?;";

        try (java.sql.Connection conn = DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(
                     "UPDATE Stock_List SET visibility = 'private', num_shared = 0 WHERE sl_id = ?")) {

            conn.setAutoCommit(false);
            ps.setInt(1, slId);
            ps.executeUpdate();

            try (java.sql.PreparedStatement ps2 =
                         conn.prepareStatement("DELETE FROM Shared_list WHERE sl_id = ?")) {
                ps2.setInt(1, slId);
                ps2.executeUpdate();
            }

            conn.commit();
            conn.setAutoCommit(true);
            System.out.println("List set to PRIVATE and all shares removed.");
        } catch (java.sql.SQLException e) {
            System.err.println("Error making list private: " + e.getMessage());
        }
    }

    //Set the stock list to public
    private void makeListPublic(int slId) {
        String sql = "UPDATE Stock_List SET visibility = 'public' WHERE sl_id = ?;";

        try (java.sql.Connection conn = DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, slId);
            int updated = ps.executeUpdate();
            if (updated > 0) {
                System.out.println("List set to PUBLIC.");
            } else {
                System.out.println("No such list.");
            }
        } catch (java.sql.SQLException e) {
            System.err.println("Error making list public: " + e.getMessage());
        }
    }

    //Set the stock list for only choosed friends can watch it
    private void shareListWithFriend(int currentUserId, int slId, java.util.Scanner scanner) {
        System.out.print("Enter friend's user_id to share with: ");
        int friendId;
        try {
            friendId = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Invalid user id.");
            return;
        }
        if (friendId == currentUserId) {
            System.out.println("You cannot share with yourself.");
            return;
        }

        String sqlCheckFriend =
            "SELECT 1 FROM Friendship " +
            "WHERE ((user1_id = ? AND user2_id = ?) OR (user1_id = ? AND user2_id = ?)) " +
            "  AND status = 'ACTIVE';";

        try (java.sql.Connection conn = DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sqlCheckFriend)) {

            ps.setInt(1, currentUserId);
            ps.setInt(2, friendId);
            ps.setInt(3, friendId);
            ps.setInt(4, currentUserId);

            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("You are not friends with this user (or friendship not accepted).");
                    return;
                }
            }

            String sqlInsert =
                "INSERT INTO Shared_list (sl_id, user_id) " +
                "VALUES (?, ?) " +
                "ON CONFLICT (sl_id, user_id) DO NOTHING;";

            try (java.sql.PreparedStatement ps2 = conn.prepareStatement(sqlInsert)) {
                ps2.setInt(1, slId);
                ps2.setInt(2, friendId);
                ps2.executeUpdate();
            }

            String sqlUpdateCount =
                "UPDATE Stock_List SET num_shared = (" +
                "  SELECT COUNT(*) FROM Shared_list WHERE sl_id = ?" +
                ") WHERE sl_id = ?;";

            try (java.sql.PreparedStatement ps3 = conn.prepareStatement(sqlUpdateCount)) {
                ps3.setInt(1, slId);
                ps3.setInt(2, slId);
                ps3.executeUpdate();
            }

            System.out.println("Shared list " + slId + " with user " + friendId + ".");
        } catch (java.sql.SQLException e) {
            System.err.println("Error sharing list with friend: " + e.getMessage());
        }
    }


    //Show all stock lists can viewing for current user
    public void viewAccessibleStockLists(int currentUserId) {
        System.out.println("=== Accessible Stock Lists ===");

        String sql =
            "SELECT sl.sl_id, sl.user_id, u.username, sl.visibility, " +
            "       CASE " +
            "         WHEN sl.user_id = ? THEN 'private' " +
            "         WHEN sl.visibility = 'public' THEN 'public' " +
            "         WHEN EXISTS (SELECT 1 FROM Shared_list sh " +
            "                     WHERE sh.sl_id = sl.sl_id AND sh.user_id = ?) " +
            "              THEN 'shared' " +
            "         ELSE 'unknown' " +
            "       END AS category " +
            "FROM Stock_List sl " +
            "JOIN Users u ON sl.user_id = u.user_id " +
            "WHERE sl.user_id = ? " +
            "   OR sl.visibility = 'public' " +
            "   OR EXISTS (SELECT 1 FROM Shared_list sh " +
            "              WHERE sh.sl_id = sl.sl_id AND sh.user_id = ?) " +
            "ORDER BY sl.sl_id;";

        try (java.sql.Connection conn = DatabaseConnection.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, currentUserId);
            ps.setInt(2, currentUserId);
            ps.setInt(3, currentUserId);
            ps.setInt(4, currentUserId);

            try (java.sql.ResultSet rs = ps.executeQuery()) {
                boolean hasAny = false;
                System.out.printf("%-6s %-10s %-15s %-10s %-10s%n",
                        "sl_id", "owner_id", "owner_name", "visibility", "access_type");
                while (rs.next()) {
                    hasAny = true;
                    int slId = rs.getInt("sl_id");
                    int ownerId = rs.getInt("user_id");
                    String ownerName = rs.getString("username");
                    String vis = rs.getString("visibility");
                    String cat = rs.getString("category");
                    System.out.printf("%-6d %-10d %-15s %-10s %-10s%n",
                            slId, ownerId, ownerName, vis, cat);
                }
                if (!hasAny) {
                    System.out.println("No accessible stock lists found.");
                }
            }

        } catch (java.sql.SQLException e) {
            System.err.println("Error listing accessible stock lists: " + e.getMessage());
        }
    }

    //Delete stock list
    public boolean deleteStockList(int slId, int currentUserId) {
        String sqlCheck = "SELECT user_id FROM Stock_List WHERE sl_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement psCheck = conn.prepareStatement(sqlCheck)) {

            psCheck.setInt(1, slId);
            int ownerId = -1;

            try (ResultSet rs = psCheck.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("[Delete Stock List] No such stock list with sl_id = " + slId);
                    return false;
                }
                ownerId = rs.getInt("user_id");
            }

            if (ownerId != currentUserId) {
                System.out.println("[Delete Stock List] You are not the owner of this stock list.");
                return false;
            }

            conn.setAutoCommit(false);

            try (PreparedStatement psDelReviews = conn.prepareStatement(
                        "DELETE FROM Review WHERE sl_id = ?"
                    );
                PreparedStatement psDelShared = conn.prepareStatement(
                        "DELETE FROM Shared_list WHERE sl_id = ?"
                    );
                PreparedStatement psDelItems = conn.prepareStatement(
                        "DELETE FROM List_Items WHERE sl_id = ?"
                    );
                PreparedStatement psDelList = conn.prepareStatement(
                        "DELETE FROM Stock_List WHERE sl_id = ?"
                    )) {

                psDelReviews.setInt(1, slId);
                psDelReviews.executeUpdate();

                psDelShared.setInt(1, slId);
                psDelShared.executeUpdate();

                psDelItems.setInt(1, slId);
                psDelItems.executeUpdate();

                psDelList.setInt(1, slId);
                int affected = psDelList.executeUpdate();

                if (affected == 0) {
                    System.out.println("[Delete Stock List] Unexpected: stock list not deleted.");
                    conn.rollback();
                    conn.setAutoCommit(true);
                    return false;
                }

                conn.commit();
                conn.setAutoCommit(true);

                System.out.println("[Delete Stock List] Stock list " + slId +
                                " and all related data have been deleted.");
                return true;

            } catch (SQLException e) {
                System.err.println("Error in deleteStockList (inner): " + e.getMessage());
                try {
                    conn.rollback();
                    conn.setAutoCommit(true);
                } catch (SQLException ex) {
                    System.err.println("Error rolling back: " + ex.getMessage());
                }
                return false;
            }

        } catch (SQLException e) {
            System.err.println("Error in deleteStockList: " + e.getMessage());
            return false;
        }
    }


    //List all stock lists created by current user
    public void listMyStockLists(int userId) {
        String sql = "SELECT sl_id, visibility, num_shared " +
                     "FROM Stock_List " +
                     "WHERE user_id = ? " +
                     "ORDER BY sl_id;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("=== Your Stock Lists ===");
                boolean any = false;
                while (rs.next()) {
                    any = true;
                    int slId = rs.getInt("sl_id");
                    String vis = rs.getString("visibility");
                    int numShared = rs.getInt("num_shared");

                    System.out.printf("sl_id=%d | visibility=%s | num_shared=%d%n",
                            slId,
                            vis,
                            numShared
                    );
                }
                if (!any) {
                    System.out.println("(You don't have any stock lists yet.)");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in listMyStockLists: " + e.getMessage());
        }
    }




}