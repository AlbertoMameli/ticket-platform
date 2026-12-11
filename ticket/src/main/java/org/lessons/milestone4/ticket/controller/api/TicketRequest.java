package org.lessons.milestone4.ticket.controller.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTO di input per le API REST di creazione e modifica ticket.
 * Usare un DTO (invece dell'entità) evita il 415: il client invia JSON
 * con Content-Type: application/json e Spring lo mappa con @RequestBody.
 */
public class TicketRequest {

    @NotBlank(message = "Il titolo non può essere vuoto")
    @Size(max = 50, message = "Il titolo non può superare i 50 caratteri")
    private String titolo;

    @NotBlank(message = "La descrizione non può essere vuota")
    @Size(min = 10, max = 300, message = "La descrizione deve essere tra 10 e 300 caratteri")
    private String descrizione;

    @NotNull(message = "La categoria è obbligatoria")
    private Integer categoriaId;

    @NotNull(message = "L'operatore è obbligatorio")
    private Integer operatoreId;

    /** Opzionale: se assente, in creazione viene usato lo stato "Da fare". */
    private Integer statoId;

    public String getTitolo() {
        return titolo;
    }

    public void setTitolo(String titolo) {
        this.titolo = titolo;
    }

    public String getDescrizione() {
        return descrizione;
    }

    public void setDescrizione(String descrizione) {
        this.descrizione = descrizione;
    }

    public Integer getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Integer categoriaId) {
        this.categoriaId = categoriaId;
    }

    public Integer getOperatoreId() {
        return operatoreId;
    }

    public void setOperatoreId(Integer operatoreId) {
        this.operatoreId = operatoreId;
    }

    public Integer getStatoId() {
        return statoId;
    }

    public void setStatoId(Integer statoId) {
        this.statoId = statoId;
    }
}
