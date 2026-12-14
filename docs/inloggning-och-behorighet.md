# Inloggning och behörighet i VFU-portalen

Inloggningen finns i `next/`. React visar formuläret, Spring Boot kontrollerar lösenord och behörighet, och PostgreSQL lagrar kontona. Instruktioner för att starta portalen finns i [next/README.md](../next/README.md).

## Vad vi tog från VFU 3.1

Vi utgick från `VFUSocionom_3.1medHotfix-failfast` i högskolans arkiv `VFUSocionom2024-2025_inlämning.zip`. Vi läste bland annat `LoginController`, `Authenticator` och `IndexController` och jämförde sedan med hur den körbara versionen svarade.

Användaren skriver sitt StudentID eller sin e-postadress. I referensen jämförs värdet med det som finns i databasen. För studenter innebär det att vi söker i `student_data.email` och använder lösenordet som hör till kontot. Portalen lägger inte till någon e-postdomän. De gamla lösenordshasharna kan användas direkt eftersom Spring Boot verifierar samma format (`iterationer:salt:hash`) med `PBKDF2WithHmacSHA1`.

Om samma adress finns för flera roller prövas de i följande ordning. Den första rollen vars lösenord stämmer används för sessionen.

| Ordning | Roll | Startsida |
| --- | --- | --- |
| 1 | Administratör | `/admin/` |
| 2 | Student | `/student/` |
| 3 | VFU-samordnare | `/vfu-samordnare/` |
| 4 | Handledare | `/handledare/` |

Vid fel lösenord visas samma felmeddelande som i 3.1. StudentID eller e-postadress står kvar och lösenordsfältet töms. En inloggad användare som öppnar startsidan eller inloggningssidan skickas till sin egen rollsida. Den som försöker öppna en annan rolls startsida hamnar först på inloggningsvägen och sedan på sin egen rollsida. Utloggning avslutar sessionen och tar användaren till `/login/`. En session löper ut efter tio timmars inaktivitet.

## Ansvar i koden

- `LoginForm.jsx` hanterar formuläret och visar felmeddelanden. React använder den väg som Spring Boot skickar tillbaka.
- `PortalAccounts` läser lösenordshasharna från PostgreSQL. `LegacyPassword` jämför lösenordet med hashen, och `PortalAuthentication` väljer rollen.
- `LoginController` tar emot inloggning och utloggning. `PortalSession` sparar konto och roll på servern. `RoleHomeController` kontrollerar att sessionens roll får hämta uppgifterna för den begärda sidan.
- Flyway skapar tabellen `portal_accounts` när backend startar med en databas.

## Skillnader i den nya portalen

Inloggningen visas i den popup som redan finns i den nya startsidan. Referensen visar inloggningen som en egen HTML-sida. Spring Boot och React kommunicerar via JSON, så exempelvis fel lösenord ger `401` till React, medan den gamla servern skickar tillbaka en HTML-sida med felmeddelandet. Spring Boot byter sessions-ID vid inloggning och ogiltigförklarar hela sessionen vid utloggning.

Vi har jämfört inloggningen och åtkomsten till rollernas startsidor. Själva startsidorna visar roll och konto i den nya portalen. Referensens arbetsflöden på rollernas sidor, till exempel studentens val av VFU-plats, ingår inte i den här ändringen. En ny databas får inget förvalt administratörskonto.

## Importera befintliga konton

En ny PostgreSQL-databas innehåller inga konton. Använd en godkänd kopia av VFU 3.1-databasen och kör importen efter att Spring Boot har skapat tabellen. Om du använder Docker Compose kör du följande från repots rot med rätt sökväg till SQLite-filen.

```bash
python3 next/scripts/import-vfu31-accounts.py /sökväg/till/vfu_database.sqlite \
  docker compose -f next/compose.yaml exec -T db psql -U vfu -d vfu
```

Med en separat PostgreSQL-installation kan du använda `psql` direkt och ange dina anslutningsuppgifter. Importen öppnar SQLite-filen för läsning och tar med kontoidentifierare, roller och lösenordshashar från `admin`, `student_data`, `vfu_sam` och `handledare`. Befintliga konton skrivs inte över om importen körs igen. Lägg inte SQLite-filen eller exporterade lösenordshashar i Git.

## Konton för den tillfälliga testportalen

Kontona nedan gäller bara i den [tillfälliga lokala testportalen](http://127.0.0.1:5190/login/) medan den körs. De skapas inte av `npm run dev`. Logga ut innan du byter konto.

| Roll | StudentID / Email | Lösenord |
| --- | --- | --- |
| Student | `student@example.test` | `VFU-test-431!` |
| Administratör | `admin@example.test` | `VFU-admin-732!` |

## Så testade vi

Backendtesterna körs med `bash ./gradlew -p next/backend test`. Vi jämförde också VFU 3.1 med den nya portalen mot PostgreSQL 17 med påhittade konton. Vi testade de fyra rollerna, flera roller på samma adress, fel lösenord, oaktiverat konto, besök på en annan rolls sida, utloggning och upprepad kontoimport. I Chrome kontrollerade vi dessutom att lösenordsfältet töms vid fel lösenord, att en inloggad student skickas till `/student/` från startsidan och att utloggning öppnar inloggningspopupen.

Vi körde också `npm run dev` med lokal PostgreSQL och testade inloggning, rollkontroll och utloggning på den ordinarie porten `5173`. När databasen inte går att nå returnerar inloggningen `503` utan att skapa en session. Startsidan visas även om sessionskontrollen fortfarande väntar på svar.
