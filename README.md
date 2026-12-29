<div align="center">

<img src="docs/logo.svg" alt="Notiflow logo" width="96">

# Notiflow

One API that sends notifications by email, Telegram, Discord and in-app inbox, and a dashboard that shows what happened to each one.

[![CI](https://github.com/TUES-PBL-2026-2027/11V_19_Martin_Dimitrov/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/TUES-PBL-2026-2027/11V_19_Martin_Dimitrov/actions/workflows/ci.yml)
![Java 25](https://img.shields.io/badge/Java-25-5145cd)
![Spring Boot 4.1](https://img.shields.io/badge/Spring_Boot-4.1-5145cd?logo=springboot&logoColor=white)
![React 19](https://img.shields.io/badge/React-19-5145cd?logo=react&logoColor=white)
![PostgreSQL 18](https://img.shields.io/badge/PostgreSQL-18-5145cd?logo=postgresql&logoColor=white)
![Kubernetes](https://img.shields.io/badge/Kubernetes-deployed-5145cd?logo=kubernetes&logoColor=white)

<img src="docs/screenshots/overview.png" alt="The overview page: 102 notifications split into email, Telegram, Discord and in-app inbox, with the latest ones below" width="900">

</div>

## Contents

1. [What it does](#what-it-does)
2. [Screenshots](#screenshots)
3. [Demo shop](#demo-shop)
4. [How it works](#how-it-works)
5. [Architecture](#architecture)
6. [Design patterns](#design-patterns)
7. [Database](#database)
8. [Technologies](#technologies)
9. [Run it](#run-it)
10. [API](#api)
11. [Bell for a website](#bell-for-a-website)
12. [CI/CD](#cicd)
13. [Tests](#tests)
14. [Known limitations](#known-limitations)
15. [Author](#author)

## What it does

An online shop has to tell its customers that an order was received, shipped or refunded. Each channel has its own API, its own limits and its own errors, and every program that sends messages has to solve this again. With Notiflow, the shop sends one HTTP request. Notiflow writes the message for each channel, delivers it, tries again when a channel is down, and keeps the result.

- **Four channels**: email, Telegram, Discord and an in-app inbox. One request can use several.
- **Templates** with variables such as `{{name}}`, and a different text for each channel.
- **Retries**: up to 5 attempts, with a longer wait each time.
- **No double requests**: repeating a request with the same `Idempotency-Key` does not send twice.
- **Dashboard** with live statuses, filters and every delivery attempt.
- **Own sender**: a business can send emails from its own Gmail account.
- **Encrypted credentials**: Telegram tokens, Discord webhooks and Gmail passwords are stored with AES-256-GCM and never shown again.
- **Bell for a website**: one script tag shows a customer their in-app messages. Short-lived tokens open only the inbox of that customer.

## Screenshots

The shop, its customers and its orders are invented.

<table>
  <tr>
    <td width="50%">
      <img src="docs/screenshots/setup.png" alt="Setup, step 3 of 5: Connect Discord"><br>
      <b>Setup.</b> Five steps after the registration. Each one can be skipped.
    </td>
    <td width="50%">
      <img src="docs/screenshots/templates.png" alt="A list of five templates with their channels"><br>
      <b>Templates.</b> One template can have a text for several channels.
    </td>
  </tr>
  <tr>
    <td colspan="2">
      <img src="docs/screenshots/settings.png" alt="Settings with a switch for each channel"><br>
      <b>Settings.</b> Channels are turned on and off here. Saved credentials are never shown.
    </td>
  </tr>
</table>

## Demo shop

[`demo/`](demo) is Pine & Co., an invented online shop. It uses Notiflow like any other business: only through the API, with its own API key.

<img src="docs/screenshots/demo-shop.png" alt="The shop Pine & Co. with three products, the sent request with a hidden API key, the status of each channel and a bell with one unread message" width="900">

- **Place order** sends one request to the chosen channels: the bell, email and Telegram for the customer, and Discord as an alert for the staff.
- **Ship order** sends a second message. Each event has its own `Idempotency-Key`, so trying again never sends twice.
- **What happened behind the scenes** shows the request, the live status of each channel and every error of Notiflow.
- **The API key stays on the server.** The browser gets only a widget token for the demo customer.

### Connect it

Without an API key the shop starts and explains what to do:

1. Create an account in Notiflow and copy the API key.
2. In the settings, turn on the channels and add the address of the shop to the allowed origins: `http://localhost:8081` with Docker Compose, `http://localhost:8091` on Kubernetes.
3. Give the key to the shop:
   - **Docker Compose**: save it as `DEMO_API_KEY` in `.env` and run `docker compose up -d`.
   - **Kubernetes**: save it as the repository secret `DEMO_API_KEY` and run all jobs of the last pipeline on `main` again. Then restart the shop: `kubectl --context docker-desktop -n notiflow rollout restart deployment/demo`.

## How it works

This is the path of one email, Telegram or Discord notification. "Worker" is a background thread of the backend, and "Channel" is the email server, Telegram or Discord.

```mermaid
sequenceDiagram
    autonumber
    participant Shop
    participant API
    participant DB as Database
    participant Worker
    participant Channel
    participant Dashboard

    Shop->>API: POST /api/v1/notifications
    API->>API: Check and fill in the template
    API->>DB: Save notification (PENDING)<br/>and job in one transaction
    API-->>Shop: 202 with the ids
    API-->>Dashboard: Live event: PENDING

    loop Every second
        Worker->>DB: Claim the next job (SENDING)
    end
    Worker-->>Dashboard: Live event: SENDING
    Worker->>Channel: Send the message
    alt Accepted
        Worker->>DB: Save attempt (SENT)
    else Temporary error, attempts left
        Worker->>DB: Save attempt and<br/>next time (RETRYING)
    else Permanent error or no attempts left
        Worker->>DB: Save attempt (FAILED)
    end
    Worker-->>Dashboard: Live event: new status
```

The API answers before the message is sent, so a slow channel does not slow down the shop. An in-app message needs no worker: it is saved to the inbox and marked SENT in the same transaction.

### Statuses

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> SENDING: a worker takes the job
    SENDING --> SENT: accepted
    SENDING --> RETRYING: temporary error
    RETRYING --> SENDING: the wait is over
    SENDING --> FAILED: permanent error or no attempts left
    SENT --> [*]
    FAILED --> [*]
```

| Status | In the dashboard | Meaning |
|---|---|---|
| `PENDING` | Waiting | Saved, not sent yet |
| `SENDING` | Sending | A worker is sending it now |
| `RETRYING` | Trying again | It failed, another attempt is planned |
| `SENT` | Sent | The channel accepted it |
| `FAILED` | Failed | No more attempts |

<details>
<summary><b>Which errors are tried again?</b></summary>

<br>

The waits between the 5 attempts are 30 seconds, 2 minutes, 10 minutes and 1 hour.

| Channel | Tried again | Failed at once |
|---|---|---|
| Telegram, Discord | No connection, timeout, HTTP 429 and 5xx | Every other answer that is not 2xx |
| Email | No connection, SMTP 4xx, rejected login of the shared account | SMTP 5xx, rejected login of the Gmail account of the business |

If a worker stops in the middle of a job, its lease ends after 2 minutes. This counts as one temporary error, and another worker continues.

</details>

## Architecture

The backend is a **modular monolith**: one program, split into modules with clear borders. The dashboard is a separate React app. nginx serves it and forwards the API requests to the backend.

```mermaid
flowchart TD
    Browser([Browser]) --> nginx[nginx and React dashboard]
    Shop([Shop backend]) --> nginx
    nginx --> Backend

    subgraph Backend[Spring Boot backend]
        timeline --> notifications
        timeline --> delivery
        delivery --> notifications
        delivery --> identity
        notifications --> identity
        notifications --> templates
    end

    Backend --> DB[(PostgreSQL)]
    delivery --> Channels([Email, Telegram, Discord])
```

An arrow between modules means "uses". All modules also use `shared`.

| Module | What it does |
|---|---|
| [`identity`](backend/src/main/java/com/notiflow/identity) | Businesses, login, API keys, channel settings and their encryption |
| [`templates`](backend/src/main/java/com/notiflow/templates) | Templates and filling in their variables |
| [`notifications`](backend/src/main/java/com/notiflow/notifications) | Send requests, statuses, the in-app inbox and the widget tokens |
| [`delivery`](backend/src/main/java/com/notiflow/delivery) | The job queue, the workers, the retries and the external channels |
| [`timeline`](backend/src/main/java/com/notiflow/timeline) | Lists, statistics and live events for the dashboard. It has no tables |
| [`shared`](backend/src/main/java/com/notiflow/shared) | Error handling, rate limiter, clock and the list of channels |

A module uses only the interfaces, data types and events that another module publishes. `notifications` does not know `delivery`: it publishes an event, and `delivery` reacts to it.

### Ports and adapters

Every module that has its own logic is split into three layers:

| Layer | What is inside | What it may use |
|---|---|---|
| `domain` | The rules, for example which status can follow which | Only plain Java |
| `application` | The use cases, and the **ports** | `domain`, but no web or database code |
| `adapters` | Controllers, database code, email and HTTP clients | Everything it needs |

A **port** is an interface that says what the application needs, for example "send this notification". An **adapter** is the class that does it with a real technology, for example SMTP. The port is like a wall socket: the application does not care what is plugged in. So a test can plug in a fake, and a new channel does not change the existing rules.

These borders are not only a promise. [`ArchitectureTest`](backend/src/test/java/com/notiflow/ArchitectureTest.java) fails the build when somebody breaks them.

## Design patterns

| Pattern | Problem | Why this pattern | Where |
|---|---|---|---|
| **Strategy** | Each channel sends in a different way | The worker calls one interface. A new channel is a new class, not a new `if` | [`ChannelSender`](backend/src/main/java/com/notiflow/delivery/application/port/ChannelSender.java), [`EmailSender`](backend/src/main/java/com/notiflow/delivery/adapters/channels/EmailSender.java), [`TelegramSender`](backend/src/main/java/com/notiflow/delivery/adapters/channels/TelegramSender.java), [`DiscordSender`](backend/src/main/java/com/notiflow/delivery/adapters/channels/DiscordSender.java) |
| **Repository** | The rules should not depend on the database | The use cases see a simple interface, and unit tests replace it | [`DeliveryJobRepository`](backend/src/main/java/com/notiflow/delivery/application/port/DeliveryJobRepository.java), [`JpaDeliveryJobRepository`](backend/src/main/java/com/notiflow/delivery/adapters/persistence/JpaDeliveryJobRepository.java) |
| **Observer** (events) | Other modules must react to a new status, but the sender should not know them | The sender publishes an event, and everyone who is interested listens | [`NotificationStatusChanged`](backend/src/main/java/com/notiflow/notifications/domain/event/NotificationStatusChanged.java), [`StatusStream`](backend/src/main/java/com/notiflow/timeline/adapters/web/StatusStream.java) |
| **Transactional outbox** | A crash between "saved" and "queued" would lose a message | The job is saved in the same transaction as the notification: both exist or none | [`QueueDelivery`](backend/src/main/java/com/notiflow/delivery/application/QueueDelivery.java) |
| **Lease** | Several workers must not take the same job, and a crashed one must not keep it | A worker owns a job for 2 minutes with a random token. A late result with an old token is ignored | [`DeliveryJob`](backend/src/main/java/com/notiflow/delivery/domain/DeliveryJob.java), [`DeliveryQueue`](backend/src/main/java/com/notiflow/delivery/application/DeliveryQueue.java) |
| **Idempotency key** | A client that got no answer sends the request again | The key is unique for each business, so the second request gets the first result | [`SendNotifications`](backend/src/main/java/com/notiflow/notifications/application/SendNotifications.java) |
| **State machine** | A sent notification must never go back to waiting | All allowed changes are in one enum, everything else is an error | [`NotificationStatus`](backend/src/main/java/com/notiflow/notifications/domain/NotificationStatus.java) |
| **Value object** | Invalid values could travel through the whole program | A record checks itself when it is created and never changes | [`Target`](backend/src/main/java/com/notiflow/notifications/domain/Target.java), [`RetryPolicy`](backend/src/main/java/com/notiflow/delivery/domain/RetryPolicy.java) |
| **Factory method** | A new object needs an id, a first status and checks | One named method creates it in a correct state | [`Notification.create`](backend/src/main/java/com/notiflow/notifications/domain/Notification.java), [`ApiKey.generate`](backend/src/main/java/com/notiflow/identity/domain/ApiKey.java) |
| **Token bucket** | One client could send too many requests or guess passwords | It allows short bursts, but limits the average speed | [`RateLimiter`](backend/src/main/java/com/notiflow/shared/RateLimiter.java) |

## Database

PostgreSQL with 9 tables. Flyway creates them from the [migrations](backend/src/main/resources/db/migration) when the backend starts. The same schema is also available [as a picture](docs/er-diagram.png).

```mermaid
erDiagram
    business ||--o{ channel_configs : "has"
    business ||--o{ templates : "owns"
    business ||--o{ notification_requests : "sends"
    templates ||--o{ template_contents : "one per channel"
    templates |o--o{ notifications : "used by"
    notification_requests ||--o{ notifications : "one per channel"
    notifications ||--o| inbox_messages : "in-app only"
    notifications ||--o| delivery_jobs : "other channels"
    notifications ||--o{ delivery_attempts : "tried by"

    business {
        uuid id PK
        varchar login_email UK
        varchar password_hash
        varchar company_name
        varchar message_prefix
        varchar message_suffix
        varchar api_key_prefix
        varchar api_key_hash UK
        text[] allowed_origins
        timestamptz created_at
    }
    channel_configs {
        uuid id PK
        uuid business_id FK "unique with channel"
        varchar channel
        boolean enabled
        bytea settings_encrypted "nullable"
        timestamptz created_at
    }
    templates {
        uuid id PK
        uuid business_id FK "unique with name"
        varchar name
        boolean is_default "one per business"
        timestamptz created_at
    }
    template_contents {
        uuid id PK
        uuid template_id FK "unique with channel"
        varchar channel
        varchar subject "nullable"
        text body
    }
    notification_requests {
        uuid id PK
        uuid business_id FK "unique with idempotency_key"
        varchar idempotency_key
        varchar request_hash
        timestamptz created_at
    }
    notifications {
        uuid id PK
        uuid request_id FK "unique with channel"
        uuid template_id FK "nullable"
        varchar channel
        varchar recipient "nullable"
        text rendered_subject "nullable"
        text rendered_body
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }
    inbox_messages {
        uuid id PK
        uuid notification_id FK, UK
        varchar recipient
        timestamptz read_at "nullable"
        timestamptz created_at
    }
    delivery_jobs {
        uuid id PK
        uuid notification_id FK, UK
        integer attempt_count
        timestamptz next_attempt_at
        uuid lease_token "nullable"
        timestamptz lease_until "nullable"
        timestamptz completed_at "nullable"
    }
    delivery_attempts {
        uuid id PK
        uuid notification_id FK "unique with attempt_number"
        integer attempt_number
        varchar outcome
        text error_message "nullable"
        timestamptz attempted_at
    }
```

| Table | What one row is |
|---|---|
| `business` | A registered company with its login, API key hash and message settings |
| `channel_configs` | One channel of a business: on or off, and its encrypted credential |
| `templates` | A named template of a business |
| `template_contents` | The text of a template for one channel |
| `notification_requests` | One accepted send request with its idempotency key |
| `notifications` | One message over one channel, with its final text and status |
| `inbox_messages` | One in-app message and the time when it was read |
| `delivery_jobs` | The work that is left for one notification: when to try next and who is working on it |
| `delivery_attempts` | One try to deliver a notification and its result |

The final text is saved with each notification, so editing or deleting a template does not change the history.

## Technologies

| Technology | Used for | Why |
|---|---|---|
| Java 25 | Backend | Long-term support version. Records keep the domain classes short |
| Spring Boot 4.1 | Web, security, email, scheduling | One framework for all of it, with safe defaults |
| PostgreSQL 18 | Data and job queue | `FOR UPDATE SKIP LOCKED` makes a safe queue, so no extra message broker is needed |
| Flyway | Database changes | Every change is a file in Git and runs once |
| Hibernate (JPA) | Database access | Less SQL by hand. It checks at the start that the classes match the tables |
| Bucket4j and Caffeine | Rate limits | Small libraries that work in memory, without another server |
| springdoc | API documentation | Swagger UI is made from the code, so it stays up to date |
| React 19 and TypeScript | Dashboard | Small reusable components, and types find mistakes before the browser does |
| Vite | Dashboard build | Fast start and small setup |
| TanStack Query | Server data in the dashboard | Loading, errors and refreshing work the same way on every page |
| CSS modules | Styles | The styles of one component cannot break another one |
| Server-sent events | Live statuses | Data goes only from the server to the browser, so WebSockets are not needed |
| nginx | Dashboard and proxy | One address for the dashboard and the API, so the session cookie works without CORS |
| Testcontainers | Backend tests | The tests use a real PostgreSQL, not an imitation |
| ArchUnit | Architecture rules | The borders between modules are checked by a test |
| Node.js and Express | Backend of the demo shop | Small, and different from Notiflow, like a real customer |
| Vitest and React Testing Library | Dashboard, bell and shop tests | The tests use the page like a person does |
| Docker Compose | Local start | One command starts everything |
| Kubernetes | Deployment | Updates without downtime, health checks and automatic restarts |
| GitHub Actions | CI/CD | It is next to the code and can use a runner on our own computer |

## Run it

### With Docker Compose

You need Git, Docker with Compose, and `openssl` for the random values. On Windows, use Git Bash: it includes `openssl`.

1. Get the code.

   ```bash
   git clone https://github.com/TUES-PBL-2026-2027/11V_19_Martin_Dimitrov.git
   cd 11V_19_Martin_Dimitrov
   ```

2. Create your settings file. Git ignores it.

   ```bash
   cp .env.example .env
   ```

3. Create two random values. Run this twice, and use a different value for each key.

   ```bash
   openssl rand -base64 32
   ```

4. Open `.env` and replace every `change-me` in the first four settings: a database password, an invite code of your choice, and the two random values.

5. Start everything. The first build takes a few minutes.

   ```bash
   docker compose up --build
   ```

6. Open http://localhost:8080 and choose **Create an account**. Enter the invite code from `.env`.

| Address | What |
|---|---|
| http://localhost:8080 | Dashboard |
| http://localhost:8080/swagger-ui.html | API documentation |
| http://localhost:8081 | [Demo shop](#demo-shop) |
| http://localhost:8025 | Mailpit, a test mailbox. All emails land here until you configure Gmail |

To stop, press `Ctrl+C`. `docker compose down` removes the containers and keeps the data. `docker compose down -v` also deletes the data.

<details>
<summary><b>Environment variables</b></summary>

<br>

| Name | Required | Default | What it is |
|---|---|---|---|
| `DATABASE_PASSWORD` | yes | | Password of the PostgreSQL user. It is set when the database is created, so change it before the first start |
| `NOTIFLOW_INVITE_CODE` | yes | | Needed to register a business |
| `NOTIFLOW_ENCRYPTION_KEY` | yes | | 32 random bytes in Base64. Encrypts the channel credentials. If it is lost, they must be entered again |
| `NOTIFLOW_WIDGET_SECRET` | yes | | At least 32 random bytes in Base64. Signs the widget tokens |
| `SESSION_COOKIE_SECURE` | no | `true` | Use `false` only for plain HTTP on another host than localhost |
| `SEND_REQUESTS_PER_MINUTE` | no | `60` | Limit of send requests for each business |
| `DASHBOARD_PORT` | no | `8080` | Port of the dashboard and the API |
| `MAILPIT_PORT` | no | `8025` | Port of the test mailbox |
| `DEMO_PORT` | no | `8081` | Port of the demo shop |
| `DEMO_API_KEY` | no | empty | API key of the business that the demo shop uses |
| `MAIL_HOST` | no | `mailpit` | SMTP server for businesses without an own Gmail account |
| `MAIL_PORT` | no | `1025` | SMTP port |
| `MAIL_TLS` | no | `false` | `true` turns on STARTTLS and the SMTP login |
| `MAIL_USERNAME` | no | empty | SMTP user |
| `MAIL_PASSWORD` | no | empty | SMTP password. Gmail needs an [app password](https://support.google.com/accounts/answer/185833) |
| `MAIL_FROM` | no | `notiflow@example.com` | Sender address |

</details>

<details>
<summary><b>Work on the dashboard</b></summary>

<br>

You need Node.js 24. Start the project with Docker Compose first, with the default port 8080. Then:

```bash
cd frontend
npm ci
npm run dev
```

Vite prints the address, reloads the page after each change, and sends the API requests to http://localhost:8080.

</details>

### On Kubernetes

The [pipeline](.github/workflows/ci.yml) deploys every push to `main` to the Kubernetes cluster of Docker Desktop. The dashboard is then on http://localhost:8090 and the demo shop on http://localhost:8091.

| Object | What it is |
|---|---|
| Deployment `frontend` | nginx with the dashboard and the bell. The only way to the backend from outside |
| Deployment `demo` | The demo shop, 1 replica |
| Deployment `backend` | The Spring Boot application, 1 replica |
| StatefulSet `postgres` | The database, with a 1 GiB volume |
| Deployment `mailpit` | The test mailbox, only inside the cluster |
| ConfigMap `notiflow-config` | Normal settings |
| Secret `notiflow-secrets` | Passwords and keys. The pipeline creates it from the GitHub secrets |
| Secret `demo-secrets` | The API key of the demo shop. Empty while the GitHub secret `DEMO_API_KEY` is missing |

The old pod works until the new one is ready, so an update has no downtime. The backend has startup, readiness and liveness probes. The backend, the frontend and the demo shop run without root rights.

<details>
<summary><b>Set up the deployment</b></summary>

<br>

1. Turn on Kubernetes in Docker Desktop. The context must be named `docker-desktop`.
2. Install a [self-hosted runner](https://docs.github.com/en/actions/hosting-your-own-runners) for the repository on the same Windows computer. It needs Docker, `kubectl`, JDK 25 and Node.js 24.
3. Add four repository secrets: `DATABASE_PASSWORD`, `NOTIFLOW_INVITE_CODE`, `NOTIFLOW_ENCRYPTION_KEY` and `NOTIFLOW_WIDGET_SECRET`. The fifth, `DEMO_API_KEY`, is optional.
4. In a fork, change the image names in `ci.yml`, `k8s/backend.yaml`, `k8s/frontend.yaml` and `k8s/demo.yaml`.
5. Push to `main`.

Check the result:

```bash
kubectl --context docker-desktop -n notiflow get pods
curl http://localhost:8090/actuator/info
```

The second command shows the commit that is running.

To read the emails in the cluster, open http://localhost:8026 after this command:

```bash
kubectl --context docker-desktop -n notiflow port-forward service/mailpit 8026:8025
```

</details>

## API

Register in the dashboard, copy the API key, and turn on the channels Email and In-app inbox. Then send one notification over both:

```bash
curl -X POST http://localhost:8080/api/v1/notifications \
  -H "X-API-Key: nf_FAKE_KEY_REPLACE_ME" \
  -H "Idempotency-Key: order-1001-shipped" \
  -H "Content-Type: application/json" \
  -d '{
    "channels": [
      {"channel": "EMAIL", "recipient": "customer@example.com"},
      {"channel": "IN_APP", "recipient": "customer-42"}
    ],
    "message": {"subject": "Your order", "body": "Your order was shipped."}
  }'
```

The answer is `202 Accepted`:

```json
{
  "requestId": "11111111-1111-4111-8111-111111111111",
  "notifications": [
    {"id": "22222222-2222-4222-8222-222222222222", "channel": "EMAIL"},
    {"id": "33333333-3333-4333-8333-333333333333", "channel": "IN_APP"}
  ]
}
```

- Send the same request again: you get the same answer, and nothing is sent twice.
- Use the same `Idempotency-Key` for a different request: you get `409 Conflict`.
- Use `templateId` and `variables` instead of `message` to send a template.
- Read the status with `GET /api/v1/notifications/{id}`.

All endpoints are in **Swagger UI**: http://localhost:8080/swagger-ui.html (the project must be running). The OpenAPI file is at http://localhost:8080/v3/api-docs.

<details>
<summary><b>Three ways to log in to the API</b></summary>

<br>

| For | How |
|---|---|
| The backend of a business | The `X-API-Key` header |
| The dashboard | A session cookie, and a CSRF token for every change |
| An inbox on a website | A Bearer token for one recipient, valid for 15 minutes. The backend of the business requests it from `POST /api/v1/widget-tokens` |

</details>

## Bell for a website

`/widget.js` shows a bell with the number of unread messages. It opens a list, newest first, and marks a message as read when it is opened.

1. Turn on the channel In-app inbox, and add the address of the website to the allowed origins in the settings.
2. Give your own backend an endpoint that creates a token. The API key must never reach the browser.

   ```bash
   curl -X POST http://localhost:8080/api/v1/widget-tokens \
     -H "X-API-Key: nf_FAKE_KEY_REPLACE_ME" \
     -H "Content-Type: application/json" \
     -d '{"recipient": "customer-42"}'
   ```

   Take the recipient from the login of the customer, not from the request. Otherwise anybody could read the messages of somebody else.

3. Put the script where the bell should appear. `data-get-token` is the name of a function that returns the token.

   ```html
   <script src="http://localhost:8080/widget.js" data-get-token="getInboxToken" async></script>
   <script>
     async function getInboxToken() {
       const response = await fetch('/your-token-endpoint', { method: 'POST' })
       return (await response.json()).token
     }
   </script>
   ```

The bell checks for new messages every 5 seconds and calls the function again before a token ends. It shows message text as plain text, and its styles and the styles of the website do not mix. A website with a Content-Security-Policy must allow the address of Notiflow in `script-src` and `connect-src`.

## CI/CD

```mermaid
flowchart TD
    Push([git push]) --> backend[backend: tests and build]
    Push --> frontend[frontend: lint, tests and build]
    Push --> demo[demo: lint, tests and build]
    backend --> main{Branch main?}
    frontend --> main
    demo --> main
    main -- no --> Stop([Done])
    main -- yes --> image[image: build and push the images to GHCR]
    image --> deploy[deploy: apply k8s and wait for the rollout]
    deploy -- ready --> Live([New version is running])
    deploy -- failed --> Back([Roll back all apps])
```

1. Every push runs `backend`, `frontend` and `demo`. If one fails, nothing else starts.
2. On `main`, `image` builds three Docker images. Their tag is the commit SHA, so it is always clear which code is running.
3. `deploy` creates the Secrets, applies the files from [`k8s/`](k8s) and waits until all pods are ready.
4. If that fails, the pipeline returns the backend, the frontend and the demo shop to their previous images. Settings and database changes are not rolled back.

The jobs run on a self-hosted Windows runner, because the cluster is on the same computer.

## Tests

| Part | What is tested | With |
|---|---|---|
| Domain and use cases | Statuses, retries, templates, idempotency, credentials | JUnit |
| API and database | Registration, login limits, sending, inbox, widget, live events | Spring Boot Test with a real PostgreSQL |
| Channels | Accepted messages, temporary and permanent errors | Mailpit for email, a local HTTP server for Telegram and Discord |
| Architecture | The borders between layers and modules | ArchUnit |
| Dashboard | The pages, the API client and the live updates | Vitest and React Testing Library |
| Bell | New tokens, plain text, reading, a blocked website | Vitest with jsdom |
| Demo shop | Orders, errors, and that the API key never reaches the browser or the log | Vitest with a fake Notiflow |

Backend, in `backend/`. It needs JDK 25 and a running Docker:

```bash
./mvnw verify
```

Dashboard and bell in `frontend/`, shop in `demo/`. Both need Node.js 24:

```bash
npm ci
npm run lint
npm test
npm run build
```

## Known limitations

- **A message can arrive twice.** If a worker stops after sending and before saving the result, the message is sent again.
- **Only one backend instance.** Sessions, rate limits and live connections are in memory. A restart logs everybody out.
- **Not tested with the real Telegram and Discord.** The tests use a local server instead of them. The Gmail account of a business is tested only with Mailpit.
- **Cluster emails go to Mailpit** unless the business connects its own Gmail account. They are lost when the Mailpit pod restarts.
- **The bell shows the latest 50 messages** and needs a browser from 2024 or newer.
- **The demo shop forgets its orders** when it restarts. All its visitors are the same demo customer.
- **The dashboard sends only test messages.** Real notifications come from the API.
- **No password change or reset**, no email verification and no account deletion.
- **No HTTPS and no database backups** in the Kubernetes setup. It is made for one computer.
- **The login limit by IP is shared** on Docker Desktop, because it hides the real address of the visitor.
- **Emails are plain text.** HTML is not supported.
- **Old data is never deleted**, and there is no way to change the encryption key without entering the credentials again.

## Author

**Martin Dimitrov**, 11V, No. 19, TUES, 2026/2027
