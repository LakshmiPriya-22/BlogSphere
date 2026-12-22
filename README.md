# Inkwell – Multi-User Blogging Platform

| Layer    | Technology                                   |
|----------|----------------------------------------------|
| Frontend | React.js (Vite), React Router, Axios         |
| Backend  | Java 17, Spring Boot 3.2, Spring Data JPA    |
| Database | MySQL 8                                      |
| Security | Spring Security + JWT (stateless), BCrypt    |
| API      | REST (JSON) consumed through Axios           |

## Features
- **Authentication**: register, log in, JWT-secured API, role based access (USER / ADMIN)
- **Articles**: create, edit, save as draft, publish / unpublish, delete (own articles only)
- **Explore**: public listing, keyword search (title, summary, content, author), category filter, pagination
- **Engagement**: like / unlike, comment (delete own comment, or any comment on your article), follow / unfollow authors, "authors I follow" feed
- **Author profiles**: bio, avatar URL, follower counts, published articles
- **Personal dashboard**: stats (published, drafts, likes, comments, followers), article management, following list, profile editing
- **Admin panel**: platform stats, suspend / reinstate / delete users, hide / unhide / delete inappropriate articles, delete comments, manage categories

## Prerequisites
- JDK 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8 running on `localhost:3306`

## 1. Database
The database `blogdb` and all tables are created automatically on first start
(`createDatabaseIfNotExist=true`, `ddl-auto=update`). You only need a MySQL user that can create databases.

Edit `backend/src/main/resources/application.properties` or set environment variables:
```
DB_USERNAME=root
DB_PASSWORD=root
JWT_SECRET=<at least 32 random characters>
```

## 2. Run the backend
```
cd backend
mvn spring-boot:run
```
API runs on http://localhost:8080. On first start it creates the categories and an admin account:

| Email           | Password |
|-----------------|----------|
| admin@blog.com  | admin123 |

Change these in `application.properties` (`app.admin.*`) before deploying anywhere real.

## 3. Run the frontend
```
cd frontend
npm install
npm run dev
```
Open http://localhost:5173. The API URL is set in `frontend/.env` (`VITE_API_URL`).

## REST API

| Method | Endpoint | Access |
|--------|----------|--------|
| POST | /api/auth/register, /api/auth/login | public |
| GET | /api/articles?q=&categoryId=&authorId=&page= | public |
| GET | /api/articles/{id}, /api/articles/{id}/comments | public (drafts/hidden: owner/admin only) |
| GET | /api/categories, /api/users/{id}/profile | public |
| GET | /api/articles/mine, /api/articles/feed | user |
| POST / PUT / DELETE | /api/articles, /api/articles/{id} | owner |
| PATCH | /api/articles/{id}/status?value=PUBLISHED\|DRAFT | owner |
| POST | /api/articles/{id}/like | user |
| POST / DELETE | /api/articles/{id}/comments, /{id}/comments/{cid} | user (delete: comment owner, article owner, admin) |
| POST | /api/users/{id}/follow | user (toggle) |
| GET / PUT | /api/users/me | user |
| GET | /api/users/me/dashboard, /api/users/me/following | user |
| GET | /api/admin/stats, /users, /articles, /comments | admin |
| PATCH | /api/admin/users/{id}/ban, /api/admin/articles/{id}/hide | admin (toggle) |
| DELETE | /api/admin/users/{id}, /articles/{id}, /comments/{id}, /categories/{id} | admin |
| POST | /api/admin/categories | admin |

Send the token as `Authorization: Bearer <jwt>` (the Axios interceptor in `frontend/src/api.js` does this automatically).

## Project structure
```
blog-platform/
├── backend/   (Spring Boot: config, security, model, repository, service, controller, dto)
└── frontend/  (React: pages, components, AuthContext, api.js)
```

## Notes
- Suspended users cannot log in and their existing tokens stop working; their articles disappear from public pages.
- Article text is rendered as plain text, which avoids XSS from user content.
- Production build of the frontend: `npm run build` (output in `frontend/dist`).
