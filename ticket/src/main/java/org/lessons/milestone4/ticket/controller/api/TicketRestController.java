package org.lessons.milestone4.ticket.controller.api;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.lessons.milestone4.ticket.model.Categoria;
import org.lessons.milestone4.ticket.model.Stato;
import org.lessons.milestone4.ticket.model.Ticket;
import org.lessons.milestone4.ticket.model.User;
import org.lessons.milestone4.ticket.repository.CategoriaRepository;
import org.lessons.milestone4.ticket.repository.StatoRepository;
import org.lessons.milestone4.ticket.repository.TicketRepository;
import org.lessons.milestone4.ticket.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;

import jakarta.validation.Valid;

@RestController // Indico che questa classe espone RestApi quindi non restituisce html ma json
@RequestMapping("/api/tickets")
public class TicketRestController {

    private final TicketRepository ticketRepository;
    private final StatoRepository statoRepository;
    private final CategoriaRepository categoriaRepository;
    private final UserRepository userRepository;

    public TicketRestController(TicketRepository ticketRepository, StatoRepository statoRepository,
            CategoriaRepository categoriaRepository, UserRepository userRepository) {
        this.ticketRepository = ticketRepository;
        this.statoRepository = statoRepository;
        this.categoriaRepository = categoriaRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<TicketResponse>> index() {
        List<TicketResponse> tickets = ticketRepository.findAll().stream()
                .map(TicketResponse::from)
                .toList();
        // Lista vuota -> 200 con array vuoto (più comodo per i client del 204 senza body).
        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/{id}") // prendo il singolo ticket tramite id
    public ResponseEntity<TicketResponse> show(@PathVariable Integer id) {
        Optional<Ticket> ticketOpt = ticketRepository.findById(id);

        // Se non esiste un ticket con quell'ID, ritorno NOT_FOUND (404)
        if (ticketOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        // Altrimenti ritorno il ticket trovato
        return ResponseEntity.ok(TicketResponse.from(ticketOpt.get()));
    }

    @GetMapping("/categoria/{categoriaId}")
    public ResponseEntity<List<TicketResponse>> getByCategoria(@PathVariable Integer categoriaId) {
        Optional<Categoria> categoriaOpt = categoriaRepository.findById(categoriaId);

        if (categoriaOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        List<TicketResponse> tickets = ticketRepository.findByCategoriaId(categoriaId).stream()
                .map(TicketResponse::from)
                .toList();

        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/stato/{statoId}")
    public ResponseEntity<List<TicketResponse>> getByStatoId(@PathVariable Integer statoId) {
        // Verifico che esista uno stato con quell’ID
        Optional<Stato> statoOpt = statoRepository.findById(statoId);

        if (statoOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        List<TicketResponse> tickets = ticketRepository.findByStatoId(statoId).stream()
                .map(TicketResponse::from)
                .toList();

        return ResponseEntity.ok(tickets);
    }

    /**
     * Crea un ticket. Il client deve inviare JSON con
     * Content-Type: application/json: senza @RequestBody (o con un
     * Content-Type diverso) Spring rispondeva 415, il problema dei commit
     * di luglio 2025. Risponde 201 con il ticket creato e header Location.
     */
    @PostMapping
    public ResponseEntity<?> store(@Valid @RequestBody TicketRequest request) {
        Optional<Categoria> categoriaOpt = categoriaRepository.findById(request.getCategoriaId());
        Optional<User> operatoreOpt = userRepository.findById(request.getOperatoreId());
        if (categoriaOpt.isEmpty() || operatoreOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("errore", "Categoria o operatore non validi."));
        }
        if (!operatoreOpt.get().isDisponibile()) {
            return ResponseEntity.badRequest().body(Map.of("errore", "L'operatore scelto non è disponibile."));
        }

        Stato stato = risolviStato(request.getStatoId());
        if (stato == null) {
            return ResponseEntity.badRequest().body(Map.of("errore", "Stato non valido."));
        }

        Ticket ticket = new Ticket();
        ticket.setTitolo(request.getTitolo());
        ticket.setDescrizione(request.getDescrizione());
        ticket.setCategoria(categoriaOpt.get());
        ticket.setOperatore(operatoreOpt.get());
        ticket.setStato(stato);
        ticket.setDataCreazione(LocalDateTime.now());

        Ticket salvato = ticketRepository.save(ticket);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(salvato.getId())
                .toUri();
        return ResponseEntity.created(location).body(TicketResponse.from(salvato));
    }

    /** Aggiorna un ticket esistente. Risponde 200, 400 se i dati non sono validi, 404 se non esiste. */
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Integer id, @Valid @RequestBody TicketRequest request) {
        Optional<Ticket> ticketOpt = ticketRepository.findById(id);
        if (ticketOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Optional<Categoria> categoriaOpt = categoriaRepository.findById(request.getCategoriaId());
        Optional<User> operatoreOpt = userRepository.findById(request.getOperatoreId());
        if (categoriaOpt.isEmpty() || operatoreOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("errore", "Categoria o operatore non validi."));
        }

        Stato stato = null;
        if (request.getStatoId() != null) {
            Optional<Stato> statoOpt = statoRepository.findById(request.getStatoId());
            if (statoOpt.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("errore", "Stato non valido."));
            }
            stato = statoOpt.get();
        }

        Ticket ticket = ticketOpt.get();
        ticket.setTitolo(request.getTitolo());
        ticket.setDescrizione(request.getDescrizione());
        ticket.setCategoria(categoriaOpt.get());
        ticket.setOperatore(operatoreOpt.get());
        if (stato != null) {
            ticket.setStato(stato);
        }

        return ResponseEntity.ok(TicketResponse.from(ticketRepository.save(ticket)));
    }

    /** Elimina un ticket. Risponde 204, 404 se non esiste. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        if (!ticketRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        ticketRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    /** Stato richiesto oppure "Da fare" di default (come nella creazione MVC). Null se l'id non esiste. */
    private Stato risolviStato(Integer statoId) {
        if (statoId == null) {
            return statoRepository.findByValore(Stato.DA_FARE).orElse(null);
        }
        return statoRepository.findById(statoId).orElse(null);
    }

    /** Errori di validazione del DTO -> 400 con i messaggi per campo. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errori = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(errore -> errori.put(errore.getField(), errore.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errori);
    }

    /** Content-Type sbagliato (es. form-urlencoded invece di JSON) -> 415 esplicito. */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, String>> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(Map.of("errore",
                        "Content-Type non supportato: inviare JSON con Content-Type: application/json."));
    }
}
