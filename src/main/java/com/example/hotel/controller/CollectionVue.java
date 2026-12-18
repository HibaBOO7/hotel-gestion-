package com.example.hotel.controller;

import com.example.hotel.model.Ligne;
import com.example.hotel.dao.Liste;
import com.example.hotel.enums.Fiche;
import java.util.Collection;
import java.util.Set;
import java.util.List;
import java.util.LinkedHashMap;
import java.time.LocalDate;
import com.example.hotel.service.Registre;
import static com.example.hotel.util.Format.*;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.FlowPane;
import javafx.geometry.Insets;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.IntConsumer;
import static com.example.hotel.controller.Vue.*;
import static com.example.hotel.enums.Fiche.*;

class CollectionVue {
    private final Bureau b;
    private final Operations op;
    private final FlowPane actions;
    private final StackPane contenu;
    private final VBox racine=charger("Collection");
    private TableView<Ligne> table;
    CollectionVue(Bureau b){
        this.b=b;op=new Operations(b);
        actions=(FlowPane)racine.lookup("#actions");contenu=(StackPane)racine.lookup("#contenu");
    }
    private void action(String texte,Consumer<Ligne> commande){
        actions.getChildren().add(bouton(texte,()->commande.accept(selection(table))));
    }
    Node ouvrir(int index){
        Liste liste=switch(index){
            case 1 -> Liste.CLIENT;case 2 -> Liste.CHAMBRE;case 3 -> Liste.CATEGORIE;case 4 -> Liste.TARIF;
            case 5 -> Liste.RESERVATION;case 7 -> Liste.SEJOUR;case 8 -> Liste.SERVICE;
            case 9 -> Liste.CONSOMMATION;case 10 -> Liste.FACTURE;case 11 -> Liste.PAIEMENT;
            case 12 -> Liste.UTILISATEUR;case 13 -> Liste.PARAMETRE;default -> Liste.MAINTENANCE;
        };
        var lignes=b.session.liste(liste);
        table=liste==Liste.CHAMBRE?tableau(lignes,"numero","etage","categorie","capacite","prix","disponibilite","etat","mise_en_service"):tableau(lignes);
        contenu.getChildren().add(table);
        TextField recherche=new TextField();recherche.setPromptText("Rechercher…");
        actions.getChildren().add(recherche);
        var filtres=new LinkedHashMap<String,ComboBox<String>>();
        List<String> colonnes=switch(liste){
            case CHAMBRE -> List.of("etage","categorie","disponibilite");
            case RESERVATION,SEJOUR,FACTURE -> List.of("statut");
            default -> List.of();
        };
        for(String k:colonnes){
            var c=choix(("Tous · "+titre(k)));
            c.getItems().addAll(lignes.stream().map(l->l.texte(k)).distinct().sorted().toList());
            filtres.put(k,c);actions.getChildren().add(c);
        }
        var max=new TextField();max.setPromptText("Prix max.");max.setPrefWidth(100);
        var grille=new ToggleButton("Cartes");
        if(liste==Liste.CHAMBRE){
            actions.getChildren().addAll(max,grille);
            action("Nettoyage terminé",l->confirmer("Chambre prête ?",()->{b.accueil.nettoyer(l.id());b.succes();}));
        }
        Runnable filtrer=()->{
            var selection=lignes.stream().filter(l->l.values().stream().anyMatch(v->afficher(v).toLowerCase().contains(recherche.getText().toLowerCase())))
                .filter(l->filtres.entrySet().stream().allMatch(e->e.getValue().getSelectionModel().getSelectedIndex()==0 ||
                    l.texte(e.getKey()).equals(e.getValue().getValue())))
                .filter(l->max.getText().isBlank() || max.getText().matches("[0-9]+([.,][0-9]{0,2})?") && l.montant("prix").compareTo(argent(max.getText()))<=0).toList();
            table.getItems().setAll(selection);
            if(!grille.isSelected()){contenu.getChildren().setAll(table);return;}
            var cartes=new FlowPane(14,14);
            for(var h:selection){
                String etat=h.texte("disponibilite");
                var carte=new VBox(10,label("N° "+h.texte("numero")+"   ·   "+h.texte("categorie"),"fort"),
                    label("Étage "+h.texte("etage")+"   /   "+h.texte("capacite")+" pers.","muted"),
                    label(h.texte("prix")+" "+b.devise+" / nuit","fort"),label(etat,couleur(etat)));
                carte.setPrefWidth(225);carte.setPadding(new Insets(18));carte.getStyleClass().add("carte");
                carte.setOnMouseClicked(e->{grille.setSelected(false);contenu.getChildren().setAll(table);table.getSelectionModel().select(h);table.scrollTo(h);});
                cartes.getChildren().add(carte);
            }
            if(selection.isEmpty())cartes.getChildren().add(new Label("Aucune chambre correspondante"));
            contenu.getChildren().setAll(defiler(cartes));
        };
        recherche.textProperty().addListener(o->filtrer.run());max.textProperty().addListener(o->filtrer.run());
        filtres.values().forEach(c->c.setOnAction(e->filtrer.run()));grille.setOnAction(e->filtrer.run());
        action("Consulter",this::consulter);
        table.setOnMouseClicked(e->{if(e.getClickCount()==2)essayer(()->consulter(selection(table)));});
        switch(liste){
            case RESERVATION -> {
                actions.getChildren().add(principal("Réserver",()->op.reserver(null)));
                action("Modifier",op::reserver);action("Annuler",op::annuler);action("Arrivée",op::arriver);
                action("Note",op::details);action("Encaisser",l->op.payer(l,false));
            }
            case SEJOUR -> {
                action("Ajouter une prestation",l->op.consommer(l,null));
                action("Note",op::details);action("Encaisser",l->op.payer(l,false));action("Départ",l->op.payer(l,true));
            }
            case CONSOMMATION -> {
                actions.getChildren().add(principal("Choisir un séjour",()->b.aller(7)));
                action("Corriger",l->op.consommer(null,l));
            }
            case FACTURE -> {
                action("Aperçu PDF",l->op.pdf(l.id()));action("Encaisser",l->op.payer(l,false));action("Détail",op::details);
            }
            case PAIEMENT -> actions.getChildren().add(principal("Encaisser sur dossier",()->b.aller(5)));
            default -> {
                Fiche f=Fiche.valueOf(liste.name());
                if(f==CLIENT || b.session.admin()){
                    if(f!=PARAMETRE)actions.getChildren().add(principal("Ajouter",()->editer(f,null,null)));
                    action("Modifier",l->editer(f,l,null));
                    if(f!=PARAMETRE)action(Set.of(CLIENT,SERVICE,UTILISATEUR).contains(f)?"Archiver":"Supprimer",
                        l->confirmer("Confirmer le retrait de cette fiche ?",()->{new Registre(b.session).retirer(f,l.id());b.succes();}));
                }
                if(f==CLIENT)action("Historique",l->{
                    var v=fiche();v.setPrefWidth(910);
                    v.getChildren().add(tableau(b.session.liste(Liste.RESERVATION).stream().filter(r->r.entier("client_id")==l.id()).toList(),
                        "reference","numero","statut","date_arrivee","date_depart","date_checkin","date_checkout"));
                    dialogue("Réservations et séjours",v,null,null);
                });
            }
        }
        return racine;
    }
    private void consulter(Ligne l){
        var v=fiche();
        l.forEach((k,x)->{if(!k.endsWith("_id")&&!k.equals("id")){
            var texte=new Label(titre(k)+"     •     "+afficher(x));texte.setWrapText(true);v.getChildren().add(texte);
        }});
        dialogue("Détails de la fiche",v,null,null);
    }
    void editer(Fiche f,Ligne source,IntConsumer apres){
        var v=fiche();var saisies=new LinkedHashMap<String,Supplier<Object>>();
        var l=source==null?new Ligne():source;
        for(String k:f.champs){
            String nom=titre(k);
            switch(k){
                case "categorie_id","chambre_id" -> {
                    var c=options(b.session.liste(k.equals("categorie_id")?Liste.CATEGORIES:Liste.CHAMBRES),l.get(k));
                    champ(v,nom,c);saisies.put(k,()->requis(c).id());
                }
                case "date_debut","date_fin" -> {
                    var c=dateur(source==null?LocalDate.now().plusDays(k.equals("date_fin")?1:0):l.date(k));
                    champ(v,nom,c);saisies.put(k,c::getValue);
                }
                case "role","categorie","etat" -> {
                    var c=switch(k){
                        case "role" -> choix("RECEPTIONNISTE","ADMINISTRATEUR");
                        case "etat" -> choix("PRETE","NETTOYAGE");
                        default -> choix("RESTAURANT","SPA","BLANCHISSERIE","AUTRES");
                    };
                    if(source!=null)c.setValue(l.texte(k));champ(v,nom,c);saisies.put(k,c::getValue);
                }
                case "actif" -> {
                    var c=new CheckBox("Actif");c.setSelected(source==null || Set.of("1","true").contains(l.texte(k)));
                    v.getChildren().add(c);saisies.put(k,()->c.isSelected()?1:0);
                }
                default -> {
                    TextField t=k.equals("mot_de_passe")?new PasswordField():new TextField(l.texte(k));
                    if(t instanceof PasswordField && source!=null)t.setPromptText("Vide pour conserver le mot de passe");
                    champ(v,nom,t);
                    saisies.put(k,()->switch(k){
                        case "capacite","etage" -> entier(t.getText());
                        case "prix_base","prix_nuit","prix_unitaire","taxe" -> argent(t.getText());
                        case "mot_de_passe" -> t.getText();
                        default -> t.getText().strip();
                    });
                }
            }
        }
        dialogue(source==null?"Nouvelle fiche":"Modifier la fiche",v,"Enregistrer",()->{
            var valeurs=new Ligne();saisies.forEach((k,s)->valeurs.put(k,s.get()));
            int id=new Registre(b.session).sauver(f,source==null?0:l.id(),valeurs);
            if(apres!=null)apres.accept(id);else b.succes();
        });
    }
}
