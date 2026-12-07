package museu.servico;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;

import museu.dao.DaoGenerico;
import museu.dao.HorarioMuseuDAO;
import museu.dao.PessoaAgendadaDAO;
import museu.dto.DadosConfirmacao;
import museu.dto.DadosVisita;
import museu.dto.DadosVisitante;
import museu.modelo.Agendamento;
import museu.modelo.HorarioMuseu;
import museu.modelo.PessoaAgendada;
import museu.util.JPAProvider;
import museu.validacao.AgendamentoValidacao;
import museu.validacao.ConfirmacaoValidacao;
import museu.validacao.ConfirmacaoValidacao.ResultadoConfirmacao;
import museu.validacao.PessoaAgendadaValidacao;

@ApplicationScoped
public class AgendamentoServico {
	
	private JPAProvider provider;

	public AgendamentoServico() {
	}

	@Inject
	public AgendamentoServico(JPAProvider provider) {
	    this.provider = provider;
	}

    public enum ResultadoGrupo {

        VALIDO,
        GRUPO_VAZIO,
        NOME_INVALIDO,
        CPF_INVALIDO,
        CPF_REPETIDO,
        INGRESSO_INVALIDO

    }//enum ResultadoGrupo.

    public ResultadoGrupo validarGrupo(List<DadosVisitante> visitantes) {

        if (visitantes == null || visitantes.isEmpty()) {
            return ResultadoGrupo.GRUPO_VAZIO;
        }

        Set<String> cpfs = new HashSet<>();

        for (DadosVisitante visitante : visitantes) {

            if (visitante == null ||
                    !PessoaAgendadaValidacao.nomeValido(visitante.nome())) {

                return ResultadoGrupo.NOME_INVALIDO;
            }

            if (!PessoaAgendadaValidacao.cpfValido(visitante.cpf())) {
                return ResultadoGrupo.CPF_INVALIDO;
            }

            String cpf = PessoaAgendadaValidacao.normalizarCpf(
                    visitante.cpf());

            if (!cpfs.add(cpf)) {
                return ResultadoGrupo.CPF_REPETIDO;
            }

            if (!PessoaAgendadaValidacao.tipoIngressoValido(
                    visitante.tipoIngresso())) {

                return ResultadoGrupo.INGRESSO_INVALIDO;
            }
        }

        return ResultadoGrupo.VALIDO;
    }
    
    public UUID confirmarAgendamento(DadosVisita visita, DadosConfirmacao confirmacao,
            List<DadosVisitante> visitantes,
            UUID codigoConfirmacao) {

        List<DadosVisitante> grupo = visitantes == null
                ? List.of()
                : new ArrayList<>(visitantes);

        ResultadoGrupo resultadoGrupo = validarGrupo(grupo);

        if (resultadoGrupo != ResultadoGrupo.VALIDO) {
            throw new IllegalArgumentException(resultadoGrupo.name());
        }

        if (visita == null || visita.museuId() == null ||
                visita.horarioId() == null ||
                visita.dataVisita() == null ||
                visita.horaInicio() == null) {

            throw new IllegalArgumentException(
                    "Selecione os dados da visita.");
        }

        if (confirmacao == null || codigoConfirmacao == null) {
            throw new IllegalArgumentException(
                    "Dados de confirmação incompletos.");
        }

        EntityManager manager = provider.getEntityManager();

        try {

            EntityTransaction transacao = manager.getTransaction();

            try {

                transacao.begin();

                HorarioMuseuDAO horarioDAO = new HorarioMuseuDAO(manager);

                HorarioMuseu horario = horarioDAO.buscarParaConfirmacao(visita.horarioId());

                if (horario == null ||
                        !horario.getMuseu().getId().equals(visita.museuId()) ||
                        !horario.getHoraInicio().equals(visita.horaInicio())) {

                    throw new IllegalArgumentException(
                            "Horário inválido para esta visita.");
                }

                PessoaAgendadaDAO pessoaDAO =
                        new PessoaAgendadaDAO(manager);

                long ocupadas = pessoaDAO.contarPorHorarioEData(
                        horario.getId(), visita.dataVisita());

                long disponiveis =
                        AgendamentoValidacao.calcularVagasDisponiveis(
                                horario.getMuseu().getCapacidadePorHorario(),
                                ocupadas);

                DadosConfirmacao dadosAtualizados = new DadosConfirmacao(
                        confirmacao.email(),
                        confirmacao.termoAceito(),
                        grupo.size(),
                        disponiveis);

                ResultadoConfirmacao resultado =
                        ConfirmacaoValidacao.verificarConfirmacao(
                                visita, dadosAtualizados);

                if (resultado != ResultadoConfirmacao.PERMITIDA) {
                    throw new IllegalArgumentException(resultado.name());
                }

                Agendamento agendamento = new Agendamento(
                        horario,
                        visita.dataVisita(),
                        confirmacao.email(),
                        confirmacao.termoAceito(),
                        codigoConfirmacao);

                DaoGenerico<Agendamento> agendamentoDAO =
                        new DaoGenerico<>(manager, Agendamento.class);

                agendamentoDAO.adicionar(agendamento);

                for (DadosVisitante visitante : grupo) {

                    PessoaAgendada pessoa = new PessoaAgendada(
                            agendamento,
                            visitante.nome(),
                            PessoaAgendadaValidacao.normalizarCpf(
                                    visitante.cpf()),
                            visitante.tipoIngresso());

                    pessoaDAO.adicionar(pessoa);
                }

                transacao.commit();

                return agendamento.getCodigoConfirmacao();

            } catch (RuntimeException e) {

                if (transacao.isActive()) {

                    try {
                        transacao.rollback();

                    } catch (RuntimeException erroRollback) {
                        e.addSuppressed(erroRollback);
                    }
                }

                throw e;
            }

        } finally {
            manager.close();
        }
    }

}//class AgendamentoServico.