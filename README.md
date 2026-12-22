# Student Management System

A simple web app to manage students. You can add, edit and delete students, and choose the department from a list.

**Live demo:** https://studentform-olive.vercel.app/

> The backend is on a free plan, so the first load may take about a minute.

## Features

- Add, edit and delete students
- Choose the department from a dropdown
- Serial numbers (S.No) update automatically after a delete
- The same email or phone number cannot be added twice
- Checks that the email and phone number are valid

## Technologies used

- **Frontend:** HTML, CSS, JavaScript
- **Backend:** Java (Servlets), Apache Tomcat
- **Database:** TiDB Cloud (MySQL compatible)
- **Build tool:** Maven
- **Deployment:** Docker, Render (backend), Vercel (frontend)
- **Other:** HikariCP (database connection pool), Gson (JSON), Git and GitHub

## How it works

The web page (Vercel) sends requests to the Java backend (Render). The backend reads and saves the data in the TiDB database and sends the result back to the page.

## Project files

- `StudentServlet.java` - add, list, edit and delete students
- `DBConnection.java` - connects to the database
- `AppInit.java` - creates the table when the app starts
- `CorsFilter.java` - allows the Vercel page to call the backend
- `index.html`, `script.js`, `style.css` - the web page

## Note

There is no login. Anyone with the link can edit the data, so do not store real personal details.

## Author

Thilak
