package io.github.gabrielgalaso.ingressos_api.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import io.github.gabrielgalaso.ingressos_api.entity.Assento;
import io.github.gabrielgalaso.ingressos_api.entity.Evento;
import io.github.gabrielgalaso.ingressos_api.entity.Ingresso;
import org.openpdf.text.Document;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Service
public class GeradorPdfService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
    private static final Font TITULO = new Font(Font.HELVETICA, 20, Font.BOLD);
    private static final Font TEXTO = new Font(Font.HELVETICA, 12);

    public byte[] gerar(Ingresso ingresso) {
        Assento assento = ingresso.getAssento();
        Evento evento = assento.getSetor().getEvento();

        try {
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            Document documento = new Document(PageSize.A5);
            PdfWriter.getInstance(documento, saida);

            documento.open();
            documento.add(new Paragraph(evento.getNome(), TITULO));
            documento.add(new Paragraph(evento.getDataHora().format(DATA), TEXTO));
            documento.add(new Paragraph(evento.getLocal().getNome() + " - "
                    + evento.getLocal().getCidade(), TEXTO));
            documento.add(new Paragraph("Setor: " + assento.getSetor().getNome()
                    + "   Assento: " + assento.getFila() + assento.getNumero(), TEXTO));
            documento.add(new Paragraph("Cliente: "
                    + ingresso.getReserva().getCliente().getNome(), TEXTO));

            Image qrCode = Image.getInstance(gerarQrCode(ingresso.getCodigo()));
            qrCode.scaleToFit(200, 200);
            qrCode.setAlignment(Image.ALIGN_CENTER);
            documento.add(qrCode);

            documento.add(new Paragraph("Código: " + ingresso.getCodigo(), TEXTO));
            documento.close();

            return saida.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Erro ao gerar o PDF do ingresso " + ingresso.getCodigo(), e);
        }
    }

    private byte[] gerarQrCode(String conteudo) throws Exception {
        BitMatrix matriz = new QRCodeWriter().encode(conteudo, BarcodeFormat.QR_CODE, 400, 400);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(matriz, "PNG", png);
        return png.toByteArray();
    }
}