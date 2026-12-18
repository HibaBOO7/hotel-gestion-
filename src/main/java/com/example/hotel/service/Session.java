package com.example.hotel.service;

import com.example.hotel.model.Ligne;
import com.example.hotel.dao.Liste;
import com.example.hotel.config.Base;
import static com.example.hotel.exception.Refus.verifier;
import java.util.List;
import org.mindrot.jbcrypt.BCrypt;

public final class Session {
    private final int id;
    public final String nom,role;
    private volatile boolean ouverte=true;

    private Session(Ligne u){
        id=u.id();
        nom=u.texte("prenom")+" "+u.texte("nom");
        role=u.texte("role");
    }
    public static Session connecter(String email,String mot){
        return Base.transaction(d->{
            var u=d.lire("SELECT * FROM utilisateur WHERE email=? AND actif",email.strip());
            verifier(!u.isEmpty() && BCrypt.checkpw(mot,u.getFirst().texte("mot_de_passe")),
                    "Identifiants incorrects ou compte désactivé.");
            return new Session(u.getFirst());
        });
    }
    public boolean admin(){return role.equals("ADMINISTRATEUR");}
    public void fermer(){ouverte=false;}
    public int id(){return id;}
    public <T> T agir(boolean administration,boolean ecriture,Base.Operation<T> action){
        return Base.transaction(d->{
            // Verrou commun aux écritures du petit établissement, pris avant toute vérification.
            if(ecriture) d.unique("SELECT id FROM parametre WHERE id=1 FOR UPDATE");
            verifier(ouverte && (!administration || admin()) &&
                !d.lire("SELECT id FROM utilisateur WHERE actif AND id=? AND role=?",id,role).isEmpty(),
                "Accès refusé. Vérifiez vos droits ou reconnectez-vous.");
            return action.appliquer(d);
        });
    }
    public List<Ligne> liste(Liste liste){
        return agir(liste==Liste.UTILISATEUR,false,d->d.lire(liste.sql));
    }
}
