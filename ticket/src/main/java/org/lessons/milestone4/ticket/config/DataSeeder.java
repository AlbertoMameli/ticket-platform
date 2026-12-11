package org.lessons.milestone4.ticket.config;

import java.util.HashSet;
import java.util.Set;

import org.lessons.milestone4.ticket.model.Categoria;
import org.lessons.milestone4.ticket.model.Role;
import org.lessons.milestone4.ticket.model.Stato;
import org.lessons.milestone4.ticket.model.User;
import org.lessons.milestone4.ticket.repository.CategoriaRepository;
import org.lessons.milestone4.ticket.repository.RoleRepository;
import org.lessons.milestone4.ticket.repository.StatoRepository;
import org.lessons.milestone4.ticket.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Popola il database vuoto al primo avvio: senza ruoli, stati, categorie e
 * utenti non si può nemmeno fare login (TicketController.store cerca lo
 * stato "Da fare" e l'app parte con le tabelle vuote). I dati vengono
 * creati solo se mancano, quindi i riavvii successivi non duplicano nulla.
 *
 * Credenziali demo (da cambiare dopo il primo accesso):
 * admin: admin@ticket.it / admin123 (ADMIN)
 * operatore: operatore@ticket.it / operatore123 (OPERATORE)
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final StatoRepository statoRepository;
    private final CategoriaRepository categoriaRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(StatoRepository statoRepository, CategoriaRepository categoriaRepository,
            RoleRepository roleRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.statoRepository = statoRepository;
        this.categoriaRepository = categoriaRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role adminRole = trovaOCreaRuolo("ADMIN");
        Role operatoreRole = trovaOCreaRuolo("OPERATORE");

        trovaOCreaStato(Stato.DA_FARE);
        trovaOCreaStato(Stato.IN_CORSO);
        trovaOCreaStato(Stato.COMPLETATO);

        trovaOCreaCategoria("Hardware");
        trovaOCreaCategoria("Software");
        trovaOCreaCategoria("Rete");
        trovaOCreaCategoria("Altro");

        creaUtenteSeAssente("admin@ticket.it", "Admin", "admin123", adminRole);
        creaUtenteSeAssente("operatore@ticket.it", "Operatore Demo", "operatore123", operatoreRole);
    }

    private Role trovaOCreaRuolo(String nome) {
        return roleRepository.findByNome(nome).orElseGet(() -> {
            Role ruolo = new Role();
            ruolo.setNome(nome);
            return roleRepository.save(ruolo);
        });
    }

    private void trovaOCreaStato(String valore) {
        statoRepository.findByValore(valore).orElseGet(() -> {
            Stato stato = new Stato();
            stato.setValore(valore);
            return statoRepository.save(stato);
        });
    }

    private void trovaOCreaCategoria(String nome) {
        categoriaRepository.findByNome(nome).orElseGet(() -> {
            Categoria categoria = new Categoria();
            categoria.setNome(nome);
            return categoriaRepository.save(categoria);
        });
    }

    private void creaUtenteSeAssente(String email, String nome, String passwordInChiaro, Role ruolo) {
        if (userRepository.findByEmail(email).isPresent()) {
            return;
        }
        User utente = new User();
        utente.setEmail(email);
        utente.setNome(nome);
        utente.setPassword(passwordEncoder.encode(passwordInChiaro));
        utente.setDisponibile(true);
        utente.setRoles(new HashSet<>(Set.of(ruolo)));
        userRepository.save(utente);
    }
}
