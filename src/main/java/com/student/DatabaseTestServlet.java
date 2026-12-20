package com.student;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;

@WebServlet("/DatabaseTestServlet")
public class DatabaseTestServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/plain;charset=UTF-8");
        try (Connection c = DBConnection.getConnection();
             Statement s = c.createStatement()) {
            resp.getWriter().println("DATABASE CONNECTED OK");
            try (ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM students")) {
                if (rs.next()) resp.getWriter().println("students rows: " + rs.getInt(1));
            }
        } catch (Exception e) {
            resp.setStatus(500);
            resp.getWriter().println("DATABASE ERROR:");
            resp.getWriter().println(e.getClass().getName() + ": " + e.getMessage());
        }
    }
}
