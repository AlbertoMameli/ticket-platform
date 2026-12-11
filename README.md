# ticket-platform

Piattaforma di ticketing e supporto per **Gestione Cantieri Marmaris.srl**, progetto della milestone finale.

## Cosa fa

- Login con email e password (utenti salvati nel database), due ruoli: `ADMIN` e `OPERATORE`.
- L'admin crea, modifica ed elimina ticket e li vede tutti; l'operatore vede solo i ticket assegnati a lui, può cambiare stato e aggiungere note.
- Ticket con titolo, descrizione, categoria, stato (`Da fare`, `In corso`, `COMPLETATO`), operatore assegnato e note.
- Ricerca per titolo, cambio stato dalla lista, gestione della disponibilità dell'operatore.
- API REST in sola lettura e scrittura sotto `/api/tickets` (vedi sotto).

## Requisiti

- Java 24
- Maven (è incluso il wrapper `mvnw` in `ticket/`)
- MySQL in esecuzione su `localhost:3306`, con database `ticketpltf_db`
  (le credenziali sono in `ticket/src/main/resources/application.properties`)

## Avvio

```bash
cd ticket
./mvnw spring-boot:run
```

L'app parte su `http://localhost:8080` (porta di default di Spring Boot).

Al primo avvio il `DataSeeder` popola il database vuoto con ruoli, stati,
categorie di esempio e due utenti demo. Ai riavvii successivi non duplica nulla.

### Credenziali demo (da cambiare dopo il primo accesso)

| Utente | Email | Password | Ruolo |
|---|---|---|---|
| Admin | admin@ticket.it | admin123 | ADMIN |
| Operatore Demo | operatore@ticket.it | operatore123 | OPERATORE |

## API REST

Base path: `/api/tickets`. Tutte le chiamate richiedono autenticazione
(HTTP Basic con un utente del database); creazione, modifica ed eliminazione
richiedono il ruolo `ADMIN`.

| Metodo | Endpoint | Descrizione | Risposta |
|---|---|---|---|
| GET | `/api/tickets` | Elenco ticket | 200 con array JSON |
| GET | `/api/tickets/{id}` | Singolo ticket | 200, 404 se non esiste |
| GET | `/api/tickets/categoria/{categoriaId}` | Ticket per categoria | 200, 404 se la categoria non esiste |
| GET | `/api/tickets/stato/{statoId}` | Ticket per stato | 200, 404 se lo stato non esiste |
| POST | `/api/tickets` | Crea un ticket | 201, 400 se i dati non sono validi |
| PUT | `/api/tickets/{id}` | Modifica un ticket | 200, 400 se i dati non sono validi, 404 se non esiste |
| DELETE | `/api/tickets/{id}` | Elimina un ticket | 204, 404 se non esiste |

Esempio di creazione (attenzione al `Content-Type: application/json`):

```bash
curl -u admin@ticket.it:admin123 -X POST http://localhost:8080/api/tickets \
  -H "Content-Type: application/json" \
  -d '{"titolo":"Stampante rotta","descrizione":"La stampante dell ufficio non stampa più.","categoriaId":1,"operatoreId":2}'
```

Se `statoId` non viene indicato, il ticket nasce con stato `Da fare`.
Le risposte espongono `operatoreId`, `categoriaId` e `statoId` con i relativi nomi.

## Test

```bash
cd ticket
./mvnw test
```

I test usano un database H2 in memoria (nessun MySQL necessario) e coprono
le API REST: creazione, validazione, `Content-Type` sbagliato (415),
modifica, eliminazione e accesso non autenticato.
