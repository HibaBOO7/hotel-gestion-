package com.example.hotel.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import com.example.hotel.model.Reservation;
import com.example.hotel.model.Nuitee;
import com.example.hotel.model.Ligne;
import com.example.hotel.exception.Refus;

public record HotelDao(Connection connexion){
    private void lier(PreparedStatement p,Object[] args) throws SQLException {
        for(int i=0;i<args.length;i++) p.setObject(i+1,args[i]);
    }
    public List<Ligne> lire(String sql,Object... args) throws SQLException {
        try(var p=connexion.prepareStatement(sql)){
            lier(p,args);
            try(var rs=p.executeQuery()){
                var lignes=new ArrayList<Ligne>();
                var meta=rs.getMetaData();
                while(rs.next()){
                    var l=new Ligne();
                    for(int i=1;i<=meta.getColumnCount();i++)
                        l.put(meta.getColumnLabel(i),rs.getObject(i));
                    lignes.add(l);
                }
                return lignes;
            }
        }
    }
    public Ligne unique(String sql,Object... args) throws SQLException {
        var resultats=lire(sql,args);
        if(resultats.size()!=1) throw new Refus("Fiche introuvable ou sélection ambiguë.");
        return resultats.getFirst();
    }
    public int ecrire(String sql,Object... args) throws SQLException {
        try(var p=connexion.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
            lier(p,args);
            p.executeUpdate();
            try(var rs=p.getGeneratedKeys()){return rs.next()?rs.getInt(1):0;}
        }
    }
    public Ligne dossier(int id) throws SQLException {
        return unique("SELECT * FROM dossier WHERE id=?",id);
    }
    public List<Ligne> disponibles(Reservation r,int sauf,int categorie) throws SQLException {
        return lire("""
            SELECT h.id,concat(h.numero,' · ',c.nom,' · ',c.prix_base,' de base') libelle,c.capacite,c.prix_base,c.id categorie_id
            FROM chambre h JOIN categorie_chambre c ON c.id=h.categorie_id
            WHERE h.mise_en_service<=? AND c.capacite>=? AND (?=0 OR c.id=?)
            AND NOT EXISTS(SELECT 1 FROM maintenance m WHERE m.chambre_id=h.id AND m.date_debut<? AND m.date_fin>?)
            AND NOT EXISTS(SELECT 1 FROM reservation a WHERE a.chambre_id=h.id AND a.id<>?
              AND a.statut IN ('EN_ATTENTE','CONFIRMEE','EN_COURS')
              AND a.date_arrivee<? AND a.date_depart>?)
            ORDER BY h.numero
            """,r.arrivee(),r.personnes(),categorie,categorie,r.depart(),r.arrivee(),sauf,r.depart(),r.arrivee());
    }
    public List<Nuitee> tarifs(Reservation r,int sauf) throws SQLException {
        var h=disponibles(r,sauf,0).stream().filter(l->l.id()==r.chambre()).findFirst()
            .orElseThrow(()->new Refus("Chambre indisponible ou capacité insuffisante."));
        r.controler(h.entier("capacite"));
        return Nuitee.calculer(r,h.montant("prix_base"),
            lire("SELECT * FROM tarif_saisonnier WHERE categorie_id=?",h.get("categorie_id")));
    }
}
