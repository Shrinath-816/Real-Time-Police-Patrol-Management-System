## Problem Understanding

Individuals responsible for police operations often lack real-time visibility into field officers during patrols. Traditional monitoring relies heavily on manual communication, making it difficult to ensure:
- Officers are actively patrolling
- Officers remain within assigned areas
- Timely detection of inactivity or anomalies

This system addresses the need for:
- Real-time tracking of officers
- Automated monitoring and alerting
- Structured patrol lifecycle management

## What is Implemented vs Skipped

### Implemented
- Patrol lifecycle management (PLANNED → ACTIVE → COMPLETED)
- Officer assignment with role validation
- JWT-based authentication
- Real-time tracking using Redis
- WebSocket-based live updates
- Scheduler-based inactivity alert system
- Redis-based duplicate alert prevention
- Dockerized deployment

### Skipped / Simplified
- No UI frontend (backend-only system)
- No geofencing or route deviation detection
- Location persistence is synchronous (not batched/streamed)
- No distributed event system (e.g., Kafka)

## 🚀 Docker Setup Instructions

### Prerequisites

* Docker Desktop installed and running

<!-- --- -->

### Step 1: Build the application

```bash
./mvnw clean package -DskipTests
```

---

### Step 2: Run using Docker Compose

```bash
docker-compose up --build
```

---

### Step 3: Access the application

* Backend API: http://localhost:8080

---

### Services Started

* Spring Boot App → Port 8080
* PostgreSQL → Port 5432
* Redis → Port 6379

---

### Notes

* The application connects to PostgreSQL and Redis using Docker network
* No manual database setup required
* Default users can be inserted manually if needed




# CopMap - Police Patrolling Platform

## 1. Project Overview
CopMap is a resilient, real-time backend platform designed to oversee, track, and manage police patrolling operations. The core focal point is providing guaranteed visibility of officers in the field to station supervisors. The system enforces the lifecycle of a patrol, authenticates field units, broadcasts live GPS tracking data via WebSockets, and automatically generates alerts when anomalies like officer inactivity occur.

## 2. Domain Understanding
In real-world police operations, patrolling operations follow a strict chain of custody and execution:
- **Station Officer**: Acts as the planner and dispatcher. They create patrol zones, set schedules, and securely assign officers to these designated operations.
- **Field Officer**: The active unit on the ground executing the patrol. Once assigned, they begin the patrol broadcast and their devices continuously emit GPS location pings.
- **Supervisor/System Oversight**: Supervisors require a real-time view of field officers. By tracking continuous activity, the system reduces the manual overhead of welfare checks and ensures units are actively covering their designated areas.

## 3. System Architecture
CopMap is implemented as a **Modular Monolith** using Spring Boot. This provides clear domain boundaries without the network overhead and deployment complexity of microservices, ensuring high cohesion.
- **Auth Module**: Secures all endpoints using stateless JWT authentication, enforcing Role-Based Access Control (RBAC).
- **Patrol Module**: Manages the strict state machine of a patrol (`PLANNED` → `ACTIVE` → `COMPLETED`) and handles safe assignment logic.
- **Tracking Module**: The high-throughput ingestion layer for inbound GPS pings. It caches to Redis for immediate reads and publishes to a Pub/Sub channel for WebSocket distribution.
- **Alert Module**: A background scheduler process that continuously evaluates the state of active patrols and generates threshold-based alerts.

### Data Flow
1. **Setup**: A Patrol is created (`PLANNED`) → FIELD_OFFICERs are assigned → Patrol is `ACTIVE`.
2. **Execution**: Officer posts `/location` → System validates JWT & Assignment → Updates Redis Cache → Publishes onto Redis Pub/Sub → Broadcasts to WebSocket subscribers.
3. **Monitoring**: Scheduled `AlertService` polls Redis → Evaluates last ping timestamps → Generates `INACTIVITY` alerts into Postgres if limits are breached.

## 4. Architecture Diagram

```text
       [Field Officer / Supervisor Clients]
                   |         ^ 
             (REST HTTP)    (STOMP WebSockets)
                   v         |
          +-----------------------------+
          |      Spring Boot App        |
          |                             |
          |  [Controllers]              |
          |  [Services & Schedulers]    |
          |  [Security / JWT Filter]    |
          +-----------------------------+
               /                   \
        (Persistence)          (High I/O Cache & Pub/Sub)
             v                       v
      +--------------+        +-------------+
      |  PostgreSQL  |        |    Redis    |
      +--------------+        +-------------+
```

## 5. Database Design
CopMap leverages PostgreSQL for reliable ACID compliance over persistent domain models.
- **Users**: Core identities storing `email`, `password` (BCrypt encoded), and `Role` (`STATION_OFFICER` or `FIELD_OFFICER`).
- **Patrols**: Stores `title`, `area`, `status` and timestamp boundaries.
- **PatrolAssignments**: A mapping table resolving the Many-to-Many relationship between `Patrols` and `Users`, ensuring officers can be tracked against specific operations.
- **LocationLogs**: Time-series log of all historical tracking coordinates. Tracks `officerId`, `patrolId`, `lat`, `long`, and `timestamp`.
- **Alerts**: Persists anomalies surfaced by the engine (e.g., `INACTIVITY`). Tracks `patrolId`, `officerId`, and an operational context message.

### Entity Relationships

- User (1) ↔ (M) PatrolAssignment
- Patrol (1) ↔ (M) PatrolAssignment
- Patrol (1) ↔ (M) Alerts
- Patrol (1) ↔ (M) LocationLogs

## 6. Redis Usage
Redis is the cornerstone of CopMap's real-time capabilities. A purely relational SQL design will face high-contention locking under constant, heavy read/write metrics associated with GPS polling.
- **Live Location Cache**: We store the absolute latest coordinates using `patrol:{patrolId}:officer:{officerId}` mapped to a JSON payload. A TTL of 5 minutes is attached to organically drop stale actors without manual cleanup jobs.
- **Duplicate Alert Prevention (Debouncing)**: When `AlertService` generates an inactivity warning, it writes an interlocking key `alert:inactivity:patrol:{p}:officer:{o}` into Redis with a 5-minute TTL. This prevents the supervisor dashboard and database from being spammed continuously if the officer remains disconnected.
- **Pub/Sub Message Broker**: Scales the WebSocket architecture natively. If the backend scales horizontally to multiple nodes, Redis Pub/Sub ensures a ping received on Node A reaches WebSocket clients connected to Node B.

## 7. Real-Time System
Websocket infrastructure is wired up via Spring's `SimpMessagingTemplate` alongside full STOMP support.
- Inbound locations aren't sent directly via WebSockets; they arrive via authenticated REST `POST` to ensure payload validation.
- Successful updates are published to the internal Redis channel. A `MessageListener` catches this and forces the local STOMP broker to emit onto `/topic/patrols/{id}`. Supervisors natively receive sub-second updates rendering seamlessly mapped interfaces.

## 8. Alert System
Monitoring without automation is inherently flawed. CopMap solves this by offloading anomaly detection to the application's scheduler.
- A `@Scheduled` routine awakens every 60 seconds (`fixedRate = 60000`).
- It grabs all `ACTIVE` patrols and resolves assigned officers.
- It pulls their last known state directly from Redis (avoiding costly DB aggregates). 
- If `now() - last_ping_timestamp > 2 minutes`, it triggers an `INACTIVITY` exception, creating an Alert entity. Crucially, Redis lock cooldowns enforce rate-limiting on identical sequential alerts.

## 9. API Design

## API Documentation

All APIs are documented and can be tested using the provided Postman collection:
CopMap_Postman_Collection.json

### Auth
- `POST /auth/login` - Authenticate and exchange credentials for a stateless JWT

### Patrol Lifecycle
- `POST /patrols` - Create a patrol structure
- `POST /patrols/{id}/assign` - Safely attach available FIELD_OFFICERs
- `POST /patrols/{id}/start` - Locks the patrol into `ACTIVE` state
- `POST /patrols/{id}/end` - Finalizes patrol to `COMPLETED` state

### Tracking & Telemetry
- `POST /tracking/location` - Post an active location ping securely (JWT derived)
- `GET /tracking/patrols/{id}/live` - Retrieve instantaneous latest coordinates of all assigned officers

### Alerts
- `GET /alerts/{patrolId}` - Retrieve historical alerts executed during a specific patrol

## 10. How to Run (Docker)
CopMap is entirely containerized. No local installations of Java, Postgres, or Redis are strictly necessary.
1. Ensure `docker` and `docker-compose` are installed on your host.
2. In the project root, execute:
   ```bash
   docker-compose up --build
   ```
3. The cluster initializes. The Spring Boot backend exposes natively on **port 8080**.
4. Postgres operates on `5432` and Redis on `6379`.

## 11. Trade-Offs
- **Modular Monolith vs Microservices**: We favored a monolithic design to limit operational deployment complexity and network latency between tightly coupled domains like Patrol and Tracking.
- **DB Sink for Locations**: Currently, every REST ping synchronously saves an entry into `LocationLogs`. While acceptable for thousands of updates, massively scaling this application would require shifting pure location persistence to an asynchronous batching stream.
- **Polling Scheduler vs Event-Driven**: We implemented an active polling cron job for inactivity logic. A true distributed Event-Driven mechanism (like a Kafka timer wheel) is technically superior but significantly increases infrastructural weight. 

## 12. Future Improvements
- **Geofence Computations**: Hooking in PostGIS extensions to run `ST_Contains` logic, alerting supervisors if an officer deviates geographically outside their prescribed patrol block.
- **Event Streaming**: Offloading location persistence to Kafka topics.
- **Refresh Tokens**: Bolstering JWT security by expiring access tokens rapidly and leaning on secure, HttpOnly refresh tokens.

## 13. Testing
A fully configured **Postman Collection** is included at the root of the repository (`CopMap_Postman_Collection.json`). Bearer tokens acquired from `/auth/login` can be configured globally to execute the full state machine end-to-end. Unit tests covering critical service-layer logic inside `PatrolServiceTest` are also provided.

## 14. Conclusion
CopMap is engineered with a deep pragmatic focus on what makes backend systems reliable. By rigorously protecting state machines, heavily optimizing read-heavy live tracking through Redis, handling asynchronous debouncing, and securing edge-contracts, the application provides a highly resilient, enterprise-grade mapping engine easily capable of functioning in real operational environments.
