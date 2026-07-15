# GateKeep

A secure, end-to-end encrypted, cloud-synced TOTP (2FA) authenticator for the web — Java/Spring Boot backend.

This is a from-scratch Java rewrite of the original Flask project's README/spec, using
your `.env` values (`SITENAME=GateKeep`, SQLite by default).

## How the encryption works

- Your **login password** authenticates you to the server (bcrypt-hashed, never stored in plaintext).
- Your **vault passphrase** is a separate secret you set on first login. It never leaves
  the browser. All TOTP secrets are AES-encrypted (CryptoJS) client-side with this
  passphrase before being sent to the server, and decrypted client-side to compute codes.
  The server only ever stores ciphertext — it cannot generate your codes.
- There is currently no "forgot vault passphrase" recovery — if you lose it, your stored
  entries can't be decrypted (this mirrors real E2E encryption trade-offs; a future version
  could add re-encryption on passphrase change).

## Prerequisites

- Java 21+
- Maven 3.9+ (or use the Dockerfile, which bundles it)

## Environment variables

Same variables as the original spec, read from a `.env` file at the project root (see `.env.sample`):

| Variable | Default | Description |
|---|---|---|
| `SECRET_KEY` | random UUID | Used to sign "remember me" tokens |
| `SITENAME` | "Second Password" | Site name shown in the UI |
| `DATABASE_URL` | unset | PostgreSQL URL, e.g. `postgresql://user:pass@host:5432/db`. If unset, SQLite is used |
| `SQLITE_PATH` | "user.db" | SQLite file path (used only if `DATABASE_URL` is unset) |
| `HOST` | "0.0.0.0" | Bind address |
| `PORT` | 8000 | Port |

## Development

```bash
mvn spring-boot:run
```

The app will be available at `http://localhost:8000`.

## Build a jar

```bash
mvn clean package
java -jar target/gatekeep.jar
```

## Docker

```bash
docker build -t gatekeep .
docker run -p 8000:8000 --env-file .env gatekeep
```

## CapRover

The included `captain-definition` points at the `Dockerfile`; configure your env vars in
the CapRover dashboard as usual.

## Tech stack

- **Backend**: Spring Boot 3 (Java 21), Spring Security (session auth, bcrypt), Spring Data JPA/Hibernate
- **Database**: SQLite (default) or PostgreSQL, switched automatically via `DATABASE_URL`
- **Frontend**: Bootstrap 5, vanilla JS, CryptoJS (client-side AES), Web Crypto API (client-side TOTP/HMAC-SHA1 code generation)

## Project layout

```
src/main/java/com/gatekeep/
  config/        DataSource + Spring Security configuration
  controller/    REST endpoints (auth, vault, totp entries, config)
  dto/           Request bodies
  model/         JPA entities (User, TotpEntry)
  repository/    Spring Data repositories
  security/      UserDetailsService
src/main/resources/
  application.properties
  static/        login.html, signup.html, index.html (dashboard), css/, js/
```

## Known limitations / things to harden before real production use

- CSRF protection is currently disabled (session-cookie API, same-origin frontend only).
  Add CSRF tokens back if you expose this beyond its own frontend.
- No rate limiting on login/signup.
- No vault-passphrase recovery/rotation flow.
- No email verification / password reset flow.
