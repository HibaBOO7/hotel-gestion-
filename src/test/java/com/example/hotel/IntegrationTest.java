package com.example.hotel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import com.example.hotel.service.Accueil;
import com.example.hotel.service.Session;
import com.example.hotel.util.Pdf;
import java.util.Objects;
import static org.junit.jupiter.api.Assertions.*;

class IntegrationTest {
    @Test
    @EnabledIfEnvironmentVariable(named="HOTEL_TEST",matches="OUI")
    void mysqlEtFacture() throws Exception {
        String url=Objects.requireNonNull(System.getenv("HOTEL_URL"));
        assertTrue(url.split("[?]")[0].endsWith("/hotel_management_test"),"Utiliser une base de test isolée");
        Parcours.main(new String[0]);
        Concurrence.main(new String[0]);
        var s=Session.connecter("admin@hotelia.ma","Hotelia!2026");
        byte[] pdf=Pdf.generer(new Accueil(s).note(31));
        try(var doc=org.apache.pdfbox.pdmodel.PDDocument.load(pdf)){
            assertTrue(doc.getNumberOfPages()>0);
            String texte=new org.apache.pdfbox.text.PDFTextStripper().getText(doc);
            assertTrue(texte.contains("Total TTC") && texte.contains("Reste à payer"));
        }
    }
}
