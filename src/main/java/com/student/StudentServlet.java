
package com.student;

import java.io.BufferedReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.Gson;

@WebServlet("/students")
public class StudentServlet extends HttpServlet {

    private final Gson gson = new Gson();

    // Read JSON request body
    private JsonObject readJson(HttpServletRequest request)
            throws IOException {

        request.setCharacterEncoding("UTF-8");

        StringBuilder body = new StringBuilder();
        String line;

        try (BufferedReader reader = request.getReader()) {
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }

        return JsonParser.parseString(body.toString())
                         .getAsJsonObject();
    }

    // Send JSON response
    private void sendJson(HttpServletResponse response,
                          int status, Object data)
            throws IOException {

        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(gson.toJson(data));
    }

    // GET: Display all students
    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws IOException {

        String sql = "SELECT id, name, register_no, department, email, phone "
                   + "FROM students ORDER BY id";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            com.google.gson.JsonArray students =
                    new com.google.gson.JsonArray();

            while (rs.next()) {

                JsonObject student = new JsonObject();

                student.addProperty("id", rs.getInt("id"));
                student.addProperty("name", rs.getString("name"));
                student.addProperty("register_no",
                        rs.getString("register_no"));
                student.addProperty("department",
                        rs.getString("department"));
                student.addProperty("email", rs.getString("email"));
                student.addProperty("phone", rs.getString("phone"));

                students.add(student);
            }

            sendJson(response, HttpServletResponse.SC_OK, students);

        } catch (SQLException e) {

            getServletContext().log(
                    "DATABASE ERROR while loading students", e);

            sendJson(response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    error("Unable to retrieve student records"));
        }
    }

    // POST: Add a new student
    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws IOException {

        try {
            JsonObject data = readJson(request);

            String name = data.get("name").getAsString();
            String registerNo = data.get("register_no").getAsString();
            String department = data.get("department").getAsString();
            String email = data.get("email").getAsString();
            String phone = data.get("phone").getAsString();

            String sql = "INSERT INTO students "
                       + "(name, register_no, department, email, phone) "
                       + "VALUES (?, ?, ?, ?, ?)";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, name);
                ps.setString(2, registerNo);
                ps.setString(3, department);
                ps.setString(4, email);
                ps.setString(5, phone);

                ps.executeUpdate();
            }

            sendJson(response, HttpServletResponse.SC_CREATED,
                    message("Student added successfully"));

        } catch (SQLException e) {

            getServletContext().log(
                    "DATABASE ERROR while adding student", e);

            sendJson(response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    error("Unable to add student. Register number may already exist."));

        } catch (Exception e) {

            sendJson(response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    error("Invalid student data"));
        }
    }

    // PUT: Update an existing student
    @Override
    protected void doPut(HttpServletRequest request,
                         HttpServletResponse response)
            throws IOException {

        try {
            JsonObject data = readJson(request);

            int id = data.get("id").getAsInt();
            String name = data.get("name").getAsString();
            String registerNo = data.get("register_no").getAsString();
            String department = data.get("department").getAsString();
            String email = data.get("email").getAsString();
            String phone = data.get("phone").getAsString();

            String sql = "UPDATE students SET name=?, register_no=?, "
                       + "department=?, email=?, phone=? WHERE id=?";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setString(1, name);
                ps.setString(2, registerNo);
                ps.setString(3, department);
                ps.setString(4, email);
                ps.setString(5, phone);
                ps.setInt(6, id);

                int rows = ps.executeUpdate();

                if (rows == 0) {
                    sendJson(response, HttpServletResponse.SC_NOT_FOUND,
                            error("Student not found"));
                    return;
                }
            }

            sendJson(response, HttpServletResponse.SC_OK,
                    message("Student updated successfully"));

        } catch (SQLException e) {

            getServletContext().log(
                    "DATABASE ERROR while updating student", e);

            sendJson(response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    error("Unable to update student"));

        } catch (Exception e) {

            sendJson(response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    error("Invalid student data"));
        }
    }

    // DELETE: Delete a student
    @Override
    protected void doDelete(HttpServletRequest request,
                            HttpServletResponse response)
            throws IOException {

        try {
            String idValue = request.getParameter("id");

            // Also support id supplied in JSON body
            if (idValue == null || idValue.isBlank()) {
                JsonObject data = readJson(request);
                idValue = data.get("id").getAsString();
            }

            int id = Integer.parseInt(idValue);

            String sql = "DELETE FROM students WHERE id=?";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, id);

                int rows = ps.executeUpdate();

                if (rows == 0) {
                    sendJson(response, HttpServletResponse.SC_NOT_FOUND,
                            error("Student not found"));
                    return;
                }
            }

            sendJson(response, HttpServletResponse.SC_OK,
                    message("Student deleted successfully"));

        } catch (SQLException e) {

            getServletContext().log(
                    "DATABASE ERROR while deleting student", e);

            sendJson(response,
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    error("Unable to delete student"));

        } catch (Exception e) {

            sendJson(response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    error("Invalid student ID"));
        }
    }

    private JsonObject error(String message) {
        JsonObject result = new JsonObject();
        result.addProperty("error", message);
        return result;
    }

    private JsonObject message(String message) {
        JsonObject result = new JsonObject();
        result.addProperty("message", message);
        return result;
    }
}
