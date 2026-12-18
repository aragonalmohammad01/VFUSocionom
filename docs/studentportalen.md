# Studentportalen

Studenten loggar in med sitt vanliga konto och öppnar `/student/`. Samma sida visar registrering, rangordnade VFU-önskemål eller status beroende på vad som finns sparat. Backend identifierar studenten genom sessionen.

## Kör lokalt

Följ [startinstruktionerna](../next/README.md) och logga in med ett [lokalt testkonto](inloggning-och-behorighet.md#lokala-testkonton). Välj **Gävle (test)** för elva påhittade verksamheter, eller **Bollnäs (test)** för en studieort utan utbud. Med **Gör om ansökan** kan du återvända till registreringen. Administratören kan ändra maxgränsen under **VFU-önskemål** på sin startsida.

## Arkitektur och validering

`StudentPage.jsx` visar det steg som API:t returnerar. `studentApi.js` hanterar anrop och fel, och `studentValidation.js` ger återkoppling för telefon, brev och bilaga. På servern kontrollerar `StudentPortalController` session och roll, `StudentService` tillämpar affärsregler och styr transaktionerna, och `StudentRepository` använder parametriserad SQL.

Telefonnummer är frivilligt och lagras som text för att behålla inledande nollor och plustecken. Nummer får innehålla siffror, ett inledande plus och enstaka mellanslag eller bindestreck mellan siffergrupper. `0701234567` och `+46701234567` fungerar. React visar ett fältfel och Spring Boot validerar även direkta API-anrop. Flyway `V3` lägger till en PostgreSQL-regel som kontrollerar nya skrivningar och bevarar äldre sparade värden.

Namn, e-post och födelseår visas från profilen. Studentens formulär innehåller inga fält för adress, postnummer eller datum. Backend kontrollerar studieort, godkännande av informationen om personuppgifter, brev, bilaga och att rangordningen innehåller rätt antal olika behöriga verksamheter.

## Databas och integration

Flyway `V2` skapar studentprofiler, studieorter, kommuner, verksamheter, platser, ansökningar, rangordningar, inställningar, bilagor och placeringar. En studieort kopplas till verksamheter via deras kommuner. En student rangordnar verksamheter med minst en ledig, oreserverad plats. Placeringen kopplas till den individuella platsen.

Kör följande efter migreringen för att ta med profiler, studieorter, kommuner, verksamheter och platser från en godkänd VFU 3.1-kopia.

```powershell
python next/scripts/import-vfu31-accounts.py --student-data 'C:/sokvag/till/vfu_database.sqlite' docker compose -f next/compose.yaml exec -T db psql -U vfu -d vfu
```

Importen behandlar upptagna legacyplatser som reserverade. Befintliga rader bevaras vid upprepad körning. Om ett telefonnummer i en ny profil har fel format avbryts hela importen. Rätta källkopian före ett nytt försök. Historiska ansökningar, brev och matchningsbesked behöver en separat migrering inför övergången.

Samordnarnas kommande gränssnitt kan skriva till `units` och `places`. Matchningen skriver till `student_placements` och `place_supervisors`. En placering blir synlig för studenten när `published_at` har nåtts. Ansökan låses när en placering sparas, även under granskningen. Den egna ansökan kan göras om före låsningen och studentprofilen behålls.

I drift behöver `VFU_STUDENT_DATA_PROCESSING_NOTICE` innehålla högskolans godkända information om personuppgiftsbehandling. Registrering är spärrad tills informationen är angiven. I utvecklingsläget visas testtext. Bilagan är valfri, lagras i PostgreSQL och hämtas via sessionen. Portalen accepterar PDF på upp till 5 MB.

Standardgränsen är tio önskemål. Tills Erika har fastställt regeln behöver studenten fylla i lika många val som det lägsta av maxgränsen och antalet tillgängliga verksamheter. En ändrad gräns gäller ännu ej inskickade val. Kommentarsfunktion, eventuella ansökningsdeadline och slutligt filformat behöver bekräftas.

## API

| Metod | Sökväg | Funktion |
|---|---|---|
| GET | `/api/student/application` | Hämtar profil, aktuellt steg och dess data |
| POST | `/api/student/register` | Sparar registrering och eventuell bilaga |
| POST | `/api/student/preferences` | Sparar listan `unitIds` i prioritetsordning |
| PUT | `/api/student/letter` | Uppdaterar brev och valfri bilaga |
| GET | `/api/student/attachment` | Hämtar studentens egen PDF |
| DELETE | `/api/student/application` | Gör om ansökan före låsning |
| GET, PUT | `/api/admin/student-settings` | Läser och sparar maxgränsen `maxPreferences` |

Registrering och brev använder multipart med en JSON-del, `registration` respektive `letter`, och en valfri fil i `attachment`. Lyckade skrivningar ger `204`. Student-API:t returnerar `400` med en beskrivning i `detail` för felaktiga fält och format, `401` när sessionen saknas, `403` vid fel roll och `409` när ansökans tillstånd hindrar ändringen.

## Testa

Kör från projektroten med Java 21 och lokal PostgreSQL igång. Integrationstestet skapar och städar ett eget testschema med syntetiska data.

```powershell
$env:VFU_STUDENT_INTEGRATION_TEST = 'true'
.\gradlew.bat -p next/backend test
node --test next/frontend/src/pages/student/studentValidation.test.js
npm.cmd --prefix next/frontend run build
```

För ett manuellt test, logga in som studenten, registrera dig med ett påhittat brev och rangordna verksamheter i Gävle. Ladda om sidan och kontrollera att status och rangordning finns kvar. Uppdatera brevet och prova att göra om ansökan. Ändra sedan gränsen som administratör och kontrollera den i en ännu ej inskickad ansökan.
