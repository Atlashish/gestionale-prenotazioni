# Gestionale prenotazioni

Applicazione web per attività che lavorano su appuntamento: i clienti prenotano da soli, il negozio gestisce agenda, team, ferie e incassi da un'unica pagina.

> **Progetto dimostrativo.** «Linea 12» è un salone inventato, come tutti i nomi e i numeri nei dati di prova.

*English: appointment booking app for small businesses. Spring Boot 4, PostgreSQL and React, shipped as a single deployable. Double bookings are ruled out by a database constraint, not just by a check in the code.*

![Pagina iniziale](docs/iniziale.png)

| Prenotazione | Prodotti |
|---|---|
| ![Pagina di prenotazione](docs/pagina-prenotazione.png) | ![Prodotti](docs/prodotti.png) |

## Il problema che risolve

Chi prende appuntamenti al telefono si interrompe di continuo, segna due persone alla stessa ora e perde tempo con chi non si presenta.

- **Il cliente** sceglie servizio, persona e orario in meno di un minuto, senza creare un account. Riceve un'email di conferma e un promemoria il giorno prima, e può annullare da solo fino a 24 ore prima.
- **Chi lavora in salone** vede la propria agenda e segna chi è venuto e chi no.
- **Il titolare** vede tutte le agende, aggiunge le prenotazioni prese al telefono, cambia listino, prodotti, turni e ferie, controlla gli incassi.

| Agenda del giorno | Incassi |
|---|---|
| ![Agenda](docs/gestione-agenda.png) | ![Incassi](docs/gestione-incassi.png) |

<img src="docs/prenotazione-telefono.png" alt="La prenotazione dal telefono" width="280">

## Provarlo

Servono **Java 17+** e **Node 22.12+**. PostgreSQL non va installato: Maven ne avvia uno temporaneo.

```bash
cd frontend
npm ci
npm run build

cd ../backend
./mvnw spring-boot:test-run
```

(In PowerShell l'ultimo comando è `.\mvnw spring-boot:test-run`.)

- Pagina iniziale, con prenotazione e prodotti: <http://localhost:8080>
- Gestione: <http://localhost:8080/admin>, o dal link «Area riservata» in fondo alla pagina
- Documentazione delle API: <http://localhost:8080/api/docs>

| Accesso di prova | Email | Password |
|---|---|---|
| Titolare | `admin@linea12.test` | `demo-admin` |
| Collaboratrice | `nina@linea12.test` | `demo-nina` |

I dati ripartono da zero a ogni avvio. In demo le email non partono: il testo compare nel log. Con Docker: `docker compose up --build`.

## Com'è fatto

| | |
|---|---|
| Back-end | Java 17, Spring Boot 4.1, Spring Security, Spring Data JPA, Flyway |
| Database | PostgreSQL 17 |
| Front-end | React 19, React Router, Vite, CSS senza framework |
| Test | JUnit 5 su PostgreSQL vero, GreenMail per le email, Vitest |

Scelte che contano:

- **Niente doppie prenotazioni, garantito dal database.** Controllare «è libero?» prima di salvare non basta: due clienti possono confermare nello stesso istante. Un [vincolo di esclusione](backend/src/main/resources/db/migration/V1__schema.sql) di PostgreSQL rifiuta gli appuntamenti sovrapposti della stessa persona, e un test lancia 8 richieste insieme per dimostrarlo.
- **Regole di disponibilità isolate.** [`SlotCalculator`](backend/src/main/java/com/atlashish/prenotazioni/availability/SlotCalculator.java) non conosce né database né orologio: turni, pause, durata e preavviso si provano in millisecondi.
- **Le email non bloccano nulla.** Partono dopo il salvataggio e su un altro thread: se il server di posta è fermo, la prenotazione resta valida.
- **Sessione con cookie e protezione CSRF**, non token salvati nel browser: front-end e back-end sono la stessa applicazione.
- **Ruoli verificati sul server.** Un collaboratore che chiede la prenotazione di un collega riceve «non trovata».
- **Le sessioni aperte decadono subito** se cambia la password o la persona non lavora più in salone.
- **Prezzo copiato nella prenotazione**, così cambiare il listino non altera gli incassi passati.

## Adattarlo a un'altra attività

Nome, indirizzo, fuso orario, preavviso minimo e limite per annullare stanno in [`application.yml`](backend/src/main/resources/application.yml). Servizi, persone e turni si gestiscono dall'applicazione. I colori sono variabili in cima a [`styles.css`](frontend/src/styles.css).

## Sviluppo

```bash
cd backend && ./mvnw verify     # test del back-end
cd frontend && npm test         # test del front-end
cd frontend && npm run dev      # http://localhost:5173, con il back-end avviato
```

## Messa in linea

`docker build -t prenotazioni .` crea un'unica immagine con dentro anche il front-end. Il database deve permettere l'estensione `btree_gist`. Si configura con variabili d'ambiente:

| Variabile | A cosa serve |
|---|---|
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` | PostgreSQL, con URL `jdbc:postgresql://…` |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Primo accesso del titolare, usate solo se non esiste ancora nessun utente |
| `PUBLIC_URL` | Indirizzo del sito, per i link nelle email |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USER`, `MAIL_PASSWORD`, `MAIL_FROM` | Server di posta. Senza `MAIL_HOST` le email non partono e il log lo segnala |
| `API_DOCS` | `true` per pubblicare la documentazione delle API |

Il cookie di sessione viaggia solo su HTTPS.

## Cosa manca per un uso reale

- Un limite ai tentativi di accesso e alle richieste dallo stesso indirizzo IP (oggi il limite è di 5 prenotazioni al giorno per email).
- L'informativa privacy del cliente e la cancellazione automatica dei dati vecchi.
- Foto dei prodotti e vendita online, pagamenti o acconti, più sedi, SMS o WhatsApp.
