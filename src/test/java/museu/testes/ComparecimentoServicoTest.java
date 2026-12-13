package museu.testes;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import museu.dto.UsuarioAutenticado;
import museu.modelo.PerfilUsuario;
import museu.servico.ComparecimentoServico;
import museu.util.JPAProvider;

public class ComparecimentoServicoTest {

	private final ComparecimentoServico servico = new ComparecimentoServico(new JPAProvider());

	private static final Long MUSEU_LOUCURA = 1L;
	private static final Long MUSEU_MUNICIPAL = 2L;
	private static final Long HORARIO_ID = 10L;
	private static final LocalDate DATA_VISITA = LocalDate.of(2026, 12, 15);

	@Test
	public void deveRecusarConsultaSemUsuarioAutenticado() {
		assertThrows(SecurityException.class,
				() -> servico.listarVisitantes(null, MUSEU_LOUCURA, DATA_VISITA, HORARIO_ID));
	}

	@Test
	public void deveRecusarConsultaDeFuncionarioAOutroMuseu() {
		UsuarioAutenticado funcionario = new UsuarioAutenticado(7L, PerfilUsuario.FUNCIONARIO, MUSEU_LOUCURA);

		assertThrows(SecurityException.class,
				() -> servico.listarVisitantes(funcionario, MUSEU_MUNICIPAL, DATA_VISITA, HORARIO_ID));
	}

	@Test
	public void deveSolicitarHorarioMesmoQuandoAdministradorTemAcesso() {
		UsuarioAutenticado admin = new UsuarioAutenticado(8L, PerfilUsuario.ADMIN, null);

		assertThrows(IllegalArgumentException.class,
				() -> servico.listarVisitantes(admin, MUSEU_MUNICIPAL, DATA_VISITA, null));
	}
	
}//class ComparecimentoServicoTest.