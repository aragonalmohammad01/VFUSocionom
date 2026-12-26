# VFU-portalen

Den nya portalen ligger i `next/` och använder React, Spring Boot och PostgreSQL. Koden i resten av repot är referensmaterial.

## Starta lokalt

Du behöver Java 21, Node.js (20.19 eller senare inom 20-serien, eller minst 22.12) och en PostgreSQL-databas. Docker Compose startar PostgreSQL 17 på port 5433. Spring Boot kör Flyway vid start.

### Bash

Kör `npm run dev` från repots rot. Kommandot startar frontend och backend och använder en befintlig PostgreSQL på port 5433 eller startar databasen med Docker Compose. I standardkonfigurationen aktiverar det lokala testkonton.

Stoppa med Ctrl+C. Skriptet stoppar också databasen om det startade den. Databasvolymen sparas mellan starter.

### Windows PowerShell

Kör från projektroten med Docker Desktop igång. Använd separata terminaler för databas, backend och frontend.

```powershell
docker compose -f next/compose.yaml up -d --wait
```

```powershell
$env:JAVA_HOME = (Get-ChildItem 'C:/Program Files/Microsoft/jdk-21*' -Directory | Select-Object -First 1).FullName
$env:VFU_DEV_ACCOUNTS = 'true'
.\gradlew.bat -p next/backend bootRun
```

```powershell
npm.cmd --prefix next/frontend ci
npm.cmd --prefix next/frontend run dev
```

Kommandot för `JAVA_HOME` utgår från Microsoft OpenJDK. Ange sökvägen till din Java 21-installation om du använder en annan distribution.

### Konfiguration och felsökning

Öppna [startsidan](http://127.0.0.1:5173/) och välj **Logga in**. För en separat PostgreSQL anger du `VFU_DB_URL` som JDBC-adress samt `VFU_DB_USER` och `VFU_DB_PASSWORD` i terminalen där du startar backend.

- Om [backendens hälsokontroll](http://127.0.0.1:8081/actuator/health) visar `DOWN`, kontrollera backendloggen och att PostgreSQL är igång med rätt anslutningsuppgifter.
- Om inloggningen fungerar men studentens API ger `404`, kontrollera att backend på port 8081 kör aktuell kod. En importerad student behöver också en profil för att kunna öppna ansökan.
- Om port 5173 eller 8081 är upptagen, kontrollera om portalen redan körs innan du startar en ny process.

## Inloggning och behörighet

[Studentportalen](../docs/studentportalen.md) beskriver registrering, VFU-val, status, API och tester. [Adminportalen](../docs/adminportalen.md) beskriver adminfunktioner och lokala tester. [Inloggning och behörighet](../docs/inloggning-och-behorighet.md) beskriver sessioner, kontoimport och lokala testkonton.
