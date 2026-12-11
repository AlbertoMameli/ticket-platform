package org.lessons.milestone4.ticket.controller.api;

import java.time.LocalDateTime;

import org.lessons.milestone4.ticket.model.Ticket;

/**
 * DTO di output per le API REST. L'entità Ticket ha operatore, categoria e
 * note marcati @JsonIgnore, quindi non può essere esposta direttamente:
 * questo DTO espone invece gli id (e i nomi) di operatore, categoria e stato.
 */
public class TicketResponse {

    private Integer id;
    private String titolo;
    private String descrizione;
    private LocalDateTime dataCreazione;
    private Integer operatoreId;
    private String operatoreNome;
    private Integer categoriaId;
    private String categoriaNome;
    private Integer statoId;
    private String statoValore;

    public static TicketResponse from(Ticket ticket) {
        TicketResponse dto = new TicketResponse();
        dto.id = ticket.getId();
        dto.titolo = ticket.getTitolo();
        dto.descrizione = ticket.getDescrizione();
        dto.dataCreazione = ticket.getDataCreazione();
        if (ticket.getOperatore() != null) {
            dto.operatoreId = ticket.getOperatore().getId();
            dto.operatoreNome = ticket.getOperatore().getNome();
        }
        if (ticket.getCategoria() != null) {
            dto.categoriaId = ticket.getCategoria().getId();
            dto.categoriaNome = ticket.getCategoria().getNome();
        }
        if (ticket.getStato() != null) {
            dto.statoId = ticket.getStato().getId();
            dto.statoValore = ticket.getStato().getValore();
        }
        return dto;
    }

    public Integer getId() {
        return id;
    }

    public String getTitolo() {
        return titolo;
    }

    public String getDescrizione() {
        return descrizione;
    }

    public LocalDateTime getDataCreazione() {
        return dataCreazione;
    }

    public Integer getOperatoreId() {
        return operatoreId;
    }

    public String getOperatoreNome() {
        return operatoreNome;
    }

    public Integer getCategoriaId() {
        return categoriaId;
    }

    public String getCategoriaNome() {
        return categoriaNome;
    }

    public Integer getStatoId() {
        return statoId;
    }

    public String getStatoValore() {
        return statoValore;
    }
}
