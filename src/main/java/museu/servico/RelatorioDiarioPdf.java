package museu.servico;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName;

import museu.dto.ResumoDiario;

public class RelatorioDiarioPdf {

	private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	public byte[] gerar(String nomeMuseu, LocalDate dataVisita, ResumoDiario resumo) throws IOException {

		try (PDDocument documento = new PDDocument()) {
			PDPage pagina = new PDPage(PDRectangle.A4);
			documento.addPage(pagina);
			documento.getDocumentInformation().setTitle("Relatório diário de visitas");

			PDType1Font normal = new PDType1Font(FontName.HELVETICA);
			PDType1Font negrito = new PDType1Font(FontName.HELVETICA_BOLD);

			try (PDPageContentStream conteudo = new PDPageContentStream(documento, pagina)) {

				conteudo.beginText();
				conteudo.newLineAtOffset(50, pagina.getMediaBox().getHeight() - 70);

				conteudo.setFont(negrito, 20);
				conteudo.showText("Relatório diário de visitas");

				conteudo.newLineAtOffset(0, -32);
				conteudo.setFont(negrito, 14);
				conteudo.showText(nomeMuseu);

				conteudo.newLineAtOffset(0, -22);
				conteudo.setFont(normal, 12);
				conteudo.showText("Data da visita: " + dataVisita.format(FORMATO_DATA));

				conteudo.newLineAtOffset(0, -42);
				conteudo.setFont(negrito, 14);
				conteudo.showText("Totais do dia");

				conteudo.setFont(normal, 12);
				conteudo.setLeading(24);

				conteudo.newLine();
				conteudo.showText("Agendamentos: " + resumo.totalAgendamentos());

				conteudo.newLine();
				conteudo.showText("Visitantes previstos: " + resumo.visitantesPrevistos());

				conteudo.newLine();
				conteudo.showText("Visitantes que compareceram: " + resumo.visitantesPresentes());

				conteudo.endText();
			}

			ByteArrayOutputStream saida = new ByteArrayOutputStream();
			documento.save(saida);
			return saida.toByteArray();
		}
	}
	
}//class RelatorioDiarioPdf.