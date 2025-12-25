package com.example.aiquiz;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.io.UnsupportedEncodingException;


public class DatabaseManager {

    
    private static final String DB_URL = "jdbc:mysql://localhost:3306/elysium_db";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "noel"; 

   
    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection conn = getConnection()) {
                System.out.println("✅ Connected to MySQL: elysium_db");
            }
        } catch (Exception e) {
            System.err.println("❌ Database Error: " + e.getMessage());
        }
    }

    private static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    
    public static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes("UTF-8"));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException | UnsupportedEncodingException e) {
            e.printStackTrace();
            return null;
        }
    }

    

    public static boolean createUser(String username, String hashedPassword) {
        String sql = "INSERT INTO users (username, password) VALUES (?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            pstmt.setString(2, hashedPassword);
            pstmt.executeUpdate();
            return true;

        } catch (SQLIntegrityConstraintViolationException e) {
            return false; 
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static UserData authenticateUser(String username, String hashedPassword) {
        String sql = "SELECT user_id, username, password FROM users WHERE username = ? AND password = ?";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            pstmt.setString(2, hashedPassword);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    int id = rs.getInt("user_id");
                    String storedUser = rs.getString("username");
                    String storedPass = rs.getString("password");

                    UserData userData = new UserData(id, storedUser, storedPass);
                    userData.history = loadUserHistory(id); // Pre-load history
                    return userData;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static boolean deleteUser(String username) {
        if ("admin".equalsIgnoreCase(username)) return false;

        
        String deleteHistorySql = "DELETE FROM history WHERE user_id = (SELECT user_id FROM users WHERE username = ?)";
        String deleteUserSql = "DELETE FROM users WHERE username = ?";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false); 

            try (PreparedStatement pstmt1 = conn.prepareStatement(deleteHistorySql);
                 PreparedStatement pstmt2 = conn.prepareStatement(deleteUserSql)) {

                pstmt1.setString(1, username);
                pstmt1.executeUpdate();

                pstmt2.setString(1, username);
                int rows = pstmt2.executeUpdate();

                conn.commit(); 
                return rows > 0;
            } catch (SQLException e) {
                conn.rollback(); 
                e.printStackTrace();
                return false;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static List<String> getAllUsernames() {
        List<String> usernames = new ArrayList<>();
        
        String sql = "SELECT username FROM users WHERE username != 'admin' ORDER BY username";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                usernames.add(rs.getString("username"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return usernames;
    }

    public static int getUserId(String username) {
        String sql = "SELECT user_id FROM users WHERE username = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("user_id");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1; // Not found
    }

   

    public static boolean addHistoryEntry(int userId, String topic, Integer score, String timestamp) {
        String sql = "INSERT INTO history (user_id, topic, score, timestamp) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, topic);
            if (score != null) {
                pstmt.setInt(3, score);
            } else {
                pstmt.setNull(3, Types.INTEGER);
            }
            pstmt.setString(4, timestamp);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static List<UserData.HistoryEntry> loadUserHistory(int userId) {
        List<UserData.HistoryEntry> history = new ArrayList<>();
        String sql = "SELECT topic, score, timestamp FROM history WHERE user_id = ? ORDER BY timestamp DESC";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    
                    int scoreVal = rs.getInt("score");
                    Integer score = rs.wasNull() ? null : scoreVal;
                    
                    history.add(new UserData.HistoryEntry(
                        rs.getString("topic"),
                        score,
                        rs.getString("timestamp")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return history;
    }

    public static boolean deleteHistoryEntry(int userId, String topic, String timestamp) {
        String sql = "DELETE FROM history WHERE user_id = ? AND topic = ? AND timestamp = ? LIMIT 1";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, topic);
            pstmt.setString(3, timestamp);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}