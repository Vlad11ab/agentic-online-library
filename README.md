# online-library

Schelet: baza, API-ul gol și documentația în `online-library-docs/`. Comenzi în terminal (zsh, pe Mac), cu `mvn` (nu `mvnw`).

1. `cd online-library-ops`, apoi `cp .env.example .env` și completezi în `.env` valorile `<…>` (parola bazei, parola root).
2. `docker compose up -d --wait` (MySQL pe portul 3308).
3. `cd ../online-library-api`, apoi `mvn verify` (cu Docker pornit; testele pornesc singure o bază goală).
4. `export DB_PASSWORD=<parola-bazei>` (aceeași ca în `.env`), apoi `mvn spring-boot:run`; fără `DB_PASSWORD` exportat aplicația nu pornește.
5. În alt terminal: `curl localhost:8070/actuator/health` → `{"status":"UP"}`.

În log, pe schelet, Flyway scrie că nu are ce aplica (0 migrations): migrările apar abia în F1.
