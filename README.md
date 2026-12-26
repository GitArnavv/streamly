# Streamly

A social media app with photos, videos, reels and 24-hour stories.

## Features

- JWT auth with rotating refresh tokens
- Follow users, home feed, profiles
- Likes and comments
- Fuzzy search for posts and people
- Media on Amazon S3, with a local disk fallback

## Tech stack

**Backend:** Java 25, Spring Boot 4, Spring Security, Spring Data JPA, MySQL, Elasticsearch, AWS S3  
**Frontend:** React, Vite, Tailwind CSS, TanStack Query, React Router

## Quick start

You need JDK 25, Node.js (current LTS) and Docker.

**1. Start MySQL and Elasticsearch** (local development only)

```bash
docker run -d --name streamly-mysql -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=streamly mysql:8.4

docker run -d --name streamly-es -p 9200:9200 \
  -e discovery.type=single-node -e xpack.security.enabled=false \
  docker.elastic.co/elasticsearch/elasticsearch:9.1.0
```

**2. Run the backend** (http://localhost:8080)

```bash
cd streamly
SPRING_DATASOURCE_PASSWORD=root ./mvnw spring-boot:run
```

**3. Run the frontend** (http://localhost:5173)

```bash
cd streamly-web
echo "VITE_API_URL=http://localhost:8080" > .env.local
npm install
npm run dev
```

## Configuration

| Variable | Purpose | Default |
|---|---|---|
| `SPRING_DATASOURCE_PASSWORD` | MySQL password | none |
| `SPRING_ELASTICSEARCH_URIS` | Elasticsearch address | `http://localhost:9200` |
| `JWT_SECRET` | Token signing key (32+ bytes) | demo value, override it |
| `AWS_S3_BUCKET`, `AWS_REGION` | Media storage | `streamly-app-2026`, `ap-south-1` |
| `VITE_API_URL` | Backend address for the web app | none |

S3 uses the standard AWS credential chain.

## Docs

See [Architecture](docs/ARCHITECTURE.md).
