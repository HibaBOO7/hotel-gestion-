package com.example.hotel.dao;

import com.example.hotel.enums.Fiche;

public enum Liste {
    CLIENT("SELECT * FROM client ORDER BY nom"),
    CHAMBRE("SELECT * FROM parc ORDER BY numero"),
    CATEGORIE("SELECT * FROM categorie_chambre"),
    TARIF("SELECT t.*,c.nom categorie FROM tarif_saisonnier t JOIN categorie_chambre c ON c.id=t.categorie_id"),
    MAINTENANCE("SELECT m.*,h.numero FROM maintenance m JOIN chambre h ON h.id=m.chambre_id"),
    SERVICE("SELECT * FROM service ORDER BY categorie,nom"),
    UTILISATEUR("SELECT id,nom,prenom,email,role,actif FROM utilisateur"),
    PARAMETRE("SELECT * FROM parametre"),
    CLIENTS("SELECT id,concat(nom,' ',prenom,' · ',cin_passeport) libelle FROM client WHERE actif ORDER BY nom"),
    CATEGORIES("SELECT id,nom libelle FROM categorie_chambre"),
    CHAMBRES("SELECT id,numero libelle FROM chambre ORDER BY numero"),
    SERVICES("SELECT id,concat(nom,' · ',prix_unitaire) libelle,prix_unitaire FROM service WHERE actif ORDER BY nom"),
    RESERVATION("SELECT id,reference,client,numero,date_arrivee,date_depart,statut,nombre_personnes,verse,devise,observations,date_reservation,client_id,chambre_id,date_checkin,date_checkout FROM dossier ORDER BY id DESC"),
    SEJOUR("SELECT id,reference,client,numero,date_checkin,date_depart,date_checkout,statut,prestations,verse,devise FROM dossier WHERE sejour_id IS NOT NULL ORDER BY date_checkout IS NULL DESC,date_checkin DESC"),
    CONSOMMATION("SELECT x.id,r.reference,r.numero,x.libelle,x.quantite,x.prix_unitaire_applique,x.quantite*x.prix_unitaire_applique sous_total,x.date_consommation,r.statut,r.id reservation_id FROM consommation x JOIN dossier r ON r.sejour_id=x.sejour_id ORDER BY x.id DESC"),
    FACTURE("SELECT d.id,f.numero_facture,d.client,f.date_facture,f.montant_nuitees,f.montant_services,f.montant_taxes,f.montant_total,d.verse,f.montant_total-d.verse reste,d.devise,f.statut FROM facture f JOIN dossier d ON d.facture_id=f.id ORDER BY f.id DESC"),
    PAIEMENT("SELECT p.id,p.reference,r.reference dossier,r.client,r.numero_facture,p.date_paiement,p.type_paiement,p.mode_paiement,p.montant,r.devise FROM paiement p JOIN dossier r ON r.id=p.reservation_id ORDER BY p.id DESC");

    public final String sql;
    Liste(String sql){this.sql=sql;}
    public static Liste de(Fiche fiche){return valueOf(fiche.name());}
}
