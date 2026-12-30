package com.tacautac.examen;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.qrcode.QRCodeWriter;
import com.tacautac.examen.entity.Attestation;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import java.io.*;

final class DocumentPdf {
    static byte[] generer(Attestation a, String lien) throws Exception {
        var qr = new QRCodeWriter().encode(lien, BarcodeFormat.QR_CODE, 1, 1);
        var sortie = new ByteArrayOutputStream();
        try (var doc = new PDDocument()) {
            var page = new PDPage();
            doc.addPage(page);
            try (var c = new PDPageContentStream(doc,page)) {
                c.setNonStrokingColor(0.03f,0.15f,0.26f);
                c.addRect(0,600,612,192);
                c.fill();
                c.setNonStrokingColor(1f,1f,1f);
                texte(c,700,16,"TAC AU TAC    /    EXPRESSION ORALE");
                texte(c,635,32,"Attestation de simulation");
                c.setNonStrokingColor(0.03f,0.15f,0.26f);
                texte(c,520,24,"Niveau atteint : "+a.getNiveauAtteint()+"   /   "+a.getSessionExamen().getLangue());
                texte(c,472,15,"Épreuve "+a.getSessionExamen().getId()+" du "+a.getDateEmission().toLocalDate());
                texte(c,435,13,a.getMentionIndicative());
                texte(c,345,13,"Scannez ce code pour vérifier la validité de ce document.");
                float pas=165f/qr.getWidth();
                for (int y=0;y<qr.getHeight();y++)
                    for (int x=0;x<qr.getWidth();x++)
                        if (qr.get(x,y)) c.addRect(52+x*pas,310-(y+1)*pas,pas,pas);
                c.fill();
                texte(c,100,12,"Référence : "+a.getCodeVerification());
            }
            doc.save(sortie);
        }
        return sortie.toByteArray();
    }

    private static void texte(PDPageContentStream c, int y, int taille, String ligne) throws IOException {
        c.beginText();
        c.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA),taille);
        c.newLineAtOffset(52,y);
        c.showText(ligne);
        c.endText();
    }
}
