// 1) Put your real Render URL here (used when the page is hosted on Vercel):
const RENDER_URL = "https://student-registration-form-taob.onrender.com/StudentRegistrationSystem";
// 2) If the page is served by Tomcat itself (Render or localhost), use a relative path.
const onTomcat = location.hostname.endsWith("onrender.com") || location.hostname === "localhost";
const API = (onTomcat ? "/StudentRegistrationSystem" : RENDER_URL) + "/students";

// Edit this list to change the department options.
const DEPARTMENTS = [
  "Computer Science",
  "Information Technology",
  "Artificial Intelligence & Data Science",
  "Electronics & Communication",
  "Electrical & Electronics",
  "Mechanical",
  "Civil",
  "Business Administration",
  "Commerce",
  "Mathematics",
  "Physics",
  "Chemistry",
  "English"
];

let students = [];

function fillDepartments(selected = "") {
  const sel = document.getElementById("department");
  const list = DEPARTMENTS.slice();
  if (selected && !list.includes(selected)) list.push(selected); // keep old custom values
  sel.innerHTML = '<option value="">Select Department</option>' +
    list.map(d => `<option value="${esc(d)}">${esc(d)}</option>`).join("");
  sel.value = selected || "";
}

function show(msg, ok = true) {
  const m = document.getElementById("message");
  m.textContent = msg;
  m.className = ok ? "ok" : "err";
}

async function loadStudents() {
  try {
    const res = await fetch(API);
    const data = await res.json();
    if (!res.ok) throw new Error(data.error || "Failed to load");
    students = data;
    renderTable();
  } catch (e) {
    show("Could not load students: " + e.message, false);
  }
}

function esc(s) {
  return String(s ?? "").replace(/[&<>"']/g, c =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

function renderTable() {
  const body = document.getElementById("studentTable");
  // S.No is always 1,2,3... in order, so it renumbers automatically after a delete.
  body.innerHTML = students.map((s, i) => `
    <tr>
      <td>${i + 1}</td>
      <td>${esc(s.name)}</td>
      <td>${esc(s.email)}</td>
      <td>${esc(s.phone)}</td>
      <td>${esc(s.department)}</td>
      <td><div class="row">
        <button onclick="editStudent(${s.id})">Edit</button>
        <button class="danger" onclick="deleteStudent(${s.id})">Delete</button>
      </div></td>
    </tr>`).join("");
}

async function saveStudent() {
  const id = document.getElementById("studentId").value;
  const student = {
    id: id ? Number(id) : 0,
    name: document.getElementById("name").value.trim(),
    email: document.getElementById("email").value.trim(),
    phone: document.getElementById("phone").value.trim(),
    department: document.getElementById("department").value
  };
  if (!student.name) { show("Name is required", false); return; }

  try {
    const res = await fetch(API, {
      method: id ? "PUT" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(student)
    });
    const data = await res.json();
    if (!res.ok) throw new Error(data.error || "Save failed");
    show(id ? "Student updated" : "Student added");
    resetForm(false);
    loadStudents();
  } catch (e) {
    show("Error: " + e.message, false);
  }
}

function editStudent(id) {
  const s = students.find(x => x.id === id);
  if (!s) return;
  document.getElementById("studentId").value = s.id;
  document.getElementById("name").value = s.name || "";
  document.getElementById("email").value = s.email || "";
  document.getElementById("phone").value = s.phone || "";
  fillDepartments(s.department || "");
  document.getElementById("formTitle").textContent = "Edit Student";
  window.scrollTo({ top: 0, behavior: "smooth" });
}

async function deleteStudent(id) {
  if (!confirm("Delete this student?")) return;
  try {
    const res = await fetch(API + "?id=" + id, { method: "DELETE" });
    const data = await res.json();
    if (!res.ok) throw new Error(data.error || "Delete failed");
    show("Student deleted");
    loadStudents();
  } catch (e) {
    show("Error: " + e.message, false);
  }
}

function resetForm(clearMsg = true) {
  ["studentId", "name", "email", "phone"].forEach(i => document.getElementById(i).value = "");
  fillDepartments("");
  document.getElementById("formTitle").textContent = "Add Student";
  if (clearMsg) show("");
}

fillDepartments("");
loadStudents();
