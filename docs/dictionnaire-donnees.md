# Dictionnaire des données
Les montants sont exprimés dans la devise du dossier, les taxes en pourcentage, les instants en heure locale. Toute colonne sans NOT NULL ni clé primaire accepte NULL. Les dates de fin sont exclusives. actif permet l'archivage. entete, identite, numero_chambre, libelle et prix sont les valeurs historiques.

## parametre
Champ | Type et contraintes
---|---
id | INT PRIMARY KEY CHECK(id=1)
nom | VARCHAR(90) NOT NULL
contact | VARCHAR(160) NOT NULL
devise | CHAR(3) NOT NULL
taxe | DECIMAL(5,2) NOT NULL CHECK(taxe BETWEEN 0 AND 100)

## utilisateur
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
nom | VARCHAR(60) NOT NULL
prenom | VARCHAR(60) NOT NULL
email | VARCHAR(150) NOT NULL UNIQUE
mot_de_passe | CHAR(60) NOT NULL
role | ENUM('ADMINISTRATEUR','RECEPTIONNISTE') NOT NULL
actif | BOOLEAN NOT NULL DEFAULT TRUE

## client
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
cin_passeport | VARCHAR(30) NOT NULL UNIQUE
nom | VARCHAR(60) NOT NULL
prenom | VARCHAR(60) NOT NULL
telephone | VARCHAR(25) NOT NULL
email | VARCHAR(150) UNIQUE
adresse | VARCHAR(180)
nationalite | VARCHAR(50)
actif | BOOLEAN NOT NULL DEFAULT TRUE

## categorie_chambre
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
nom | VARCHAR(60) NOT NULL UNIQUE
description | VARCHAR(250)
capacite | INT NOT NULL CHECK(capacite>0)
prix_base | DECIMAL(12,2) NOT NULL CHECK(prix_base>0)
equipements | VARCHAR(250)

## chambre
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
numero | VARCHAR(12) NOT NULL UNIQUE
etage | INT NOT NULL
mise_en_service | DATE NOT NULL DEFAULT (CURRENT_DATE)
etat | ENUM('PRETE','NETTOYAGE') NOT NULL
categorie_id | INT NOT NULL

## maintenance
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
chambre_id | INT NOT NULL
date_debut | DATE NOT NULL
date_fin | DATE NOT NULL
motif | VARCHAR(150) NOT NULL

## tarif_saisonnier
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
categorie_id | INT NOT NULL
nom_saison | VARCHAR(60) NOT NULL
date_debut | DATE NOT NULL
date_fin | DATE NOT NULL
prix_nuit | DECIMAL(12,2) NOT NULL CHECK(prix_nuit>0)

## reservation
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
reference | VARCHAR(45) NOT NULL UNIQUE
client_id | INT NOT NULL
chambre_id | INT NOT NULL
date_reservation | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
date_arrivee | DATE NOT NULL
date_depart | DATE NOT NULL
nombre_personnes | INT NOT NULL CHECK(nombre_personnes>0)
statut | ENUM('EN_ATTENTE','CONFIRMEE','ANNULEE','EN_COURS','TERMINEE') NOT NULL
observations | VARCHAR(500)
taxe | DECIMAL(5,2) NOT NULL CHECK(taxe BETWEEN 0 AND 100)
devise | CHAR(3) NOT NULL

## nuitee
Champ | Type et contraintes
---|---
reservation_id | INT NOT NULL
jour | DATE NOT NULL
prix | DECIMAL(12,2) NOT NULL CHECK(prix>0)
saison | VARCHAR(60) NOT NULL

## sejour
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
reservation_id | INT NOT NULL UNIQUE
date_checkin | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
date_checkout | DATETIME
statut | ENUM('EN_COURS','TERMINE') NOT NULL

## service
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
nom | VARCHAR(80) NOT NULL UNIQUE
categorie | ENUM('RESTAURANT','SPA','BLANCHISSERIE','AUTRES') NOT NULL
description | VARCHAR(250)
prix_unitaire | DECIMAL(12,2) NOT NULL CHECK(prix_unitaire>0)
actif | BOOLEAN NOT NULL DEFAULT TRUE

## consommation
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
sejour_id | INT NOT NULL
service_id | INT NOT NULL
quantite | INT NOT NULL CHECK(quantite>0)
prix_unitaire_applique | DECIMAL(12,2) NOT NULL CHECK(prix_unitaire_applique>0)
date_consommation | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
libelle | VARCHAR(80) NOT NULL

## facture
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
numero_facture | VARCHAR(45) NOT NULL UNIQUE
sejour_id | INT NOT NULL UNIQUE
date_facture | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
montant_nuitees | DECIMAL(16,2) NOT NULL CHECK(montant_nuitees>0)
montant_services | DECIMAL(16,2) NOT NULL CHECK(montant_services>=0)
montant_taxes | DECIMAL(16,2) NOT NULL CHECK(montant_taxes>=0)
montant_total | DECIMAL(16,2) NOT NULL
statut | ENUM('NON_PAYEE','PARTIELLEMENT_PAYEE','PAYEE') NOT NULL
entete | VARCHAR(300) NOT NULL
identite | VARCHAR(300) NOT NULL
numero_chambre | VARCHAR(12) NOT NULL

## paiement
Champ | Type et contraintes
---|---
id | INT AUTO_INCREMENT PRIMARY KEY
reservation_id | INT NOT NULL
facture_id | INT
montant | DECIMAL(16,2) NOT NULL CHECK(montant>0)
date_paiement | DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
type_paiement | ENUM('ACOMPTE','PARTIEL','SOLDE','REMBOURSEMENT') NOT NULL
mode_paiement | ENUM('ESPECES','CARTE','VIREMENT') NOT NULL
reference | VARCHAR(45) NOT NULL UNIQUE
