package com.example.hotel.service;

import com.example.hotel.model.Ligne;
import com.example.hotel.enums.Fiche;
import static com.example.hotel.exception.Refus.verifier;
import java.util.Collections;
import java.util.Set;
import org.mindrot.jbcrypt.BCrypt;
import static com.example.hotel.enums.Fiche.*;

public record Registre(Session session){
    public void retirer(Fiche f,int id){
        session.agir(f!=CLIENT,true,d->{
            verifier(f!=PARAMETRE && !(f==UTILISATEUR && id==session.id()),"Suppression interdite.");
            if(f==MAINTENANCE) verifier(!d.lire("SELECT id FROM maintenance WHERE id=? AND date_debut>=CURRENT_DATE",id).isEmpty(),"Période passée.");
            if(f==CLIENT || f==SERVICE || f==UTILISATEUR)
                d.ecrire("UPDATE "+f.table+" SET actif=0 WHERE id=?",id);
            else d.ecrire("DELETE FROM "+f.table+" WHERE id=?",id);
            return null;
        });
    }
    public int sauver(Fiche f,int id,Ligne champs){
        return session.agir(f!=CLIENT,true,d->{
            var v=new Ligne();
            for(String k:f.champs){
                Object valeur=champs.get(k);
                if(k.equals("mot_de_passe")){
                    String mot=champs.texte(k);
                    if(id!=0 && mot.isEmpty()) continue;
                    verifier(mot.length()>=8 && mot.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72,"Mot de passe requis, de 8 caractères à 72 octets.");
                    valeur=BCrypt.hashpw(mot,BCrypt.gensalt(11));
                }else if(champs.texte(k).isBlank()){
                    verifier(Set.of("adresse","nationalite","description","equipements").contains(k) || (f==CLIENT && k.equals("email")),"Complétez les champs obligatoires.");
                    valeur=null;
                }
                v.put(k,valeur);
            }
            if(v.get("email")!=null) verifier(v.texte("email").matches("[^ @]+@[^ @]+[.][^ @]+"),"Courriel invalide.");
            if(f==CLIENT) verifier(v.texte("telephone").matches("[+0-9 ()-]{7,25}"),"Téléphone invalide.");
            if(f==PARAMETRE){
                verifier(id==1 && v.texte("devise").matches("[A-Z]{3}"),"Devise attendue sur trois lettres majuscules.");
                verifier(d.lire("SELECT id FROM reservation WHERE devise<>? AND statut IN ('EN_ATTENTE','CONFIRMEE','EN_COURS')",v.get("devise")).isEmpty(),"Clôturez les dossiers ouverts avant de changer de devise.");
            }
            if(f==UTILISATEUR && id==session.id())
                verifier(v.texte("role").equals(session.role) && v.texte("actif").equals("1"),"Conservez vos propres droits.");
            if(f==TARIF || f==MAINTENANCE){
                var a=v.date("date_debut");
                var b=v.date("date_fin");
                verifier(a.isBefore(b),"La fin doit suivre le début.");
                String cle=f.champs[0];
                verifier(d.lire("SELECT id FROM "+f.table+" WHERE "+cle+"=? AND id<>? AND date_debut<? AND date_fin>?",v.get(cle),id,b,a).isEmpty(),"Période déjà utilisée.");
                if(f==MAINTENANCE){
                    verifier(d.lire("SELECT id FROM reservation WHERE chambre_id=? AND statut<>'ANNULEE' AND date_arrivee<? AND date_depart>?",v.get(cle),b,a).isEmpty(),"Une réservation couvre cette période.");
                }
            }
            if(f==CATEGORIE && id!=0)
                verifier(d.lire("SELECT r.id FROM reservation r JOIN chambre h ON r.chambre_id=h.id WHERE h.categorie_id=? AND r.nombre_personnes>? AND r.statut NOT IN ('ANNULEE','TERMINEE')",id,v.get("capacite")).isEmpty(),"Capacité incompatible avec les réservations.");
            if(f==CHAMBRE && id!=0){
                var h=d.unique("SELECT * FROM chambre WHERE id=?",id);
                verifier(d.lire("SELECT id FROM reservation WHERE chambre_id=? AND statut='EN_COURS'",id).isEmpty(),"Chambre occupée.");
                if(h.entier("categorie_id")!=v.entier("categorie_id"))
                    verifier(d.lire("SELECT id FROM reservation WHERE chambre_id=? AND statut IN ('CONFIRMEE','EN_ATTENTE')",id).isEmpty(),"Des réservations sont prévues.");
            }
            // Les noms de colonnes proviennent exclusivement de Fiche.
            if(id==0) return d.ecrire("INSERT INTO "+f.table+" ("+String.join(",",v.keySet())+") VALUES ("+
                    String.join(",",Collections.nCopies(v.size(),"?"))+")",v.values().toArray());
            String sql="UPDATE "+f.table+" SET "+String.join("=?,",v.keySet())+"=? WHERE id=?";
            v.put("id",id);
            d.ecrire(sql,v.values().toArray());
            return id;
        });
    }
}
