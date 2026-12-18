package com.example.hotel;

import org.junit.jupiter.api.Test;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class InterfaceTest {
    @Test void ressourcesEtChargement() throws Exception {
        var fin=new CompletableFuture<Void>();
        Platform.startup(()->{
            try{
                for(String nom:new String[]{"Marque","Connexion","Bureau","Collection","Fiche"}){
                    Parent p=FXMLLoader.load(Main.res("views/"+nom+".fxml"));
                    Scene scene=new Scene(p,1366,768);
                    scene.getStylesheets().add(Main.res("styles/hotel.css").toExternalForm());
                    p.applyCss();p.layout();
                    if(nom.equals("Collection"))assertNotNull(p.lookup("#actions"));
                    if(nom.equals("Connexion"))assertNotNull(p.lookup("#entrer"));
                }
                fin.complete(null);
            }catch(Throwable t){fin.completeExceptionally(t);}
        });
        try{fin.get(30,TimeUnit.SECONDS);}finally{Platform.exit();}
    }
}
