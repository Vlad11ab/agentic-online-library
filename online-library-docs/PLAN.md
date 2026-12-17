# online-library — planul

Bibliotecă online: cărți cu mai mulți autori, pe care membrii le împrumută pe termen fix. Același schelet ca `online-shop`, cu două diferențe: regulile sunt pe date și termene, nu pe cantități, iar rolurile și permisiunile sunt ale unei biblioteci (membru, bibliotecar).

Scopul cursului „AI toolkit — Java”: citești un tipar în modelul terminat `online-shop` și îl aplici în `online-school`, apoi aici. Fiecare pas: întâi în `online-school` (al doilea exemplu, după model) → apoi în `online-library` la același pas (dovada că tiparul e general) → abia apoi pasul următor. Ordinea de mai jos e aceeași în ambele proiecte.

## Foldere

| Folder | Ce e | Port | Apare la |
|---|---|---|---|
| `online-library-api/` | Spring Boot 4.1, Java 21, MySQL, Flyway; de la F3a conturi proprii (`users`), login cu token JWT semnat de API (`jjwt`) | 8070 | F1 |
| `online-library-ai/` | Spring AI: server MCP, asistent RAG; nu intră în cursul tău (F5–F6) | 8085 | F5 |
| `online-library-client/` | doar `docker-compose.yaml` (MySQL + API în container); fără aplicație client, U-a și U-b nu intră în cursul tău | — | — |
| `online-library-ops/` | `docker-compose.yaml` (compose-ul de server), `.env.example`; `nginx/templates/` (`default.conf.template`, `backend.conf.template`) (O); `probe-mcp.sh` (F5, nu intră în cursul tău) | intrarea nginx 8170 (MySQL local: 3308, din `online-library-api/docker-compose.yaml`) | O |
| `online-library-docs/` | `PLAN.md`, `FEATURES.md`, `api-contract.md`, `openapi.yaml`, `STRUCTURA_BD.md`, `knowledge/` | — | — |

La pornire există scheletul API-ului (aplicația Spring Boot goală, fără feature-uri) și un `docker-compose.yaml` doar cu MySQL; F1–F2 le construiești tu.

Evoluția compose-ului:

| Moment | `online-library-api/docker-compose.yaml` (local; îl scrii la pasul `compose-local` din `PASI.md`) | `online-library-client/docker-compose.yaml` (local) | `online-library-ops/docker-compose.yaml` (server) |
|---|---|---|---|
| până la O | `mysql` pe `127.0.0.1:3308`, pentru `mvn spring-boot:run` | `mysql` + `api` (`build: ../online-library-api`) pe `127.0.0.1:8070` (API în container, fără client) | `mysql`, fără porturi publicate |
| O | la fel | la fel | stiva: `mysql`, `api` cu `build:`, `nginx` pe 8170 (singurul port publicat) |
| CI | workflow GitHub Actions: `mvn test` pe fiecare pull request spre `main`, în `online-library-api` | — | GitHub Actions |
| F5 (nu intră în cursul tău) | la fel | la fel | + `ai` cu `build:` |
| F6 | + `pgvector` | + `pgvector` | + `pgvector` |

## Documentele

| Fișier | La ce folosește |
|---|---|
| `FEATURES.md` | pentru fiecare pas: ce construiești, tiparul din model de citit, migrările, rutele, regulile și „Gata când” |
| `api-contract.md` | adresa, rutele, codurile, permisiunile, rolurile și permisiunile |
| `openapi.yaml` | contractul complet al API-ului; de la el pornește orice endpoint |
| `STRUCTURA_BD.md` | tabelele și migrarea în care apare fiecare |
| `knowledge/` | regulamentul bibliotecii, pentru asistentul din F6 |

Uneltele Claude Code (hooks, skills, agenți, workflows, plugin) le construiești după fișele din `agentic-docs`, nu din acest document. Fiecare pas are caseta „Nou față de online-school” în `FEATURES.md` (ce se schimbă față de proiectul-pereche).

## Ordinea

Aceeași în `online-library` și în `online-school`, cu aceleași nume de pași.


| Pas | Ce construiești | Tipar din model | NEW |
|---|---|---|---|
| F1 | `Book` CRUD, cu `Clock` injectat | F1 | — |
| F2 | `Author` + legătura `BookAuthor` + căutare paginată | F2 | — |
| F3a | conturi în API: `users` (`V2`), register (mereu `MEMBER`) și login cu token JWT (`jjwt`, HS256), BCrypt, filtrul JWT, permisiuni deduse din rol, `LIBRARIAN` creat la pornire, `GET /api/users/me`, 401 / 403 ca `ProblemDetail`; testele de scriere din F1 trec pe token | drumul `jjwt` din model: `deff11d`, `6834631`, `6a006ae`, `74f6ad7` | — (JWT din lecția de Spring Security) |
| F3b | inclus în F3a (înregistrarea membrului e `POST /api/auth/register`) | — | — |
| F4 | împrumuturi: termene, stare calculată, penalizare, 409; migrările `loans` (`member_id`, `member_email`, `member_name`) și catalogul de pornire; handlerul generic 500 | F4 | — (+ handlerul 500) |
| U-a | nu intră în cursul tău: clientul (schelet, login, catalog) | — | — |
| U-b | nu intră în cursul tău: ecranele clientului | — | — |
| O | stiva în compose: `api` și clientul cu `build:`, nginx ca intrare unică pe 8170; compose-ul de server din `online-library-ops` | Ops + nginx | — |
| F5 | nu intră în cursul tău: `online-library-ai`, server MCP | — | — |
| F6 | nu intră în cursul tău: asistent RAG pe `online-library-ai` | — | — |

Ordinea ta, ca în `PASI.md` din `agentic-docs`: F1 → F3a → O → CI → F2 → F4 (F3b e inclus în F3a); migrările sunt numerotate pe ordinea asta (`STRUCTURA_BD.md`). F5–F6 și U-a–U-b nu intră în cursul tău.

Un pas se închide doar cu „Gata când” verificat prin rulare și cu `mvn test` verde (în `online-library-api`).

## Rămân doar de citit în model

Nu se construiesc aici:

| Ce | De ce nu |
|---|---|
| Swagger protejat prin `oauth2-proxy` | infrastructură de autentificare în plus, fără nimic nou pentru proiect; `openapi.yaml` îți dă contractul oricum; aici `/swagger-ui/**` și `/v3/api-docs/**` rămân publice |
| Monitorizarea (Prometheus, Grafana, Tempo, Loki) | ține de traseul proiectului final, nu de uneltele Claude Code |
| Serverul cu HTTPS | e lecția de deploy (DevOps / AWS), nu a cursului de toolkit |
| Al doilea și al treilea client | același tipar ca primul |
| Suita e2e `online-shop-e2e/` | se citește, nu se construiește: rulează pe o stivă completă (trei clienți, Grafana, Swagger protejat) pe care proiectul nu o are |
| Imaginile în Docker Hub | publicarea e deploy, nu cod; `build:` în compose ajunge |
| Descoperirea OAuth pentru MCP (`/.well-known`, login din Claude Code prin browser) | confort, nu cerință: tokenul din antet ajunge pentru „Gata când”; de aceea nu există nici clientul `online-library-mcp-client` |

## Reguli

- Contractul din `openapi.yaml` nu se schimbă ca să se potrivească codului; codul se potrivește contractului.
- Schema doar prin Flyway (`ddl-auto: validate`); o migrare aplicată nu se mai editează, se adaugă alta. Numerotarea e în `STRUCTURA_BD.md`.
- **Pornirea API-ului pe baza de dezvoltare face parte din „Gata când”.** testele pornesc fără bază de date reală și nu prind o migrare care pică peste date. La orice pas cu migrare: `mvn spring-boot:run` pe baza ta (cu cărțile și autorii introduși de tine), `curl $API/actuator/health` → `{"status":"UP"}` și toate rândurile din `flyway_schema_history` cu `success = 1`. O coloană obligatorie pe un tabel cu rânduri se scrie în trei pași (nulabilă → completare → `NOT NULL`).
- **O singură stivă pornită odată** (memorie Docker): `docker compose down` (fără `-v`) înainte să pornești alta. Nu pornești odată stiva lui `online-school`, nici pe cea a modelului. **Local:** `docker compose up -d --wait` în `online-library-api` (doar MySQL pe `127.0.0.1:3308`), apoi `mvn spring-boot:run`; pentru API-ul în container (fără client), `docker compose up -d --build --wait` în `online-library-client`. **Pe server:** doar `online-library-ops/docker-compose.yaml`.
- MySQL fixează parolele la prima pornire (crearea volumului): completezi `.env` ÎNAINTE de primul `docker compose up`; dacă ai greșit, `docker compose down -v` în `online-library-api` și iei de la capăt.
- Secretele (`JWT_SECRET`, `ADMIN_PASSWORD`, `ANTHROPIC_API_KEY`, parolele bazelor) doar din variabile de mediu, fără valori implicite în `application.yaml`; `.env` nu se comite. Valorile pentru teste stau în `src/test/resources`.
- Conturile stau în API (de la F3a): membrii se înregistrează singuri (`POST /api/auth/register`, mereu `MEMBER`), bibliotecarul e creat la pornire din `ADMIN_EMAIL` / `ADMIN_PASSWORD`. Doar două roluri: „adminul aplicației” e `LIBRARIAN`. Parola doar ca hash BCrypt.
- Data de azi doar dintr-un `Clock` injectat, niciodată `LocalDate.now()` fără argument; testele fixează ceasul.
- Teste: unit cu Mockito și MockMvc standalone (`MockMvcBuilders.standaloneSetup`), rulate cu `mvn test`; fără bază de date în teste. Permisiunile se verifică prin comenzi `curl` pe API-ul pornit (401 fără token, 403 cu rol greșit, 200 / 201 cu token bun); detalii în `FEATURES.md`, F3a.
- Mapper static, id `Long`, `delete` = `void` + 204, mesaje de eroare în engleză ca `ProblemDetail`, fără comentarii în cod (excepție: `// Arrange`, `// Act`, `// Assert` în teste).
- Filtrarea, sortarea și paginarea în bază, nu în Java, cu query methods derivate și `Pageable`. `mvn`, nu `mvnw`.
- Până la O adresele din „Gata când” sunt pe `http://localhost:8070`; de la O pe intrarea nginx, `http://localhost:8170`.
- F5, F6, U-a și U-b nu intră în cursul tău: rămân în fișiere ca să nu se renumeroteze pașii.
- Commit-uri în engleză, Conventional Commits cu scope-ul feature-ului (`feat(loans): …`).
