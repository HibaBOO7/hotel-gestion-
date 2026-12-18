package com.example.hotel.controller;

import com.example.hotel.dao.Liste;
import java.util.Set;
import com.example.hotel.service.Accueil;
import com.example.hotel.service.Session;
import static com.example.hotel.util.Format.*;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.application.Platform;
import static com.example.hotel.controller.Vue.*;
import org.kordamp.ikonli.javafx.FontIcon;
import javafx.animation.*;
import javafx.util.Duration;

public class Bureau {
    @FXML private Label nom,role,titre,avatar,info;
    @FXML private VBox menu;
    @FXML private StackPane page;
    @FXML private ProgressIndicator chargement;
    Session session;
    Accueil accueil;
    String devise;
    private int position;
    private final PauseTransition pause=new PauseTransition(Duration.seconds(4));
    static final String[] pages={"Tableau de bord","Clients","Chambres","Catégories","Tarifs saisonniers","Réservations","Planning","Séjours","Services","Consommations","Factures","Paiements","Utilisateurs","Paramètres","Maintenance"};
    static final String[] icones={"chart-pie","users","bed","layer-group","tags","calendar-check","calendar-alt","key","concierge-bell","coffee","file-invoice","wallet","user-lock","cog","tools"};
    void ouvrir(Session s){
        session=s;accueil=new Accueil(s);
        nom.setText(s.nom);role.setText(afficher(s.role));avatar.setText(s.nom.substring(0,1));
        for(int i=0;i<pages.length;i++){
            if(!s.admin() && Set.of(0,3,4,12,13,14).contains(i)) continue;
            int index=i;
            var b=bouton(pages[i],()->aller(index));
            b.setGraphic(new FontIcon("fas-"+icones[i]));b.setMaxWidth(Double.MAX_VALUE);
            b.setUserData(i);menu.getChildren().add(b);
        }
        aller(s.admin()?0:5);
    }
    void aller(int index){
        position=index;titre.setText(pages[index]);
        for(Node b:menu.getChildren()){
            b.getStyleClass().remove("actif");
            if(b.getUserData().equals(index))b.getStyleClass().add("actif");
        }
        actualiser();
    }
    @FXML void actualiser(){
        chargement.setVisible(true);
        Platform.runLater(()->{
            try{
                essayer(()->{
                    devise=session.liste(Liste.PARAMETRE).getFirst().texte("devise");
                    Node vue=switch(position){
                        case 0 -> new Indicateurs(this).afficherMois(false);
                        case 6 -> new Indicateurs(this).afficherMois(true);
                        default -> new CollectionVue(this).ouvrir(position);
                    };
                    page.getChildren().setAll(vue);
                    var fondu=new FadeTransition(Duration.millis(180),vue);
                    fondu.setFromValue(0.4);fondu.setToValue(1);fondu.play();
                });
            }finally{chargement.setVisible(false);}
        });
    }
    void succes(){
        info.setText("✓   Opération enregistrée");
        pause.setOnFinished(e->info.setText(""));pause.playFromStart();actualiser();
    }
    @FXML private void sortir(){
        session.fermer();menu.getScene().setRoot(charger("Connexion"));
    }
}
