package com.index;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.MessageDigest;

//@WebServlet("/RegisterServlet") 
public class RegisterServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    
    // Use the correct table name
    private static final String TABLE_NAME = "users";

    private String hashPassword(String password) {
        if (password == null) {
            throw new RuntimeException("Password cannot be null");
        }
        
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
        } catch (Exception e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        PrintWriter out = response.getWriter();
        
        String name = request.getParameter("name");
        String dob = request.getParameter("dob");
        String email = request.getParameter("email");
        String mobile = request.getParameter("mobile");
        String gender = request.getParameter("gender");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");
        
        // Basic validation
        if (name == null || name.trim().isEmpty() || 
            dob == null || dob.trim().isEmpty() || 
            email == null || email.trim().isEmpty() || 
            mobile == null || mobile.trim().isEmpty() || 
            gender == null || gender.trim().isEmpty() || 
            password == null || password.trim().isEmpty() ||
            confirmPassword == null || confirmPassword.trim().isEmpty()) {
            
            sendJsonResponse(out, "error", "Please fill in all fields");
            return;
        }

        // Check if passwords match
        if (!password.equals(confirmPassword)) {
            sendJsonResponse(out, "error", "Passwords do not match");
            return;
        }

        // Check password strength
        if (password.length() < 6) {
            sendJsonResponse(out, "error", "Password must be at least 6 characters long");
            return;
        }

        // Validate mobile number
        if (!mobile.matches("\\d{10}")) {
            sendJsonResponse(out, "error", "Please enter a valid 10-digit mobile number");
            return;
        }

        // Validate email format
        if (!email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            sendJsonResponse(out, "error", "Please enter a valid email address");
            return;
        }

        String hashedPassword = hashPassword(password);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            conn = DBConnection.getConnection();
            
            if (conn == null) {
                sendJsonResponse(out, "error", "Database connection failed. Please try again.");
                return;
            }

            // Check if user already exists by email
            if (isUserRegistered(conn, email, "email")) {
                sendJsonResponse(out, "error", "Email already registered. Please use a different email.");
                return;
            }

            // Check if mobile already exists
            if (isUserRegistered(conn, mobile, "mobile")) {
                sendJsonResponse(out, "error", "Mobile number already registered. Please use a different number.");
                return;
            }

            // Insert new user
            String sql = "INSERT INTO users  (name, dob, email, mobile, gender, password) VALUES (?, ?, ?, ?, ?, ?)";
            ps = conn.prepareStatement(sql);
            ps.setString(1, name);
            ps.setString(2, dob);
            ps.setString(3, email);
            ps.setString(4, mobile);
            ps.setString(5, gender);
            ps.setString(6, hashedPassword);

            int rowsAffected = ps.executeUpdate();

            if (rowsAffected > 0) {
                // Registration successful
                sendJsonResponse(out, "success", "Registration successful! Redirecting to login...");
            } else {
                // Registration failed
                sendJsonResponse(out, "error", "Registration failed. Please try again.");
            }

        } catch (SQLException e) {
            e.printStackTrace();
            // More specific error message based on SQL exception
            if (e.getMessage().contains("Unknown column")) {
                sendJsonResponse(out, "error", "Database configuration error. Please contact administrator.");
            } else {
                sendJsonResponse(out, "error", "Server error. Please try again later.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendJsonResponse(out, "error", "Server error. Please try again later.");
        } finally {
            try {
                if (rs != null) rs.close();
                if (ps != null) ps.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
    
    // Helper method to check if user is already registered by email or mobile
    private boolean isUserRegistered(Connection conn, String value, String field) {
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            String sql = "SELECT COUNT(*) FROM users WHERE " + field + " = ?";
            ps = conn.prepareStatement(sql);
            ps.setString(1, value);
            rs = ps.executeQuery();
            
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                if (rs != null) rs.close();
                if (ps != null) ps.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return false;
    }
    
    // Helper method to create JSON response
    private void sendJsonResponse(PrintWriter out, String status, String message) {
        String jsonResponse = "{\"success\":" + ("success".equals(status) ? "true" : "false") + 
                             ", \"message\":\"" + escapeJson(message) + "\"}";
        out.print(jsonResponse);
        out.flush();
    }
    
    // Helper method to escape special characters in JSON
    private String escapeJson(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\b", "\\b")
                   .replace("\f", "\\f")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}