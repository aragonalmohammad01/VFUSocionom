# VFU-portalen

Den nya portalen ligger i `next/` och använder React, Spring Boot och PostgreSQL. Koden i resten av repot är referensmaterial.

## Starta lokalt

Kör `npm run dev` från repots rot. Du behöver Java 21 och Node.js 22.12 eller senare inom 22-serien. Kommandot startar React och Spring Boot. Det använder en PostgreSQL som redan körs på port 5433 eller startar databasen med Docker Compose. Spring Boot skapar kontotabellen med Flyway innan inloggningen öppnas.

Öppna [startsidan](http://127.0.0.1:5173/) och välj **Logga in**. [Backendens hälsokontroll](http://127.0.0.1:8081/actuator/health) visar om databasanslutningen fungerar. Om Docker Compose saknas och ingen databas körs går det fortfarande att öppna startsidan. För en separat PostgreSQL med andra anslutningsuppgifter anger du `VFU_DB_URL`, `VFU_DB_USER` och `VFU_DB_PASSWORD` i terminalen där du kör `npm run dev`. `VFU_DB_URL` ska vara en JDBC-adress.

Stoppa med Ctrl+C. Om utvecklingskommandot startade databasen stoppas även den. Databasvolymen sparas mellan starter.

## Inloggning och behörighet

`npm run dev` skapar testkonton för student och administratör i standarddatabasen på `127.0.0.1:5433`. Läs vilka uppgifter kontona använder, hur du importerar konton från VFU 3.1 och hur behörigheten fungerar i [dokumentationen om inloggning och behörighet](../docs/inloggning-och-behorighet.md).
