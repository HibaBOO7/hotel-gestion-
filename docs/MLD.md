# Modèle logique
PK désigne la clé primaire, FK une référence vers id de la relation indiquée.

- **parametre** (id PK, nom, contact, devise, taxe)
- **utilisateur** (id PK, nom, prenom, email, mot_de_passe, role, actif)
- **client** (id PK, cin_passeport, nom, prenom, telephone, email, adresse, nationalite, actif)
- **categorie_chambre** (id PK, nom, description, capacite, prix_base, equipements)
- **chambre** (id PK, numero, etage, mise_en_service, etat, categorie_id FK → categorie_chambre)
- **maintenance** (id PK, chambre_id FK → chambre, date_debut, date_fin, motif)
- **tarif_saisonnier** (id PK, categorie_id FK → categorie_chambre, nom_saison, date_debut, date_fin, prix_nuit)
- **reservation** (id PK, reference, client_id FK → client, chambre_id FK → chambre, date_reservation, date_arrivee, date_depart, nombre_personnes, statut, observations, taxe, devise)
- **nuitee** (reservation_id PK FK → reservation, jour PK, prix, saison)
- **sejour** (id PK, reservation_id FK → reservation, date_checkin, date_checkout, statut)
- **service** (id PK, nom, categorie, description, prix_unitaire, actif)
- **consommation** (id PK, sejour_id FK → sejour, service_id FK → service, quantite, prix_unitaire_applique, date_consommation, libelle)
- **facture** (id PK, numero_facture, sejour_id FK → sejour, date_facture, montant_nuitees, montant_services, montant_taxes, montant_total, statut, entete, identite, numero_chambre)
- **paiement** (id PK, reservation_id FK → reservation, facture_id FK → facture, montant, date_paiement, type_paiement, mode_paiement, reference)
