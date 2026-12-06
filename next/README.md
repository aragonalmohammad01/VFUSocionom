# VFU-portalen – lokalt grundskelett

Skelettet använder React, Spring Boot och en separat PostgreSQL-databas.
Spring Boots hälsoendpoint kontrollerar databasanslutningen.

## Starta lokalt

Du behöver Java 21 och Node.js 22.12 eller senare inom 22-serien. Kör från repots rot:

```bash
npm run dev
```

Kommandot startar React och Spring Boot. Med en tillgänglig Docker Compose startar
det även PostgreSQL på port 5433. Om Docker Compose saknas kan du fortfarande
öppna React-sidorna. Databasfunktionerna kräver en PostgreSQL-instans.

Öppna [VFU-portalen](http://127.0.0.1:5173/). Menyfliken Logga in går till
React-formuläret på `/login/` och Kontakt går till `/contact/`. Formuläret skickar
inloggningen till VFU 3.1, som kontrollerar uppgifterna och öppnar rollens sida.
Starta den lokala 3.1-testkopian i en egen terminal eftersom `npm run dev` startar
den nya portalen. Formuläret använder port 4567 som standard. Sätt
`VITE_REFERENCE_URL` när du startar React om 3.1 körs på en annan adress.

Du kan även kontrollera
[backendens hälsosvar](http://127.0.0.1:8081/actuator/health) direkt.

Stoppa med Ctrl+C. Kommandot stoppar även PostgreSQL-containern om det var
utvecklingskommandot som startade den. Databasvolymen sparas mellan starter.

Om du redan kör PostgreSQL lokalt kan du sätta `VFU_DB_URL`, `VFU_DB_USER`
och `VFU_DB_PASSWORD` i terminalen där du kör `npm run dev`. Med en angiven
`VFU_DB_URL` sköter du databasens start och stopp separat.
