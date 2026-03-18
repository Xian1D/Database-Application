package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ReviewManager {

    //Show the reviews
    public void showReviewsForList(int slId, int currentUserId) {
        String sqlListInfo = "SELECT user_id AS owner_id, visibility " +
                            "FROM Stock_List WHERE sl_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement psList = conn.prepareStatement(sqlListInfo)) {

            psList.setInt(1, slId);

            int ownerId = -1;
            String visibility = null;

            try (ResultSet rs = psList.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("[Reviews] No such stock list with sl_id = " + slId);
                    return;
                }
                ownerId = rs.getInt("owner_id");
                visibility = rs.getString("visibility");
            }

            boolean isOwner = (currentUserId == ownerId);
            boolean isPublic = visibility != null && visibility.equalsIgnoreCase("public");

            String sqlReviews;
            if (isPublic || isOwner) {
                sqlReviews =
                    "SELECT r.rev_id, r.user_id, u.username, r.text " +
                    "FROM Review r " +
                    "JOIN Users u ON u.user_id = r.user_id " +
                    "WHERE r.sl_id = ? " +
                    "ORDER BY r.rev_id;";
            } else {
                sqlReviews =
                    "SELECT r.rev_id, r.user_id, u.username, r.text " +
                    "FROM Review r " +
                    "JOIN Users u ON u.user_id = r.user_id " +
                    "WHERE r.sl_id = ? AND r.user_id = ? " +
                    "ORDER BY r.rev_id;";
            }

            try (PreparedStatement psRev = conn.prepareStatement(sqlReviews)) {
                psRev.setInt(1, slId);
                if (!isPublic && !isOwner) {
                    psRev.setInt(2, currentUserId);
                }

                try (ResultSet rsRev = psRev.executeQuery()) {
                    System.out.println("=== Reviews for Stock List sl_id = " + slId + " ===");
                    boolean hasAny = false;

                    while (rsRev.next()) {
                        hasAny = true;
                        int uid = rsRev.getInt("user_id");
                        String uname = rsRev.getString("username");
                        String text = rsRev.getString("text");

                        System.out.println("User: " + uname + " (user_id=" + uid + ")");
                        System.out.println("----- Review -----");
                        if (text == null || text.trim().isEmpty()) {
                            System.out.println("(no review text)");
                        } else {
                            System.out.println(text);
                        }
                        System.out.println("======================================");
                    }

                    if (!hasAny) {
                        System.out.println("(No reviews visible for you on this list.)");
                    }
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in showReviewsForList: " + e.getMessage());
        }
    }


    //Add or edit review
    public void upsertReview(int slId, int currentUserId, String text) {
        if (text == null) text = "";
        if (text.length() > 4000) {
            System.out.println("Review too long (max 4000 chars). Truncated.");
            text = text.substring(0, 4000);
        }

        String sql = "INSERT INTO Review(sl_id, user_id, text) " +
                     "VALUES (?, ?, ?) " +
                     "ON CONFLICT (sl_id, user_id) " +
                     "DO UPDATE SET text = EXCLUDED.text;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, slId);
            ps.setInt(2, currentUserId);
            ps.setString(3, text);
            int affected = ps.executeUpdate();

            if (affected > 0) {
                System.out.println("Your review has been saved/updated for list " + slId + ".");
            } else {
                System.out.println("No change for review (unexpected).");
            }

        } catch (SQLException e) {
            System.err.println("Error in upsertReview: " + e.getMessage());
        }
    }


    //Delete review
    public boolean deleteReview(int slId, int currentUserId, int targetUserId) {
        String sqlListInfo = "SELECT user_id AS owner_id FROM Stock_List WHERE sl_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement psList = conn.prepareStatement(sqlListInfo)) {

            psList.setInt(1, slId);

            int ownerId = -1;
            try (ResultSet rs = psList.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("[DeleteReview] No such stock list with sl_id = " + slId);
                    return false;
                }
                ownerId = rs.getInt("owner_id");
            }

            boolean isOwner = (currentUserId == ownerId);
            boolean deletingSelf = (currentUserId == targetUserId);

            if (!isOwner && !deletingSelf) {
                System.out.println("You can only delete your own review unless you are the list owner.");
                return false;
            }

            String sqlDelete = "DELETE FROM Review WHERE sl_id = ? AND user_id = ?;";

            try (PreparedStatement psDel = conn.prepareStatement(sqlDelete)) {
                psDel.setInt(1, slId);
                psDel.setInt(2, targetUserId);
                int affected = psDel.executeUpdate();

                if (affected > 0) {
                    System.out.println("Review deleted for user_id=" + targetUserId + " on list " + slId + ".");
                    return true;
                } else {
                    System.out.println("No review found for user_id=" + targetUserId + " on this list.");
                    return false;
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in deleteReview: " + e.getMessage());
            return false;
        }
    }
}