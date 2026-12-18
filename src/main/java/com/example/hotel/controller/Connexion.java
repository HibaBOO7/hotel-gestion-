package com.example.hotel.controller;

import com.example.hotel.exception.Refus;
import com.example.hotel.Main;
import com.example.hotel.service.Session;
import static com.example.hotel.util.Format.*;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.control.PasswordField;
import javafx.scene.control.CheckBox;
import javafx.application.Platform;
import java.io.IOException;
import static com.example.hotel.controller.Vue.*;
import java.util.prefs.Preferences;
public class Connexion {
    @FXML private TextField email,clair;
    @FXML private PasswordField secret;
    @FXML private CheckBox voir,retenir;
    @FXML private Button entrer;
    @FXML private Label message;
    private final Preferences prefs=Preferences.userNodeForPackage(Connexion.class);
    @FXML private void initialize(){
        email.setText(prefs.get("courriel",""));
        retenir.setSelected(!email.getText().isEmpty());
        clair.textProperty().bindBidirectional(secret.textProperty());
        clair.visibleProperty().bind(voir.selectedProperty());clair.managedProperty().bind(clair.visibleProperty());
        secret.visibleProperty().bind(voir.selectedProperty().not());secret.managedProperty().bind(secret.visibleProperty());
    }
    @FXML private void connexion(){
        String adresse=email.getText(),mot=secret.getText();
        if(!adresse.contains("@") || mot.isBlank()){message.setText("Indiquez une adresse et un mot de passe.");return;}
        entrer.setDisable(true);message.setText("Connexion en cours…");
        Thread.startVirtualThread(()->{
            try{
                var session=Session.connecter(adresse,mot);
                Platform.runLater(()->essayer(()->{
                    entrer.setDisable(false);
                    prefs.put("courriel",retenir.isSelected()?adresse:"");
                    var f=new FXMLLoader(Main.res("views/Bureau.fxml"));
                    try{
                        Parent racine=f.load();
                        entrer.getScene().setRoot(racine);
                        f.<Bureau>getController().ouvrir(session);
                    }catch(IOException e){throw new IllegalStateException(e);}
                }));
            }catch(Exception e){
                Platform.runLater(()->{entrer.setDisable(false);message.setText(e instanceof Refus?e.getMessage():"Connexion impossible.");});
            }
        });
    }
}
