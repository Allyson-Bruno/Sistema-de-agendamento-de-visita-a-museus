package museu.servico;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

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
import museu.dto.MuseuComHorarios;
import museu.dto.ResumoAgendamento;

@ApplicationScoped
public class GraphQLServico {

	@Inject
	private ConsultaMuseuServico consultaMuseuServico;
	
	@Inject
	private AgendamentoServico agendamentoServico;

	private GraphQL graphQL;

	@PostConstruct
	public void inicializar() {
		InputStream arquivo = GraphQLServico.class.getResourceAsStream("/graphql/schema.graphqls");

		if (arquivo == null) {
			throw new IllegalStateException("Arquivo graphql/schema.graphqls não encontrado.");
		}

		try (InputStreamReader leitor = new InputStreamReader(arquivo, StandardCharsets.UTF_8)) {

			TypeDefinitionRegistry tipos = new SchemaParser().parse(leitor);
			
			RuntimeWiring ligacoes = RuntimeWiring.newRuntimeWiring()
			        .type("Query", tipo -> tipo.dataFetcher(
			                "museus", ambiente -> consultaMuseuServico.listarMuseusComHorarios()))
			        .type("Museu", tipo -> tipo.dataFetcher(
			                "agendamentos", this::buscarAgendamentosDoMuseu))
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
	
	private List<ResumoAgendamento> buscarAgendamentosDoMuseu(
	        DataFetchingEnvironment ambiente) {

		MuseuComHorarios museu = ambiente.getSource();
		
		String dataInformada = ambiente.getArgument("data");

	    LocalDate dataVisita;
	    try {
	        dataVisita = LocalDate.parse(dataInformada);
	    } catch (DateTimeParseException e) {
	        throw new IllegalArgumentException(
	                "Informe uma data válida no formato YYYY-MM-DD.");
	    }

	    return agendamentoServico.listarPorMuseuEData(museu.id(), dataVisita);
	}
	

}// class GraphQLServico.