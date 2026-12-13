package museu.testes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import museu.dao.DaoGenerico;
import museu.dao.FuncionarioDAO;
import museu.dto.UsuarioAutenticado;
import museu.modelo.Funcionario;
import museu.modelo.Museu;
import museu.modelo.PerfilUsuario;
import museu.modelo.Usuario;
import museu.servico.AutenticacaoServico;
import museu.servico.ConsultaMuseuServico;
import museu.util.JPAProvider;

public class UsuarioIT {

	@Test
	public void deveLerContaAdministrativaDoScript() {
		JPAProvider provider = new JPAProvider();
		provider.inicializar();

		try {
			EntityManager manager = provider.getEntityManager();

			try {
				Usuario usuario = manager.createQuery("""
						SELECT u
						FROM Usuario u
						WHERE u.login = :login
						""", Usuario.class).setParameter("login", "all").getSingleResult();

				assertNotNull(usuario.getId());
				assertEquals("all", usuario.getLogin());
				assertEquals(PerfilUsuario.ADMIN, usuario.getPerfil());
				assertNotNull(usuario.getSenhaHash());
				assertFalse(usuario.getSenhaHash().isBlank());
			} finally {
				manager.close();
			}
		} finally {
			provider.encerrar();
		}
	}

	@Test
	public void deveLocalizarMuseuDoFuncionarioPeloLogin() {
		JPAProvider provider = new JPAProvider();
		provider.inicializar();

		try {
			EntityManager manager = provider.getEntityManager();

			try {
				EntityTransaction transacao = manager.getTransaction();
				transacao.begin();

				try {
					Museu museu = manager.createQuery("""
							SELECT m
							FROM Museu m
							WHERE m.nome = :nome
							""", Museu.class).setParameter("nome", "Museu da Loucura").getSingleResult();

					Long museuIdEsperado = museu.getId();
					String login = "func-teste-" + UUID.randomUUID();
					String senhaHash = BCrypt.hashpw("senha-teste", BCrypt.gensalt());

					Usuario usuario = new Usuario(login, senhaHash, PerfilUsuario.FUNCIONARIO);

					new DaoGenerico<>(manager, Usuario.class).adicionar(usuario);
					
					FuncionarioDAO funcionarioDAO = new FuncionarioDAO(manager);
					assertFalse(funcionarioDAO.existePorCpf("12345678909"));

					Funcionario funcionario = new Funcionario("Funcionário de teste", "12345678909", museu, usuario);

					funcionarioDAO.adicionar(funcionario);
					
					manager.flush();
					manager.clear();
					
					assertTrue(funcionarioDAO.existePorCpf("12345678909"));

					Funcionario encontrado = manager.createQuery("""
							SELECT f
							FROM Funcionario f
							JOIN FETCH f.usuario
							JOIN FETCH f.museu
							WHERE f.usuario.login = :login
							""", Funcionario.class).setParameter("login", login).getSingleResult();

					assertEquals(login, encontrado.getUsuario().getLogin());
					assertEquals(PerfilUsuario.FUNCIONARIO, encontrado.getUsuario().getPerfil());
					assertEquals(museuIdEsperado, encontrado.getMuseu().getId());
				} finally {
					if (transacao.isActive()) {
						transacao.rollback();
					}
				}
			} finally {
				manager.close();
			}
		} finally {
			provider.encerrar();
		}
	}

	@Test
	public void deveAutenticarAdministradorComSenhaCorreta() {
		JPAProvider provider = new JPAProvider();
		provider.inicializar();

		try {
			AutenticacaoServico servico = new AutenticacaoServico(provider);

			UsuarioAutenticado autenticado = servico.autenticar("all", "123")
					.orElseThrow(() -> new AssertionError("A conta administrativa deveria ter sido autenticada."));

			assertNotNull(autenticado.usuarioId());
			assertEquals(PerfilUsuario.ADMIN, autenticado.perfil());
			assertNull(autenticado.museuId());

			ConsultaMuseuServico consulta = new ConsultaMuseuServico(provider);

			Long idMunicipal = buscarIdMuseuPorNome(provider, "Museu Municipal de Barbacena");
			Long idLoucura = buscarIdMuseuPorNome(provider, "Museu da Loucura");

			Museu municipal = consulta.buscarMuseuPermitido(autenticado, idMunicipal).orElseThrow();
			Museu loucura = consulta.buscarMuseuPermitido(autenticado, idLoucura).orElseThrow();

			assertEquals("Museu Municipal de Barbacena", municipal.getNome());
			assertEquals("Museu da Loucura", loucura.getNome());

		} finally {
			provider.encerrar();
		}
	}

	@Test
	public void deveRecusarAdministradorComSenhaIncorreta() {
		JPAProvider provider = new JPAProvider();
		provider.inicializar();

		try {
			AutenticacaoServico servico = new AutenticacaoServico(provider);

			assertFalse(servico.autenticar("all", "senha-incorreta").isPresent());
		} finally {
			provider.encerrar();
		}
	}

	private Long buscarIdMuseuPorNome(JPAProvider provider, String nome) {
		EntityManager manager = provider.getEntityManager();

		try {
			return manager.createQuery("""
					SELECT m.id
					FROM Museu m
					WHERE m.nome = :nome
					""", Long.class).setParameter("nome", nome).getSingleResult();
		} finally {
			manager.close();
		}
	}

	@Nested
	class AutenticacaoDeFuncionario {

		private JPAProvider provider;
		private AutenticacaoServico servico;
		private String login;

		private static final String SENHA = "senha-de-teste";

		@BeforeEach
		void preparar() {
			provider = new JPAProvider();
			provider.inicializar();

			servico = new AutenticacaoServico(provider);
			login = "func-it-" + UUID.randomUUID();
		}

		@Test
		void deveRecusarLoginInexistente() {
			assertTrue(servico.autenticar(login, SENHA).isEmpty());
		}

		@Test
		void deveAutenticarFuncionarioComSeuMuseu() {
			EntityManager manager = provider.getEntityManager();

			try {
				EntityTransaction transacao = manager.getTransaction();
				transacao.begin();

				try {
					Museu museu = manager.createQuery("""
							SELECT m
							FROM Museu m
							WHERE m.nome = :nome
							""", Museu.class).setParameter("nome", "Museu da Loucura").getSingleResult();

					Usuario usuario = criarUsuarioFuncionario(manager);
					Funcionario funcionario = new Funcionario("Funcionário de teste", "12345678909", museu, usuario);

					new DaoGenerico<>(manager, Funcionario.class).adicionar(funcionario);
					transacao.commit();

					UsuarioAutenticado autenticado = servico.autenticar(login, SENHA)
							.orElseThrow(() -> new AssertionError("O funcionário com museu deveria entrar."));

					assertEquals(usuario.getId(), autenticado.usuarioId());
					assertEquals(PerfilUsuario.FUNCIONARIO, autenticado.perfil());
					assertEquals(museu.getId(), autenticado.museuId());

					ConsultaMuseuServico consulta = new ConsultaMuseuServico(provider);

					Museu permitido = consulta.buscarMuseuPermitido(autenticado, museu.getId()).orElseThrow();

					assertEquals("Museu da Loucura", permitido.getNome());

					Long idMunicipal = buscarIdMuseuPorNome(provider, "Museu Municipal de Barbacena");

					assertTrue(consulta.buscarMuseuPermitido(autenticado, idMunicipal).isEmpty());

				} finally {
					if (transacao.isActive()) {
						transacao.rollback();
					}
				}
			} finally {
				manager.close();
			}
		}

		@Test
		void deveRecusarFuncionarioSemVinculoMesmoComSenhaCorreta() {
			EntityManager manager = provider.getEntityManager();

			try {
				EntityTransaction transacao = manager.getTransaction();
				transacao.begin();

				try {
					criarUsuarioFuncionario(manager);
					transacao.commit();
				} finally {
					if (transacao.isActive()) {
						transacao.rollback();
					}
				}
			} finally {
				manager.close();
			}

			assertTrue(servico.autenticar(login, SENHA).isEmpty());
		}

		private Usuario criarUsuarioFuncionario(EntityManager manager) {
			String hash = BCrypt.hashpw(SENHA, BCrypt.gensalt());
			Usuario usuario = new Usuario(login, hash, PerfilUsuario.FUNCIONARIO);
			new DaoGenerico<>(manager, Usuario.class).adicionar(usuario);
			return usuario;
		}

		@AfterEach
		void limpar() {
			try {
				EntityManager manager = provider.getEntityManager();

				try {
					EntityTransaction transacao = manager.getTransaction();
					transacao.begin();

					try {
						manager.createQuery("""
								DELETE FROM Funcionario f
								WHERE f.usuario.id IN (
								    SELECT u.id FROM Usuario u WHERE u.login = :login
								)
								""").setParameter("login", login).executeUpdate();

						manager.createQuery("""
								DELETE FROM Usuario u WHERE u.login = :login
								""").setParameter("login", login).executeUpdate();

						transacao.commit();
					} finally {
						if (transacao.isActive()) {
							transacao.rollback();
						}
					}
				} finally {
					manager.close();
				}
			} finally {
				provider.encerrar();
			}
		}
	}

}// class UsuarioIT.