package com.example.hotel.enums;

public enum Fiche {
    CLIENT("client","cin_passeport nom prenom telephone email adresse nationalite actif"),
    CHAMBRE("chambre","numero etage categorie_id etat"),
    CATEGORIE("categorie_chambre","nom description capacite prix_base equipements"),
    TARIF("tarif_saisonnier","categorie_id nom_saison date_debut date_fin prix_nuit"),
    MAINTENANCE("maintenance","chambre_id date_debut date_fin motif"),
    SERVICE("service","nom categorie description prix_unitaire actif"),
    UTILISATEUR("utilisateur","nom prenom email role actif mot_de_passe"),
    PARAMETRE("parametre","nom contact devise taxe");

    public final String table;
    public final String[] champs;
    Fiche(String table,String champs){this.table=table;this.champs=champs.split(" ");}
}
