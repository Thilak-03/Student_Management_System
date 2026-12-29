package com.student;
import com.google.gson.JsonObject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
@WebServlet("/students")
public class StudentServlet extends HttpServlet {
    static class Student {
        int id;
        String studentId;
        String name;
        String email;
        String phone;
        String department;
    }
    private static final Pattern STUDENT_ID = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9-]{2,19}$");
    private static final Pattern NAME = Pattern.compile("^[A-Za-z][A-Za-z .'-]{1,99}$");
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9]+([._%+-][A-Za-z0-9]+)*@([A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^(?:\\+91|91|0)?([6-9]\\d{9})$");
    private static final Set<String> DEPARTMENTS = Set.of(
            "Computer Science",
            "Information Technology",
            "Electronics & Communication",
            "Electrical & Electronics",
            "Mechanical",
            "Civil");

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }
    private static boolean hasNonEnglish(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) > 127) return true;
        }
        return false;
    }
    private static void requireEnglish(String value, String fieldName) {
        if (hasNonEnglish(value)) {
            throw new IllegalArgumentException(fieldName + ": please type in English only (Tamil is not allowed)");
        }
    }
    private static Student validate(Student s) {
        String id = clean(s.studentId).toUpperCase();
        if (id.isEmpty()) throw new IllegalArgumentException("Student ID is required");
        requireEnglish(id, "Student ID");
        if (!STUDENT_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Student ID must be 3-20 characters: letters, numbers and hyphen only");
        }
        s.studentId = id;
        String name = clean(s.name).replaceAll("\\s+", " ");
        if (name.isEmpty()) throw new IllegalArgumentException("Name is required");
        requireEnglish(name, "Name");
        if (!NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("Name must be 2-100 characters: English letters, spaces, . ' - only");
        }
        s.name = name;
        String email = clean(s.email).toLowerCase();
        if (email.isEmpty()) throw new IllegalArgumentException("Email is required");
        requireEnglish(email, "Email");
        if (email.length() > 150 || !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("Enter a valid email, like name@example.com");
        }
        s.email = email;
        String phone = clean(s.phone).replaceAll("[\\s\\-()]", "");
        if (phone.isEmpty()) throw new IllegalArgumentException("Phone number is required");
        requireEnglish(phone, "Phone");
        Matcher m = PHONE.matcher(phone);
        if (!m.matches()) {
            throw new IllegalArgumentException("Enter a valid 10-digit mobile number starting with 6, 7, 8 or 9");
        }
        s.phone = m.group(1);
        String dept = clean(s.department);
        if (dept.isEmpty()) throw new IllegalArgumentException("Please select a department");
        if (!DEPARTMENTS.contains(dept)) throw new IllegalArgumentException("Please select a department from the list");
        s.department = dept;
        return s;
    }
    private static String findDuplicate(Connection c, Student s, int excludeId) throws SQLException {
        String[][] checks = {
                {"student_id", s.studentId, "A student with this Student ID already exists"},
                {"email", s.email, "A student with this email already exists"},
                {"phone", s.phone, "A student with this phone number already exists"}
        };
        for (String[] chk : checks) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT 1 FROM students WHERE " + chk[0] + " = ? AND id <> ? LIMIT 1")) {
                ps.setString(1, chk[1]);
                ps.setInt(2, excludeId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return chk[2];
                }
            }
        }
        return null;
    }
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        List<Student> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, student_id, name, email, phone, department FROM students ORDER BY id ASC")) {
            while (rs.next()) {
                Student s = new Student();
                s.id = rs.getInt("id");
                s.studentId = rs.getString("student_id");
                s.name = rs.getString("name");
                s.email = rs.getString("email");
                s.phone = rs.getString("phone");
                s.department = rs.getString("department");
                list.add(s);
            }
            Http.send(resp, 200, list);
        } catch (Exception e) {
            Http.error(resp, 500, "Server error: " + e.getMessage());
        }
    }
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Student s = validate(Http.read(req, Student.class));
            try (Connection c = DBConnection.getConnection()) {
                String dup = findDuplicate(c, s, 0);
                if (dup != null) {
                    Http.error(resp, 409, dup);
                    return;
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO students (student_id, name, email, phone, department) VALUES (?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, s.studentId);
                    ps.setString(2, s.name);
                    ps.setString(3, s.email);
                    ps.setString(4, s.phone);
                    ps.setString(5, s.department);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) s.id = keys.getInt(1);
                    }
                } catch (SQLIntegrityConstraintViolationException dupKey) {
                    Http.error(resp, 409, "A student with this Student ID, email or phone already exists");
                    return;
                }
            }
            Http.send(resp, 201, s);
        } catch (IllegalArgumentException e) {
            Http.error(resp, 400, e.getMessage());
        } catch (Exception e) {
            Http.error(resp, 500, "Server error: " + e.getMessage());
        }
    }
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Student s = validate(Http.read(req, Student.class));
            if (s.id <= 0) throw new IllegalArgumentException("Student id is missing");

            try (Connection c = DBConnection.getConnection()) {
                String dup = findDuplicate(c, s, s.id);
                if (dup != null) {
                    Http.error(resp, 409, dup);
                    return;
                }
                int changed;
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE students SET student_id=?, name=?, email=?, phone=?, department=? WHERE id=?")) {
                    ps.setString(1, s.studentId);
                    ps.setString(2, s.name);
                    ps.setString(3, s.email);
                    ps.setString(4, s.phone);
                    ps.setString(5, s.department);
                    ps.setInt(6, s.id);
                    changed = ps.executeUpdate();
                } catch (SQLIntegrityConstraintViolationException dupKey) {
                    Http.error(resp, 409, "A student with this Student ID, email or phone already exists");
                    return;
                }
                if (changed == 0) {
                    Http.error(resp, 404, "Student not found");
                    return;
                }
            }
            Http.send(resp, 200, s);
        } catch (IllegalArgumentException e) {
            Http.error(resp, 400, e.getMessage());
        } catch (Exception e) {
            Http.error(resp, 500, "Server error: " + e.getMessage());
        }
    }
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int id;
        try {
            id = Integer.parseInt(req.getParameter("id"));
        } catch (NumberFormatException e) {
            Http.error(resp, 400, "Invalid student id");
            return;
        }
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM students WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            JsonObject o = new JsonObject();
            o.addProperty("deleted", id);
            Http.send(resp, 200, o);
        } catch (Exception e) {
            Http.error(resp, 500, "Server error: " + e.getMessage());
        }
    }
}
