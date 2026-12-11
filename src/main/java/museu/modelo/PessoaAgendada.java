package museu.modelo;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

@Entity
@Table(name = "pessoa_agendada")
public class PessoaAgendada {

	/*
	 * O @ManyToOne liga cada pessoa à sua reserva pela coluna agendamento_id.
	 */

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "agendamento_id", nullable = false)
	private Agendamento agendamento;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "cpf", nullable = false)
	private Pessoa pessoa;

	// @Enumerated(EnumType.STRING) diz ao Hibernate que o valor MEIA_ENTRADA.
	// Corresponde ao texto MEIA_ENTRADA no PostgreSQL.
	@Enumerated(EnumType.STRING)
	@Column(name = "tipo_ingresso", nullable = false, length = 30)
	private TipoIngresso tipoIngresso;

	protected PessoaAgendada() {
	}

	public PessoaAgendada(Agendamento agendamento, Pessoa pessoa, TipoIngresso tipoIngresso) {
		this.agendamento = agendamento;
		this.pessoa = pessoa;
		this.tipoIngresso = tipoIngresso;
	}

	public Long getId() {
		return id;
	}

	public Agendamento getAgendamento() {
		return agendamento;
	}

    public String getNome() {
        return pessoa.getNome();
    }

    public String getCpf() {
        return pessoa.getCpf();
    }

	public TipoIngresso getTipoIngresso() {
		return tipoIngresso;
	}

}// class PessoaAgendada.