// 1) Put your real Render URL here (used when the page is hosted on Vercel):
const RENDER_URL = "https://student-management-system-xxxx.onrender.com/StudentRegistrationSystem";

// 2) If the page is served by Tomcat itself (Render or localhost), use a relative path.
const onTomcat = location.hostname.endsWith("onrender.com") || location.hostname === "localhost";
const API = (onTomcat ? "/StudentRegistrationSystem" : RENDER_URL) + "/students";

let students = [];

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
  body.innerHTML = students.map(s => `
    <tr>
      <td>${s.id}</td>
      <td>${esc(s.name)}</td>
      <td>${esc(s.email)}</td>
      <td>${esc(s.phone)}</td>
      <td>${esc(s.course)}</td>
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
    course: document.getElementById("course").value.trim()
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
  document.getElementById("course").value = s.course || "";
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
  ["studentId", "name", "email", "phone", "course"].forEach(i => document.getElementById(i).value = "");
  document.getElementById("formTitle").textContent = "Add Student";
  if (clearMsg) show("");
}

loadStudents();
