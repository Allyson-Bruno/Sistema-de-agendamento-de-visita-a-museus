package museu.modelo;

import java.time.LocalDate;
import java.util.UUID;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

@Entity
@Table(name = "agendamento")
public class Agendamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "horario_museu_id", nullable = false)
    private HorarioMuseu horarioMuseu;

    @Column(name = "data_visita", nullable = false)
    private LocalDate dataVisita;

    @Column(name = "email_responsavel", nullable = false, length = 254)
    private String emailResponsavel;

    @Column(name = "codigo_confirmacao", nullable = false, unique = true)
    private UUID codigoConfirmacao;

    @Column(name = "termo_aceito", nullable = false)
    private boolean termoAceito;

    protected Agendamento() {
    }
    
    public Agendamento(HorarioMuseu horarioMuseu, LocalDate dataVisita, String emailResponsavel,
        boolean termoAceito,
        UUID codigoConfirmacao) {

		this.horarioMuseu = horarioMuseu;
		this.dataVisita = dataVisita;
		this.emailResponsavel = emailResponsavel.strip();
		this.termoAceito = termoAceito;
		this.codigoConfirmacao = codigoConfirmacao;
	}

    public Long getId() {
        return id;
    }

    public HorarioMuseu getHorarioMuseu() {
        return horarioMuseu;
    }

    public LocalDate getDataVisita() {
        return dataVisita;
    }

    public String getEmailResponsavel() {
        return emailResponsavel;
    }

    public UUID getCodigoConfirmacao() {
        return codigoConfirmacao;
    }

    public boolean isTermoAceito() {
        return termoAceito;
    }
    
}//class Agendamento