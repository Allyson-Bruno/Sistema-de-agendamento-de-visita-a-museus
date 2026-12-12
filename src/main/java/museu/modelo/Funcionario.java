package museu.modelo;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.OneToOne;
import javax.persistence.Table;

@Entity
@Table(name = "funcionario")
public class Funcionario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String nome;

	@Column(nullable = false, unique = true, length = 11)
	private String cpf;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "museu_id", nullable = false)
	private Museu museu;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false, unique = true)
	private Usuario usuario;

	protected Funcionario() {
	}

	public Funcionario(String nome, String cpf, Museu museu, Usuario usuario) {
		this.nome = nome;
		this.cpf = cpf;
		this.museu = museu;
		this.usuario = usuario;
	}

	public Long getId() {
		return id;
	}

	public String getNome() {
		return nome;
	}

	public String getCpf() {
		return cpf;
	}

	public Museu getMuseu() {
		return museu;
	}

	public Usuario getUsuario() {
		return usuario;
	}
	
}//class Funcionario.