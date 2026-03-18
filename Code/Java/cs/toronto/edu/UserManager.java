package cs.toronto.edu;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserManager {

    //Register a new user account
    public int registerUser(String username, String passwordPlain) {
        if (username == null || username.isEmpty() ||
            passwordPlain == null || passwordPlain.isEmpty()) {
            System.out.println("Username/password cannot be empty.");
            return -1;
        }

        String sql = "INSERT INTO users(username, password) " +
                     "VALUES (?, ?) " +
                     "RETURNING user_id;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, passwordPlain);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int newId = rs.getInt("user_id");
                    System.out.println("User registered: username=" + username + ", user_id=" + newId);
                    return newId;
                } else {
                    System.out.println("Register failed: no id returned.");
                    return -1;
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in registerUser: " + e.getMessage());
            return -1;
        }
    }

    //Login
    public int loginUser(String username, String passwordPlain) {
        if (username == null || username.isEmpty() ||
            passwordPlain == null || passwordPlain.isEmpty()) {
            System.out.println("Username/password cannot be empty.");
            return -1;
        }

        String sql = "SELECT user_id, password " +
                     "FROM users " +
                     "WHERE username = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("Login failed: user not found.");
                    return -1;
                }

                int userId = rs.getInt("user_id");
                String storedPassword = rs.getString("password");

                if (storedPassword != null && storedPassword.equals(passwordPlain)) {
                    System.out.println("Login success: username=" + username + ", user_id=" + userId);
                    return userId;
                } else {
                    System.out.println("Login failed: wrong password.");
                    return -1;
                }
            }

        } catch (SQLException e) {
            System.err.println("Error in loginUser: " + e.getMessage());
            return -1;
        }
    }

    //Check whether user is exists by user id
    public boolean userExists(int userId) {
        String sql = "SELECT 1 FROM users WHERE user_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            System.err.println("Error in userExists(userId): " + e.getMessage());
            return false;
        }
    }

    //Check whether user is exists by username
    public boolean userExists(String username) {
        String sql = "SELECT 1 FROM users WHERE username = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            System.err.println("Error in userExists(username): " + e.getMessage());
            return false;
        }
    }

    //Delete user
    public boolean deleteUser(int userId) {
        String sql = "DELETE FROM users WHERE user_id = ?;";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            int affected = ps.executeUpdate();
            if (affected > 0) {
                System.out.println("User deleted: user_id=" + userId);
                return true;
            } else {
                System.out.println("No such user to delete: user_id=" + userId);
                return false;
            }

        } catch (SQLException e) {
            System.err.println("Error in deleteUser: " + e.getMessage());
            return false;
        }
    }
}