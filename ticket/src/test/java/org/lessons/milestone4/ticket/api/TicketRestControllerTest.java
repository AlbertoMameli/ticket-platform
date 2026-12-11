package org.lessons.milestone4.ticket.api;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lessons.milestone4.ticket.model.Categoria;
import org.lessons.milestone4.ticket.model.Role;
import org.lessons.milestone4.ticket.model.Stato;
import org.lessons.milestone4.ticket.model.Ticket;
import org.lessons.milestone4.ticket.model.User;
import org.lessons.milestone4.ticket.repository.CategoriaRepository;
import org.lessons.milestone4.ticket.repository.RoleRepository;
import org.lessons.milestone4.ticket.repository.StatoRepository;
import org.lessons.milestone4.ticket.repository.TicketRepository;
import org.lessons.milestone4.ticket.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Test delle API REST con database H2 in memoria. Verificano in particolare
 * che la creazione via JSON funzioni (niente più 415) e che validazione,
 * 404 e autenticazione si comportino come documentato nel README.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TicketRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private StatoRepository statoRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Categoria categoria;
    private User operatore;

    @BeforeEach
    void preparaDati() {
        Stato daFare = new Stato();
        daFare.setValore(Stato.DA_FARE);
        statoRepository.save(daFare);

        categoria = new Categoria();
        categoria.setNome("Software");
        categoriaRepository.save(categoria);

        Role ruoloOperatore = new Role();
        ruoloOperatore.setNome("OPERATORE");
        roleRepository.save(ruoloOperatore);

        operatore = new User();
        operatore.setNome("Operatore Test");
        operatore.setEmail("operatore@test.it");
        operatore.setPassword(passwordEncoder.encode("test123"));
        operatore.setDisponibile(true);
        operatore.setRoles(Set.of(ruoloOperatore));
        userRepository.save(operatore);
    }

    private String nuovoTicketJson() {
        return """
                {"titolo":"Stampante rotta","descrizione":"La stampante non stampa più nulla.","categoriaId":%d,"operatoreId":%d}
                """.formatted(categoria.getId(), operatore.getId());
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void createConJsonValidoRisponde201EdEsponeGliId() throws Exception {
        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nuovoTicketJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titolo").value("Stampante rotta"))
                .andExpect(jsonPath("$.categoriaId").value(categoria.getId()))
                .andExpect(jsonPath("$.operatoreId").value(operatore.getId()))
                .andExpect(jsonPath("$.statoValore").value(Stato.DA_FARE));
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void createConDatiMancantiRisponde400() throws Exception {
        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titolo\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void createConContentTypeSbagliatoRisponde415() throws Exception {
        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(nuovoTicketJson()))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    @WithMockUser(authorities = "OPERATORE")
    void getTicketInesistenteRisponde404() throws Exception {
        mockMvc.perform(get("/api/tickets/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void updateERemovalFunzionano() throws Exception {
        String creato = mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nuovoTicketJson()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int id = Integer.parseInt(creato.replaceAll(".*\"id\"\\s*:\\s*(\\d+).*", "$1"));

        mockMvc.perform(put("/api/tickets/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nuovoTicketJson().replace("Stampante rotta", "Stampante riparata")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titolo").value("Stampante riparata"));

        mockMvc.perform(delete("/api/tickets/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/tickets/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "OPERATORE")
    void elencoTicketVisibileAdUtenteAutenticato() throws Exception {
        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void apiSenzaAutenticazioneNonPassa() throws Exception {
        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().is3xxRedirection());
    }
}
