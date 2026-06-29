# Animal Care Platform

## 1. Introducere

Animal Care Platform este o aplicație web creată pentru a sprijini animalele fără stăpân și oamenii implicați în îngrijirea sau adoptarea lor. Ideea proiectului a pornit de la o problemă simplă, dar importantă: multe animale au nevoie de o șansă reală de a fi văzute, îngrijite și adoptate responsabil.

Platforma aduce într-un singur loc informațiile despre animale, cererile de adopție, comunicarea dintre adoptatori, veterinari și manageri, precum și evidența medicală. În loc ca aceste lucruri să fie gestionate separat sau greu de urmărit, aplicația oferă un flux mai clar, mai organizat și mai ușor de folosit.

Prin acest proiect, procesul de adopție devine mai transparent, iar persoanele responsabile pot lua decizii mai bune pe baza informațiilor disponibile. Aplicația include și componente asistate de inteligență artificială, care completează funcționalitățile clasice și oferă un plus de sprijin în zona de asistență veterinară.

## 2. Utilizare publică pe server

Aplicația este disponibilă public la:

```text
https://animal-care.tech
```

Versiunea publică este hostată pe server și poate fi accesată direct din browser, fără instalare locală. Aplicația rulează cu servicii separate pentru interfața web, backend, baza de date și componentele AI, iar accesul utilizatorilor se face prin conturi cu roluri diferite.

După autentificare, fiecare utilizator are în aplicație un ghid de utilizare care explică funcționalitățile disponibile pentru rolul său. Platforma este gândită pentru trei tipuri principale de utilizatori:

- adoptatorii își pot crea singuri cont prin pagina de register;
- veterinarii primesc conturi create de manager;
- managerul este creat manual de dezvoltator direct în baza de date și administrează platforma.

Astfel, adoptatorii pot căuta animale și trimite cereri de adopție, veterinarii pot gestiona informații medicale și pot comunica în platformă, iar managerul poate administra animalele, adopțiile și conturile de veterinari.

### 2.1. Observații despre hostare

Versiunea publică folosește containere Docker pentru serviciile aplicației și Nginx pentru accesul prin domeniu. Fișierele necesare se găsesc în directorul `deploy`.

Detaliile tehnice necesare serverului sunt prezentate în `deploy/.env_example`. Aici sunt definite domeniul public, datele bazei PostgreSQL, cheia JWT, setările pentru email, regulile CORS și modelele Ollama. Fișierul se copiază ca `deploy/.env`, iar valorile demonstrative se înlocuiesc cu datele reale ale serverului.

Fișierul `deploy/.env` conține parole și chei private, de aceea nu trebuie adăugat în repository. Structura serviciilor se găsește în `deploy/docker-compose.yml`, iar configurațiile pentru accesul web se află în `deploy/nginx`.

## 3. Utilizare privată locală (clonarea proiectului local)

Pentru rularea completă pe un calculator propriu sunt necesare următoarele componente:

- PostgreSQL pentru baza de date
- backend-ul realizat cu Java 21, Spring Boot și Maven
- frontend-ul realizat cu Angular și Node.js
- serviciul pentru predicțiile modelului ML, pornit din `AI_MODEL/ml_api.py`
- partea de chat AI, formată din Ollama și serviciul `AI_MODEL/vet_chat.py`

Dependențele proiectului sunt declarate în următoarele trei fișiere:

- `animal-platform-backend/pom.xml` pentru backend
- `animal-platform-frontend/package.json` pentru frontend
- `AI_MODEL/requirements.txt` pentru componentele Python și AI

Instalarea lor este prezentată la pasul corespunzător fiecărei componente.

Modelele ML antrenate sunt incluse în proiect în directoarele `AI_MODEL/models_final_model` și `AI_MODEL/models_final_training`, deci nu este necesară reantrenarea lor pentru rularea aplicației.

### 3.1. Instalarea și configurarea pe Windows

#### Pasul 1: instalarea programelor necesare

Programele se descarcă de pe paginile oficiale:

1. [Git for Windows](https://git-scm.com/download/win) – se poate instala folosind opțiunile implicite
2. [Java JDK 21 Temurin](https://adoptium.net/temurin/releases/?version=21&os=windows&arch=x64&package=jdk) – se descarcă installer-ul `.msi`, iar la instalare se activează opțiunile pentru `PATH` și `JAVA_HOME`
3. [Apache Maven](https://maven.apache.org/download.cgi) – se descarcă arhiva Binary zip, se dezarhivează, iar directorul `bin` al Maven se adaugă în variabila `PATH`
4. [Node.js](https://nodejs.org/en/download) – se instalează versiunea LTS, care include și npm
5. [Python pentru Windows](https://www.python.org/downloads/windows/) – la instalare se bifează opțiunea `Add Python to PATH`
6. [PostgreSQL pentru Windows](https://www.postgresql.org/download/windows/) – se recomandă PostgreSQL 16; în timpul instalării trebuie reținută parola aleasă pentru utilizatorul `postgres`
7. [Ollama pentru Windows](https://ollama.com/download/windows) – după instalare, Ollama rulează de obicei automat în fundal

La instalarea PostgreSQL se păstrează componentele PostgreSQL Server și pgAdmin 4 și se reține parola aleasă pentru utilizatorul `postgres`.

Instalările se verifică prin următoarele comenzi:

```powershell
git --version
java -version
mvn -version
node --version
npm --version
python --version
ollama --version
```

#### Pasul 2: clonarea proiectului

În PowerShell se rulează:

```powershell
git clone https://github.com/123alexandra123/AnimalCareApp.git
cd AnimalCareApp
```

#### Pasul 3: crearea și pregătirea bazei de date

Baza de date se creează și se pregătește din interfața pgAdmin 4:

1. Se deschide pgAdmin 4 din meniul Start
2. În partea stângă se deschide `Servers`, apoi serverul PostgreSQL 16 instalat local
3. La conectare se introduce parola stabilită pentru utilizatorul `postgres` în timpul instalării PostgreSQL
4. Se apasă click dreapta pe `Databases`, apoi `Create` și `Database`
5. În câmpul `Database` se scrie `animal_platform`, iar la `Owner` se păstrează utilizatorul `postgres`
6. Se apasă `Save` pentru crearea bazei de date

După crearea bazei se rulează fișierul SQL, `animal_platform_database.sql`, inclus în rădăcina proiectului:

1. În pgAdmin se selectează baza de date `animal_platform`
2. Din meniul de sus se alege `Tools`, apoi `Query Tool`
3. În Query Tool se apasă butonul `Open File`
4. Se selectează fișierul `animal_platform_database.sql` din directorul `AnimalCareApp`
5. Se apasă butonul `Execute Script`
6. După terminarea execuției se apasă click dreapta pe `Schemas > public > Tables` și se alege `Refresh`

În lista `Tables` trebuie să apară tabelele `users`, `animals`, `adoptions`, `adoption_messages`, `medical_records` și `chat_messages`. Astfel, baza de date este creată și pregătită pentru conectarea backend-ului.

Fișierul SQL creează structura bazei de date, dar nu adaugă automat conturi sau alte date inițiale. Utilizatorii și animalele vor fi adăugate ulterior prin aplicație. Pentru contul de manager se înregistrează mai întâi un cont normal în aplicație, apoi în pgAdmin se deschide tabelul `users` și se schimbă valoarea coloanei `role` în `ADMIN` pentru contul respectiv.

#### Pasul 4: configurarea backend-ului

Se creează fișierul local de configurare pornind de la exemplul inclus în proiect:

```powershell
Copy-Item "animal-platform-backend\src\main\resources\application.properties.example" "animal-platform-backend\src\main\resources\application.properties"
```

Se deschide fișierul `animal-platform-backend/src/main/resources/application.properties` și se înlocuiesc toate valorile demonstrative de mai jos cu valorile reale folosite local:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/animal_platform
spring.datasource.username=postgres
spring.datasource.password=parola_aleasa_la_instalarea_postgresql

spring.mail.username=adresa_gmail_folosita_pentru_trimiterea_emailurilor
spring.mail.password=parola_de_aplicatie_generata_pentru_contul_gmail
app.contact.to-email=adresa_care_primeste_mesajele_din_formularul_de_contact

app.jwt.secret=o_cheie_lunga_unica_si_greu_de_ghicit_pentru_semnarea_tokenurilor
ml.api.url=http://localhost:5000/api/predict
vet.chat.api.url=http://localhost:5001/api/vet-chat
```

Se completează concret:

- `spring.datasource.password` cu parola utilizatorului `postgres` aleasă la instalarea PostgreSQL
- `spring.mail.username` cu adresa Gmail de pe care aplicația trimite emailurile
- `spring.mail.password` cu parola de aplicație generată din contul Google, nu cu parola normală a contului
- `app.contact.to-email` cu adresa la care trebuie să ajungă mesajele trimise din formularul de contact
- `app.jwt.secret` cu o cheie lungă și unică folosită pentru autentificare

#### Pasul 5: instalarea dependențelor Python

Din rădăcina proiectului se creează un mediu virtual și se instalează toate pachetele din `AI_MODEL/requirements.txt`:

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install --upgrade pip
.\.venv\Scripts\python.exe -m pip install -r ".\AI_MODEL\requirements.txt"
```

Comenzile folosesc direct Python din mediul virtual, astfel încât nu este necesară activarea lui și nici modificarea politicii de execuție din PowerShell.

#### Pasul 6: instalarea modelelor Ollama folosite de proiect

Aplicația este configurată implicit să folosească următoarele două modele:

```text
OLLAMA_MAIN_MODEL=gemma4:latest
OLLAMA_FAST_MODEL=gemma3:4b
```

`gemma4:latest` este modelul principal folosit pentru generarea textului conversațional, iar `gemma3:4b` este modelul mai rapid folosit în special la extragerea simptomelor din conversație.

Modelele se descarcă o singură dată:

```powershell
ollama pull gemma4:latest
ollama pull gemma3:4b
```

Se verifică instalarea lor cu:

```powershell
ollama list
```

Nu trebuie setate variabile de mediu dacă se folosesc aceste nume, deoarece ele sunt deja valorile implicite din `AI_MODEL/vet_chat.py`.

Dacă Ollama nu rulează în fundal, se pornește într-un terminal separat:

```powershell
ollama serve
```

#### Pasul 7: instalarea dependențelor backend și frontend

Dependențele backend-ului sunt descărcate de Maven:

```powershell
cd animal-platform-backend
mvn clean install -DskipTests
cd ..
```

Dependențele frontend-ului sunt descărcate din `package.json`:

```powershell
cd animal-platform-frontend
npm install
cd ..
```

Angular CLI nu trebuie instalat global, deoarece proiectul îl conține în propriile dependențe.

#### Pasul 8: pornirea aplicației

Aplicația completă se pornește în terminale PowerShell separate, toate deschise în rădăcina proiectului.

Terminalul 1 – serviciul pentru predicțiile modelului ML:

```powershell
.\.venv\Scripts\python.exe ".\AI_MODEL\ml_api.py"
```

Terminalul 2 – partea de chat AI, care folosește Ollama:

```powershell
.\.venv\Scripts\python.exe ".\AI_MODEL\vet_chat.py" --api
```

Terminalul 3 – backend-ul Spring Boot:

```powershell
cd animal-platform-backend
mvn spring-boot:run
```

Terminalul 4 – frontend-ul Angular:

```powershell
cd animal-platform-frontend
npx ng serve
```

PostgreSQL și Ollama trebuie să ruleze înainte de pornirea acestor patru terminale.

### 3.2. Ordinea de pornire și adresele locale

La fiecare rulare a aplicației se respectă această ordine:

1. se verifică dacă PostgreSQL rulează
2. se verifică dacă Ollama rulează și are modelele instalate
3. se pornește `AI_MODEL/ml_api.py`
4. se pornește `AI_MODEL/vet_chat.py --api`
5. se pornește backend-ul Spring Boot
6. se pornește frontend-ul Angular

Serviciile pot fi verificate la următoarele adrese:

- frontend: `http://localhost:4200`
- backend: `http://localhost:8080`
- starea serviciului ML: `http://localhost:5000/api/health`
- starea serviciului Vet Chat: `http://localhost:5001/api/health`

Aplicația se deschide în browser la `http://localhost:4200`.

Comenzile pentru verificarea completă a proiectului sunt prezentate în secțiunea 4, „Rularea testelor”.

## 4. Rularea testelor

Comenzile de mai jos se rulează în PowerShell din rădăcina proiectului. Testele sunt împărțite pe backend, frontend, componente AI, smoke tests și fluxuri E2E.

### Backend - teste unitare și de integrare Java Spring Boot

Aceste teste verifică autentificarea, înregistrarea, resetarea parolei, CRUD-ul pentru animale, filtrarea, securitatea pe roluri, upload-ul de imagini, adopțiile, accesul la AI și medical records, logica de business, JWT și serviciile principale.

```powershell
cd animal-platform-backend
mvn test
cd ..
```

Rezultat așteptat:

```text
Tests run: 138, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### Frontend - teste unitare Angular

Aceste teste verifică servicii și componente Angular precum autentificarea, register, forgot password, reset password, roluri, rute de dashboard, filtrarea animalelor, statusul animalelor, upload-ul de imagini, erorile HTTP și componentele principale.

La prima rulare sau după modificări de dependențe:

```powershell
cd animal-platform-frontend
npm install
cd ..
```

Rulare teste:

```powershell
cd animal-platform-frontend
npm run test:ci
cd ..
```

Rezultat așteptat:

```text
TOTAL: 61 SUCCESS
```

### Python AI - teste rapide și complete

Testele Python verifică modulele AI și endpoint-urile asociate. Markerele disponibile sunt:

- `unit` pentru teste rapide fără servicii externe;
- `ai` pentru teste ale modulelor și endpoint-urilor AI;
- `slow` pentru teste lente, în special Vet Chat;
- `integration` pentru teste care necesită servicii pornite.

Rulare rapidă modele:

```powershell
.\.venv\Scripts\python.exe -m pytest TESTS\python\test_models.py -v
```

Rulare AI fără teste lente:

```powershell
.\.venv\Scripts\python.exe -m pytest TESTS\python -m "not slow" -v
```

Rulare AI completă:

```powershell
.\.venv\Scripts\python.exe -m pytest TESTS\python -v
```

Rezultat așteptat:

```text
46 passed
```

### Smoke tests - integrare cu serviciile pornite

Smoke tests verifică dacă aplicația reală răspunde pe porturile așteptate. Dacă serviciile nu sunt pornite, testele sunt marcate ca `skipped`.

PostgreSQL și Ollama trebuie să ruleze, iar terminalele următoare se deschid separat din rădăcina proiectului.

Terminal 1 - backend:

```powershell
cd animal-platform-backend
mvn spring-boot:run
```

Terminal 2 - ML API:

```powershell
.\.venv\Scripts\python.exe ".\AI_MODEL\ml_api.py"
```

Terminal 3 - VetChat API:

```powershell
.\.venv\Scripts\python.exe ".\AI_MODEL\vet_chat.py" --api
```

Terminal 4 - smoke tests:

```powershell
.\.venv\Scripts\python.exe -m pytest TESTS\smoke -v
```

Rezultat așteptat:

```text
19 passed
```

### E2E Playwright - fluxuri UI reale

Testele E2E verifică într-un browser real pornirea aplicației, afișarea paginii principale, navigarea login-register, validarea login-ului invalid, încărcarea paginii de animale și accesarea Vet AI Chat pentru utilizator autentificat. Răspunsurile backend sunt controlate în teste, astfel încât aceste verificări să nu depindă de serviciile externe.

Pentru rularea lor trebuie să fie instalat Google Chrome, deoarece configurația Playwright a proiectului folosește acest browser.

```powershell
cd animal-platform-frontend
npm run e2e
```

Rezultat așteptat:

```text
5 passed
```

### Rulare completă recomandată

```powershell
cd animal-platform-backend
mvn test
cd ..
```

```powershell
cd animal-platform-frontend
npm run test:ci
cd ..
```

```powershell
.\.venv\Scripts\python.exe -m pytest TESTS\python -v
```

Smoke tests (cu serviciile specificate mai sus pornite):

```powershell
.\.venv\Scripts\python.exe -m pytest TESTS\smoke -v
```

```powershell
cd animal-platform-frontend
npm run e2e
```

Rezumat așteptat:

```text
Backend Java : 138 passed
Angular      : 61 success
Python AI    : 46 passed
Smoke tests  : 19 passed
Playwright   : 5 passed
```

## 5. Structura proiectului

```text
animal-platform-backend/    backend Java Spring Boot, API, securitate, modele, servicii și teste
animal-platform-frontend/   aplicația Angular, teste unitare Angular și teste E2E Playwright
AI_MODEL/                   componente Python pentru ML și Vet Chat
TESTS/python/               teste Python pentru componentele AI
TESTS/smoke/                teste de integrare pentru serviciile pornite
deploy/                     configurație pentru server, Docker, Nginx și servicii auxiliare
```

Tehnologiile principale folosite sunt Angular, Java Spring Boot, PostgreSQL, Python, Playwright, Docker, Nginx, Ollama și componente AI/ML pentru asistență veterinară.

## 6. Concluzie

Animal Care este o platformă completă pentru gestionarea animalelor, adopțiilor, evidenței medicale și comunicării dintre utilizatori. Proiectul folosește tehnologii moderne precum Angular, Spring Boot, PostgreSQL, Python, Docker și Inteligență Artificială, pentru a oferi un sistem clar, organizat și ușor de extins.

Pe lângă funcționalitățile de bază ale platformei, precum managementul animalelor, gestionarea cererilor de adopție, cabinetul veterinar și comunicarea dintre utilizatori, aplicația include și un modul AI destinat doar utilizatorilor cu rol de veterinar sau administrator. Acesta oferă sprijin în analiza preliminară a simptomelor și în organizarea informațiilor medicale, fără a înlocui medicii veterinari, ci având rolul de a-i ajuta în procesul de evaluare și luare a deciziilor.

Astfel, platforma contribuie la digitalizarea proceselor din cadrul adăpostului și la crearea unui mediu mai organizat, mai transparent și mai empatic, cu impact direct asupra animalelor și asupra persoanelor implicate în îngrijirea și adopția lor.
