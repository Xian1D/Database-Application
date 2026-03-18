package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.sql.Timestamp;

public class FriendManager {

    private static final int BLOCK_MINUTES = 5;

    //List current friends
    public void listFriends(int userId) {
        String sql =
            "SELECT f.fre_id, " +
            "       CASE WHEN f.user1_id = ? THEN f.user2_id ELSE f.user1_id END AS friend_id, " +
            "       u.username, " +
            "       f.since_time, " +
            "       f.status " +
            "FROM Friendship f " +
            "JOIN Users u ON u.user_id = CASE WHEN f.user1_id = ? THEN f.user2_id ELSE f.user1_id END " +
            "WHERE (f.user1_id = ? OR f.user2_id = ?) " +
            "ORDER BY f.since_time DESC NULLS LAST;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            ps.setInt(4, userId);

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("=== Your Friends ===");
                boolean any = false;
                while (rs.next()) {
                    any = true;
                    int freId = rs.getInt("fre_id");
                    int friendId = rs.getInt("friend_id");
                    String uname = rs.getString("username");
                    String status = rs.getString("status");
                    LocalDateTime since = rs.getTimestamp("since_time") != null
                            ? rs.getTimestamp("since_time").toLocalDateTime()
                            : null;
                    System.out.printf(
                        "fre_id=%d | user_id=%d | username=%s | status=%s | since=%s%n",
                        freId, friendId, uname, status, since
                    );
                }
                if (!any) {
                    System.out.println("(You have no friends yet.)");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in listFriends: " + e.getMessage());
        }
    }

    //List current pending friend requests
    public void listPendingRequests(int userId) {
        String sqlIncoming =
            "SELECT fr.fr_id, fr.from_user_id, u.username AS from_name, fr.request_time " +
            "FROM Friend_request fr " +
            "JOIN Users u ON fr.from_user_id = u.user_id " +
            "WHERE fr.to_user_id = ? AND fr.status = 'PENDING' " +
            "ORDER BY fr.request_time DESC";

        String sqlOutgoing =
            "SELECT fr.fr_id, fr.to_user_id, u.username AS to_name, fr.request_time " +
            "FROM Friend_request fr " +
            "JOIN Users u ON fr.to_user_id = u.user_id " +
            "WHERE fr.from_user_id = ? AND fr.status = 'PENDING' " +
            "ORDER BY fr.request_time DESC";

        try (Connection conn = DatabaseConnection.getConnection()) {

            System.out.println("=== Incoming Friend Requests ===");
            boolean hasIncoming = false;
            try (PreparedStatement psIn = conn.prepareStatement(sqlIncoming)) {
                psIn.setInt(1, userId);
                try (ResultSet rs = psIn.executeQuery()) {
                    while (rs.next()) {
                        hasIncoming = true;
                        int frId = rs.getInt("fr_id");
                        int fromId = rs.getInt("from_user_id");
                        String fromName = rs.getString("from_name");
                        Timestamp ts = rs.getTimestamp("request_time");

                        System.out.printf(
                            "fr_id=%d | from user_id=%d (%s) | requested at=%s%n",
                            frId, fromId, fromName, ts
                        );
                    }
                }
            }
            if (!hasIncoming) {
                System.out.println("(No incoming pending requests.)");
            }

            System.out.println();
            System.out.println("=== Outgoing Friend Requests ===");
            boolean hasOutgoing = false;
            try (PreparedStatement psOut = conn.prepareStatement(sqlOutgoing)) {
                psOut.setInt(1, userId);
                try (ResultSet rs = psOut.executeQuery()) {
                    while (rs.next()) {
                        hasOutgoing = true;
                        int frId = rs.getInt("fr_id");
                        int toId = rs.getInt("to_user_id");
                        String toName = rs.getString("to_name");
                        Timestamp ts = rs.getTimestamp("request_time");

                        System.out.printf(
                            "fr_id=%d | to user_id=%d (%s) | requested at=%s%n",
                            frId, toId, toName, ts
                        );
                    }
                }
            }
            if (!hasOutgoing) {
                System.out.println("(No outgoing pending requests.)");
            }

        } catch (SQLException e) {
            System.err.println("Error in listPendingRequests: " + e.getMessage());
        }
    }

    //Sending friend request to other user
    public void sendFriendRequest(int fromUserId, String toUsername) {
        String findUserSql =
            "SELECT user_id FROM Users WHERE username = ?;";

        String checkActiveFriendSql =
            "SELECT 1 FROM Friendship " +
            "WHERE ((user1_id = ? AND user2_id = ?) OR (user1_id = ? AND user2_id = ?)) " +
            "  AND status = 'ACTIVE' " +
            "LIMIT 1;";

        String checkOutgoingReqSql =
            "SELECT fr_id, status, request_time " +
            "FROM Friend_request " +
            "WHERE from_user_id = ? AND to_user_id = ?;";

        String checkIncomingReqSql =
            "SELECT fr_id, status, request_time " +
            "FROM Friend_request " +
            "WHERE from_user_id = ? AND to_user_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection()) {

            int toUserId = -1;
            try (PreparedStatement ps = conn.prepareStatement(findUserSql)) {
                ps.setString(1, toUsername);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("No such user: " + toUsername);
                        return;
                    }
                    toUserId = rs.getInt("user_id");
                }
            }

            if (fromUserId == toUserId) {
                System.out.println("You cannot send a friend request to yourself.");
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(checkActiveFriendSql)) {
                ps.setInt(1, fromUserId);
                ps.setInt(2, toUserId);
                ps.setInt(3, toUserId);
                ps.setInt(4, fromUserId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        System.out.println("You are already friends.");
                        return;
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(checkIncomingReqSql)) {
                ps.setInt(1, toUserId);
                ps.setInt(2, fromUserId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String status = rs.getString("status");
                        if ("PENDING".equalsIgnoreCase(status)) {
                            System.out.println("This user has already sent you a friend request. Please respond to it in 'Respond to a friend request'.");
                            return;
                        }
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(checkOutgoingReqSql,
                                                            ResultSet.TYPE_FORWARD_ONLY,
                                                            ResultSet.CONCUR_UPDATABLE)) {
                ps.setInt(1, fromUserId);
                ps.setInt(2, toUserId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String oldStatus = rs.getString("status");
                        Timestamp lastTime = rs.getTimestamp("request_time");

                        if ("PENDING".equalsIgnoreCase(oldStatus)) {
                            System.out.println("A pending friend request to this user already exists.");
                            return;
                        }

                        if (lastTime != null) {
                            long nowMs = System.currentTimeMillis();
                            long lastMs = lastTime.getTime();
                            long diffMs = nowMs - lastMs;
                            long fiveMinutesMs = 5L * 60L * 1000L;

                            if (diffMs < fiveMinutesMs) {
                                long remainSec = (fiveMinutesMs - diffMs) / 1000L;
                                System.out.println(
                                    "You must wait " + remainSec +
                                    " more seconds before sending a new request to this user.");
                                return;
                            }
                        }

                        rs.updateString("status", "PENDING");
                        rs.updateTimestamp("request_time", new Timestamp(System.currentTimeMillis()));
                        rs.updateRow();
                        System.out.println("Friend request re-sent to " + toUsername + ".");
                        return;
                    }
                }
            }

            String insertSql =
                "INSERT INTO Friend_request (from_user_id, to_user_id, status, request_time) " +
                "VALUES (?, ?, 'PENDING', NOW());";

            try (PreparedStatement psInsert = conn.prepareStatement(insertSql)) {
                psInsert.setInt(1, fromUserId);
                psInsert.setInt(2, toUserId);
                psInsert.executeUpdate();
                System.out.println("Friend request sent to " + toUsername + ".");
            }

        } catch (SQLException e) {
            System.err.println("Error in sendFriendRequest: " + e.getMessage());
        }
    }

    //Responding the friend request
    public void respondToRequest(int userId, int frId, boolean accept) {
        try (Connection conn = DatabaseConnection.getConnection()) {

            int fromId;
            int toId;
            String status;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT from_user_id, to_user_id, status " +
                    "FROM Friend_request WHERE fr_id = ?;")) {
                ps.setInt(1, frId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("No such friend request.");
                        return;
                    }
                    fromId = rs.getInt("from_user_id");
                    toId = rs.getInt("to_user_id");
                    status = rs.getString("status");
                }
            }

            if (toId != userId) {
                System.out.println("You are not the receiver of this request.");
                return;
            }

            if (!"pending".equalsIgnoreCase(status)) {
                System.out.println("This request is not pending anymore.");
                return;
            }

            if (accept) {
                conn.setAutoCommit(false);
                try {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE Friend_request " +
                            "SET status = 'accepted', request_time = now() " +
                            "WHERE fr_id = ?;")) {
                        ps.setInt(1, frId);
                        ps.executeUpdate();
                    }

                    int u1 = Math.min(fromId, toId);
                    int u2 = Math.max(fromId, toId);

                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE Friendship " +
                            "SET status = 'accepted', since_time = now() " +
                            "WHERE user1_id = ? AND user2_id = ?;")) {
                        ps.setInt(1, u1);
                        ps.setInt(2, u2);
                        int updated = ps.executeUpdate();
                        if (updated == 0) {
                            try (PreparedStatement ps2 = conn.prepareStatement(
                                    "INSERT INTO Friendship(user1_id, user2_id, since_time, status) " +
                                    "VALUES (?, ?, now(), 'accepted');")) {
                                ps2.setInt(1, u1);
                                ps2.setInt(2, u2);
                                ps2.executeUpdate();
                            }
                        }
                    }

                    conn.commit();
                    System.out.println("Friend request accepted. You are now friends.");

                } catch (SQLException e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }

            } else {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE Friend_request " +
                        "SET status = 'rejected', request_time = now() " +
                        "WHERE fr_id = ?;")) {
                    ps.setInt(1, frId);
                    ps.executeUpdate();
                }
                System.out.println("Friend request rejected.");
            }

        } catch (SQLException e) {
            System.err.println("Error in respondToRequest: " + e.getMessage());
        }
    }

    //Delete friend
    public void deleteFriend(int userId, int friendId) {
        if (userId == friendId) {
            System.out.println("You cannot delete yourself.");
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {

            int u1 = Math.min(userId, friendId);
            int u2 = Math.max(userId, friendId);

            int deleted;
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM Friendship WHERE user1_id = ? AND user2_id = ?;")) {
                ps.setInt(1, u1);
                ps.setInt(2, u2);
                deleted = ps.executeUpdate();
            }

            if (deleted == 0) {
                System.out.println("You are not friends with user_id=" + friendId);
                return;
            }

            int updated;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE Friend_request " +
                    "SET status = 'deleted', request_time = now() " +
                    "WHERE from_user_id = ? AND to_user_id = ?;")) {
                ps.setInt(1, userId);
                ps.setInt(2, friendId);
                updated = ps.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO Friend_request(from_user_id, to_user_id, status, request_time) " +
                        "VALUES (?, ?, 'deleted', now());")) {
                    ps.setInt(1, userId);
                    ps.setInt(2, friendId);
                    ps.executeUpdate();
                }
            }

            System.out.println("Friend deleted. You must wait " + BLOCK_MINUTES +
                               " minutes before sending a new request to this user.");

        } catch (SQLException e) {
            System.err.println("Error in deleteFriend: " + e.getMessage());
        }
    }

}