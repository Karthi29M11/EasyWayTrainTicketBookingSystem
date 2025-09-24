package com.index;

import java.io.IOException;
import java.sql.*;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.MessageDigest;

public class LoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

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

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        // Basic validation
        if (email == null || email.trim().isEmpty() ||
            password == null || password.trim().isEmpty()) {
            response.sendRedirect("login.html?error=Please enter both email and password");
            return;
        }

        String hashedPassword = hashPassword(password);

        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                response.sendRedirect("login.html?error=Database connection failed. Please try again.");
                return;
            }

            // Check if email exists
            if (!isUserRegistered(email, conn)) {
                response.sendRedirect("login.html?error=Email not registered. Please register first.");
                return;
            }

            // Check email + password
            String sql = "SELECT id, name, email, user_type FROM users WHERE email=? AND password=?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, email);
                ps.setString(2, hashedPassword);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        HttpSession session = request.getSession();
                        session.setAttribute("user_id", rs.getInt("id"));
                        session.setAttribute("user_name", rs.getString("name"));
                        session.setAttribute("user_email", rs.getString("email"));
                        session.setAttribute("user_type", rs.getString("user_type"));
                        session.setAttribute("loginSuccess", "true");

                        // redirect to home
                        response.sendRedirect("home.html?loginSuccess=true");
                    } else {
                        response.sendRedirect("login.html?error=Invalid password. Please try again.");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect("login.html?error=Server error. Please try again later.");
        }
    }

    private boolean isUserRegistered(String email, Connection conn) {
        String sql = "SELECT COUNT(*) FROM users WHERE email = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
}
