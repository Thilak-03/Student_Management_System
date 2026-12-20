
package com.student;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/db-test")
public class DatabaseTestServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try (Connection connection = DBConnection.getConnection()) {

            if (connection != null && !connection.isClosed()) {

                response.setStatus(HttpServletResponse.SC_OK);

                response.getWriter().write(
                    "{\"status\":\"success\","
                    + "\"message\":\"TiDB database connection successful\"}"
                );
            }

        } catch (SQLException e) {

            getServletContext().log(
                "TIDB CONNECTION TEST FAILED", e
            );

            response.setStatus(
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );

            response.getWriter().write(
                "{\"status\":\"failed\","
                + "\"message\":\"Database connection failed. Check Render logs.\"}"
            );
        }
    }
}
