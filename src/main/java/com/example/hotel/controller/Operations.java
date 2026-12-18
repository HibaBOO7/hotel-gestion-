package com.example.hotel.controller;

import com.example.hotel.model.Reservation;
import com.example.hotel.model.Facture;
import com.example.hotel.model.Ligne;
import com.example.hotel.dao.Liste;
import com.example.hotel.enums.Fiche;
import com.example.hotel.enums.Statut;
import com.example.hotel.exception.Refus;
import static com.example.hotel.exception.Refus.verifier;
import java.util.Set;
import java.math.BigDecimal;
import java.time.LocalDate;
import com.example.hotel.service.Accueil;
import static com.example.hotel.util.Format.*;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.application.Platform;
import java.util.function.Supplier;
import static com.example.hotel.controller.Vue.*;
import com.example.hotel.util.Pdf;

record Operations(Bureau b){
    private String bilan(Facture f,String devise){
        return "Nuitées   "+f.nuits()+"     •     Services   "+f.services()+"\nSous-total HT   "+f.ht()+
            "     •     Taxes ("+f.taux()+" %)   "+f.taxes()+"\nTotal TTC   "+f.total()+" "+devise+
            "\nDéjà versé   "+f.verse()+"     •     Reste   "+f.reste()+" "+devise;
    }
    void reserver(Ligne source){
        boolean nouveau=source==null;
        verifier(nouveau || Set.of(Statut.CONFIRMEE,Statut.EN_ATTENTE).contains(source.statut()),"Réservation non modifiable.");
        int id=nouveau?0:source.id();
        var gauche=fiche();var droite=fiche();
        var arrivee=dateur(nouveau?LocalDate.now():source.date("date_arrivee"));
        var depart=dateur(nouveau?LocalDate.now().plusDays(1):source.date("date_depart"));
        var nombre=new TextField(nouveau?"1":source.texte("nombre_personnes"));
        var categorie=options(b.session.liste(Liste.CATEGORIES),null);
        categorie.setPromptText("Toutes les catégories");
        var chambres=new ComboBox<Ligne>();
        var clients=options(b.session.liste(Liste.CLIENTS),nouveau?null:source.get("client_id"));
        var tarifs=new TextArea();tarifs.setEditable(false);tarifs.setPrefRowCount(7);
        var total=new Label();total.setWrapText(true);
        var avance=new TextField("0");var mode=modes();
        var statut=choix("CONFIRMEE","EN_ATTENTE");
        if(!nouveau)statut.setValue(source.texte("statut"));
        var observations=new TextField(nouveau?"":source.texte("observations"));
        Supplier<Reservation> periode=()->new Reservation(0,0,arrivee.getValue(),depart.getValue(),entier(nombre.getText()));
        Supplier<Reservation> demande=()->new Reservation(requis(chambres).id(),requis(clients).id(),arrivee.getValue(),depart.getValue(),entier(nombre.getText()));
        var devis=new javafx.beans.property.SimpleObjectProperty<Accueil.Devis>();
        chambres.valueProperty().addListener((o,a,h)->{
            devis.set(null);tarifs.clear();total.setText("");
            if(h!=null)essayer(()->{
                var r=new Reservation(h.id(),0,arrivee.getValue(),depart.getValue(),entier(nombre.getText()));
                var offre=b.accueil.estimer(r,id);devis.set(offre);
                for(var n:offre.nuits())tarifs.appendText(afficher(n.jour())+"     "+n.saison()+"     "+n.prix()+"\n");
                tarifs.positionCaret(0);total.setText(bilan(offre.total(),offre.devise()));
            });
        });
        Runnable rechercher=()->{
            chambres.setValue(null);
            var libres=b.accueil.libres(periode.get(),id,categorie.getValue()==null?0:categorie.getValue().id());
            chambres.getItems().setAll(libres);chambres.setPromptText(libres.size()+" chambre(s) disponible(s)");
            if(!nouveau)libres.stream().filter(h->h.id()==source.entier("chambre_id")).findFirst().ifPresent(chambres::setValue);
        };
        javafx.beans.InvalidationListener vider=o->{chambres.setValue(null);chambres.getItems().clear();};
        arrivee.valueProperty().addListener(vider);depart.valueProperty().addListener(vider);
        nombre.textProperty().addListener(vider);categorie.valueProperty().addListener(vider);
        champ(gauche,"1   /   Arrivée",arrivee);champ(gauche,"Départ",depart);champ(gauche,"Voyageurs",nombre);
        champ(gauche,"Catégorie facultative",categorie);
        gauche.getChildren().add(new HBox(8,principal("Rechercher",rechercher),bouton("Toutes",()->categorie.setValue(null))));
        champ(gauche,"2   /   Chambre",chambres);champ(gauche,"3   /   Client",clients);
        gauche.getChildren().add(bouton("+ Créer un client",()->new CollectionVue(b).editer(Fiche.CLIENT,null,cle->{
            clients.getItems().setAll(b.session.liste(Liste.CLIENTS));
            clients.getItems().stream().filter(c->c.id()==cle).findFirst().ifPresent(clients::setValue);
        })));
        champ(droite,"4   /   Estimation par nuit",tarifs);droite.getChildren().add(total);
        champ(droite,"5   /   Nouvel acompte",avance);champ(droite,"Mode de paiement",mode);
        champ(droite,"Statut",statut);champ(droite,"Observations",observations);
        var v=new VBox(new HBox(10,gauche,droite));v.setPrefWidth(920);
        rechercher.run();
        dialogue(nouveau?"Nouvelle réservation":source.texte("reference"),v,"Enregistrer",()->{
            b.accueil.reserver(id,demande.get(),Statut.valueOf(statut.getValue()),observations.getText(),argent(avance.getText()),mode.getValue(),devis.get());
            b.succes();
        });
    }
    void arriver(Ligne l){
        confirmer("Confirmer l’arrivée de "+l.texte("client")+" en chambre "+l.texte("numero")+" ?",()->{b.accueil.arriver(l.id());b.succes();});
    }
    void annuler(Ligne l){
        var v=fiche();var mode=modes();
        v.getChildren().add(new Label("Annulation de "+l.texte("reference")+" • "+l.texte("client")));
        champ(v,"Remboursement à enregistrer : "+l.texte("verse")+" "+l.texte("devise"),mode);
        dialogue("Annuler la réservation",v,"Confirmer l’annulation",()->{b.accueil.annuler(l.id(),mode.getValue());b.succes();});
    }
    void consommer(Ligne sejour,Ligne correction){
        boolean ajout=correction==null;
        var l=ajout?sejour:correction;
        verifier(l.statut()==Statut.EN_COURS,"Sélectionnez un séjour en cours.");
        var v=fiche();var liste=options(b.session.liste(Liste.SERVICES),null);
        var q=new TextField(ajout?"1":l.texte("quantite"));var total=new Label();
        if(ajout)champ(v,"Service et prix unitaire",liste);
        else v.getChildren().add(new Label(l.texte("libelle")+" · "+l.texte("prix_unitaire_applique")));
        Runnable calcul=()->{
            try{
                BigDecimal p=ajout?requis(liste).montant("prix_unitaire"):l.montant("prix_unitaire_applique");
                total.setText("Sous-total   "+Facture.prestation(p,entier(q.getText()))+" "+b.devise);
            }catch(Refus e){total.setText(e.getMessage());}
        };
        q.textProperty().addListener(o->calcul.run());liste.setOnAction(e->calcul.run());calcul.run();
        champ(v,ajout?"Quantité":"Quantité (0 pour retirer la ligne)",q);v.getChildren().add(total);
        dialogue("Prestations   /   "+l.texte("reference"),v,"Enregistrer",()->{
            b.accueil.consommer(ajout?l.id():l.entier("reservation_id"),ajout?0:l.id(),ajout?requis(liste).id():0,
                entier(q.getText()),ajout?requis(liste).montant("prix_unitaire"):l.montant("prix_unitaire_applique"));
            b.succes();
        });
    }
    private VBox note(Accueil.Note n){
        var v=fiche();v.setPrefWidth(715);
        var r=n.dossier();
        v.getChildren().addAll(label(r.texte("client")+"    •    Chambre "+r.texte("numero"),"fort"),
            label(afficher(r.get("date_arrivee"))+"   —   "+afficher(r.get("date_depart")),"muted"));
        var lignes=new StringBuilder();
        for(var x:n.nuits())lignes.append(afficher(x.get("jour"))+"     "+x.texte("saison")+"     "+x.texte("prix")+"\n");
        for(var x:n.services())lignes.append(x.texte("libelle")+"     "+x.texte("quantite")+" × "+x.texte("prix_unitaire_applique")+"\n");
        for(var p:n.paiements())lignes.append(afficher(p.get("type_paiement"))+"     "+afficher(p.get("mode_paiement"))+"     "+p.texte("montant")+"\n");
        var texte=new TextArea(lignes.toString());texte.setEditable(false);texte.setPrefRowCount(9);
        v.getChildren().addAll(texte,label(bilan(n.total(),r.texte("devise")),"fort"));return v;
    }
    void details(Ligne l){dialogue("Détail du dossier",note(b.accueil.note(l.id())),null,null);}
    void payer(Ligne l,boolean depart){
        var n=b.accueil.note(l.id());
        verifier(!depart || n.dossier().statut()==Statut.EN_COURS,"Sélectionnez un séjour en cours.");
        var v=note(n);var montant=new TextField(n.total().reste().toPlainString());var mode=modes();
        if(depart && !LocalDate.now().equals(n.dossier().date("date_depart")))
            v.getChildren().add(label("Départ décalé. Seules les nuitées du forfait réservé sont facturées.","orange"));
        champ(v,depart?"Paiement au départ (0 pour reporter le solde)":"Montant à encaisser",montant);
        champ(v,"Mode de règlement",mode);
        dialogue(depart?"Départ et facturation":"Encaissement",v,depart?"Clôturer et générer le PDF":"Valider le paiement",()->{
            if(depart)b.accueil.partir(l.id(),argent(montant.getText()),mode.getValue(),n.total());
            else b.accueil.payer(l.id(),argent(montant.getText()),mode.getValue());
            b.succes();
            if(depart)Platform.runLater(()->essayer(()->pdf(l.id())));
        });
    }
    void pdf(int id){Pdf.apercu(b.accueil.note(id));}
}
