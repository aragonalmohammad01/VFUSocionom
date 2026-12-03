# VFU-portalen – lokalt grundskelett

Skelettet använder React, Spring Boot och en separat PostgreSQL-databas. Statussidan
kontrollerar databasanslutningen via Spring Boots hälsoendpoint.

## Starta lokalt

Du behöver Java 21, Node.js 22.12 eller senare inom 22-serien och Docker med Compose.
Kör kommandona från repots rot, i varsin terminal.

**Databas**

```bash
docker compose -f next/compose.yaml up -d --wait
```

**Backend**

```bash
bash ./gradlew -p next/backend bootRun
```

**Frontend**

```bash
cd next/frontend
npm ci
npm run dev
```

Öppna [VFU-portalen](http://127.0.0.1:5173/). Du kan även kontrollera
[backendens hälsosvar](http://127.0.0.1:8081/actuator/health) direkt.

Stoppa frontend och backend med Ctrl+C. Stoppa databasen från repots rot med
`docker compose -f next/compose.yaml stop`. Databasvolymen sparas mellan starter.

Om du redan kör PostgreSQL lokalt kan du sätta `VFU_DB_URL`, `VFU_DB_USER`
och `VFU_DB_PASSWORD` i terminalen där du startar backend. Compose använder
port 5433 och lokala utvecklingsuppgifter.
