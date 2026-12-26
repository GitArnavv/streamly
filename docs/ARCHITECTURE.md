# Streamly architecture

## 1. Overview

A React single-page app talks to one Spring Boot service over REST. The service is a layered monolith.

```mermaid
flowchart LR
    Web[React SPA] -->|REST + JWT| API[Spring Boot API]
    API -->|JPA| DB[(MySQL)]
    API -->|index and search| ES[(Elasticsearch)]
    API -->|upload and presign| S3[(Amazon S3)]
    API -.->|fallback| Disk[(Local disk)]
    Web -->|presigned URL| S3
    Web -->|/api/media| API
```

## 2. Backend layers

```mermaid
flowchart TD
    F[JWT filter] --> C[Controllers]
    C --> S[Services]
    S --> R[Repositories]
    R --> D[(MySQL / Elasticsearch)]
```

| Package | Responsibility |
|---|---|
| `config` | Security, CORS, JWT filter, S3 clients |
| `controller` | HTTP mapping and request validation |
| `service` | Business rules, storage, search sync |
| `repository` | JPA and Elasticsearch queries |
| `entity` / `document` | Database tables / search indexes |
| `dto` | Request and response records |
| `exception` | Domain errors mapped to HTTP responses |

## 3. Data model

```mermaid
erDiagram
    USERS ||--o{ POSTS : creates
    USERS ||--o{ COMMENTS : writes
    USERS ||--o{ POST_LIKES : gives
    USERS ||--o{ FOLLOWS : "follower or followee"
    USERS ||--o{ REFRESH_TOKENS : owns
    POSTS ||--o{ COMMENTS : has
    POSTS ||--o{ POST_LIKES : receives
```

- Post types are `VIDEO`, `IMAGE`, `REEL` and `STORY`.
- Unique constraints on `(user_id, post_id)` and `(follower_id, followee_id)` stop duplicate likes and follows.
- `refresh_tokens.user_id` is a plain column, not a JPA relationship.
- Hibernate manages the schema (`ddl-auto: update`).

## 4. Key flows

### Authentication

Access tokens last 15 minutes and refresh tokens 7 days. Each refresh revokes the old token. Reusing a revoked token revokes all of that user's sessions.

```mermaid
sequenceDiagram
    participant W as Web
    participant A as API
    participant D as MySQL
    W->>A: POST /api/auth/login
    A->>D: verify BCrypt hash, save refresh token
    A-->>W: access + refresh token
    W->>A: request with expired access token
    A-->>W: 401
    W->>A: POST /api/auth/refresh
    A->>D: revoke old token, save new one
    A-->>W: new token pair
    W->>A: retry request
```

The web app keeps both tokens in `localStorage` and shares one in-flight refresh per tab.

### Upload

```mermaid
sequenceDiagram
    participant W as Web
    participant A as API
    participant S as S3
    participant D as MySQL
    participant E as Elasticsearch
    W->>A: POST /api/posts (multipart)
    A->>S: store media and thumbnail
    Note over A,S: On SDK error, write to uploads/
    A->>D: save post
    opt not a story
        A->>E: index title and description
    end
    A-->>W: post with media URL
```

Videos and reels need a thumbnail. Uploads are limited to 100 MB per file. S3 URLs are presigned for one hour.

### Feed, reels, stories and search

- **Feed:** non-story posts from followed users, newest first, built at read time.
- **Reels:** all reels, newest first.
- **Stories:** your own and followed users' stories that have not expired. They expire after 24 hours but are not deleted.
- **Search:** Elasticsearch returns matching IDs, then post data is loaded from MySQL. User results come from the index.
- **Index sync:** written on signup and upload, and rebuilt in full at startup.

## 5. API

All routes need a bearer token except `/api/auth/**` and `/api/media/**`.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/auth/signup`, `/login`, `/refresh` | Accounts and tokens |
| POST | `/api/posts` | Create a post |
| GET | `/api/posts` | Home feed |
| GET | `/api/posts/{id}` | One post |
| GET | `/api/posts/reels`, `/stories` | Reels and stories |
| POST, DELETE | `/api/posts/{id}/like` | Like and unlike |
| GET, POST | `/api/posts/{postId}/comments` | List and add comments |
| DELETE | `/api/posts/{postId}/comments/{commentId}` | Delete your comment |
| GET | `/api/users/me`, `/{username}` | Current user and profiles |
| GET | `/api/users/{username}/posts`, `/followers`, `/following` | User lists |
| POST, DELETE | `/api/users/{username}/follow` | Follow and unfollow |
| GET | `/api/search/posts`, `/users` | Search (`q`) |
| GET | `/api/media/**` | Locally stored files |

Paginated lists take `page` and `size`, with size capped at 50.

## 6. Decisions and trade-offs

| Decision | Benefit | Cost |
|---|---|---|
| Layered monolith | Simple to build and deploy | Parts cannot scale separately |
| Stateless JWT | No session store | Access tokens cannot be revoked early |
| Feed built on read | No fan-out writes | Slower as follows and posts grow |
| Synchronous indexing | Search updates at once | Elasticsearch outage breaks signup and upload |
| Local disk fallback | Works without S3 | Hides S3 errors, fails across instances |

## 7. Known limitations

- Comment lists, follower lists and post search read lazy relations outside a transaction.
- Upload file types are not validated.
- Logout does not revoke the refresh token.
- Feed responses run several queries per post.

## 8. Possible next steps

Not built yet: Kafka-based indexing, Redis caching, Flyway migrations and integration tests with Testcontainers.
