package com.example.hotel.util;

import com.example.hotel.service.Accueil.Note;
import com.example.hotel.exception.Refus;
import java.io.*;
import java.awt.Color;
import java.awt.print.PrinterJob;
import java.nio.file.Files;
import java.nio.charset.Charset;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.printing.PDFPageable;
import org.apache.pdfbox.rendering.PDFRenderer;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.BorderPane;
import javafx.scene.image.*;
import javafx.stage.Stage;
import javafx.stage.FileChooser;
import javafx.scene.Scene;
import static com.example.hotel.util.Format.afficher;

public final class Pdf {
    private final PDDocument document=new PDDocument();
    private PDPageContentStream flux;
    private float y;
    private final Note note;
    private final Color marine=new Color(15,23,42),or=new Color(212,175,55);
    private Pdf(Note note){this.note=note;}
    private void texte(String s,float x,float haut,int taille,Color couleur) throws IOException {
        flux.beginText();
        flux.setFont(taille>10?PDType1Font.HELVETICA_BOLD:PDType1Font.HELVETICA,taille);
        flux.setNonStrokingColor(couleur);
        flux.newLineAtOffset(x,haut);
        var latin=Charset.forName("windows-1252");
        flux.showText(new String(s.replaceAll("\\p{Cc}"," ").getBytes(latin),latin));
        flux.endText();
    }
    private void page() throws IOException {
        if(flux!=null)flux.close();
        var p=new PDPage(PDRectangle.A4);document.addPage(p);
        flux=new PDPageContentStream(document,p);
        flux.setNonStrokingColor(marine);flux.addRect(0,754,596,90);flux.fill();
        texte("H",38,786,30,or);
        flux.setStrokingColor(or);flux.moveTo(34,812);flux.lineTo(49,820);flux.lineTo(64,812);flux.stroke();
        texte("Hôtelia",77,786,21,Color.WHITE);
        texte("FACTURE    "+note.dossier().texte("numero_facture"),290,790,13,Color.WHITE);
        texte("Merci pour votre confiance.     •     Hôtelia",38,32,10,marine);
        texte("Page "+document.getNumberOfPages(),505,32,10,marine);
        y=726;
    }
    private void ligne(String gauche,String droite,boolean fort) throws IOException {
        if(y<70)page();
        int taille=fort?12:10;
        var police=fort?PDType1Font.HELVETICA_BOLD:PDType1Font.HELVETICA;
        var couleur=fort?new Color(37,99,235):marine;
        int limite=droite.isBlank()?76:48;
        while(gauche.length()>limite){
            ligne(gauche.substring(0,limite),"",fort);gauche=gauche.substring(limite);
        }
        if(y<70)page();
        texte(gauche,38,y,taille,couleur);
        texte(droite,554-police.getStringWidth(droite)*taille/1000,y,taille,couleur);
        y-=fort?24:18;
    }
    private byte[] produire() throws IOException {
        var sortie=new ByteArrayOutputStream();
        try(document){
            page();var r=note.dossier();var f=note.total();
            ligne(r.texte("entete"),"",false);
            ligne("Émise le "+afficher(r.get("date_facture")),"Chambre "+r.texte("numero_chambre"),true);
            ligne("Client   "+r.texte("identite"),"",false);
            ligne("Arrivée   "+afficher(r.get("date_checkin")),"Départ   "+afficher(r.get("date_checkout")),false);
            ligne("Nuitées   /   "+note.nuits().size(),r.texte("devise"),true);
            for(var n:note.nuits())ligne(afficher(n.get("jour"))+"    "+n.texte("saison"),n.texte("prix"),false);
            ligne("Prestations","Quantité × PU     /     Total",true);
            for(var c:note.services()){
                var p=c.montant("prix_unitaire_applique");
                ligne(c.texte("libelle"),c.texte("quantite")+" × "+p+"     /     "+p.multiply(c.montant("quantite")),false);
            }
            ligne("Hébergement",f.nuits().toString(),false);
            ligne("Services",f.services().toString(),false);
            ligne("Sous-total HT",f.ht().toString(),false);
            ligne("Taxes   "+f.taux()+" %",f.taxes().toString(),false);
            ligne("Total TTC",f.total()+" "+r.texte("devise"),true);
            for(var p:note.paiements())
                ligne(afficher(p.get("type_paiement"))+"   "+afficher(p.get("mode_paiement"))+"   "+afficher(p.get("date_paiement")),p.texte("montant"),false);
            ligne("Reste à payer",f.reste()+" "+r.texte("devise"),true);
            flux.close();document.save(sortie);
        }
        return sortie.toByteArray();
    }
    public static byte[] generer(Note n) throws IOException {return new Pdf(n).produire();}
    private static void erreur(){new Alert(Alert.AlertType.ERROR,"Échec de l’opération PDF. Vérifiez le fichier et l’imprimante.").showAndWait();}
    public static void apercu(Note n){
        try{
            byte[] donnees=generer(n);
            var fenetre=new Stage();fenetre.setTitle("Aperçu de facture");
            var pages=new VBox(10);
            try(var doc=PDDocument.load(donnees)){
                var rendu=new PDFRenderer(doc);
                for(int i=0;i<doc.getNumberOfPages();i++){
                    var image=rendu.renderImageWithDPI(i,90);
                    var sortie=new ByteArrayOutputStream();
                    javax.imageio.ImageIO.write(image,"png",sortie);
                    pages.getChildren().add(new ImageView(new Image(new ByteArrayInputStream(sortie.toByteArray()))));
                }
            }
            var sauver=new Button("Exporter en PDF");var imprimer=new Button("Imprimer");
            sauver.setOnAction(e->{
                var choix=new FileChooser();choix.setTitle("Enregistrer la facture");
                choix.setInitialFileName(n.dossier().texte("numero_facture")+".pdf");
                var fichier=choix.showSaveDialog(fenetre);
                if(fichier!=null)try{Files.write(fichier.toPath(),donnees);}catch(IOException ex){erreur();}
            });
            imprimer.setOnAction(e->{
                try(var doc=PDDocument.load(donnees)){
                    var job=PrinterJob.getPrinterJob();job.setPageable(new PDFPageable(doc));
                    if(job.printDialog())job.print();
                }catch(Exception ex){erreur();}
            });
            var barre=new HBox(12,sauver,imprimer);barre.setPadding(new javafx.geometry.Insets(12));
            var scene=new Scene(new BorderPane(new ScrollPane(pages),barre,null,null,null),800,630);
            scene.getStylesheets().add(com.example.hotel.Main.res("styles/hotel.css").toExternalForm());
            fenetre.setScene(scene);fenetre.show();
        }catch(IOException e){throw new Refus("Impossible de préparer la facture PDF.");}
    }
}
