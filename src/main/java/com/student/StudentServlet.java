package com.student;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
@WebServlet(urlPatterns = "/students", loadOnStartup = 1)
public class StudentServlet extends HttpServlet {
    private final Gson gson = new Gson();
    static class Student {
        int id;
        String name;
        String email;
        String phone;
        String department;
    }
    @Override
    public void init() throws ServletException {
        try (Connection c = DBConnection.getConnection();
             Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS students ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "name VARCHAR(100) NOT NULL,"
                    + "email VARCHAR(150),"
                    + "phone VARCHAR(20),"
                    + "department VARCHAR(100))");
            boolean hasCourse = false, hasDepartment = false;
            DatabaseMetaData md = c.getMetaData();
            try (ResultSet rs = md.getColumns(c.getCatalog(), null, "students", null)) {
                while (rs.next()) {
                    String col = rs.getString("COLUMN_NAME");
                    if ("course".equalsIgnoreCase(col)) hasCourse = true;
                    if ("department".equalsIgnoreCase(col)) hasDepartment = true;
                }
            }
            if (hasCourse && !hasDepartment) {
                s.executeUpdate("ALTER TABLE students CHANGE COLUMN course department VARCHAR(100)");
            } else if (!hasDepartment) {
                s.executeUpdate("ALTER TABLE students ADD COLUMN department VARCHAR(100)");
            }
        } catch (Exception e) {
            log("Could not prepare students table on startup", e);
        }
    }
    private void send(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(gson.toJson(body));
    }
    private void error(HttpServletResponse resp, int status, Exception e) throws IOException {
        JsonObject o = new JsonObject();
        o.addProperty("error", e instanceof IllegalArgumentException
                ? e.getMessage()
                : e.getClass().getSimpleName() + ": " + e.getMessage());
        send(resp, status, o);
    }
    private Student readStudent(HttpServletRequest req) throws IOException {
        String body = req.getReader().lines().collect(Collectors.joining());
        Student s = gson.fromJson(body, Student.class);
        if (s == null || s.name == null || !s.name.trim().matches("^\\p{L}[\\p{L} .'-]{1,99}$")) {
            throw new IllegalArgumentException("Invalid name");
        }
        s.name = s.name.trim();
        if (s.email != null && !s.email.isBlank()
                && !s.email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$")) {
            throw new IllegalArgumentException("Invalid email");
        }
        if (s.phone != null && !s.phone.isBlank()
                && !s.phone.trim().matches("^[6-9]\\d{9}$")) {
            throw new IllegalArgumentException("Phone must be 10 digits starting with 6-9");
        }
        return s;
    }
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        List<Student> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, name, email, phone, department FROM students ORDER BY id ASC")) {
            while (rs.next()) {
                Student s = new Student();
                s.id = rs.getInt("id");
                s.name = rs.getString("name");
                s.email = rs.getString("email");
                s.phone = rs.getString("phone");
                s.department = rs.getString("department");
                list.add(s);
            }
            send(resp, 200, list);
        } catch (Exception e) {
            error(resp, 500, e);
        }
    }
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Student s = readStudent(req);
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT INTO students (name, email, phone, department) VALUES (?,?,?,?)",
                         Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, s.name);
                ps.setString(2, s.email);
                ps.setString(3, s.phone);
                ps.setString(4, s.department);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) s.id = keys.getInt(1);
                }
            }
            send(resp, 201, s);
        } catch (IllegalArgumentException e) {
            error(resp, 400, e);
        } catch (Exception e) {
            error(resp, 500, e);
        }
    }
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Student s = readStudent(req);
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "UPDATE students SET name=?, email=?, phone=?, department=? WHERE id=?")) {
                ps.setString(1, s.name);
                ps.setString(2, s.email);
                ps.setString(3, s.phone);
                ps.setString(4, s.department);
                ps.setInt(5, s.id);
                ps.executeUpdate();
            }
            send(resp, 200, s);
        } catch (IllegalArgumentException e) {
            error(resp, 400, e);
        } catch (Exception e) {
            error(resp, 500, e);
        }
    }
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            int id = Integer.parseInt(req.getParameter("id"));
            try (Connection c = DBConnection.getConnection();
                 PreparedStatement ps = c.prepareStatement("DELETE FROM students WHERE id=?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
            JsonObject o = new JsonObject();
            o.addProperty("deleted", id);
            send(resp, 200, o);
        } catch (NumberFormatException e) {
            error(resp, 400, e);
        } catch (Exception e) {
            error(resp, 500, e);
        }
    }
}
