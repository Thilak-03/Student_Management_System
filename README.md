# Setup

## Render -> Environment variables
DB_HOST      = gateway01.xxxxx.prod.aws.tidbcloud.com   (from TiDB Cloud "Connect")
DB_PORT      = 4000
DB_NAME      = test            (your TiDB database name)
DB_USER      = xxxxxxxx.root   (full username including the prefix)
DB_PASSWORD  = your TiDB password
ALLOWED_ORIGIN = https://studentregistrationform-red.vercel.app   (optional)

## Test after deploy
https://YOUR-APP.onrender.com/StudentRegistrationSystem/DatabaseTestServlet
https://YOUR-APP.onrender.com/StudentRegistrationSystem/students
https://YOUR-APP.onrender.com/StudentRegistrationSystem/        (frontend, served by Tomcat)

## Vercel (optional)
Deploy the 3 files from src/main/webapp (index.html, script.js, style.css).
Edit RENDER_URL at the top of script.js first.
