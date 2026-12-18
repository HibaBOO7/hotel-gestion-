package com.example.hotel.controller;

import com.example.hotel.model.Ligne;
import com.example.hotel.enums.Fiche;
import com.example.hotel.exception.Refus;
import static com.example.hotel.exception.Refus.verifier;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.time.LocalDate;
import com.example.hotel.Main;
import static com.example.hotel.util.Format.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Alert;
import javafx.scene.control.Control;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TableCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.BorderPane;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.collections.FXCollections;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Screen;
import java.io.IOException;
import javafx.util.converter.LocalDateStringConverter;

final class Vue {
    static <T> T charger(String nom){
        try{return FXMLLoader.load(Main.res("views/"+nom+".fxml"));}
        catch(IOException e){throw new IllegalStateException(e);}
    }
    static void essayer(Runnable action){
        try{action.run();}
        catch(Exception e){
            if(!(e instanceof Refus))e.printStackTrace();
            var a=new Alert(Alert.AlertType.ERROR,e instanceof Refus?e.getMessage():"Opération impossible. Vérifiez votre sélection et les valeurs saisies.",ButtonType.OK);
            a.setTitle("Hôtelia");a.setHeaderText("Vérification nécessaire");a.showAndWait();
        }
    }
    static Label label(String texte,String style){
        var l=new Label(texte);l.getStyleClass().add(style);return l;
    }
    static Button bouton(String nom,Runnable action){
        var b=new Button(nom);
        b.setOnAction(e->essayer(action));
        return b;
    }
    static Button principal(String nom,Runnable action){
        var b=bouton(nom,action);b.getStyleClass().add("primaire");return b;
    }
    static ScrollPane defiler(Node n){
        var s=new ScrollPane(n);s.setFitToWidth(true);s.setPannable(true);return s;
    }
    static VBox fiche(){return charger("Fiche");}
    static void champ(VBox zone,String titre,Control champ){
        champ.setMaxWidth(Double.MAX_VALUE);
        zone.getChildren().addAll(label(titre,"muted"),champ);
    }
    static DatePicker dateur(LocalDate date){
        var d=new DatePicker(date);
        d.setConverter(new LocalDateStringConverter(DATE,DATE));d.setEditable(false);
        return d;
    }
    static ComboBox<String> choix(String... textes){
        var c=new ComboBox<String>(FXCollections.observableArrayList(textes));
        c.setConverter(new javafx.util.StringConverter<>(){
            public String toString(String x){return afficher(x);}
            public String fromString(String x){return x;}
        });
        c.getSelectionModel().selectFirst();return c;
    }
    static ComboBox<Ligne> options(List<Ligne> liste,Object id){
        var c=new ComboBox<Ligne>(FXCollections.observableArrayList(liste));
        liste.stream().filter(l->l.texte("id").equals(String.valueOf(id))).findFirst().ifPresent(c::setValue);
        c.setPromptText("Sélectionner…");return c;
    }
    static Ligne requis(ComboBox<Ligne> c){
        verifier(c.getValue()!=null,"Choisissez une valeur dans chaque liste obligatoire.");return c.getValue();
    }
    static ComboBox<String> modes(){return choix("ESPECES","CARTE","VIREMENT");}
    static void dialogue(String titre,VBox contenu,String valider,Runnable action){
        Stage fenetre=new Stage();
        fenetre.initModality(Modality.APPLICATION_MODAL);
        fenetre.setTitle("Hôtelia   /   "+titre);
        var bas=new HBox(10,bouton("Fermer",fenetre::close));
        bas.setAlignment(Pos.CENTER_RIGHT);bas.setPadding(new Insets(16));
        if(action!=null) bas.getChildren().add(principal(valider,()->{action.run();fenetre.close();}));
        var cadre=new BorderPane(defiler(contenu));
        var haut=label(titre,"titre");haut.setPadding(new Insets(18));
        cadre.setTop(haut);cadre.setBottom(bas);
        var scene=new Scene(cadre,Math.max(520,contenu.getPrefWidth()+50),Math.min(680,Screen.getPrimary().getVisualBounds().getHeight()-80));
        scene.getStylesheets().add(Main.res("styles/hotel.css").toExternalForm());
        fenetre.setScene(scene);fenetre.showAndWait();
    }
    static void confirmer(String texte,Runnable action){
        var a=new Alert(Alert.AlertType.CONFIRMATION,texte,ButtonType.YES,ButtonType.NO);
        a.setTitle("Hôtelia");a.setHeaderText("Confirmer l’opération");
        if(a.showAndWait().orElse(ButtonType.NO)==ButtonType.YES) action.run();
    }
    static String titre(String cle){
        return switch(cle){
            case "cin_passeport" -> "CIN / Passeport";
            case "mot_de_passe" -> "Mot de passe";
            case "categorie_id","categorie" -> "Catégorie";
            case "chambre_id","numero" -> "N° chambre";
            case "date_checkin" -> "Arrivée réelle";
            case "date_checkout" -> "Départ réel";
            case "date_arrivee" -> "Arrivée";
            case "date_depart" -> "Départ";
            case "date_debut" -> "Début";
            case "date_fin" -> "Fin exclue";
            case "etat" -> "État";
            case "etage" -> "Étage";
            case "mise_en_service" -> "Mise en service";
            case "prenom" -> "Prénom";
            case "capacite" -> "Capacité";
            case "telephone" -> "Téléphone";
            case "equipements" -> "Équipements";
            case "nationalite" -> "Nationalité";
            case "reference" -> "Référence";
            case "quantite" -> "Quantité";
            case "libelle" -> "Libellé";
            case "verse" -> "Versé";
            case "role" -> "Rôle";
            case "disponibilite" -> "Disponibilité";
            case "prix_unitaire_applique" -> "Prix appliqué";
            case "numero_facture" -> "N° facture";
            case "montant_nuitees" -> "Nuitées";
            case "date_reservation" -> "Réservé le";
            default -> Character.toUpperCase(cle.charAt(0))+cle.substring(1).replace('_',' ');
        };
    }
    static String couleur(String s){
        return switch(s){
            case "Disponible","Payée","Terminée" -> "vert";
            case "Occupée","Annulée","Non payée" -> "rouge";
            case "En nettoyage","En attente","Partiellement payée" -> "orange";
            case "En maintenance" -> "gris";
            default -> "bleu";
        };
    }
    static TableView<Ligne> tableau(List<Ligne> lignes,String... champs){
        var t=new TableView<Ligne>(FXCollections.observableArrayList(lignes));
        t.setPlaceholder(label("Aucun résultat","muted"));t.setFixedCellSize(44);
        Collection<String> cles=champs.length>0?Arrays.asList(champs):lignes.isEmpty()?List.of():lignes.getFirst().keySet();
        for(String k:cles){
            if(k.equals("id") || k.endsWith("_id")) continue;
            var c=new TableColumn<Ligne,String>(titre(k));
            c.setCellValueFactory(v->new ReadOnlyStringWrapper(afficher(v.getValue().get(k))));
            c.setPrefWidth(switch(k){case "client","libelle","reference","numero_facture","statut","disponibilite"->205;case "numero","etage","prix","actif"->108;default->165;});
            if(k.equals("statut") || k.equals("disponibilite")) c.setCellFactory(col->new TableCell<>(){
                @Override protected void updateItem(String s,boolean vide){
                    super.updateItem(s,vide);setText(null);setGraphic(vide||s==null?null:label(s,couleur(s)));
                }
            });
            t.getColumns().add(c);
        }
        return t;
    }
    static Ligne selection(TableView<Ligne> t){
        var l=t.getSelectionModel().getSelectedItem();verifier(l!=null,"Sélectionnez une ligne.");return l;
    }
}
