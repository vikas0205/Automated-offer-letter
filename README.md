# NexaCraft HR Suite
Enterprise HR Management, Recruitment & Offer Letter Automation Platform for **NexaCraft Private Limited**.

## Architecture
- **Frontend**: React 18, TypeScript, Vite, Tailwind CSS, Shadcn-style UI, Lucide Icons, TanStack Query, React Router, Recharts
- **Backend**: Java 21, Spring Boot 3.4.4, Spring Security (JWT + BCrypt + RBAC), Spring Data JPA, Flyway
- **Database**: PostgreSQL
- **Document Engine**: OpenPDF (multi-page PDF with letterhead & page numbering), Apache POI (DOCX & Excel XLSX exports), live HTML preview & editor

## Workspaces
1. **Technical Department** (Blue theme) — `NC-TECH-YYYY-XXXX`
2. **Freelance HR Department** (Purple theme) — `NC-HR-YYYY-XXXX`
3. **Telecaller / Non-Technical Department** (Green theme) — `NC-TEL-YYYY-XXXX`

## Local Development
### Backend
1. Configure PostgreSQL (`nexacraft_hr`) or set environment variables from `backend/.env.example`.
2. Run:
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```
3. Run tests:
   ```bash
   cd backend
   ./mvnw test
   ```

### Frontend
1. Configure `VITE_API_BASE_URL` in `frontend/.env` (defaults to `http://localhost:8080/api`).
2. Run:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
