package com.example.hotel;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.util.Locale;
import java.io.IOException;

public class Main extends Application {
    public static java.net.URL res(String nom){return Main.class.getResource(nom);}
    @Override public void start(Stage fenetre) throws IOException {
        Locale.setDefault(Locale.FRANCE);
        fenetre.setTitle("Hôtelia   •   Gestion hôtelière");
        var scene=new Scene(FXMLLoader.load(res("views/Connexion.fxml")),1180,680);
        scene.getStylesheets().add(res("styles/hotel.css").toExternalForm());
        fenetre.setScene(scene);
        fenetre.setMaximized(true);
        fenetre.show();
    }
}
