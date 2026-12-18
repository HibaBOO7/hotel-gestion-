package com.example.hotel.service;

import com.example.hotel.model.Reservation;
import com.example.hotel.model.Nuitee;
import com.example.hotel.model.Facture;
import com.example.hotel.model.Ligne;
import com.example.hotel.dao.HotelDao;
import com.example.hotel.enums.Statut;
import static com.example.hotel.exception.Refus.verifier;
import java.util.List;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.sql.SQLException;
import static com.example.hotel.enums.Statut.*;

public record Accueil(Session session){
    public record Note(Ligne dossier,List<Ligne> nuits,List<Ligne> services,List<Ligne> paiements,Facture total){}
    public record Devis(List<Nuitee> nuits,Facture total,String devise){}
    private static String reference(String prefixe){return prefixe+"-"+UUID.randomUUID().toString().substring(0,13).toUpperCase();}
    private static void transition(Ligne r,Statut suite){
        verifier(r.statut().accepte(suite),"Opération incompatible avec le statut actuel.");
    }
    public List<Ligne> libres(Reservation r,int sauf,int categorie){
        return session.agir(false,false,d->d.disponibles(r,sauf,categorie));
    }
    private Devis devis(HotelDao d,Reservation r,int sauf) throws SQLException {
        var p=d.unique("SELECT * FROM parametre");
        var nuits=d.tarifs(r,sauf);
        var prix=nuits.stream().map(Nuitee::prix).reduce(BigDecimal.ZERO,BigDecimal::add);
        var verse=sauf==0?BigDecimal.ZERO:d.dossier(sauf).montant("verse");
        return new Devis(nuits,new Facture(prix,BigDecimal.ZERO,p.montant("taxe"),verse),p.texte("devise"));
    }
    public Devis estimer(Reservation r,int sauf){return session.agir(false,false,d->devis(d,r,sauf));}

    public int reserver(int id,Reservation r,Statut statut,String observations,BigDecimal avance,String mode,Devis attendu){
        return session.agir(false,true,d->{
            verifier(!r.arrivee().isBefore(LocalDate.now()),"Arrivée dans le passé.");
            verifier(statut==CONFIRMEE || statut==EN_ATTENTE,"Statut invalide.");
            d.unique("SELECT id FROM chambre WHERE id=? FOR UPDATE",r.chambre());
            d.unique("SELECT id FROM client WHERE id=? AND actif",r.client());
            if(id!=0){
                var ancien=d.dossier(id);
                verifier(ancien.statut()==EN_ATTENTE || ancien.statut()==CONFIRMEE && statut==CONFIRMEE,"Modification interdite.");
                verifier(ancien.montant("verse").signum()==0 || ancien.entier("client_id")==r.client(),"Un acompte lie ce client au dossier.");
            }
            var offre=devis(d,r,id);
            verifier(offre.equals(attendu),"Le tarif a changé. Actualisez le devis.");
            verifier(offre.total.reste().signum()>=0 && avance.signum()>=0,"Vérifiez les acomptes.");
            int cle=id;
            if(id==0){
                cle=d.ecrire("""
                    INSERT INTO reservation(reference,client_id,chambre_id,date_arrivee,date_depart,nombre_personnes,statut,observations,taxe,devise)
                    VALUES(?,?,?,?,?,?,?,?,?,?)
                    """,reference("R"),r.client(),r.chambre(),r.arrivee(),r.depart(),r.personnes(),statut.name(),observations,offre.total.taux(),offre.devise);
            }else{
                d.ecrire("UPDATE reservation SET client_id=?,chambre_id=?,date_arrivee=?,date_depart=?,nombre_personnes=?,statut=?,observations=?,taxe=? WHERE id=?",
                    r.client(),r.chambre(),r.arrivee(),r.depart(),r.personnes(),statut.name(),observations,offre.total.taux(),id);
                d.ecrire("DELETE FROM nuitee WHERE reservation_id=?",id);
            }
            for(var n:offre.nuits) d.ecrire("INSERT INTO nuitee VALUES(?,?,?,?)",cle,n.jour(),n.prix(),n.saison());
            if(avance.signum()>0) encaisser(d,cle,avance,mode);
            return cle;
        });
    }
    public void annuler(int id,String mode){
        session.agir(false,true,d->{
            var r=d.dossier(id);
            transition(r,ANNULEE);
            if(r.montant("verse").signum()>0)
                d.ecrire("INSERT INTO paiement(reservation_id,montant,type_paiement,mode_paiement,reference) VALUES(?,?,'REMBOURSEMENT',?,?)",
                    id,r.get("verse"),mode,reference("A"));
            d.ecrire("UPDATE reservation SET statut='ANNULEE' WHERE id=?",id);
            return null;
        });
    }
    public void arriver(int id){
        session.agir(false,true,d->{
            var r=d.dossier(id);
            transition(r,EN_COURS);
            verifier(r.date("date_arrivee").equals(LocalDate.now()),"Arrivée prévue à une autre date. Modifiez la réservation.");
            var h=d.unique("SELECT * FROM parc WHERE id=?",r.get("chambre_id"));
            verifier(h.texte("disponibilite").equals("Réservée"),"Chambre occupée, en nettoyage ou en maintenance.");
            d.ecrire("INSERT INTO sejour(reservation_id,statut) VALUES(?,'EN_COURS')",id);
            d.ecrire("UPDATE reservation SET statut='EN_COURS' WHERE id=?",id);
            return null;
        });
    }
    public void consommer(int id,int correction,int service,int q,BigDecimal prix){
        session.agir(false,true,d->{
            var r=d.dossier(id);
            verifier(r.statut()==EN_COURS,"Séjour clôturé ou absent.");
            var s=r.get("sejour_id");
            if(correction==0){
                var v=d.unique("SELECT * FROM service WHERE actif AND id=?",service);
                Facture.prestation(prix,q);
                verifier(prix.compareTo(v.montant("prix_unitaire"))==0,"Actualisez le catalogue.");
                d.ecrire("INSERT INTO consommation(sejour_id,service_id,quantite,prix_unitaire_applique,libelle) VALUES(?,?,?,?,?)",
                    s,service,q,prix,v.get("nom"));
            }else{
                verifier(q>=0,"Quantité négative.");
                d.unique("SELECT id FROM consommation WHERE id=? AND sejour_id=?",correction,s);
                if(q==0) d.ecrire("DELETE FROM consommation WHERE id=?",correction);
                else d.ecrire("UPDATE consommation SET quantite=? WHERE id=?",q,correction);
                verifier(Facture.de(d.dossier(id)).reste().signum()>=0,"Correction incompatible avec les paiements.");
            }
            return null;
        });
    }
    public Note note(int id){
        return session.agir(false,false,d->{
            var r=d.dossier(id);
            if(r.get("facture_id")!=null)
                r.putAll(d.unique("SELECT entete,identite,numero_chambre,date_facture FROM facture WHERE id=?",r.get("facture_id")));
            return new Note(r,d.lire("SELECT * FROM nuitee WHERE reservation_id=? ORDER BY jour",id),
                d.lire("SELECT * FROM consommation WHERE sejour_id=? ORDER BY id",r.get("sejour_id")),
                d.lire("SELECT * FROM paiement WHERE reservation_id=? ORDER BY id",id),Facture.de(r));
        });
    }
    private void encaisser(HotelDao d,int id,BigDecimal somme,String mode) throws SQLException {
        var r=d.dossier(id);
        verifier(r.statut()!=ANNULEE,"Dossier annulé.");
        var f=Facture.de(r);
        f.valider(somme);
        boolean solde=somme.compareTo(f.reste())==0;
        String type=r.get("sejour_id")==null?"ACOMPTE":solde?"SOLDE":"PARTIEL";
        d.ecrire("INSERT INTO paiement(reservation_id,facture_id,montant,type_paiement,mode_paiement,reference) VALUES(?,?,?,?,?,?)",
            id,r.get("facture_id"),somme,type,mode,reference("P"));
        if(r.get("facture_id")!=null)
            d.ecrire("UPDATE facture SET statut=? WHERE id=?",solde?"PAYEE":"PARTIELLEMENT_PAYEE",r.get("facture_id"));
    }
    public void payer(int id,BigDecimal somme,String mode){
        session.agir(false,true,d->{encaisser(d,id,somme,mode);return null;});
    }
    public void partir(int id,BigDecimal somme,String mode,Facture attendue){
        session.agir(false,true,d->{
            var r=d.dossier(id);
            transition(r,TERMINEE);
            // Départ anticipé : le forfait réservé reste dû. L'occupation suit les heures réelles.
            var f=Facture.de(r);
            verifier(f.equals(attendue) && somme.signum()>=0,"Actualisez la note et vérifiez le paiement.");
            var p=d.unique("SELECT * FROM parametre");
            d.ecrire("""
                INSERT INTO facture(numero_facture,sejour_id,montant_nuitees,montant_services,montant_taxes,montant_total,statut,entete,identite,numero_chambre)
                VALUES(?,?,?,?,?,?,?,?,?,?)
                """,reference("F"),r.get("sejour_id"),f.nuits(),f.services(),f.taxes(),f.total(),f.statut(),
                p.texte("nom")+" | "+p.texte("contact"),r.get("client"),r.get("numero"));
            if(somme.signum()>0) encaisser(d,id,somme,mode);
            d.ecrire("UPDATE sejour SET statut='TERMINE',date_checkout=NOW() WHERE id=?",r.get("sejour_id"));
            d.ecrire("UPDATE reservation SET statut='TERMINEE' WHERE id=?",id);
            d.ecrire("UPDATE chambre SET etat='NETTOYAGE' WHERE id=?",r.get("chambre_id"));
            return null;
        });
    }
    public void nettoyer(int chambre){
        session.agir(false,true,d->{d.ecrire("UPDATE chambre SET etat='PRETE' WHERE id=? AND etat='NETTOYAGE'",chambre);return null;});
    }
}
