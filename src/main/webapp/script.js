
document.addEventListener("DOMContentLoaded", () => {

    // Actual Render API URL
    const API_URL =
        "https://student-registration-form-taob.onrender.com/StudentRegistrationSystem/students";

    const form = document.getElementById("studentForm");
    const tableBody = document.getElementById("studentTable");
    const status = document.getElementById("status");
    const clearBtn = document.getElementById("clearBtn");
    const saveBtn = document.getElementById("saveBtn");
    const studentId = document.getElementById("studentId");

    // Display status messages
    function showStatus(message, isError = false) {
        status.textContent = message;
        status.style.color = isError ? "#b00020" : "#087443";
    }

    // Common API request function
    async function request(url, options = {}) {

        const response = await fetch(url, options);
        const text = await response.text();

        if (!response.ok) {
            throw new Error(
                `HTTP ${response.status}: ${text
                    .replace(/<[^>]*>/g, " ")
                    .trim()
                    .slice(0, 200)}`
            );
        }

        if (!text.trim()) {
            return {};
        }

        try {
            return JSON.parse(text);
        } catch {
            throw new Error(
                "Invalid server response. Expected JSON but received HTML or other text."
            );
        }
    }

    // Load all student records
    async function loadStudents() {

        try {
            showStatus("Loading student records...");

            const students = await request(API_URL, {
                method: "GET",
                headers: {
                    "Accept": "application/json"
                }
            });

            if (!Array.isArray(students)) {
                throw new Error("Invalid student data received.");
            }

            tableBody.replaceChildren();

            if (students.length === 0) {

                const row = document.createElement("tr");
                const cell = document.createElement("td");

                cell.colSpan = 7;
                cell.textContent = "No student records found.";

                row.appendChild(cell);
                tableBody.appendChild(row);

                showStatus("No student records available.");
                return;
            }

            students.forEach(student => {

                const row = document.createElement("tr");

                const values = [
                    student.id,
                    student.name,
                    student.register_no ?? student.registerNo,
                    student.department,
                    student.email,
                    student.phone
                ];

                values.forEach(value => {

                    const cell = document.createElement("td");
                    cell.textContent = value ?? "";

                    row.appendChild(cell);
                });

                // Edit and Delete buttons
                const actionCell = document.createElement("td");

                const editBtn = document.createElement("button");
                editBtn.type = "button";
                editBtn.textContent = "Edit";

                editBtn.addEventListener("click", () => {
                    fillForm(student);
                });

                const deleteBtn = document.createElement("button");
                deleteBtn.type = "button";
                deleteBtn.textContent = "Delete";
                deleteBtn.style.marginLeft = "5px";

                deleteBtn.addEventListener("click", () => {
                    deleteStudent(student.id);
                });

                actionCell.append(editBtn, deleteBtn);
                row.appendChild(actionCell);

                tableBody.appendChild(row);
            });

            showStatus("Student records loaded successfully.");

        } catch (error) {

            console.error("Load records failed:", error);

            tableBody.innerHTML =
                '<tr><td colspan="7">Unable to load records.</td></tr>';

            showStatus(error.message, true);
        }
    }

    // Register or update student
    form.addEventListener("submit", async event => {

        event.preventDefault();

        const student = {

            name: document.getElementById("name").value.trim(),

            register_no: document.getElementById("registerNo").value.trim(),

            department: document.getElementById("department").value,

            email: document.getElementById("email").value.trim(),

            phone: document.getElementById("phone").value.trim()
        };

        if (Object.values(student).some(value => !value)) {

            showStatus("Please fill in all required fields.", true);
            return;
        }

        saveBtn.disabled = true;

        try {

            const editing = Boolean(studentId.value);

            const url = editing
                ? `${API_URL}?id=${encodeURIComponent(studentId.value)}`
                : API_URL;

            await request(url, {

                method: editing ? "PUT" : "POST",

                headers: {
                    "Content-Type": "application/json",
                    "Accept": "application/json"
                },

                body: JSON.stringify(student)
            });

            showStatus(
                editing
                    ? "Student updated successfully."
                    : "Student registered successfully."
            );

            form.reset();
            studentId.value = "";

            saveBtn.textContent = "Register Student";

            await loadStudents();

        } catch (error) {

            console.error("Save student failed:", error);
            showStatus(error.message, true);

        } finally {

            saveBtn.disabled = false;
        }
    });

    // Fill form for editing
    function fillForm(student) {

        studentId.value = student.id ?? "";

        document.getElementById("name").value =
            student.name ?? "";

        document.getElementById("registerNo").value =
            student.register_no ?? student.registerNo ?? "";

        document.getElementById("department").value =
            student.department ?? "";

        document.getElementById("email").value =
            student.email ?? "";

        document.getElementById("phone").value =
            student.phone ?? "";

        saveBtn.textContent = "Update Student";

        showStatus("Edit the details and click Update Student.");

        form.scrollIntoView({
            behavior: "smooth",
            block: "start"
        });
    }

    // Delete student
    async function deleteStudent(id) {

        if (!confirm("Are you sure you want to delete this student?")) {
            return;
        }

        try {

            await request(
                `${API_URL}?id=${encodeURIComponent(id)}`,
                {
                    method: "DELETE",
                    headers: {
                        "Accept": "application/json"
                    }
                }
            );

            showStatus("Student deleted successfully.");

            await loadStudents();

        } catch (error) {

            console.error("Delete student failed:", error);
            showStatus(error.message, true);
        }
    }

    // Clear form
    clearBtn.addEventListener("click", () => {

        form.reset();
        studentId.value = "";

        saveBtn.textContent = "Register Student";

        showStatus("Form cleared.");
    });

    // Initial loading
    loadStudents();

});
