# Aether Social Server

Self-hostable backend source for Aether Client's online social features.

## Features in this service

- Account registration and login with per-user random salts and PBKDF2-HMAC-SHA256 password hashing.
- Bearer-token sessions (14-day expiry; in-memory sessions are invalidated on server restart).
- Friend requests, accepting requests, and removing friends.
- Online presence heartbeat with optional server-name visibility.
- Private messages between accepted friends only.
- Account-owned shared waypoints.
- SQLite persistence with prepared SQL statements.

## Run locally

Requires Java 21.

```sh
cd backend
gradle installDist
AETHER_HOST=127.0.0.1 AETHER_PORT=8765 gradle run
```

Health check: `GET http://127.0.0.1:8765/health`.

From the repository root, start the service with `docker compose up -d --build`. The included multi-stage Dockerfile builds the distribution and persists SQLite data in the `aether-social-data` volume. Mount a persistent volume at `/data` if deploying another way.

## API

All endpoints except health, register and login require `Authorization: Bearer <token>`.

- `POST /api/register` and `POST /api/login`: JSON `{"username":"...","password":"..."}`
- `POST /api/logout` — invalidate the current bearer session and mark the account offline.
- `GET /api/friends`
- `POST /api/friends/request`: `{"username":"friend"}`
- `POST /api/friends/accept`: `{"username":"requester"}`
- `DELETE /api/friends/{username}`
- `POST /api/presence`: `{"server":"optional server label","visible":true}` (send every 30 seconds)
- `GET /api/messages?with=username`
- `POST /api/messages`: `{"to":"friend","message":"hello"}`
- `GET /api/waypoints`
- `POST /api/waypoints`: `{"label":"Base","dimension":"minecraft:overworld","x":0,"y":64,"z":0}`
- `POST /api/waypoints/share`: `{"id":"waypoint-id","to":"acceptedFriend"}` (only the owner can share, and only with accepted friends)

`GET /api/waypoints` returns waypoints owned by the account and waypoints shared with that account.
- `DELETE /api/waypoints/{id}`

Presence expires after 90 seconds without a heartbeat. Server names are returned only when the friend has opted into visibility.

## Production deployment and security

This repository does not contain a deployed public server URL. The service must be hosted by the project owner before online features can connect across the internet. Put it behind HTTPS (for example, a TLS-terminating reverse proxy), restrict network access, back up the SQLite data directory, and configure firewall/rate limits before public use. Do not expose this plain HTTP listener directly to the public internet. Session tokens are currently memory-only and are cleared when the process restarts.
