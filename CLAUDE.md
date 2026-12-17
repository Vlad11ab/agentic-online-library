# online-library

API Spring Boot 4.1, Java 21, MySQL 8.4, Flyway. Pașii și „Gata când”: `online-library-docs/PLAN.md`, `FEATURES.md`.

## Comenzi și porturi

- `online-library-ops/`: `docker compose up -d --wait`, după ce `.env` e completat din `.env.example`.
- `online-library-api/`: `mvn verify` (cere Docker); `mvn spring-boot:run` cu `DB_PASSWORD` exportat. `mvn`, nu `mvnw`.
- Porturi: API 8070, MySQL 3308, Keycloak 8170 (F3a; de la O, nginx pe 8170), client 5177 (Playwright 5178), `ai` 8085 (F5), pgvector 5435 (F6).
- O singură stivă pornită odată: `docker compose down`, fără `-v`, înainte de alta.

## Cod

- Pachet pe feature, la plural: `ro.mycode.onlinelibrary.books`, cu `controller`, `dto`, `exceptions`, `mapper`, `model`, `repository`, `service`. Ce e comun stă în `system`.
- Nume: `Book`, `BookRequest` / `BookResponse` (record-uri), `BookRepository`, `BookMapper` (final, metode statice), `BookNotFoundException`, `BookAlreadyExistsException`.
- Servicii separate pe scriere și citire, interfață + `Impl`: `BookCommandService` (`@Transactional`), `BookQueryService` (`readOnly = true`).
- Lombok pe entități și `@RequiredArgsConstructor` pentru injectare; id `Long`, bani `BigDecimal` / `DECIMAL(10,2)`.
- Data și ora doar dintr-un `Clock` injectat: fără `now()` gol și fără `@CreationTimestamp` (modelul îl folosește, aici nu); testele fixează ceasul.
- Codul urmează `openapi.yaml`, nu invers. `POST` → 201 + `Location`; `DELETE` → `void`, 204. Filtrarea, sortarea și paginarea se fac în bază.
- Erori `ProblemDetail`, în engleză: 400 cu `errors` pe câmp, 404, 409. Excepțiile extind `NotFoundException` / `ConflictException` din `system/exceptions`.
- Fără comentarii, în afară de `// Arrange`, `// Act`, `// Assert` în teste. Secretele doar din variabile de mediu; `.env` nu se comite.

## Baza și testele

- Schema doar prin Flyway (`ddl-auto: validate`): `V1__create_books.sql`, numerotarea din `STRUCTURA_BD.md`, constrângeri `pk_books`, `uk_books_isbn`. O migrare aplicată nu se editează.
- La un pas cu migrare, API-ul trebuie să pornească și pe baza de dezvoltare; `mvn verify` pornește o bază goală.
- Trei niveluri: unit cu Mockito (`BookCommandServiceTest`), `@WebMvcTest`, integrare `*IT` cu Testcontainers. Datele de test în `BookFixtures`; metode ca `createThrowsWhenIsbnIsTaken`.
- Git: Conventional Commits în engleză, scope = feature-ul, un commit pe strat: `feat(books): add books migration, entity and repository`, apoi `feat(books): add command and query services with unit tests`.
