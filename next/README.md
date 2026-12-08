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

Öppna [VFU-portalen](http://127.0.0.1:5173/) och välj **Logga in** uppe till
höger. Popupen skickar inloggningen via Spring Boot till VFU 3.1. Vid godkänd
inloggning öppnas användarens rollsida i 3.1.

Starta den lokala 3.1-testkopian separat. Om du följt den tidigare lokala
testuppsättningen kan du köra detta i testkopians katalog:

```bash
java -jar classes/artifacts/projekt_vfu_main_jar/oldVFU.jar
```

Port 4567 används som standard. Sätt `VFU_REFERENCE_URL` innan du kör
`npm run dev` om 3.1 använder en annan port. Öppna båda portalerna med samma
värdnamn, exempelvis `127.0.0.1`, så att webbläsaren kan använda VFU-sessionen.

Du kan även kontrollera
[backendens hälsosvar](http://127.0.0.1:8081/actuator/health) direkt.

Stoppa med Ctrl+C. Kommandot stoppar även PostgreSQL-containern om det var
utvecklingskommandot som startade den. Databasvolymen sparas mellan starter.

Om du redan kör PostgreSQL lokalt kan du sätta `VFU_DB_URL`, `VFU_DB_USER`
och `VFU_DB_PASSWORD` i terminalen där du kör `npm run dev`. Med en angiven
`VFU_DB_URL` sköter du databasens start och stopp separat.
