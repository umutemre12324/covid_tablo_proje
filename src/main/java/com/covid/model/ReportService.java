package com.covid.model;

import java.io.File;
import java.io.IOException;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import com.covid.view.CompireGrafik.CovidData;

public class ReportService {
@SuppressWarnings("CallToPrintStackTrace")
public static String generateReport(String countryCode, String date, CovidData data) {
    try (PDDocument document = new PDDocument()) {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);

        File fontFile = new File("lib/arial.ttf"); 
        PDType0Font font = PDType0Font.load(document, fontFile);

        try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
            contentStream.beginText();
            contentStream.setFont(font, 20);
            contentStream.newLineAtOffset(50, 750);
            contentStream.showText("COVID-19 Raporu - " + countryCode.toUpperCase());
            contentStream.endText();
            
            contentStream.beginText();
            contentStream.setFont(font, 14);
            contentStream.newLineAtOffset(50, 700);
            contentStream.showText("Tarih: " + (date.isEmpty() ? "Güncel" : date));
            contentStream.newLineAtOffset(0, -20);
            contentStream.showText("Toplam Vaka: " + data.cases);
            contentStream.newLineAtOffset(0, -20);
            contentStream.showText("Toplam Ölüm: " + data.deaths);
            contentStream.newLineAtOffset(0, -20);
            contentStream.showText("Toplam İyileşen: " + data.recovered);
            contentStream.endText();
        }

        String path = "reports/CovidReport_" + countryCode + "_" + (date.isEmpty() ? "current" : date.replace("/", "-")) + ".pdf";
        document.save(path);
        LoggerService.log("PDF raporu oluşturuldu: " + path);
        return path;  // 🔥 Artık yolu döndürüyoruz

    } catch (IOException e) {
        e.printStackTrace();
        LoggerService.log("HATA - PDF oluşturulamadı: " + e.getMessage());
        return null;
    }
}
}

