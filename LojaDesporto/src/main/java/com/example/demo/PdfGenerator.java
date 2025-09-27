package com.example.demo;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;

import jakarta.servlet.http.HttpServletResponse;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class PdfGenerator {

    @Autowired
    private VendaRepository vendaRepository;

    @GetMapping("/venda/{id}/pdf")
    public void gerarPdfDaVenda(@PathVariable("id") Integer id,
                                HttpServletResponse response) throws IOException {
        Optional<Venda> opt = vendaRepository.findById(id);
        if (opt.isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Venda venda = opt.get();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            gerarFaturaPdf(venda, baos);
        } catch (Exception e) {
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            return;
        }

        byte[] pdfBytes = baos.toByteArray();

        response.setContentType(MediaType.APPLICATION_PDF_VALUE);
        response.setHeader("Content-Disposition",
                           "attachment; filename=\"fatura-" + id + ".pdf\"");
        response.setContentLength(pdfBytes.length);

        response.getOutputStream().write(pdfBytes);
        response.getOutputStream().flush();
    }

    public static void gerarFaturaPdf(Venda venda, OutputStream os) throws Exception {
        Document document = new Document(PageSize.A4, 36, 36, 64, 36);
        PdfWriter.getInstance(document, os);
        document.open();

        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
        Font fontNormal = FontFactory.getFont(FontFactory.HELVETICA, 12);
        Font fontNegrito = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);

        Paragraph titulo = new Paragraph("FATURA DE VENDA", fontTitulo);
        titulo.setAlignment(Element.ALIGN_CENTER);
        document.add(titulo);
        document.add(Chunk.NEWLINE);

        PdfPTable tabelaDados = new PdfPTable(2);
        tabelaDados.setWidthPercentage(100);
        tabelaDados.setWidths(new int[]{1, 3});

        tabelaDados.addCell(cellNegrito("Fatura#:", fontNegrito));
        tabelaDados.addCell(celulaNormal(String.valueOf(venda.getId()), fontNormal));

        String dataFormatada = venda.getData().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        tabelaDados.addCell(cellNegrito("Data:", fontNegrito));
        tabelaDados.addCell(celulaNormal(dataFormatada, fontNormal));

        tabelaDados.addCell(cellNegrito("Cliente:", fontNegrito));
        tabelaDados.addCell(celulaNormal(venda.getCliente().getNome(), fontNormal));

        tabelaDados.addCell(cellNegrito("Email:", fontNegrito));
        tabelaDados.addCell(celulaNormal(venda.getCliente().getEmail(), fontNormal));

        document.add(tabelaDados);

        Paragraph subtituloItens = new Paragraph("Itens Comprados:", fontNegrito);
        subtituloItens.setSpacingBefore(10);
        document.add(subtituloItens);

        PdfPTable tabelaItens = new PdfPTable(5);
        tabelaItens.setWidthPercentage(100);
        tabelaItens.setWidths(new int[]{1, 3, 1, 1, 1});

        tabelaItens.addCell(cellHeader("Código", fontNegrito));
        tabelaItens.addCell(cellHeader("Produto", fontNegrito));
        tabelaItens.addCell(cellHeader("Qtd", fontNegrito));
        tabelaItens.addCell(cellHeader("Preço Unit.", fontNegrito));
        tabelaItens.addCell(cellHeader("Subtotal", fontNegrito));

        for (ItemVendido iv : venda.getItens()) {
            Produto prod = iv.getProduto();
            int quantidade = iv.getQuantidade();
            float precoUnit = iv.getPrecoUnitario();

            tabelaItens.addCell(celulaNormal(String.valueOf(prod.getProdutoId()), fontNormal));
            tabelaItens.addCell(celulaNormal(prod.getNome(), fontNormal));
            tabelaItens.addCell(celulaNormal(String.valueOf(quantidade), fontNormal));
            tabelaItens.addCell(celulaNormal(String.format("%.2f €", precoUnit), fontNormal));

            float subtotal = quantidade * precoUnit;
            tabelaItens.addCell(celulaNormal(String.format("%.2f €", subtotal), fontNormal));
        }

        document.add(tabelaItens);

        Paragraph total = new Paragraph(
            "\nTotal: " + String.format("%.2f €", venda.getTotal()), fontNegrito);
        total.setAlignment(Element.ALIGN_RIGHT);
        document.add(total);

        document.close();
    }

    private static PdfPCell cellHeader(String texto, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
        return cell;
    }

    private static PdfPCell celulaNormal(String texto, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, font));
        cell.setPadding(5);
        return cell;
    }

    private static PdfPCell cellNegrito(String texto, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, font));
        cell.setBorder(Rectangle.NO_BORDER);
        return cell;
    }
}
