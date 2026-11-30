package museu.bean;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.PostConstruct;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.faces.model.SelectItem;
import javax.faces.view.ViewScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.EntityManager;

import museu.dao.DaoGenerico;
import museu.dao.HorarioMuseuDAO;
import museu.dao.PessoaAgendadaDAO;
import museu.modelo.HorarioMuseu;
import museu.modelo.Museu;
import museu.modelo.TipoIngresso;
import museu.util.JPAProvider;
import museu.validacao.AgendamentoValidacao;
import museu.validacao.GrupoValidacao;
import museu.validacao.GrupoValidacao.ResultadoInclusao;
import museu.validacao.PessoaAgendadaValidacao;

@Named
@ViewScoped
public class AgendamentoBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private JPAProvider provider;

    private Long museuId;
    private Long horarioId;
    private Long museuIdDosHorarios;
    private String dataInformada;
    
    private String nomeMuseuConsultado;
    private LocalDate dataConsultada;
    private LocalTime horaConsultada;
    private Long vagasDisponiveis;
    
    private String nomeVisitante;
    private String cpfVisitante;
    private TipoIngresso tipoIngressoVisitante;

    private final List<VisitanteGrupo> visitantes = new ArrayList<>();

    private List<SelectItem> museus;
    private List<OpcaoHorario> horarios = List.of();
    
    /*
     * Carrega a lista de museus do banco de dados logo após a criação da classe e a injeção de dependências, 
     * transformando cada registro em um SelectItem para preencher campos de seleção.
     * 
     * O @PostConstruct
     * 
     * Marca o método carregarMuseus() para rodar automaticamente assim que o contêiner (CDI, Spring, EJB etc.) 
     * instancia o bean e injeta as dependências (como provider).
     * 
     * Executa apenas uma vez no ciclo de vida daquele objeto, antes de ele começar a atender requisições.
     * Evita fazer consultas pesadas no construtor, onde as dependências podem ainda não estar prontas
     */

    @PostConstruct
    public void carregarMuseus() {
        EntityManager manager = provider.getEntityManager();
        try {
            museus = new DaoGenerico<>(manager, Museu.class).listarTodos()
                    .stream()
                    .map(museu -> new SelectItem(museu.getId(), museu.getNome()))
                    .toList();
        } finally {
            manager.close();
        }
    }

    public void carregarHorarios() {
    	
    	limparDisponibilidade();
        horarioId = null;
        museuIdDosHorarios = null;
        horarios = List.of();

        if (museuId == null) {
            return;
        }

        EntityManager manager = provider.getEntityManager();
        try {
            horarios = new HorarioMuseuDAO(manager).listarPorMuseu(museuId)
                    .stream()
                    .map(horario -> new OpcaoHorario(
                            horario.getId(), horario.getHoraInicio()))
                    .toList();

            museuIdDosHorarios = museuId;
        } finally {
            manager.close();
        }
    }
    
    public void atualizarDisponibilidade() {
        if (museuId == null || horarioId == null || dataInformada == null || dataInformada.isBlank()) {
            limparDisponibilidade();
            return;
        }

        validarSelecao();
    }
  
    public void validarSelecao() {
    	
    	limparDisponibilidade();
        LocalDate data;
        try {
            data = LocalDate.parse(dataInformada);
        } catch (DateTimeParseException e) {
            exibirMensagem(FacesMessage.SEVERITY_ERROR, "Informe uma data válida.");
            return;
        }

        if (!AgendamentoValidacao.dataAgendamentoValida(data)) {
            exibirMensagem(FacesMessage.SEVERITY_ERROR,
                    "Escolha uma data de terça a domingo, a partir de hoje.");
            return;
        }

        OpcaoHorario horario = horarios.stream()
                .filter(opcao -> opcao.getId().equals(horarioId))
                .findFirst()
                .orElse(null);

        if (museuId == null || !museuId.equals(museuIdDosHorarios) || horario == null) {
            exibirMensagem(FacesMessage.SEVERITY_ERROR,
                    "Selecione o museu e um horário desse museu.");
            return;
        }

        if (!data.atTime(horario.getHoraInicio()).isAfter(LocalDateTime.now())) {
            exibirMensagem(FacesMessage.SEVERITY_ERROR,
                    "Esse horário já começou. Escolha outro horário.");
            return;
        }

        consultarDisponibilidade(data);
    }
    
    private void consultarDisponibilidade(LocalDate data) {
        EntityManager manager = provider.getEntityManager();

        try {
            HorarioMuseu horario = manager.find(HorarioMuseu.class, horarioId);

            if (horario == null || !museuId.equals(horario.getMuseu().getId())) {
                exibirMensagem(FacesMessage.SEVERITY_ERROR,
                        "O horário selecionado está indisponível. Escolha outro.");
                return;
            }

            Museu museu = horario.getMuseu();
            PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);

            long ocupadas = dao.contarPorHorarioEData(horario.getId(), data);
            long disponiveis = AgendamentoValidacao.calcularVagasDisponiveis(
                    museu.getCapacidadePorHorario(), ocupadas);

            nomeMuseuConsultado = museu.getNome();
            dataConsultada = data;
            horaConsultada = horario.getHoraInicio();
            vagasDisponiveis = disponiveis;

            if (disponiveis == 0) {
                exibirMensagem(FacesMessage.SEVERITY_WARN, "Horário lotado. Escolha outro horário.");
            } 
            
        } finally {
            manager.close();
        }
    }

    private void limparDisponibilidade() {
        nomeMuseuConsultado = null;
        dataConsultada = null;
        horaConsultada = null;
        vagasDisponiveis = null;
    }
    
    public void adicionarVisitante() {
    	
        if (!PessoaAgendadaValidacao.nomeValido(nomeVisitante)) {
            exibirMensagem(FacesMessage.SEVERITY_WARN,
                    "Informe o nome do visitante com até 120 caracteres.");
            return;
        }

        if (!PessoaAgendadaValidacao.cpfValido(cpfVisitante)) {
            exibirMensagem(FacesMessage.SEVERITY_WARN, "Informe um CPF válido.");
            return;
        }

        if (!PessoaAgendadaValidacao.tipoIngressoValido(tipoIngressoVisitante)) {
            exibirMensagem(FacesMessage.SEVERITY_WARN, "Selecione o tipo de ingresso.");
            return;
        }

        List<String> cpfsDoGrupo = visitantes.stream()
                .map(VisitanteGrupo::getCpf)
                .toList();

        ResultadoInclusao resultado = GrupoValidacao.verificarInclusao(
                cpfVisitante, cpfsDoGrupo, vagasDisponiveis);

        switch (resultado) {
            case VISITA_NAO_SELECIONADA -> exibirMensagem(FacesMessage.SEVERITY_WARN,
                    "Selecione o museu, a data e o horário da visita.");

            case CPF_REPETIDO -> exibirMensagem(FacesMessage.SEVERITY_WARN,
                    "Já existe um visitante com esse CPF no grupo.");

            case SEM_VAGA -> exibirMensagem(FacesMessage.SEVERITY_WARN,
                    "O horário selecionado não tem vaga para mais um visitante.");

            case PERMITIDA -> {
                VisitanteGrupo visitante = new VisitanteGrupo(
                        nomeVisitante.strip(),
                        PessoaAgendadaValidacao.normalizarCpf(cpfVisitante),
                        tipoIngressoVisitante);

                visitantes.add(visitante);

                nomeVisitante = null;
                cpfVisitante = null;
                tipoIngressoVisitante = null;
            }
        }
    }

    public void removerVisitante(VisitanteGrupo visitante) {
        visitantes.remove(visitante);
    }

    private void exibirMensagem(FacesMessage.Severity gravidade, String texto) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(gravidade, texto, null));
    }

    public Long getMuseuId() {
        return museuId;
    }

    public void setMuseuId(Long museuId) {
        this.museuId = museuId;
    }

    public Long getHorarioId() {
        return horarioId;
    }

    public void setHorarioId(Long horarioId) {
        this.horarioId = horarioId;
    }

    public String getDataInformada() {
        return dataInformada;
    }

    public void setDataInformada(String dataInformada) {
        this.dataInformada = dataInformada;
    }

    public List<SelectItem> getMuseus() {
        return museus;
    }

    public List<OpcaoHorario> getHorarios() {
        return horarios;
    }
    
    public String getNomeMuseuConsultado() {
        return nomeMuseuConsultado;
    }

    public LocalDate getDataConsultada() {
        return dataConsultada;
    }

    public LocalTime getHoraConsultada() {
        return horaConsultada;
    }

    public Long getVagasDisponiveis() {
        return vagasDisponiveis;
    }
    
    public String getNomeVisitante() {
        return nomeVisitante;
    }

    public void setNomeVisitante(String nomeVisitante) {
        this.nomeVisitante = nomeVisitante;
    }

    public String getCpfVisitante() {
        return cpfVisitante;
    }

    public void setCpfVisitante(String cpfVisitante) {
        this.cpfVisitante = cpfVisitante;
    }

    public TipoIngresso getTipoIngressoVisitante() {
        return tipoIngressoVisitante;
    }

    public void setTipoIngressoVisitante(TipoIngresso tipoIngressoVisitante) {
        this.tipoIngressoVisitante = tipoIngressoVisitante;
    }

    public TipoIngresso[] getTiposIngresso() {
        return TipoIngresso.values();
    }

    public List<VisitanteGrupo> getVisitantes() {
        return visitantes;
    }

    public int getTotalVisitantes() {
        return visitantes.size();
    }

    public long getVagasRestantesNoGrupo() {
        if (vagasDisponiveis == null) {
            return 0L;
        }

        return Math.max(0L, vagasDisponiveis - visitantes.size());
    }

    public boolean isGrupoExcedeVagas() {
        return vagasDisponiveis != null && visitantes.size() > vagasDisponiveis;
    }
    
    public static class VisitanteGrupo implements Serializable {

        private static final long serialVersionUID = 1L;

        private final String nome;
        private final String cpf;
        private final TipoIngresso tipoIngresso;

        public VisitanteGrupo(String nome, String cpf, TipoIngresso tipoIngresso) {
            this.nome = nome;
            this.cpf = cpf;
            this.tipoIngresso = tipoIngresso;
        }

        public String getNome() {
            return nome;
        }

        public String getCpf() {
            return cpf;
        }

        public TipoIngresso getTipoIngresso() {
            return tipoIngresso;
        }
    }

    public static class OpcaoHorario implements Serializable {

        private static final long serialVersionUID = 1L;

        private final Long id;
        private final LocalTime horaInicio;

        public OpcaoHorario(Long id, LocalTime horaInicio) {
            this.id = id;
            this.horaInicio = horaInicio;
        }

        public Long getId() {
            return id;
        }

        public LocalTime getHoraInicio() {
            return horaInicio;
        }
    }
    
}//class AgendamentoBean