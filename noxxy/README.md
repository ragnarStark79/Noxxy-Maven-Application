# Noxxy - Notes Management API

A comprehensive RESTful API for managing notes with advanced features including folders, favorites, reminders, archive, and trash with 30-day retention policy. Built with Spring Boot, MongoDB, and JWT authentication.

## 🚀 Features

- **User Authentication**
  - JWT-based authentication with BCrypt password hashing
  - User registration and login
  - Secure password storage

- **Note Management**
  - Create, read, update, and delete notes
  - Soft delete with 30-day retention in trash
  - Restore notes from trash
  - Permanent deletion (only for trashed notes)

- **Organization**
  - Folder-based organization
  - Favorite notes for quick access
  - Archive notes to declutter active workspace

- **Reminders**
  - Set reminders with ISO-8601 timestamps
  - Query upcoming reminders (next 24 hours)
  - Ready for notification integration

- **Scheduled Maintenance**
  - Automatic trash cleanup (runs daily at 2 AM)
  - Manual cleanup endpoint for on-demand operations

- **API Documentation**
  - Interactive Swagger UI at `/swagger-ui.html`
  - Complete OpenAPI 3.0 specification

## 📋 Prerequisites

- **Java 17** or higher
- **Maven 3.6+**
- **MongoDB 7.0+** (or use Docker Compose)
- **Docker** (optional, for containerized deployment)

## 🛠️ Tech Stack

- **Framework:** Spring Boot 3.2.1
- **Language:** Java 17
- **Database:** MongoDB
- **Security:** Spring Security + JWT (jjwt 0.11.5)
- **Validation:** Jakarta Validation
- **API Documentation:** Springdoc OpenAPI
- **Build Tool:** Maven
- **Testing:** JUnit 5, Mockito, Spring Boot Test, Flapdoodle Embedded MongoDB

## 📁 Project Structure

```
noxxy/
├── src/
│   ├── main/
│   │   ├── java/com/example/noxxy/
│   │   │   ├── config/          # Security, JWT, OpenAPI configuration
│   │   │   ├── controller/      # REST controllers
│   │   │   ├── dto/             # Request/Response DTOs
│   │   │   ├── model/           # MongoDB @Document classes
│   │   │   ├── repository/      # Spring Data repositories
│   │   │   ├── service/         # Business logic
│   │   │   ├── util/            # JWT utilities
│   │   │   └── NoxxyApplication.java
│   │   └── resources/
│   │       ├── application.yml
│   │       └── data/seed.json
│   └── test/
│       ├── java/...             # Unit & integration tests
│       └── resources/
│           └── application-test.yml
├── Dockerfile
├── docker-compose.yml
├── .github/workflows/ci.yml
├── pom.xml
└── README.md
```

## 🚀 Quick Start

### Method 1: Using Docker Compose (Recommended)

```bash
# Clone the repository
git clone <repository-url>
cd noxxy

# Build and run with Docker Compose
docker-compose up --build

# Application will be available at http://localhost:8080
# Swagger UI: http://localhost:8080/swagger-ui.html
```

### Method 2: Local Development

```bash
# 1. Start MongoDB
# Using Docker:
docker run -d -p 27017:27017 --name mongodb mongo:7.0

# Or install MongoDB locally

# 2. Build the project
mvn clean package

# 3. Run the application
java -jar target/noxxy-0.0.1-SNAPSHOT.jar

# Or use Maven:
mvn spring-boot:run
```

## ⚙️ Configuration

### Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `MONGODB_URI` | MongoDB connection string | `mongodb://localhost:27017/noxxy` |
| `JWT_SECRET` | Secret key for JWT signing (min 256 bits) | `noxxy-super-secret-key-change-this-in-production-minimum-256-bits` |
| `JWT_EXPIRATION_MS` | JWT token expiration in milliseconds | `86400000` (24 hours) |
| `SERVER_PORT` | Application port | `8080` |
| `SPRING_PROFILES_ACTIVE` | Active Spring profile | `dev` |

### Setting Environment Variables

**Linux/Mac:**
```bash
export MONGODB_URI=mongodb://localhost:27017/noxxy
export JWT_SECRET=your-256-bit-secret-key
```

**Windows:**
```cmd
set MONGODB_URI=mongodb://localhost:27017/noxxy
set JWT_SECRET=your-256-bit-secret-key
```

**Docker Compose:**
Edit `docker-compose.yml` environment section or create a `.env` file:
```env
JWT_SECRET=your-production-secret-key
JWT_EXPIRATION_MS=86400000
```

## 📚 API Endpoints

### Authentication

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| POST | `/api/auth/register` | Register new user | No |
| POST | `/api/auth/login` | Login and get JWT token | No |

### User

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| GET | `/api/user/me` | Get current user profile | Yes |

### Notes

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| POST | `/api/notes` | Create a new note | Yes |
| GET | `/api/notes` | List notes (supports filters) | Yes |
| GET | `/api/notes/{id}` | Get note by ID | Yes |
| PUT | `/api/notes/{id}` | Update note | Yes |
| DELETE | `/api/notes/{id}` | Move note to trash | Yes |
| POST | `/api/notes/{id}/restore` | Restore from trash | Yes |
| DELETE | `/api/notes/{id}/permanent` | Permanently delete | Yes |
| POST | `/api/notes/{id}/favorite` | Toggle favorite | Yes |
| POST | `/api/notes/{id}/archive` | Toggle archive | Yes |
| POST | `/api/notes/{id}/reminder` | Set reminder | Yes |
| GET | `/api/notes/reminders/upcoming` | Get upcoming reminders | Yes |

**Query Parameters for `/api/notes`:**
- `folderId` - Filter by folder
- `favorites=true` - Show only favorites
- `archived=true` - Show only archived
- `includeTrash=true` - Include trashed notes

### Folders

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| POST | `/api/folders` | Create folder | Yes |
| GET | `/api/folders` | List folders | Yes |
| PUT | `/api/folders/{id}` | Update folder | Yes |
| DELETE | `/api/folders/{id}` | Delete folder | Yes |

### Maintenance

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| GET | `/api/maintenance/trash/cleanup` | Manual trash cleanup | Yes |

## 🔐 Example API Usage

### 1. Register a new user

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "demo",
    "email": "demo@example.com",
    "password": "password123"
  }'
```

**Response:**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer"
}
```

### 2. Login

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "demo",
    "password": "password123"
  }'
```

### 3. Create a note (with JWT token)

```bash
TOKEN="your-jwt-token-here"

curl -X POST http://localhost:8080/api/notes \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "title": "My First Note",
    "content": "This is the content of my note",
    "reminderAt": "2024-12-25T10:00:00"
  }'
```

### 4. List all notes

```bash
curl -X GET http://localhost:8080/api/notes \
  -H "Authorization: Bearer $TOKEN"
```

### 5. Move note to trash

```bash
NOTE_ID="your-note-id"

curl -X DELETE http://localhost:8080/api/notes/$NOTE_ID \
  -H "Authorization: Bearer $TOKEN"
```

### 6. Restore from trash

```bash
curl -X POST http://localhost:8080/api/notes/$NOTE_ID/restore \
  -H "Authorization: Bearer $TOKEN"
```

### 7. Toggle favorite

```bash
curl -X POST http://localhost:8080/api/notes/$NOTE_ID/favorite \
  -H "Authorization: Bearer $TOKEN"
```

### 8. Create a folder

```bash
curl -X POST http://localhost:8080/api/folders \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Work"
  }'
```

## 🧪 Testing

### Run all tests

```bash
mvn clean test
```

### Run specific test class

```bash
mvn test -Dtest=AuthServiceTest
```

### Run integration tests only

```bash
mvn verify
```

### Test coverage

```bash
mvn clean test jacoco:report
# Report available at: target/site/jacoco/index.html
```

## 🐳 Docker Commands

### Build Docker image

```bash
docker build -t noxxy:latest .
```

### Run with Docker

```bash
# Start MongoDB
docker run -d -p 27017:27017 --name mongodb mongo:7.0

# Run application
docker run -d -p 8080:8080 \
  --name noxxy-app \
  -e MONGODB_URI=mongodb://host.docker.internal:27017/noxxy \
  -e JWT_SECRET=your-secret-key \
  noxxy:latest
```

### Docker Compose

```bash
# Start all services
docker-compose up -d

# View logs
docker-compose logs -f

# Stop all services
docker-compose down

# Rebuild and start
docker-compose up --build

# Clean up (including volumes)
docker-compose down -v
```

## 🔄 CI/CD

The project includes a GitHub Actions workflow (`.github/workflows/ci.yml`) that:

1. Runs on push/pull requests to main/develop branches
2. Sets up Java 17 and Maven
3. Caches dependencies for faster builds
4. Builds the project
5. Runs all tests
6. Generates test reports
7. Uploads build artifacts
8. Optionally builds Docker image on main branch

## 📊 Monitoring & Health

Access the following endpoints for monitoring:

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **API Docs:** `http://localhost:8080/api-docs`

## 🔒 Security Notes

1. **Change JWT Secret:** Always use a strong, random secret in production (minimum 256 bits)
2. **HTTPS:** Use HTTPS in production environments
3. **MongoDB Security:** Enable authentication for MongoDB in production
4. **Password Policy:** Implement stronger password policies as needed
5. **Rate Limiting:** Consider adding rate limiting for login endpoints
6. **CORS:** Configure CORS appropriately for your frontend

## 🗑️ Trash Cleanup Policy

- Notes moved to trash are **soft-deleted** (marked with `deletedAt` timestamp)
- Trashed notes are **automatically deleted after 30 days**
- Scheduled job runs **daily at 2 AM**
- **Manual cleanup** available via `/api/maintenance/trash/cleanup`
- Notes must be in trash to be permanently deleted

## 🎯 Future Enhancements (TODO)

- [ ] **Email Notifications** - Send email reminders for upcoming notes
- [ ] **Push Notifications** - Real-time push notifications for reminders
- [ ] **Role-Based Access Control** - Add ROLE_USER and ROLE_ADMIN
- [ ] **Note Sharing** - Share notes with other users
- [ ] **Rich Text Support** - Support markdown or HTML content
- [ ] **File Attachments** - Attach files to notes
- [ ] **Tags** - Add tagging system for better organization
- [ ] **Search** - Full-text search across notes
- [ ] **Activity Logs** - Track user actions and changes
- [ ] **Export/Import** - Export notes to JSON/PDF, import from other apps
- [ ] **Two-Factor Authentication** - Add 2FA for enhanced security
- [ ] **Mobile Apps** - Native iOS and Android apps
- [ ] **Web Frontend** - React/Vue.js frontend application

## 📄 License

This project is licensed under the MIT License.

## 👥 Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add some amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 📞 Support

For issues and questions:
- Create an issue in the GitHub repository
- Contact: dev@noxxy.com

## 🙏 Acknowledgments

Built with:
- [Spring Boot](https://spring.io/projects/spring-boot)
- [MongoDB](https://www.mongodb.com/)
- [JWT.io](https://jwt.io/)
- [Swagger/OpenAPI](https://swagger.io/)

---

**Made with ❤️ by the Noxxy Development Team**
