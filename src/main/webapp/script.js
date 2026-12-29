const RENDER_URL = "https://student-registration-form-taob.onrender.com/StudentRegistrationSystem";
const onTomcat = location.hostname.endsWith("onrender.com") || location.hostname === "localhost";
const BASE = onTomcat ? "/StudentRegistrationSystem" : RENDER_URL;
const DEPARTMENTS = [
  "Computer Science",
  "Information Technology",
  "Electronics & Communication",
  "Electrical & Electronics",
  "Mechanical",
  "Civil"
];
const RULES = {
  studentId: /^[A-Za-z0-9][A-Za-z0-9-]{2,19}$/,                      
  name: /^[A-Za-z][A-Za-z .'-]{1,99}$/,                                
  email: /^[A-Za-z0-9]+([._%+-][A-Za-z0-9]+)*@([A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?\.)+[A-Za-z]{2,}$/,
  phone: /^(?:\+91|91|0)?[6-9]\d{9}$/                                  
};
const FIELDS = {
  studentCode: "studentCode",
  name: "name",
  email: "email",
  phone: "phone",
  department: "department"
};

let students = [];
function $(id) { return document.getElementById(id); }
function esc(s) {
  return String(s ?? "").replace(/[&<>"']/g, c =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}
function show(msg, ok = true) {
  const m = $("message");
  m.textContent = msg;
  m.className = ok ? "ok" : "err";
}
function setLoading(on) { $("loading").hidden = !on; }
function sleep(ms) { return new Promise(r => setTimeout(r, ms)); }
const NON_ENGLISH = /[^\x00-\x7F]/;
const ENGLISH_ONLY_MSG = "Please type in English only (Tamil is not allowed)";
function checkForm(v) {
  const e = {};
  const code = (v.studentCode || "").trim();
  if (!code) e.studentCode = "Student ID is required";
  else if (NON_ENGLISH.test(code)) e.studentCode = ENGLISH_ONLY_MSG;
  else if (!RULES.studentId.test(code)) e.studentCode = "3-20 characters: letters, numbers and hyphen only";
  const name = (v.name || "").trim().replace(/\s+/g, " ");
  if (!name) e.name = "Name is required";
  else if (NON_ENGLISH.test(name)) e.name = ENGLISH_ONLY_MSG;
  else if (!RULES.name.test(name)) e.name = "2-100 characters: English letters, spaces, . ' - only";
  const email = (v.email || "").trim();
  if (!email) e.email = "Email is required";
  else if (NON_ENGLISH.test(email)) e.email = ENGLISH_ONLY_MSG;
  else if (email.length > 150 || !RULES.email.test(email)) e.email = "Enter a valid email, like name@example.com";
  const phone = (v.phone || "").replace(/[\s\-()]/g, "");
  if (!phone) e.phone = "Phone number is required";
  else if (NON_ENGLISH.test(phone)) e.phone = ENGLISH_ONLY_MSG;
  else if (!RULES.phone.test(phone)) e.phone = "Enter a valid 10-digit mobile number starting with 6, 7, 8 or 9";
  if (!v.department) e.department = "Please select a department";
  else if (!DEPARTMENTS.includes(v.department)) e.department = "Please select a department from the list";
  return e;
}
function showFieldErrors(errors) {
  Object.keys(FIELDS).forEach(f => {
    $("err-" + f).textContent = errors[f] || "";
    $(f).classList.toggle("invalid", !!errors[f]);
  });
}
function clearFieldError(f) {
  $("err-" + f).textContent = "";
  $(f).classList.remove("invalid");
}
async function api(path, options = {}) {
  const slowTimer = setTimeout(() => setLoading(true), 3000);
  const ctrl = new AbortController();
  const killTimer = setTimeout(() => ctrl.abort(), 120000);
  try {
    const res = await fetch(BASE + path, {
      ...options,
      headers: { "Content-Type": "application/json" },
      signal: ctrl.signal
    });
    let data = null;
    try { data = await res.json(); } catch (e) { /* no JSON body */ }
    if (!res.ok) throw new Error((data && data.error) || "Request failed (" + res.status + ")");
    return data;
  } catch (e) {
    if (e.name === "AbortError") throw new Error("The server took too long to respond. Please try again.");
    if (e instanceof TypeError) {
      const err = new Error("Cannot reach the server. It may be waking up, so wait a minute and try again.");
      err.network = true;
      throw err;
    }
    throw e;
  } finally {
    clearTimeout(slowTimer);
    clearTimeout(killTimer);
    setLoading(false);
  }
}
function fillDepartments(selected = "") {
  const sel = $("department");
  sel.innerHTML = '<option value="">Select Department *</option>' +
    DEPARTMENTS.map(d => `<option value="${esc(d)}">${esc(d)}</option>`).join("");
  sel.value = DEPARTMENTS.includes(selected) ? selected : "";
}
async function loadStudents(attempt = 1) {
  try {
    students = await api("/students");
    renderTable();
  } catch (e) {
    if (e.network && attempt < 4) {         
      show("Waiting for the server... (try " + attempt + " of 3)");
      setLoading(true);
      await sleep(8000);
      return loadStudents(attempt + 1);
    }
    show("Could not load students: " + e.message, false);
  }
}
function renderTable() {
  const body = $("studentTable");
  if (!students.length) {
    body.innerHTML = '<tr><td colspan="7" class="empty">No students yet. Add one above.</td></tr>';
    return;
  }
  body.innerHTML = students.map((s, i) => `
    <tr>
      <td>${i + 1}</td>
      <td>${esc(s.studentId)}</td>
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
function formValues() {
  return {
    studentCode: $("studentCode").value,
    name: $("name").value,
    email: $("email").value,
    phone: $("phone").value,
    department: $("department").value
  };
}
async function saveStudent() {
  const id = $("studentId").value;
  const v = formValues();
  const errors = checkForm(v);
  showFieldErrors(errors);
  const bad = Object.keys(FIELDS).find(f => errors[f]);
  if (bad) {
    show("Please fix the fields marked in red.", false);
    $(bad).focus();
    return;
  }
  const student = {
    id: id ? Number(id) : 0,
    studentId: v.studentCode.trim(),
    name: v.name.trim(),
    email: v.email.trim(),
    phone: v.phone.trim(),
    department: v.department
  };
  const btn = $("saveBtn");
  btn.disabled = true;
  try {
    await api("/students", { method: id ? "PUT" : "POST", body: JSON.stringify(student) });
    show(id ? "Student updated" : "Student added");
    resetForm(false);
    loadStudents();
  } catch (e) {
    show(e.message, false);  
  } finally {
    btn.disabled = false;
  }
}
function editStudent(id) {
  const s = students.find(x => x.id === id);
  if (!s) return;
  showFieldErrors({});
  $("studentId").value = s.id;
  $("studentCode").value = s.studentId || "";
  $("name").value = s.name || "";
  $("email").value = s.email || "";
  $("phone").value = s.phone || "";
  fillDepartments(s.department || "");
  $("formTitle").textContent = "Edit Student";
  window.scrollTo({ top: 0, behavior: "smooth" });
}
async function deleteStudent(id) {
  if (!confirm("Delete this student?")) return;
  try {
    await api("/students?id=" + id, { method: "DELETE" });
    show("Student deleted");
    loadStudents();
  } catch (e) {
    show(e.message, false);
  }
}
function resetForm(clearMsg = true) {
  ["studentId", "studentCode", "name", "email", "phone"].forEach(i => $(i).value = "");
  fillDepartments("");
  showFieldErrors({});
  $("formTitle").textContent = "Add Student";
  if (clearMsg) show("");
}
const TEXT_FIELDS = ["studentCode", "name", "email", "phone"];
Object.keys(FIELDS).forEach(f => {
  $(f).addEventListener("input", () => {
    if (TEXT_FIELDS.includes(f)) {
      const el = $(f);
      const cleaned = el.value.replace(/[^\x00-\x7F]/g, "");
      if (cleaned !== el.value) {
        el.value = cleaned;
        $("err-" + f).textContent = ENGLISH_ONLY_MSG;
        el.classList.add("invalid");
        return;
      }
    }
    clearFieldError(f);
  });
  $(f).addEventListener("change", () => clearFieldError(f));
});
fillDepartments("");
loadStudents();
