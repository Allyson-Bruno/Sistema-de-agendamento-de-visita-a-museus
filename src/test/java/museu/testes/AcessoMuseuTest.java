package museu.testes;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import museu.dto.UsuarioAutenticado;
import museu.modelo.PerfilUsuario;

public class AcessoMuseuTest {

	@Test
	public void devePermitirQueAdministradorAcesseAmbosOsMuseus() {
		UsuarioAutenticado admin = new UsuarioAutenticado(1L, PerfilUsuario.ADMIN, null);

		assertTrue(admin.podeAcessarMuseu(10L));
		assertTrue(admin.podeAcessarMuseu(20L));
	}

	@Test
	public void devePermitirQueFuncionarioAcesseSeuMuseu() {
		UsuarioAutenticado funcionario = new UsuarioAutenticado(2L, PerfilUsuario.FUNCIONARIO, 10L);

		assertTrue(funcionario.podeAcessarMuseu(10L));
	}

	@Test
	public void deveRecusarOutroMuseuMesmoComFuncionarioAutenticado() {
		UsuarioAutenticado funcionario = new UsuarioAutenticado(2L, PerfilUsuario.FUNCIONARIO, 10L);

		assertFalse(funcionario.podeAcessarMuseu(20L));
	}

	@Test
	public void deveRecusarAcessoDeFuncionarioSemMuseu() {
		UsuarioAutenticado funcionario = new UsuarioAutenticado(2L, PerfilUsuario.FUNCIONARIO, null);

		assertFalse(funcionario.podeAcessarMuseu(10L));
	}
	
}//class AcessoMuseuTest.