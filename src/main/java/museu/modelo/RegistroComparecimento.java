package museu.modelo;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.OneToOne;
import javax.persistence.Table;

@Entity
@Table(name = "registro_comparecimento")
public class RegistroComparecimento {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "pessoa_agendada_id", nullable = false, unique = true)
	private PessoaAgendada pessoaAgendada;

	@Column(name = "compareceu", nullable = false)
	private boolean compareceu;

	protected RegistroComparecimento() {
	}

	public RegistroComparecimento(PessoaAgendada pessoaAgendada, boolean compareceu) {
		this.pessoaAgendada = pessoaAgendada;
		this.compareceu = compareceu;
	}

	public Long getId() {
		return id;
	}

	public PessoaAgendada getPessoaAgendada() {
		return pessoaAgendada;
	}

	public boolean isCompareceu() {
		return compareceu;
	}
	
	public void alterarComparecimento(boolean compareceu) {
	    this.compareceu = compareceu;
	}
	
}//class RegistroComparecimento.