package museu.servico;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.PostConstruct;
import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;

import graphql.GraphQL;
import graphql.schema.DataFetchingEnvironment;
import graphql.schema.GraphQLSchema;
import graphql.schema.idl.RuntimeWiring;
import graphql.schema.idl.SchemaGenerator;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.TypeDefinitionRegistry;
import museu.dto.DetalhesAgendamento;
import museu.dto.MuseuComHorarios;
import museu.dto.ResumoAgendamento;
import museu.dto.ResumoDiario;

@ApplicationScoped
public class GraphQLServico {

	@Inject
	private ConsultaMuseuServico consultaMuseuServico;

	@Inject
	private AgendamentoServico agendamentoServico;

	@Inject
	private RelatorioDiarioServico relatorioDiarioServico;

	private GraphQL graphQL;

	@PostConstruct
	public void inicializar() {
		InputStream arquivo = GraphQLServico.class.getResourceAsStream("/graphql/schema.graphqls");

		if (arquivo == null) {
			throw new IllegalStateException("Arquivo graphql/schema.graphqls não encontrado.");
		}

		try (InputStreamReader leitor = new InputStreamReader(arquivo, StandardCharsets.UTF_8)) {

			TypeDefinitionRegistry tipos = new SchemaParser().parse(leitor);

			RuntimeWiring ligacoes = RuntimeWiring.newRuntimeWiring().type("Query",
					tipo -> tipo.dataFetcher("museus", ambiente -> consultaMuseuServico.listarMuseusComHorarios())
							.dataFetcher("agendamento", this::buscarAgendamentoPorCodigo)
							.dataFetcher("resumoMuseu", this::buscarResumoMuseu))

					.type("Museu", tipo -> tipo.dataFetcher("agendamentos", this::buscarAgendamentosDoMuseu))

					.type("Agendamento", tipo -> tipo.dataFetcher("museu", ambiente -> {
						DetalhesAgendamento reserva = ambiente.getSource();
						return Map.of("nome", reserva.museu());
					}).dataFetcher("status", ambiente -> "ATIVO"))

					.type("ResumoMuseu", tipo -> tipo.dataFetcher("totalPessoas", ambiente -> {
						ResumoDiario resumo = ambiente.getSource();
						return resumo.visitantesPrevistos();
					}))

					.build();

			GraphQLSchema schema = new SchemaGenerator().makeExecutableSchema(tipos, ligacoes);

			graphQL = GraphQL.newGraphQL(schema).build();

		} catch (IOException e) {
			throw new IllegalStateException("Erro ao ler o schema GraphQL.", e);
		}
	}

	public Map<String, Object> executar(String consulta) {
		return graphQL.execute(consulta).toSpecification();
	}

	private List<ResumoAgendamento> buscarAgendamentosDoMuseu(DataFetchingEnvironment ambiente) {

		MuseuComHorarios museu = ambiente.getSource();
		LocalDate dataVisita = converterDataVisita(ambiente.getArgument("data"));

		return agendamentoServico.listarPorMuseuEData(museu.id(), dataVisita);
	}

	private DetalhesAgendamento buscarAgendamentoPorCodigo(DataFetchingEnvironment ambiente) {

		String codigoInformado = ambiente.getArgument("codigo");
		UUID codigo;

		try {
			codigo = UUID.fromString(codigoInformado);
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("Código de confirmação inválido.");
		}

		if (!codigo.toString().equalsIgnoreCase(codigoInformado)) {
			throw new IllegalArgumentException("Código de confirmação inválido.");
		}

		return agendamentoServico.buscarComprovante(codigo).map(DetalhesAgendamento::de)
				.orElseThrow(() -> new IllegalArgumentException("Agendamento não encontrado."));
	}

	private ResumoDiario buscarResumoMuseu(DataFetchingEnvironment ambiente) {
		String idInformado = ambiente.getArgument("museuId");
		String dataInformada = ambiente.getArgument("data");

		long museuId;
		try {
			museuId = Long.parseLong(idInformado);
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("O ID do museu deve ser numérico.");
		}

		if (museuId <= 0) {
			throw new IllegalArgumentException("O ID do museu deve ser maior que zero.");
		}

		LocalDate dataVisita = converterDataVisita(dataInformada);
		return relatorioDiarioServico.consultarResumoPublico(museuId, dataVisita);
	}

	private LocalDate converterDataVisita(String dataInformada) {
		try {
			return LocalDate.parse(dataInformada);
		} catch (DateTimeParseException e) {
			throw new IllegalArgumentException("Informe uma data válida no formato YYYY-MM-DD.");
		}
	}

}// class GraphQLServico.