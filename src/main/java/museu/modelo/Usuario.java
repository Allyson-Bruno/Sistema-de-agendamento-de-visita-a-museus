package museu.modelo;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "login", nullable = false, unique = true, length = 60)
	private String login;

	@Column(name = "senha_hash", nullable = false, length = 255)
	private String senhaHash;

	@Enumerated(EnumType.STRING)
	@Column(name = "perfil", nullable = false, length = 15)
	private PerfilUsuario perfil;
	
	public Usuario(String login, String senhaHash, PerfilUsuario perfil) {
	    this.login = login;
	    this.senhaHash = senhaHash;
	    this.perfil = perfil;
	}

	protected Usuario() {
	}

	public Long getId() {
		return id;
	}

	public String getLogin() {
		return login;
	}

	public String getSenhaHash() {
		return senhaHash;
	}

	public PerfilUsuario getPerfil() {
		return perfil;
	}
	
}//class Usuario.