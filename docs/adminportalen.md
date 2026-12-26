# Adminportalen

## Arbetsstart

Arbetet med adminportalen sker i branchen `feature/admin`. Branchen skapades från `origin/feature/student` den 26 december 2026. Därmed ingår den befintliga landningssidan, inloggningen och studentportalen som utgångspunkt.

Den nya adminfunktionen ska utvecklas i `next/` med React, Spring Boot och PostgreSQL. Projektets övriga kod används som referens. Inga ändringar i adminfunktionen har gjorts ännu.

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
