# Animal Platform

## 1. Introducere

Animal Platform este o aplicație web creată pentru a sprijini animalele fără stăpân și oamenii implicați în îngrijirea sau adoptarea lor. Ideea proiectului a pornit de la o problemă simplă, dar importantă: multe animale au nevoie de o șansă reală de a fi văzute, îngrijite și adoptate responsabil.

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

## 3. Utilizare privată locală (clonarea proiectului local)

## 4. Rularea testelor

Comenzile de mai jos se rulează din root-ul proiectului. Testele sunt împărțite pe backend, frontend, componente AI, smoke tests și fluxuri E2E.

### Backend - teste unitare și de integrare Java Spring Boot

Aceste teste verifică autentificarea, înregistrarea, resetarea parolei, CRUD-ul pentru animale, filtrarea, securitatea pe roluri, upload-ul de imagini, adopțiile, accesul la AI și medical records, logica de business, JWT și serviciile principale.

```bash
cd animal-platform-backend
mvn test
```

Rezultat așteptat:

```text
Tests run: 138, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### Frontend - teste unitare Angular

Aceste teste verifică servicii și componente Angular precum autentificarea, register, forgot password, reset password, roluri, rute de dashboard, filtrarea animalelor, statusul animalelor, upload-ul de imagini, erorile HTTP și componentele principale.

La prima rulare sau după modificări de dependințe:

```bash
cd animal-platform-frontend
npm install
```

Rulare teste:

```bash
cd animal-platform-frontend
npm run test:ci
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

```bash
python -m pytest TESTS/python/test_models.py -v
```

Rulare AI fără teste lente:

```bash
python -m pytest TESTS/python/ -m "not slow" -v
```

Rulare AI completă:

```bash
python -m pytest TESTS/python/ -v
```

Rezultat așteptat:

```text
46 passed
```

### Smoke tests - integrare cu serviciile pornite

Smoke tests verifică dacă aplicația reală răspunde pe porturile așteptate. Dacă serviciile nu sunt pornite, testele sunt marcate ca `skipped`.

Terminal 1 - backend:

```bash
cd animal-platform-backend
mvn spring-boot:run
```

Terminal 2 - ML API:

```bash
python AI_MODEL/ml_api.py
```

Terminal 3 - VetChat API:

```bash
python AI_MODEL/vet_chat.py --api
```

Terminal 4 - smoke tests:

```bash
python -m pytest TESTS/smoke/ -v
```

Rezultat așteptat:

```text
19 passed
```

### E2E Playwright - fluxuri UI reale

Testele E2E verifică fluxuri reale din interfață: pornirea aplicației, afișarea paginii principale, navigarea login-register, validarea login-ului invalid, încărcarea paginii de animale și accesarea Vet AI Chat pentru utilizator autentificat.

```bash
cd animal-platform-frontend
npm run e2e
```

Rezultat așteptat:

```text
5 passed
```

### Rulare completă recomandată

```bash
cd animal-platform-backend
mvn test
```

```bash
cd animal-platform-frontend
npm run test:ci
```

```bash
python -m pytest TESTS/python/ -v
```

```bash
cd animal-platform-frontend
npm run e2e
```

Rezumat așteptat:

```text
Backend Java : 138 passed
Angular      : 61 success
Python AI    : 46 passed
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
