package museu.testes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import museu.dto.ResumoDiario;
import museu.servico.RelatorioDiarioPdf;

public class RelatorioDiarioPdfTest {

	@Test
	public void deveGerarPdfComMuseuDataETotaisDoRelatorio() throws IOException {
		RelatorioDiarioPdf gerador = new RelatorioDiarioPdf();
		ResumoDiario resumo = new ResumoDiario(2L, 3L, 1L);

		byte[] pdf = gerador.gerar("Museu Municipal de Barbacena", LocalDate.of(2026, 12, 15), resumo);

		try (PDDocument documento = Loader.loadPDF(pdf)) {
			assertEquals(1, documento.getNumberOfPages());

			List<String> linhas = new PDFTextStripper().getText(documento).lines().map(String::strip)
					.filter(linha -> !linha.isEmpty()).toList();

			assertEquals(List.of("Relatório diário de visitas", "Museu Municipal de Barbacena",
					"Data da visita: 15/12/2026", "Totais do dia", "Agendamentos: 2", "Visitantes previstos: 3",
					"Visitantes que compareceram: 1"), linhas);
		}
	}
	
}//class RelatorioDiarioPdfTest.