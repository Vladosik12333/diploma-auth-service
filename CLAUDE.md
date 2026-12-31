# diploma-auth-service

Diploma project: authentication of the travel planner. An OAuth 2.1 / OpenID Connect authorization server (Spring
Authorization Server, part of Spring Security 7) with its own users (email + password) and its own login and
registration pages. The client signs in through it (authorization code + PKCE) and sends the access token through
`diploma-gateway` to the other services; the gateway and each service check it themselves (resource servers, public
key from this service's JWKS) and take the user from its `sub`.

Decision history: our own JWT login (JSON `/v1/login` and `/v1/register` called from Vue forms) was built and
dropped for standard OAuth. Spring Authorization Server does not support the password grant (RFC 6749 §4.3,
deprecated by RFC 9700 and removed in OAuth 2.1), so in OAuth the client never sees the password and the forms live
here.

Sibling repos in `../`: `diploma-gateway` (routes `/api/auth/**`, docker compose for databases and Kafka),
`diploma-notification-service` (consumes `user-events`, sends the emails), `diploma-trip-service`,
`diploma-plan-service`, `diploma-client` (Vue UI).

## Commands

- Compile (the only check to run by default): `./mvnw -q -o compile`
- Run: `./mvnw spring-boot:run` (port 9093, context path `/api/auth`; needs auth DB on `localhost:9083` and Kafka on
  `localhost:9090` (`KAFKA_BOOTSTRAP_SERVERS`) from `../diploma-gateway` compose, and the private key, see below)
- Keys live in `.env` (git-ignored, loaded with `spring.config.import`), each PEM on one line with literal `\n`
  (the properties loader turns them into line breaks; `RsaKeyConverters` needs the BEGIN/END lines):
  `AUTH_PRIVATE_KEY` (`-----BEGIN PRIVATE KEY-----\n<base64>\n-----END PRIVATE KEY-----`, PKCS#8; never print or
  commit it) and `AUTH_PUBLIC_KEY` (`-----BEGIN PUBLIC KEY-----\n<base64>\n-----END PUBLIC KEY-----`, X.509). Both
  must belong together. To rotate: generate with
  `openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out <tmp>.pem` and
  `openssl pkey -in <tmp>.pem -pubout`, write both bodies in that format (with `printf`, not `echo`: zsh's `echo`
  turns `\n` into real line breaks) and delete the temporary file. The gateway needs no change: it reads the key
  from the JWKS endpoint.

## Working rules

- Do not run tests, start the app, or curl endpoints unless explicitly asked. Compile only.
- Questions and opinions get an answer or proposal; change code only on an explicit request.
- Prefer minimal, simple code.
- Never edit a migration that is committed or may have run. Add a new numbered changeset instead. Existing DB data
  does not need preserving (`TRUNCATE` is fine).
- Every table has `created_at` and `updated_at`. No `CHECK` constraints; validation lives in the app.

## Code conventions

- Java 25, Spring Boot 4.1, Spring Security 7. Tabs, `final` on parameters and locals, Lombok.
- Layers: `controller` → `service` (interface) + `service/impl` → `repository`. One repository and one service per
  entity.
- Service impls: class-level `@Transactional(readOnly = true)`, `@Transactional` on writing methods.
- Errors are `ApiException(HttpStatus, message)`; the page controller shows their message on the form.
- Request validation with Jakarta annotations on request records; business checks in the service.
- Constants in `constant/*Constants` (`@UtilityClass`).
- Logs: `"Did something. key={}, key={}"`. Never log passwords or tokens.

## How it works

- Flow: the client redirects to `/oauth2/authorize` (with a PKCE challenge); without a session the user lands on
  `/login` (form login, own Thymeleaf page), can go to `/register` and back (the saved authorize request survives in
  the session, so after login the flow resumes); the server redirects to the client's `/callback` with a code, and
  the client exchanges it at `/oauth2/token` with the PKCE verifier.
- Everything goes through the gateway (`http://localhost:8080/api/auth/**`), which is also the token issuer
  (`AUTH_ISSUER`). `server.forward-headers-strategy=framework` makes redirects use the gateway's host; the gateway
  must not follow redirects (`spring.http.clients.redirects=dont-follow` there).
- `SecurityConfig`: two filter chains, the authorization server endpoints (`http.oauth2AuthorizationServer`, OIDC on)
  and the rest (form login; `/login`, `/register`, `/auth.css`, `/error`, health and `/v3/api-docs` are public).
  springdoc serves `/v3/api-docs` for the gateway's Swagger UI (`OpenApiConfig`, Swagger UI itself disabled here),
  kept for future endpoints: today it lists only the HTML pages, and the OAuth endpoints (filters, not controllers)
  are described by `/.well-known/openid-configuration`. BCrypt password hashes. The
  `JWKSource` is the fixed RSA key pair from `AUTH_PRIVATE_KEY` and `AUTH_PUBLIC_KEY` (`kid` = key thumbprint), so
  restarts keep issued tokens valid. The gateway gets the public key from the JWKS endpoint (`/oauth2/jwks`).
- Users: `users` (email unique, stored trimmed and lower-cased, `password_hash`). `UserService` is the
  `UserDetailsService`: it loads by email and returns `dto/AuthUser` (extends Spring's `User`: username = email,
  plus `id`; plain fields only, never the JPA entity, because the principal lives in the session). `tokenCustomizer`
  sets `sub` to that id in the access and ID tokens (the trip and plan services store it as `user_id`; an immutable
  id, not the email, per OIDC) and adds `email` to the ID token for the UI, both read from the principal (no DB
  lookup). OIDC logout compares the signed-in principal with the authorization's, not with `sub`, so this is safe.
  If authorizations move to JDBC storage, `AuthUser` needs a Jackson mixin.
- Email verification: `users.email_verified` (migration `002`, existing users stay unverified). `register` saves the
  user unverified, creates a one-time token (`EmailVerificationTokenService.createToken`: a random UUID, stored as is
  in `email_verification_tokens`, valid 24 h; hashing it and a signed JWT link were considered and left out: a JWT
  signed with our key would also pass as an access token) and sends
  `UserRegisteredEvent(eventId, userId, email, verificationLink)` with `KafkaTemplate.send` to the Kafka topic
  `user-events` (key = user id, JSON; the type header carries the logical name `userRegistered` from
  `spring.json.type.mapping`, not the class name, and the notification service maps it to its own class). The send is asynchronous and starts inside the
  transaction (by decision; an after-commit `@TransactionalEventListener` in a producer class was tried and dropped),
  so a rolled-back registration can still send its email; a failed send is only logged (`KafkaTemplate`'s default
  `LoggingProducerListener`), not retried. `diploma-notification-service` emails the
  link (`auth.verification-url` = `AUTH_ISSUER` + `/verify`, through the gateway). `GET /verify?token=` (public)
  checks and deletes the token (`UserService.verifyEmail` → `EmailVerificationTokenService.verifyToken`), marks the user verified and shows `verify.html` with a link to the
  client (`auth.client-url`). Unverified users are disabled (`AuthUser` `enabled` = `emailVerified`); the login
  failure handler sends `DisabledException` to `/login?unverified` ("confirm your email"), other failures to
  `/login?error`. Spring checks `enabled` before the password, so the message also shows for a wrong password (tells
  that the email is registered, as `register` already does). Event records in `dto/event` are copied in the
  notification service; keep them in sync.
- Resending the link: `/login?unverified` also shows a "Send a new one" button (no input, no hidden field):
  `config/LoginFailureHandler` (extends `SimpleUrlAuthenticationFailureHandler`, default `/login?error`) on
  `DisabledException` stores the typed `username` in the session (`UserConstants.UNVERIFIED_EMAIL_ATTRIBUTE`) and
  redirects to `/login?unverified` itself (`getRedirectStrategy()` adds the context path). The endpoint reads the email
  with `@SessionAttribute`, so a resend can only go to the address last used to sign in (a `?email=` parameter and a
  flash attribute were left out). The attribute stays in the session until it ends; a `POST` without it (session
  expired) gets a 400. The form posts to `POST /resend-verification` (public). `UserService.resendVerification`
  skips unknown and verified emails and calls `EmailVerificationTokenService.createToken`, the same method `register`
  uses: a user has at most one token (`findByUserId`), the old one is deleted and replaced by a new one (new value, new
  24 h expiry), and if the old one was created less than `TOKEN_RESEND_INTERVAL` (2 min) ago it throws
  `TokenLimitException` instead. The link goes out as a new `UserRegisteredEvent` (new `eventId`), so the notification
  service is unchanged. Every outcome (sent, unknown, verified, too soon; the controller only logs the
  `TokenLimitException`) redirects to `/login?resent` with the same message, so it does not tell whether the email
  exists. `verify.html` points an expired link to signing in.
- Errors: expected ones (`ApiException`) are caught in the page controllers and shown on their page. Everything else
  (500s, 404s, errors in filters, a resend `POST` without the session email) falls through to Boot's `/error`, which
  renders `templates/error.html` (status and reason only, never the exception message; link to `auth.client-url`).
  A catch-all `@ControllerAdvice` was left out: it sees only controller exceptions and would turn Spring's mapped
  statuses (400, 405) into 500s. The default chain permits `DispatcherType.ERROR`: Spring Security also checks the
  container's internal forward to `/error`, and without it an anonymous error was sent to `/login` and a broken
  "saved request" (`/verify/verify?continue`) was stored, which the login then redirected to (404).
- Form login has `defaultSuccessUrl(auth.client-url)`: a sign-in started on `/login` directly (no saved
  `/oauth2/authorize` request) goes to the client instead of the auth service's `/` (404). The saved request still
  wins in the normal OAuth flow.
- One registered client in `application.properties` (in memory): `diploma-client`, public (no secret,
  `client-authentication-methods=none`), PKCE required, no consent, redirect `CLIENT_URL/callback`, post-logout
  `CLIENT_URL/`, scope `openid`, access token 8 h.
- No refresh tokens: Spring Authorization Server does not issue them to public clients. When the access token
  expires the client sends the user to sign in again (passes without typing while the auth session lives).
- Logout: the client calls `/connect/logout` (OIDC RP-initiated logout); issued access tokens stay valid until they
  expire (the gateway does not ask the auth service).
- Limitations: authorizations (codes, sessions' consent data) are in memory (a restart drops sign-ins in progress
  and makes the logout of earlier sign-ins fail; issued access tokens stay valid); no password reset, rate limiting of
  login attempts or user management; the resend limit is one email per user every 2 minutes only, no daily or per-IP
  cap (anyone can trigger up to 720 emails a day to an unverified address; a daily cap with a token status instead of
  deleting, and a gateway rate limiter were considered and left out: a study project) and no outbox (an event lost while Kafka is down is not sent again); the link is a
  `GET`, so mail scanners that open links can confirm an address; manual key rotation (one key at a time, so tokens
  signed with the old key stop working at once).

## Plans

The project roadmap lives in `../diploma-plan-service/CLAUDE.md` (Plans).
