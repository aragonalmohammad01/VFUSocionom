# Adminportalen

## Arbetsstart

Arbetet med adminportalen sker i branchen `feature/admin`. Branchen skapades från `origin/feature/student` den 26 december 2026. Därmed ingår den befintliga landningssidan, inloggningen och studentportalen som utgångspunkt.

Den nya adminfunktionen utvecklas i `next/` med React, Spring Boot och PostgreSQL. Projektets övriga kod används som referens.

Fortsatta ändringar i adminportalen dokumenteras här tillsammans med genomförande och tester.

## Steg 1: inventera adminfunktionerna

Adminfunktionerna i referensen finns framför allt i `src/main/resources/templates/logged_in/admin/`. Menyn och formulären visar följande arbetsområden:

| Arbetsområde | Funktioner i referensens gränssnitt |
| --- | --- |
| Studieorter och kommuner | Visa, lägga till och ta bort studieorter och kommuner. |
| Studenter | Lägga till en student, läsa in flera från CSV, granska import, visa och ta bort studenter. |
| Verksamheter och platser | Lägga till, visa, ändra och ta bort verksamheter, platser och handledare. |
| VFU-samordnare | Lägga till, visa, ändra och ta bort samordnare. |
| Matchning | Visa ansökningar och platser, matcha studenter, ändra eller ta bort placeringar och skicka besked. |
| Rensning | Ta bort studenter och handledare samt flera platser. |
| Sidtexter | Ändra och förhandsvisa startsidor för student, handledare och samordnare samt studentens statussida. |

I `next/` finns admininloggning, rollkontroll och inställningen för högsta antal VFU-önskemål. Den övriga adminportalen ska byggas mot PostgreSQL. Uppgifter som administratören kan ändra ska läsas från och sparas i databasen. Testdata hör till utvecklingsmiljön.

Vi börjar implementationen med **studieorter och kommuner**. Studentportalen använder redan dessa uppgifter för att visa verksamheter. Första leveransen omfattar en adminvy i React, ett rollskyddat API i Spring Boot och lagring i de befintliga PostgreSQL-tabellerna. Därefter tar vi studenter, verksamheter och platser, samordnare, matchning, rensning och sidtexter i den ordningen. Varje område dokumenteras och testas innan nästa påbörjas.

Ansvar delas mellan Reacts vyer och API-anrop, Spring Boots behörighetskontroll och affärsregler samt repositoryklasser för databasfrågor. Vi håller varje del avgränsad enligt SoC och SRP och väljer den enklaste lösningen som täcker referensfunktionen enligt KISS och YAGNI.

## Studieorter och kommuner

Administratören hanterar studieorter och kommuner på `/admin/`. Vyn visar alla studieorter och deras kommuner. Administratören kan lägga till och ta bort studieorter, lägga till kommuner i en studieort och ta bort kommuner från en studieort. Namn får innehålla minst två bokstäver och högst 100 tecken. Inmatningen trimmas innan den sparas. Samma kommun kan kopplas till flera studieorter, som i referensens datamodell.

Ändringarna sparas i de befintliga PostgreSQL-tabellerna `study_regions`, `municipalities` och `region_municipalities`. När en studieort tas bort försvinner dess kopplingar till kommunerna. En kommun tas bort ur databasen först när ingen studieort längre använder den. Borttagning stoppas om en verksamhet använder kommunen eller en studentansökan använder studieorten.

`AdminRegionController` kontrollerar att sessionen har administratörsrollen. `RegionService` hanterar reglerna och transaktionerna. `RegionRepository` kör parametriserade SQL-frågor. Reactkomponenten `AdminRegions` visar data från API:t och skickar ändringarna. Inga studieorter eller kommuner är hårdkodade i produktionskoden.

| Metod | Sökväg | Funktion |
| --- | --- | --- |
| GET | `/api/admin/regions` | Hämtar studieorter och kommuner |
| POST | `/api/admin/regions` | Lägger till en studieort |
| DELETE | `/api/admin/regions/{regionId}` | Tar bort en studieort |
| POST | `/api/admin/regions/{regionId}/municipalities` | Lägger till eller kopplar en kommun |
| DELETE | `/api/admin/regions/{regionId}/municipalities/{municipalityId}` | Tar bort en kommunkoppling |

Skrivningar returnerar `204`. Ogiltiga namn ger `400`, saknad session `401`, fel roll `403`, saknat objekt `404` och en upptagen eller redan tillagd post `409`.

Frontendbygget och de ordinarie backendtesterna gick igenom med `npm --prefix next/frontend run build`, `node --test next/frontend/src/pages/student/studentValidation.test.js` och `bash ./gradlew -p next/backend test`. Integrationstestet `AdminRegionIntegrationTest` täcker behörighet, tillägg, delade kommuner och skydd vid borttagning. Det körs med `VFU_ADMIN_INTEGRATION_TEST=true bash ./gradlew -p next/backend test` när PostgreSQL finns på port 5433.

## Lokal körning och test den 26 december 2026

Kör `npm run dev` från projektroten när PostgreSQL finns på port 5433. Skriptet bygger och startar Spring Boot på port 8081 och React på port 5173. Öppna `http://127.0.0.1:5173/` och välj **Logga in**. Med Docker Compose tillgängligt startar skriptet PostgreSQL enligt `next/compose.yaml`. Testkontona finns i [Inloggning och behörighet](inloggning-och-behorighet.md#lokala-testkonton).

För denna lokala körning startades en tillfällig PostgreSQL 18.7 på port 5433 eftersom Docker och PostgreSQL inte var installerade. Den ligger under `/tmp/vfu-local-pg` och försvinner när tillfälliga filer rensas. Flyway körde migreringarna V1–V3 och utvecklingskontona skapades.

Backendens inloggnings- och integrationstester för student och admin kördes mot PostgreSQL med `VFU_ADMIN_INTEGRATION_TEST=true VFU_STUDENT_INTEGRATION_TEST=true bash ./gradlew -p next/backend test --rerun-tasks`: 21 tester gick igenom utan fel. I den startade portalen gav startsidan, `/student/` och `/admin/` HTTP 200 och hälsokontrollen svarade `UP`. Studenten loggade in, öppnade ansökningsvyn och fick `403` mot admin-API:t. Admin loggade in, öppnade sin startsida och inställningar, lade till och tog bort en teststudieort och testkommun och fick `403` mot student-API:t. Båda kontona loggades ut. Testuppgifterna för studieort och kommun togs bort efteråt.
