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

## Adminfunktioner byggda den 26 december 2026

Menyn i `next/frontend/src/pages/admin/AdminPage.jsx` följer referensens grupper: **Lägg till**, **Visa**, **Matchning**, **Ta bort** och **Ändra text för användare**. Varje vy hämtar sina användaruppgifter och verksamhetsuppgifter från API:t. De fyra redigerbara sidtexterna och handledarfilerna sparas i PostgreSQL genom migrering V4.

| Referensens område | Funktion i nya portalen | Sida |
| --- | --- | --- |
| Studieorter och kommuner | Visa, lägg till och ta bort studieorter och kommunkopplingar. | `/admin/handle-regions/` |
| Lägg till studenter | Lägg till en student, granska CSV och bekräfta import. Nya studenter får ett eget genererat lösenord. | `/admin/add-students/` |
| Visa studenter | Antal registrerade och inlämnade, alla e-postadresser, sökning, ansökningsuppgifter, VFU-val, placering och borttagning. | `/admin/show-students/` |
| Verksamheter och platser | Lägg till verksamhet med kommun och antal platser, sök, ändra namn och information, lägg till eller ta bort plats, reservera plats och placera eller ta bort student. | `/admin/add-place/` |
| Handledare | Lägg till och ta bort handledare från plats, ändra telefonnummer, visa e-postadresser, sök, exportera CSV och skicka registreringslänkar. | `/admin/add-place/`, `/admin/show_handledare/` |
| VFU-samordnare | Lägg till med studieort, visa, skicka ny registreringslänk och ta bort. | `/admin/add-vfusam/`, `/admin/show-vfusam/` |
| Matchning | Statistik per studieort, automatisk förhandsgranskning och CSV, bekräftelse eller avbryt, manuell matchning, platsreservation, borttagning av placering och utskick av besked. | `/admin/match/` |
| Matchade studenter | Visa och exportera placeringar med beskedsstatus och ta bort placering. | `/admin/matchade_studenter/` |
| Rensning | Ta bort alla studenter eller handledare, valda oanvända verksamheter eller alla oanvända verksamheter. | `/admin/delete-all/`, `/admin/delete_multi_place/` |
| Sidtexter | Redigera och förhandsvisa studentens startsida och statussida samt handledarens och samordnarens startsidor. Ladda upp, ladda ner och ta bort handledarfiler. | `/admin/edit/…` |

### Data och regler

Migrering `V4__admin_management.sql` skapar profiler för samordnare och handledare, registreringstoken, sidtexter och handledarfiler. En registreringslänk kan användas en gång och lagras som hash i databasen. Studentlösenord lagras som PBKDF2-hash. Studenter, samordnare och handledare delar konto- och rollmodell med den befintliga inloggningen. Konton och placeringar skapas, ändras och tas bort genom transaktionella serviceklasser och parametriserad SQL.

En verksamhet kan inte tas bort om den finns i ett studentval eller har en placering. En plats med student eller handledare måste först tömmas. Rensningssidan visar endast verksamheter som kan tas bort. Manuell matchning kräver en registrerad student, en ledig och oreserverad plats samt att platsens kommun hör till studentens studieort. Automatisk matchning tar inlämnade studentval i prioritetsordning och söker en möjlig fördelning av lediga platser. Administratören granskar resultatet före bekräftelse. Inga besked skickas vid matchning; utskicket startas separat. Handledare kan se studenter på de platser de är kopplade till.

Sidtexter saneras på servern innan lagring och visning. Handledarfiler är tillgängliga för administratör och handledare. Filstorleken är begränsad till 10 MB. API:erna kräver rätt session och kontrollerar samma ursprung för anropen. CSV-exporten skyddar celler som annars skulle kunna tolkas som formler i kalkylprogram.

### API

| Område | API |
| --- | --- |
| Studenter | `GET/POST /api/admin/students`, `GET/DELETE /api/admin/students/{email}`, `POST /api/admin/students/csv/preview`, `POST /api/admin/students/csv/import` |
| Verksamheter | `GET/POST /api/admin/units`, `PUT/DELETE /api/admin/units/{id}`, `POST /api/admin/units/{id}/places`, `DELETE /api/admin/places/{id}`, `PUT /api/admin/places/{id}/reserved` |
| Handledare | `GET /api/admin/supervisors`, `POST /api/admin/places/{id}/supervisors`, `DELETE /api/admin/places/{id}/supervisors/{email}`, `PUT /api/admin/supervisors/{email}/phone`, `POST /api/admin/supervisors/{email}/invitation`, `POST /api/admin/supervisors/invitations` |
| Samordnare | `GET/POST /api/admin/coordinators`, `POST /api/admin/coordinators/{email}/invitation`, `DELETE /api/admin/coordinators/{email}` |
| Matchning | `GET /api/admin/matching`, `POST /api/admin/matching/confirm`, `POST /api/admin/matching/manual`, `DELETE /api/admin/matching/{email}`, `POST /api/admin/matching/notices` |
| Rensning | `DELETE /api/admin/cleanup/students`, `DELETE /api/admin/cleanup/supervisors`, `GET /api/admin/cleanup/units`, `POST /api/admin/cleanup/units/delete`, `DELETE /api/admin/cleanup/units/unused` |
| Sidtexter och filer | `GET/PUT /api/admin/content/{key}`, `GET /api/content/{key}`, `GET /api/content/supervisor-files`, `GET /api/content/supervisor-files/{id}`, `POST /api/admin/supervisor-files`, `DELETE /api/admin/supervisor-files/{id}` |
| Registrering och handledarvy | `GET/POST /api/activation/{token}`, `GET /api/portal/handledare/places` |

### Lokal körning och drift

Starta med `npm run dev` i projektroten. Använd PostgreSQL enligt `next/compose.yaml` eller anslut en egen databas med `VFU_DB_URL`, `VFU_DB_USER` och `VFU_DB_PASSWORD`. Konton för lokal testning finns i [Inloggning och behörighet](inloggning-och-behorighet.md#lokala-testkonton). `VFU_DEV_ACCOUNTS=true` är endast för utveckling. Utan SMTP-inställningar visar utvecklingsläget lösenord eller registreringslänk för administratören. Produktionsläge kräver `VFU_SMTP_HOST`, `VFU_SMTP_PORT`, `VFU_SMTP_USER`, `VFU_SMTP_PASSWORD`, `VFU_SMTP_FROM` och `VFU_PUBLIC_URL` för utskick. Flyway kör V4 vid start när `VFU_DB_MIGRATE=true`.

ElastX-konfigurationen behöver ange databas, SMTP, publik HTTPS-adress, serverbindning och sessionens säkerhetsinställningar i driftmiljön. Den konfigurationen finns ännu inte i projektet och en driftsättning har inte testats.

### Verifiering och referensens gräns

`npm --prefix next/frontend run build` gick igenom. `VFU_ADMIN_INTEGRATION_TEST=true VFU_STUDENT_INTEGRATION_TEST=true bash ./gradlew -p next/backend test --rerun-tasks` körde 28 tester utan fel mot PostgreSQL. Integrationstesterna omfattar bland annat rollskydd, studentimport, enheter och platser, handledaraktivering, samordnaraktivering, matchning, rensning, sidtexter och filer. Den nya handledarvyn testades med en placerad student.

Den lokala servern startades om med den nya koden. Via Reactserverns proxy loggade ett studentkonto in och fick `403` för sex admin-API:er. Ett adminkonto loggade in och fick `200` från samma sex API:er: studieorter, studenter, verksamheter, samordnare, matchning och sidtext. Adminsidan svarade med `200`.

Referensens adminmallar visar sidorna, formulären och menyerna. `AdminController.java` i den tillgängliga referensen är tom, och 3.1-arkivet med den tidigare serverlogiken finns inte i arbetsytan. Därför är den exakta äldre matchningsalgoritmen och e-posttexten inte verifierbara. Den nya matchningen följer studenternas prioriterade val och de databasregler som finns i projektet. Inga filer i referensens `src/` har ändrats.

## Ny navigering i adminportalen

Adminmenyn har byggts om efter det React-exempel som användaren skickade. `AdminNavigation.jsx` innehåller menygrupper och länkar med rubrik och kort beskrivning. `AdminPage.jsx` använder komponenten för alla adminvyer. Menyn byggs med projektets React och CSS; inga paket från shadcn/ui, Next.js, Tailwind eller ett ikonbibliotek har lagts till.

På bred skärm visas **Översikt**, **Lägg till**, **Visa**, **Matchning**, **Ta bort** och **Ändra text för användare** i en horisontell meny. **VFU-önskemål** visas på översiktssidan. Menygrupperna öppnas med en knapp och visar länkar med beskrivningar. Aktiv sida markeras. Menyn kan användas med tangentbord, stängs med Escape och stängs när användaren klickar utanför den.

Vid skärmbredder under 1100 pixlar visas en knapp med hamburgersymbol och texten **Meny**. Den öppnar en lodrät meny där grupperna fälls ut i sidans flöde. Samma länkar används på bred och smal skärm. Knappen visar sitt öppna läge med `aria-expanded` och har en tydlig fokusmarkering.

Ändringen är byggd med `npm --prefix next/frontend run build`.
