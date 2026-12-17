# online-library — features

Rutele și formele exacte ale API-ului sunt în `openapi.yaml`; rutele serviciului `online-library-ai` (`/api/assistant/*`, `/mcp`) sunt doar în `api-contract.md`. Aici sunt, pe pas: ce construiești, tiparul din model de citit, migrările, rutele, regulile și „Gata când”.

Fiecare pas are aceeași formă:

| Câmp | Ce spune |
|---|---|
| Construiești | rezultatul pasului |
| Tipar din model | secțiunea din `agentic-online-shop/online-shop-docs/FEATURES.md` (și fișierele din `agentic-online-shop/`) de citit înainte |
| NEW | cel mult o noțiune nouă; `—` dacă nu e niciuna |
| Migrări | fișierele Flyway; numerotarea în `STRUCTURA_BD.md` |
| Rute | ce apare în `api-contract.md` |

Fiecare pas are și caseta „Nou față de online-school” (ce se schimbă față de proiectul-pereche; restul e același tipar).

## „Gata când”: setup comun

„Gata când” = comenzi cu rezultatul așteptat, rulate pe sistemul pornit (nu doar `mvn test`). Adresele:

```bash
API=${API:-http://localhost:8070}
J='Content-Type: application/json'
code() { curl -s -o /dev/null -w '%{http_code}\n' "$@"; }
H() { printf 'Authorization: Bearer %s' "$1"; }
token() { curl -s -X POST $API/api/auth/login -H "$J" -d "{\"email\":\"$1\",\"password\":\"$2\"}" | jq -r .accessToken; }
```

- `API` este `http://localhost:8070` până la O și `http://localhost:8170` de la O încolo (nginx). `code` afișează doar codul HTTP, `H` dă antetul `Authorization`, `token` face login în API și întoarce `accessToken`; în comenzile de mai jos, `-o /dev/null -w '%{http_code}'` e același lucru cu `code`, în formă lungă. Porturile pot fi ocupate: cu `export API=http://localhost:<alt-port>` înainte de bloc, rămâne valoarea ta.
- Id-ul unui cont: `SUB=$(curl -s $API/api/users/me -H "$(H $TOKEN)" | jq -r .id)` (id-ul din tabela `users`, același cu `sub` din token). Îl folosești unde „Gata când” compară id-ul contului (`member_id`).
- Local: `docker compose up -d --wait` în `online-library-api/` (doar MySQL), apoi `mvn spring-boot:run`; tot acolo rulezi `docker compose exec mysql …` și `docker compose down -v` (resetarea bazei). Pentru API-ul în container: `docker compose up -d --build --wait` în `online-library-client/` (MySQL + API pe `127.0.0.1:8070`; fără aplicație client, nu faci interfață). Compose-ul de server e în `online-library-ops/` (de la O). `mvn`, în `online-library-api` și `online-library-ai`.
- Compose-ul din `online-library-api` (îl scrii la pasul `compose-local` din `PASI.md`) nu cere `.env` (are valori implicite doar pentru baza locală). La `mvn spring-boot:run` exporți `DB_PASSWORD=library` (aceeași valoare ca în `online-library-api/docker-compose.yaml`; `DB_USERNAME` își păstrează valoarea implicită), iar de la F3a și `JWT_SECRET` (cel puțin 32 de caractere), `ADMIN_EMAIL` și `ADMIN_PASSWORD`, citite în `application.yaml` din cheile `app.jwt.secret`, `app.admin.email`, `app.admin.password` (`app.jwt.secret: ${JWT_SECRET}` etc., fără valoare implicită) (contul de bibliotecar creat la pornire; în exemple `ADMIN_EMAIL=librarian@library.test`). Niciuna nu are valoare implicită în `application.yaml`. `DB_URL` (`jdbc:mysql://localhost:<port>/online_library`) și `PORT` le pasezi doar dacă porturile implicite sunt ocupate.
- Până la F3a API-ul nu cere token. De la F3a scrierile pe cărți și autori (deci și comenzile din „Gata când” ale F1–F2) se rulează cu `-H "$(H $LIB)"`; `GET`-urile publice rămân fără token.
- De la F3a, conturile de test: bibliotecarul e contul creat la pornire (`ADMIN_EMAIL` / `ADMIN_PASSWORD`); membrii se înregistrează prin API. Parola membrilor o ții în `PW` (cel puțin 8 caractere). Tokenul expiră în 15 minute; la 401 îl iei din nou cu `token`.

```bash
for e in member@library.test member2@library.test; do
  curl -s -o /dev/null -X POST $API/api/auth/register -H "$J" -d "{\"email\":\"$e\",\"password\":\"$PW\",\"fullName\":\"Membru Test\"}"
done
LIB=$(token $ADMIN_EMAIL $ADMIN_PASSWORD); MEMBER=$(token member@library.test $PW); MEMBER2=$(token member2@library.test $PW)
```

La a doua rulare, înregistrarea dă 409 (contul există), iar tokenurile se iau la fel.

| Cont de test | Rol | Cum apare |
|---|---|---|
| `$ADMIN_EMAIL` (`librarian@library.test`) | `LIBRARIAN` | creat la pornirea API-ului; `LIB=$(token $ADMIN_EMAIL $ADMIN_PASSWORD)` |
| `member@library.test`, `member2@library.test` | `MEMBER` | `POST /api/auth/register` (comanda de mai sus) |

F5, F6, U-a și U-b nu intră în cursul tău: rămân în fișier ca să nu se renumeroteze pașii și să rămână la fel în toate proiectele.

Fiecare pas cu migrare se verifică și prin pornirea API-ului pe baza de dezvoltare (vezi `PLAN.md`, „Reguli”): `mvn spring-boot:run`, apoi `curl -s $API/actuator/health | jq -r .status` → `UP` și `docker compose exec mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" online_library -e "select version, success from flyway_schema_history"'` → toate cu `success = 1`.

## F1 — `Book` CRUD

> **Nou față de online-school:** `Clock` injectat (data doar din el); ISBN unic de exact 13 cifre, titlul nu e unic.

| | |
|---|---|
| Construiești | `Book` de la migrare la testele de integrare; `Clock` injectat |
| Tipar din model | F1 — `Product` CRUD (`git show` pe cele patru commit-uri) |
| NEW | — |
| Migrări | `V1__create_books.sql` |
| Rute | `GET /api/books`, `GET /api/books/{id}`, `POST /api/books`, `PUT /api/books/{id}`, `DELETE /api/books/{id}` |

`Book`: `isbn` (unic, exact 13 cifre), `title` (maximum 200), `publishedYear` (între 1450 și anul curent), `totalCopies` (minimum 1), `createdAt`.

- ISBN deja folosit → 409. Carte inexistentă → 404. Corp invalid → 400 cu `errors` pe câmp. `DELETE` → 204.
- Două cărți pot avea același titlu; unic e doar ISBN-ul.
- `availableCopies` din răspuns = `totalCopies` până la F4.
- `authorIds` din cerere și `authors` din răspuns apar la F2; lista devine paginată tot la F2.

Corpul de probă: `B='{"isbn":"9780132350884","title":"Clean Code","publishedYear":2008,"totalCopies":3}'` (pentru al doilea `POST` cu alt ISBN, schimbi `isbn`).

Gata când (fără token; de la F3a aceleași comenzi cu `-H "Authorization: Bearer $LIB"`):

- `POST $API/api/books -H "$J" -d "$B"` → 201, antetul `Location` duce la cartea creată;
- același `POST` a doua oară → 409, `detail` = `Book with ISBN '…' already exists`;
- `POST` cu `isbn: "123"` → 400, cu `errors.isbn`;
- `POST` cu `publishedYear` în viitor → 400;
- `mvn test` verde, cu teste unit (Mockito) și MockMvc standalone.

## CI — `mvn test` și `docker build` pe GitHub Actions

| | |
|---|---|
| Construiești | un workflow GitHub Actions cu două joburi, `test` (`mvn test`) și `build` (`docker build` pe `online-library-api`), la `pull_request` spre `main` și la `push` pe `main` |
| Tipar din model | — (workflow-ul îl scrii prin unealta din fișa de CI din `agentic-docs`) |
| NEW | GitHub Actions |
| Migrări | — |
| Rute | — |

- `.github/workflows/ci.yaml` în rădăcina repo-ului: `on: pull_request` (țintă `main`) și `push` (pe `main`); jobul `test`: Java 21, `mvn test` cu `working-directory: online-library-api`; jobul `build`: `docker build online-library-api` (după `test`). Fără baze de date și fără secrete. Local verifici fișierul cu `actionlint` (`brew install actionlint`).

Gata când:

- `actionlint` pe `.github/workflows/ci.yaml` → fără erori;
- un pull request cu un test stricat intenționat → jobul `test` roșu pe PR (`gh pr checks`); testul reparat → `test` și `build` verzi;
- `mvn test` local verde înainte de push.

## F2 — `Author` + căutare paginată

> **Nou față de online-school:** legătura carte–autor printr-o tabelă de legătură mapată ca entitate (`BookAuthor`, două `@ManyToOne`: `book` și `author`), în loc de un singur `@ManyToOne`; o carte cu doi autori apare o singură dată în listă.

| | |
|---|---|
| Construiești | `Author`, legătura cu `Book` prin entitatea `BookAuthor` (tabela `book_authors`), `GET /api/books` paginat cu filtre |
| Tipar din model | F2 — `Category` + căutare paginată |
| NEW | — |
| Migrări | `V3__create_authors.sql` (`authors` + `book_authors`) |
| Rute | `GET /api/authors`, `GET /api/authors/{id}`, `POST /api/authors`, `PUT /api/authors/{id}`, `DELETE /api/authors/{id}`; `GET /api/books` cu parametri |

`Author`: `fullName` (unic). O carte are unul sau mai mulți autori; un autor are mai multe cărți; legătura e entitatea `BookAuthor` (`book_id`, `author_id`, cheie unică pe pereche), nu o colecție pe `Book`.

- Lista de autori e sortată după nume.
- `BookRequest` primește `authorIds` (cel puțin unul); un id inexistent → 404.
- `DELETE /api/authors/{id}` pe un autor care are cărți → 409.
- `GET /api/books`: `authorId`, `search` (în titlu, fără diferență de majuscule), `page`, `size` (implicit 12, maximum 50), `sort` (`title`, `publishedYear`, `createdAt`), `direction`. Filtrarea, sortarea și paginarea se fac în bază, nu în Java: query methods derivate din numele metodei cu `Pageable` (`findByAuthorId…` pe `BookAuthor`, `findByTitleContainingIgnoreCase` pe `Book`).
- O carte cu doi autori apare o singură dată în listă, iar `totalElements` o numără o singură dată.

Gata când:

- `curl -s "$API/api/books?authorId=1&size=5" | jq '{totalElements, n: (.content|length)}'` → doar cărțile acelui autor, fiecare o singură dată;
- `POST /api/books` cu `authorIds: []` → 400; cu un `authorIds` inexistent → 404;
- `DELETE /api/authors/{id}` pe un autor cu cărți → 409;
- API-ul pornește pe baza de dezvoltare (V1–V3 cu `success = 1`);
- `mvn test` verde.

## F3a — conturi și token JWT propriu

> **Nou față de online-school:** doar două roluri, `MEMBER` și `LIBRARIAN`; „adminul aplicației” e `LIBRARIAN`, creat la pornire. Membrii se înregistrează singuri și nu își aleg rolul.

| | |
|---|---|
| Construiești | tabela `users`, înregistrare și login cu token JWT semnat de API (`jjwt`, HS256), parola cu BCrypt, filtrul care citește tokenul, permisiuni deduse din rol, bibliotecarul creat la pornire, `GET /api/users/me`, 401 și 403 ca `ProblemDetail`; testele de scriere din F1–F2 trec pe token |
| Tipar din model | drumul cu `jjwt` din istoricul modelului: `deff11d` (users, roluri, permisiuni, `/me`), `6834631` (filtrul JWT, config stateless, 401 / 403, admin seeder), `6a006ae` (register și login), `74f6ad7` (teste pornite de la login real). Fără CORS (nu ai client). Modelul a trecut apoi pe Keycloak (`1ca15cc`): partea aceea nu o urmezi |
| NEW | — (JWT cu `jjwt` și BCrypt, din lecția de Spring Security) |
| Migrări | `V2__create_users.sql` |
| Rute | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/users/me`; restul rutelor primesc permisiuni (`api-contract.md`, „Rută → permisiune → roluri”) |

| Rol | Cine | Cum apare contul | Permisiuni în API |
|---|---|---|---|
| `MEMBER` | cititor | `POST /api/auth/register` | `LOAN_CREATE`, `LOAN_READ_OWN` |
| `LIBRARIAN` | bibliotecar | la pornirea API-ului, din `ADMIN_EMAIL` / `ADMIN_PASSWORD`, dacă emailul nu există deja | `BOOK_WRITE`, `AUTHOR_WRITE`, `LOAN_READ_ALL`, `LOAN_MANAGE` |

- **`users`** (`V2`, coloanele în `STRUCTURA_BD.md`): email unic, `password_hash` (BCrypt; parola nu se salvează și nu apare în răspunsuri sau în log), `full_name`, `role`, `created_at`.
- **Înregistrarea:** `{email, password, fullName}` → 201 `UserResponse`, cu rolul `MEMBER`. Email deja folosit → 409 `Email '…' is already registered`; email invalid, parolă sub 8 caractere, nume gol → 400 cu `errors`. Cererea nu are câmp de rol: nimeni nu devine bibliotecar prin înregistrare (un `role` trimis în corp se ignoră).
- **Login:** `{email, password}` → 200 `TokenResponse` `{accessToken, tokenType: "Bearer", expiresIn: 900}`. Email inexistent și parolă greșită → același 401, `detail` `Invalid email or password`.
- **Tokenul:** HS256, semnat cu `app.jwt.secret` (din `JWT_SECRET`); expirarea se calculează din bean-ul `Clock` (`ClockConfig`, `Clock.systemUTC()`), injectat în `JwtService`, ca testele să-l poată fixa; claim-urile: `sub` = id-ul din `users`, `email`, `name`, `role`, `permissions` (lista din rol), `exp` = `iat` + 900 s. În teste, secretul vine din `src/test/resources`.
- **Filtrul** (`OncePerRequestFilter`, înaintea `UsernamePasswordAuthenticationFilter`; creat în `SecurityConfig`, nu `@Component`, ca în model, ca să poată fi construit și testat separat): citește `Authorization: Bearer …`, verifică semnătura și expirarea, face autoritățile din `permissions`, fără prefix; principalul e `sub`. Pe un token invalid sau expirat nu aruncă: cererea merge mai departe neautentificată (rută publică → 200, rută protejată → 401).
- **Config:** stateless, CSRF oprit, `@EnableMethodSecurity`. Scrierile se protejează cu `@PreAuthorize("hasAuthority('<PERMISIUNE>')")` pe metodele controllerului, ca în `ProductController`; `SecurityConfig` doar deschide ce e public. Fiecare șir din `hasAuthority` există în enum-ul `Permission`.
- **Public:** `POST /api/auth/register`, `POST /api/auth/login`, `GET` pe cărți și autori, `/actuator/health/**`, `/swagger-ui/**`, `/v3/api-docs/**`, `/error`. Orice altă rută cere token.
- **Bibliotecarul la pornire:** un `ApplicationRunner` îl creează din `ADMIN_EMAIL` / `ADMIN_PASSWORD`, doar dacă emailul nu există; a doua pornire nu dublează contul.
- `GET /api/users/me` → `id`, `email`, `fullName`, `roles` (`["<rolul>"]`), `authorities` (permisiunile rolului).
- 401 și 403 vin ca `ProblemDetail` din `AuthenticationEntryPoint` și `AccessDeniedHandler` (pachetul `ro.mycode.onlinelibrary.security`); handlerul generic 500 vine la F4.
- Rolurile nu se moștenesc: bibliotecarul nu împrumută.
- **Dependențe** (`online-library-api/pom.xml`, ca în `online-shop-api/pom.xml` la `deff11d`): `spring-boot-starter-security`, `io.jsonwebtoken:jjwt-api`, `jjwt-impl` și `jjwt-gson` (`runtime`), toate `0.13.0`; la `test`, `spring-boot-starter-security-test`.
- **Teste** (unit cu Mockito + MockMvc standalone, rulate cu `mvn test`; fără bază de date în teste):
  - unit: `JwtService` (token valid, expirat, semnat cu altă cheie), serviciul de autentificare (email existent → 409, parolă greșită → 401, parola salvată e hash-ul), contul de administrator la pornire (creat o dată, nu dublat), rol → permisiuni;
  - MockMvc standalone (`MockMvcBuilders.standaloneSetup(controller)` cu `GlobalExceptionHandler`, serviciul mock-uit cu Mockito): `BookControllerTest`, `AuthControllerTest`: coduri, corpuri, validare; permisiunile NU se verifică aici;
  - permisiunile se verifică prin comenzile `curl` din „Gata când” (401 fără token, 403 cu rol greșit, 200 / 201 cu token bun), pe API-ul pornit.

Gata când (setup-ul de sus: API pornit cu `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`; `B` = corpul unei cărți valide, cu ISBN nou):

- `code -X POST $API/api/auth/register -H "$J" -d '{"email":"member@library.test","password":"password123","fullName":"Membru Test"}'` → `201`; a doua oară → `409`;
- `curl -s -X POST $API/api/auth/register -H "$J" -d '{"email":"x@library.test","password":"password123","fullName":"X","role":"LIBRARIAN"}' | jq -c '.roles'` → `["MEMBER"]`;
- `curl -s -X POST $API/api/auth/login -H "$J" -d '{"email":"member@library.test","password":"password123"}' | jq -r '.accessToken[0:3], .expiresIn'` → `eyJ`, apoi `900`;
- login cu parolă greșită / cu email inexistent → `401` / `401`, același `detail`;
- `curl -s -H "$(H $MEMBER)" $API/api/users/me | jq -c '{roles, a: (.authorities|sort)}'` → `{"roles":["MEMBER"],"a":["LOAN_CREATE","LOAN_READ_OWN"]}`; cu `$LIB` → `{"roles":["LIBRARIAN"],"a":["AUTHOR_WRITE","BOOK_WRITE","LOAN_MANAGE","LOAN_READ_ALL"]}`; pe https://jwt.io, `permissions` din `$MEMBER` și din `$LIB` = aceleași liste;
- `code -H "$(H $MEMBER)" $API/api/users/me` → `200`, iar fără token → `401`;
- `POST $API/api/books -H "$J" -d "$B"` fără token / cu `$MEMBER` / cu `$LIB` → `401` / `403` / `201`; 401 și 403 cu `Content-Type: application/problem+json`;
- `code $API/api/books` → `200`; cu `-H "Authorization: Bearer abc"` → `200` (pe ruta publică tokenul invalid se ignoră); `code -H "Authorization: Bearer abc" $API/api/users/me` → `401`;
- `code $API/v3/api-docs; code $API/swagger-ui/index.html` → `200` și `200`, fără token;
- API-ul oprit și pornit din nou, apoi `docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" online_library -N -e "select count(*) from users where role=\"LIBRARIAN\""'` → `1`;
- `grep -nE 'app\.(jwt\.secret|admin\.password)' online-library-api/src/main/resources/application.yaml` → doar forma `${VAR}`, fără valoare implicită; valorile de test stau în `src/test/resources/application.properties`;
- `mvn test` verde;
- API-ul pornește pe baza de dezvoltare: V1 și V2 cu `success = 1`.

## F3b — auto-înregistrarea (inclusă în F3a)

Cu conturile în API, înregistrarea membrului (`POST /api/auth/register`, mereu `MEMBER`) intră direct în F3a. F3b nu mai are nimic de construit; rămâne în listă ca să nu se renumeroteze pașii.

## F4 — împrumuturi

> **Nou față de online-school:** data doar din `Clock`; starea se calculează, fără coloană; penalizare; prelungire o singură dată.

| | |
|---|---|
| Construiești | `Loan`, regulile de termene și penalizare, stare calculată, 409, ecranele API ale membrului și ale bibliotecarului, catalogul de pornire; handlerul generic 500 |
| Tipar din model | F4 — coș și comenzi (plasare într-o tranzacție cu blocare pessimistă pe rândul cărții, stări, listare admin, catalog de pornire) |
| NEW | — (handlerul 500 e din model, nu o noțiune nouă) |
| Migrări | `V4__create_loans.sql` (`loans`: `member_id`, `member_email`, `member_name`, `book_id`, `borrowed_at`, `due_date`, `returned_at`, `renewed`, `fine`); `V5__seed_catalog.sql` (6 autori, 15 cărți, cel puțin două cu doi autori) |
| Rute | `POST /api/loans`, `GET /api/loans`, `GET /api/loans/{id}`, `PATCH /api/loans/{id}/renew`, `GET /api/admin/loans`, `PATCH /api/admin/loans/{id}/return` |

`Loan`: membrul (din token: `sub` = id-ul din `users`, email, nume), cartea, `borrowedAt`, `dueDate`, `returnedAt` (gol cât timp cartea e la membru), `renewed`, `fine`. Starea nu se ține în bază, se calculează: `RETURNED` dacă are `returnedAt`; altfel `OVERDUE` dacă azi e după `dueDate`; altfel `ACTIVE`. Azi vine doar din `Clock`.

- `POST /api/loans` cu `{bookId}`, într-o singură tranzacție, cu blocare pessimistă pe rândul cărții (numărătoarea exemplarelor libere și inserarea se fac sub blocare): `borrowedAt` = azi, `dueDate` = azi + 14 zile. 409 dacă: nu mai e niciun exemplar liber; membrul are deja 3 împrumuturi nereturnate; membrul are un împrumut întârziat; membrul are deja această carte nereturnată. Carte inexistentă → 404.
- `GET /api/loans` → ale mele, cele mai noi primele. `GET /api/loans/{id}` → 404 dacă nu e al meu.
- `PATCH /api/loans/{id}/renew` → `dueDate` + 14 zile, o singură dată. 409 dacă a mai fost prelungit, e întârziat sau e returnat; 404 dacă nu e al meu.
- Bibliotecar: `GET /api/admin/loans` (paginat, filtru `status`), `PATCH /api/admin/loans/{id}/return`.
- Returul: `returnedAt` = azi, `fine` = zilele de întârziere × 2.00 lei. Returnat deja → 409.
- `daysLate` = zilele trecute după `dueDate` (până la retur sau până azi); 0 dacă nu e întârziat. La un împrumut întârziat și nereturnat, `fine` arată penalizarea de până azi.
- `availableCopies` = `totalCopies` − împrumuturile nereturnate.
- `DELETE` pe o carte care are împrumuturi → 409. `PUT` cu `totalCopies` sub numărul de împrumuturi nereturnate → 409.
- `V5` se aplică și peste o bază care are deja cărți și autori introduși de tine (ISBN-uri sau nume care se pot bate): `INSERT IGNORE`, iar legăturile din `book_authors` se fac prin căutare după `isbn` și `full_name`, nu după id-uri fixe.

- **`GlobalExceptionHandler`** (`ro.mycode.onlinelibrary.system`): adaugi explicit două handlere. (1) `@ExceptionHandler(Exception.class)` → `ProblemDetail` 500 cu `detail` fix `Unexpected server error`, fără mesajul excepției; eroarea se loghează cu `log.error` (metodă, cale, excepție). (2) `@ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})` care doar re-aruncă excepția: re-arunci `AccessDeniedException`, altfel 403 de la `@PreAuthorize` (F3a) devine 500. Test unitar `GlobalExceptionHandlerTest` (MockMvc standalone cu `GlobalExceptionHandler`): 500 cu detaliul fix, mesajul excepției nu ajunge la client, eroarea e logată la ERROR, 404 / 409 / 400 / 405 rămân cum erau, `AccessDeniedException` și `AuthenticationException` ies neatinse (`hasRootCauseInstanceOf`). Tipar: `online-shop-api/.../system/GlobalExceptionHandler.java` și `GlobalExceptionHandlerTest.java`.

Gata când:

- `curl -s -X POST -H "Authorization: Bearer $MEMBER" -H 'Content-Type: application/json' -d '{"bookId":1}' $API/api/loans` → `201` cu `status: "ACTIVE"`, `daysLate: 0`; același apel a doua oară → `409`; cu `$LIB` → `403`;
- `PATCH $API/api/loans/{id}/renew` cu `$MEMBER` → `200` cu `dueDate` mutat cu 14 zile și `renewed: true`; a doua oară → `409`; cu `$MEMBER2` → `404`;
- `GET $API/api/admin/loans?status=ACTIVE` cu `$LIB` → `200`, `.content` conține împrumutul; cu `$MEMBER` → `403`;
- `PATCH $API/api/admin/loans/{id}/return` cu `$LIB` → `200`, `status: "RETURNED"`, `fine: 0.00`; a doua oară → `409`;
- `DELETE $API/api/books/1` cu `$LIB`, pe o carte cu împrumuturi → `409`;
- `docker compose stop mysql; curl -s -w '\n%{http_code}' $API/api/books; docker compose start mysql` → corpul cu `detail` `Unexpected server error` și, pe ultimul rând, `500`; în logul API apare eroarea reală;
- API-ul pornește pe baza de dezvoltare (care are deja cărți): V4 și V5 cu `success = 1`, `curl -s "$API/api/books?size=50" | jq .totalElements` ≥ 15;
- două cereri paralele ale unor membri diferiți pe ultimul exemplar (`totalCopies: 1`, `$MEMBER` și `$MEMBER2`): `(curl -s -o /dev/null -w '%{http_code}\n' -X POST $API/api/loans -H "$J" -H "$(H $MEMBER)" -d '{"bookId":<id>}' & curl -s -o /dev/null -w '%{http_code}\n' -X POST $API/api/loans -H "$J" -H "$(H $MEMBER2)" -d '{"bookId":<id>}' & wait)` → un `201` și un `409`; după retur, al doilea membru poate împrumuta;
- al patrulea împrumut al aceluiași membru → `409`; un membru cu un împrumut întârziat nu poate împrumuta altă carte → `409`;
- `mvn test` verde: unit Mockito cu `Clock` fix (un împrumut returnat la 5 zile după `dueDate` → `daysLate: 5`, `fine: 10.00`) și `GlobalExceptionHandlerTest` cu MockMvc standalone; după `V5`, `curl -s "$API/api/authors" | jq length` → `6` și `curl -s "$API/api/books?size=50" | jq .totalElements` → `15`.

## U-a — clientul: schelet, login, catalog

> Nu intră în cursul tău: fără interfață (client). `online-library-client/` rămâne doar cu `docker-compose.yaml` (MySQL + API în container), fără aplicație client; rutele pe care le-ar fi folosit ecranele se verifică cu `curl` în pașii de backend.

## U-b — clientul: formularul, „Împrumuturile mele”, ecranul bibliotecarului

> Nu intră în cursul tău: fără interfață (client). `online-library-client/` rămâne doar cu `docker-compose.yaml` (MySQL + API în container), fără aplicație client; rutele pe care le-ar fi folosit ecranele se verifică cu `curl` în pașii de backend.

## O — stiva în compose, nginx ca intrare unică

> **Nou față de online-school:** portul (8170) și volumul `mysql-data-library`; același tipar nginx.

| | |
|---|---|
| Construiești | `online-library-ops/docker-compose.yaml`, compose-ul de server: toată stiva (`api` cu `build:`), nginx ca intrare unică pe 8170 |
| Tipar din model | „Ops” + `online-shop-ops/nginx/templates/` + serviciul `nginx` din `online-shop-ops/docker-compose.yaml`; rutele de autentificare ale modelului nu le urmezi |
| NEW | — |
| Migrări | niciuna |
| Rute | niciuna nouă; aceleași căi, acum pe 8170: `/api/`, `/actuator/` → 404 |

- Local rămân compose-urile din `online-library-api` și `online-library-client` (scrise la pasul `compose-local`); nu se schimbă.
- **`online-library-ops/docker-compose.yaml`**: `mysql` (fără porturi publicate), `api` (`build:`, healthcheck pe `/actuator/health`; imaginea are nevoie de `curl`), `nginx` (`8170:80`); nginx pornește după `api` sănătos; fiecare serviciu are `restart: unless-stopped`.
- **nginx** (`online-library-ops/nginx/templates/`: `default.conf.template` e serverul, `backend.conf.template` rutele; `API_UPSTREAM` ca variabilă): `/api/` → `API_UPSTREAM`; `/actuator/` nerutat (404); `/` listează căile; căile nu se taie. Portul `8170:80`. `resolver 127.0.0.11 valid=10s ipv6=off;` și `set $api_upstream ${API_UPSTREAM};`, cu `proxy_pass $api_upstream` (căile rămân întregi). Antete pe server: `X-Frame-Options SAMEORIGIN` și `X-Content-Type-Options nosniff` (`add_header … always`).
- **`api` în container** primește din `.env` `DB_URL=jdbc:mysql://mysql:3306/online_library`, `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` și `server.forward-headers-strategy: framework`.

Gata când:

- în `online-library-ops`: `docker compose config -q` → fără erori;
- `docker compose up -d --wait` → cod `0`, `docker compose ps` arată `healthy` la `mysql` și `api`, iar `api` fără porturi publicate (`docker compose ps --format '{{.Service}}: {{.Ports}}' | grep -E '^(api|mysql):'` → fără `->`); `curl -s -o /dev/null -w '%{http_code}' http://localhost:8170/api/books` → `200`; `.../actuator/health` → `404`, iar `.../nonexistent` → `404`; `curl -sI http://localhost:8170/api/books | grep -iE '^(x-frame-options|x-content-type-options)'` → ambele antete;
- `code -H "$(H $LIB)" http://localhost:8170/api/users/me` → `200` (tokenul de dinainte de O merge, aceleași conturi);

## F5 — server MCP (`online-library-ai`)

> Nu intră în cursul tău: ține de partea de AI (`online-library-ai`), care nu se construiește aici.

| | |
|---|---|
| Construiești | serviciu Spring separat, server MCP cu permisiuni pe unealtă, rutat în nginx |

## F6 — asistent RAG (`online-library-ai`) + ecranul asistentului

> Nu intră în cursul tău: ține de partea de AI (`online-library-ai`), care nu se construiește aici.

| | |
|---|---|
| Construiești | indexare pe pgvector, căutare, răspuns prin Claude; ecranul asistentului în client |

