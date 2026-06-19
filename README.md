# Ambulanta - desktop kartoteka

Lokalna JavaFX + SQLite aplikacija za vođenje kartoteke pacijenata.

## Pokretanje

Windows pomoćna skripta:

```powershell
.\run-app.ps1
```

Sa Maven-om:

```powershell
mvn javafx:run
```

Sa Gradle-om:

```powershell
gradle run
```

Pri prvom pokretanju aplikacija pravi lokalnu SQLite bazu:

```text
%USERPROFILE%\.ambulanta\clinic.db
```

SQL skripta za inicijalizaciju nalazi se ovde:

```text
src/main/resources/db/schema.sql
```

## Ako nedostaje Java ili Maven

Ako PowerShell kaže da `mvn` nije prepoznat, instalirajte lokalni Maven:

```powershell
.\install-local-maven.ps1
```

Ako PowerShell kaže da `java` nije prepoznata, instalirajte Java 17 ili noviju i ponovo otvorite PowerShell:

```powershell
winget install EclipseAdoptium.Temurin.21.JDK
```

## Ograničenja za unos pacijenta

Obavezna polja su ime i prezime.

JMBG, ako se unosi, mora imati tačno 13 cifara. JMBG je jedinstven, pa dva pacijenta ne mogu imati isti JMBG.

Datum rođenja ne može biti u budućnosti.

Maksimalne dužine polja:

- Ime: 80 znakova
- Prezime: 80 znakova
- Ime roditelja: 120 znakova
- Adresa: 160 znakova
- Grad: 80 znakova
- Telefon: 40 znakova
- Mobilni telefon: 40 znakova
- Email: 120 znakova i mora biti u ispravnom formatu
