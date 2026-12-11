package org.lessons.milestone4.ticket.controller;

import org.lessons.milestone4.ticket.model.Nota;
import org.lessons.milestone4.ticket.model.Ticket;
import org.lessons.milestone4.ticket.model.User;
import org.lessons.milestone4.ticket.repository.NotaRepository;
import org.lessons.milestone4.ticket.repository.TicketRepository;
import org.lessons.milestone4.ticket.repository.UserRepository;
import org.lessons.milestone4.ticket.security.DatabaseUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.Optional;


@Controller
public class NotaController {

    // Mi preparo i miei "attrezzi" per parlare con il database.
    private final NotaRepository notaRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;

    public NotaController(NotaRepository notaRepository, TicketRepository ticketRepository,
            UserRepository userRepository) {
        this.notaRepository = notaRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
    }

    @PostMapping("/tickets/{ticketId}/note")
    public String store(@PathVariable Integer ticketId, @RequestParam("testo") String testoNota,
            Authentication authentication, RedirectAttributes redirectAttributes) {

        //  Trovo il ticket a cui associare la nota
        Optional<Ticket> optionalTicket = ticketRepository.findById(ticketId);
        if (optionalTicket.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket non trovato");
        }
        Ticket ticket = optionalTicket.get();

        if (testoNota == null || testoNota.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("erroreNota", "Il testo della nota non può essere vuoto.");
            // Reindirizzo l'utente alla stessa pagina da cui è venuto.
            return "redirect:/tickets/" + ticketId;
        }

        // Se la validazione è andata a buon fine, creo il nuovo oggetto Nota.
        Nota nuovaNota = new Nota();
        nuovaNota.setTesto(testoNota); // Imposto il testo.

        // Devo trovare chi è l'autore della nota.
        Optional<User> optionalAutore = userRepository.findByEmail(authentication.getName());
        if (optionalAutore.isEmpty()) {
            // Non dovrebbe mai succedere se l'utente è loggato, ma è un controllo di
            // sicurezza.
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autore non valido");
        }
        User autore = optionalAutore.get();

        // Collego tutti i pezzi: la nota al suo ticket e al suo autore.
        nuovaNota.setTicket(ticket);
        nuovaNota.setAutore(autore);
        nuovaNota.setDataCreazione(LocalDateTime.now()); // La data la imposto io dal server.

        // Salvo la nota nel database.
        notaRepository.save(nuovaNota);

        return "redirect:/tickets/" + ticketId;
    }

    @GetMapping("/note/{id}/edit")
    public String edit(@PathVariable Integer id, Model model, Authentication authentication) {
        // Cerco la nota da modificare nel database.
        Optional<Nota> optionalNota = notaRepository.findById(id);
        if (optionalNota.isEmpty()) {
            // Se non la trovo, lancio un errore 404.
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nota non trovata");
        }
        Nota nota = optionalNota.get();

        // Solo l'autore della nota o un ADMIN possono modificarla: prima
        // chiunque fosse loggato poteva farlo indovinando l'id.
        verificaPermessoNota(nota, authentication);

        // Passo la nota al model, così il form sarà pre-compilato.
        model.addAttribute("nota", nota);
        return "note/edit"; // Mostro la pagina di modifica.
    }

    @PostMapping("/note/{id}")
    public String update(@PathVariable Integer id, @ModelAttribute("nota") Nota formNota,
            BindingResult bindingResult, Authentication authentication) {

        // Cerco la versione "reale" della nota nel database.
        Optional<Nota> optionalNota = notaRepository.findById(id);
        if (optionalNota.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nota da aggiornare non trovata");
        }
        Nota notaDaAggiornare = optionalNota.get();

        verificaPermessoNota(notaDaAggiornare, authentication);

        // Faccio la validazione del testo.
        if (formNota.getTesto() == null || formNota.getTesto().trim().isEmpty()) {
            // Se il testo è vuoto, aggiungo un errore al BindingResult.
            bindingResult.addError(new FieldError("nota", "testo", "Il testo non può essere vuoto"));
        }

        // Se ci sono errori...
        if (bindingResult.hasErrors()) {
            formNota.setTicket(notaDaAggiornare.getTicket());
            return "note/edit"; // Ritorno alla pagina di modifica per mostrare l'errore.
        }

        // Se è tutto OK, aggiorno solo il testo della nota che ho recuperato dal DB.
        notaDaAggiornare.setTesto(formNota.getTesto());

        // Salvo le modifiche.
        notaRepository.save(notaDaAggiornare);

        // Reindirizzo l'utente alla pagina del ticket a cui appartiene la nota.
        return "redirect:/tickets/" + notaDaAggiornare.getTicket().getId();
    }

    @PostMapping("/note/{id}/delete")
    public String delete(@PathVariable Integer id, Authentication authentication) {

        Optional<Nota> optionalNota = notaRepository.findById(id);
        if (optionalNota.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nota da cancellare non trovata");
        }
        Nota nota = optionalNota.get();

        verificaPermessoNota(nota, authentication);

        Integer ticketId = nota.getTicket().getId();

        // Cancello la nota.
        notaRepository.deleteById(id);

        return "redirect:/tickets/" + ticketId;
    }

    /**
     * Una nota può essere modificata o cancellata solo dal suo autore o da un
     * ADMIN. Gli altri utenti ricevono 403. Il template mostra il link solo
     * agli admin, ma il controllo vero deve stare qui, lato server.
     */
    private void verificaPermessoNota(Nota nota, Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accesso negato");
        }
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(ruolo -> ruolo.getAuthority().equals("ADMIN"));
        if (isAdmin) {
            return;
        }
        if (authentication.getPrincipal() instanceof DatabaseUserDetails userDetails
                && nota.getAutore() != null
                && nota.getAutore().getId().equals(userDetails.getId())) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Non puoi modificare le note di altri utenti");
    }
}
