# Modèle physique MySQL 8.0.16+
Le script [schema.sql](../database/schema.sql) est la définition exécutable. InnoDB assure les verrous et les références restrictives. Les index planning, saison et indisponible commencent par la ressource puis les bornes. La vue parc donne la situation actuelle et dossier agrège chaque réservation sans multiplier les paiements par les prestations.
```sql
CREATE DATABASE IF NOT EXISTS hotel_management CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE hotel_management;
SET NAMES utf8mb4;
CREATE TABLE parametre (
 id INT PRIMARY KEY CHECK(id=1),
 nom VARCHAR(90) NOT NULL,
 contact VARCHAR(160) NOT NULL,
 devise CHAR(3) NOT NULL,
 taxe DECIMAL(5,2) NOT NULL CHECK(taxe BETWEEN 0 AND 100)
);
INSERT INTO parametre VALUES(1,'Hôtelia','12 avenue des Roses, Marrakech | +212 524 000 000','MAD',10);
CREATE TABLE utilisateur (
 id INT AUTO_INCREMENT PRIMARY KEY,
 nom VARCHAR(60) NOT NULL,
 prenom VARCHAR(60) NOT NULL,
 email VARCHAR(150) NOT NULL UNIQUE,
 mot_de_passe CHAR(60) NOT NULL,
 role ENUM('ADMINISTRATEUR','RECEPTIONNISTE') NOT NULL,
 actif BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE client (
 id INT AUTO_INCREMENT PRIMARY KEY,
 cin_passeport VARCHAR(30) NOT NULL UNIQUE,
 nom VARCHAR(60) NOT NULL,
 prenom VARCHAR(60) NOT NULL,
 telephone VARCHAR(25) NOT NULL,
 email VARCHAR(150) UNIQUE,
 adresse VARCHAR(180),
 nationalite VARCHAR(50),
 actif BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE categorie_chambre (
 id INT AUTO_INCREMENT PRIMARY KEY,
 nom VARCHAR(60) NOT NULL UNIQUE,
 description VARCHAR(250),
 capacite INT NOT NULL CHECK(capacite>0),
 prix_base DECIMAL(12,2) NOT NULL CHECK(prix_base>0),
 equipements VARCHAR(250)
);
CREATE TABLE chambre (
 id INT AUTO_INCREMENT PRIMARY KEY,
 numero VARCHAR(12) NOT NULL UNIQUE,
 etage INT NOT NULL,
 mise_en_service DATE NOT NULL DEFAULT (CURRENT_DATE),
 etat ENUM('PRETE','NETTOYAGE') NOT NULL,
 categorie_id INT NOT NULL,
 FOREIGN KEY(categorie_id) REFERENCES categorie_chambre(id)
);
CREATE TABLE maintenance (
 id INT AUTO_INCREMENT PRIMARY KEY,
 chambre_id INT NOT NULL,
 date_debut DATE NOT NULL,
 date_fin DATE NOT NULL,
 motif VARCHAR(150) NOT NULL,
 CHECK(date_debut<date_fin),
 INDEX indisponible(chambre_id,date_debut,date_fin),
 FOREIGN KEY(chambre_id) REFERENCES chambre(id)
);
CREATE TABLE tarif_saisonnier (
 id INT AUTO_INCREMENT PRIMARY KEY,
 categorie_id INT NOT NULL,
 nom_saison VARCHAR(60) NOT NULL,
 date_debut DATE NOT NULL,
 date_fin DATE NOT NULL,
 prix_nuit DECIMAL(12,2) NOT NULL CHECK(prix_nuit>0),
 CHECK(date_debut<date_fin),
 INDEX saison(categorie_id,date_debut,date_fin),
 FOREIGN KEY(categorie_id) REFERENCES categorie_chambre(id)
);
CREATE TABLE reservation (
 id INT AUTO_INCREMENT PRIMARY KEY,
 reference VARCHAR(45) NOT NULL UNIQUE,
 client_id INT NOT NULL,
 chambre_id INT NOT NULL,
 date_reservation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 date_arrivee DATE NOT NULL,
 date_depart DATE NOT NULL,
 nombre_personnes INT NOT NULL CHECK(nombre_personnes>0),
 statut ENUM('EN_ATTENTE','CONFIRMEE','ANNULEE','EN_COURS','TERMINEE') NOT NULL,
 observations VARCHAR(500),
 taxe DECIMAL(5,2) NOT NULL CHECK(taxe BETWEEN 0 AND 100),
 devise CHAR(3) NOT NULL,
 CHECK(date_arrivee<date_depart),
 INDEX planning(chambre_id,date_arrivee,date_depart,statut),
 INDEX suivi(statut,date_arrivee),
 FOREIGN KEY(client_id) REFERENCES client(id),
 FOREIGN KEY(chambre_id) REFERENCES chambre(id)
);
CREATE TABLE nuitee (
 reservation_id INT NOT NULL,
 jour DATE NOT NULL,
 prix DECIMAL(12,2) NOT NULL CHECK(prix>0),
 saison VARCHAR(60) NOT NULL,
 PRIMARY KEY(reservation_id,jour),
 FOREIGN KEY(reservation_id) REFERENCES reservation(id)
);
CREATE TABLE sejour (
 id INT AUTO_INCREMENT PRIMARY KEY,
 reservation_id INT NOT NULL UNIQUE,
 date_checkin DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 date_checkout DATETIME,
 statut ENUM('EN_COURS','TERMINE') NOT NULL,
 CHECK((statut='EN_COURS' AND date_checkout IS NULL) OR (statut='TERMINE' AND date_checkout IS NOT NULL AND date_checkout>=date_checkin)),
 FOREIGN KEY(reservation_id) REFERENCES reservation(id)
);
CREATE TABLE service (
 id INT AUTO_INCREMENT PRIMARY KEY,
 nom VARCHAR(80) NOT NULL UNIQUE,
 categorie ENUM('RESTAURANT','SPA','BLANCHISSERIE','AUTRES') NOT NULL,
 description VARCHAR(250),
 prix_unitaire DECIMAL(12,2) NOT NULL CHECK(prix_unitaire>0),
 actif BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE consommation (
 id INT AUTO_INCREMENT PRIMARY KEY,
 sejour_id INT NOT NULL,
 service_id INT NOT NULL,
 quantite INT NOT NULL CHECK(quantite>0),
 prix_unitaire_applique DECIMAL(12,2) NOT NULL CHECK(prix_unitaire_applique>0),
 date_consommation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 libelle VARCHAR(80) NOT NULL,
 FOREIGN KEY(sejour_id) REFERENCES sejour(id),
 FOREIGN KEY(service_id) REFERENCES service(id)
);
CREATE TABLE facture (
 id INT AUTO_INCREMENT PRIMARY KEY,
 numero_facture VARCHAR(45) NOT NULL UNIQUE,
 sejour_id INT NOT NULL UNIQUE,
 date_facture DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 montant_nuitees DECIMAL(16,2) NOT NULL CHECK(montant_nuitees>0),
 montant_services DECIMAL(16,2) NOT NULL CHECK(montant_services>=0),
 montant_taxes DECIMAL(16,2) NOT NULL CHECK(montant_taxes>=0),
 montant_total DECIMAL(16,2) NOT NULL,
 statut ENUM('NON_PAYEE','PARTIELLEMENT_PAYEE','PAYEE') NOT NULL,
 entete VARCHAR(300) NOT NULL,
 identite VARCHAR(300) NOT NULL,
 numero_chambre VARCHAR(12) NOT NULL,
 CHECK(montant_total=montant_nuitees+montant_services+montant_taxes),
 INDEX ventes(date_facture),
 FOREIGN KEY(sejour_id) REFERENCES sejour(id)
);
CREATE TABLE paiement (
 id INT AUTO_INCREMENT PRIMARY KEY,
 reservation_id INT NOT NULL,
 facture_id INT,
 montant DECIMAL(16,2) NOT NULL CHECK(montant>0),
 date_paiement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 type_paiement ENUM('ACOMPTE','PARTIEL','SOLDE','REMBOURSEMENT') NOT NULL,
 mode_paiement ENUM('ESPECES','CARTE','VIREMENT') NOT NULL,
 reference VARCHAR(45) NOT NULL UNIQUE,
 FOREIGN KEY(reservation_id) REFERENCES reservation(id),
 FOREIGN KEY(facture_id) REFERENCES facture(id)
);
CREATE VIEW dossier AS
 SELECT r.*,concat(c.prenom,' ',c.nom,' · ',c.cin_passeport) client,h.numero,
 s.id sejour_id,s.date_checkin,s.date_checkout,f.id facture_id,f.numero_facture,
 (SELECT sum(n.prix) FROM nuitee n WHERE n.reservation_id=r.id) nuits,
 coalesce((SELECT sum(x.quantite*x.prix_unitaire_applique) FROM consommation x WHERE x.sejour_id=s.id),0) prestations,
 coalesce((SELECT sum(if(p.type_paiement='REMBOURSEMENT',-p.montant,p.montant)) FROM paiement p WHERE p.reservation_id=r.id),0) verse
 FROM reservation r JOIN client c ON c.id=r.client_id JOIN chambre h ON h.id=r.chambre_id
 LEFT JOIN sejour s ON s.reservation_id=r.id LEFT JOIN facture f ON f.sejour_id=s.id;
CREATE VIEW parc AS
 SELECT h.*,c.nom categorie,c.capacite,coalesce(t.prix_nuit,c.prix_base) prix,
 CASE WHEN EXISTS(SELECT 1 FROM reservation r WHERE r.chambre_id=h.id AND r.statut='EN_COURS') THEN 'Occupée'
 WHEN EXISTS(SELECT 1 FROM maintenance m WHERE m.chambre_id=h.id AND CURRENT_DATE>=m.date_debut AND CURRENT_DATE<m.date_fin) THEN 'En maintenance'
 WHEN h.etat='NETTOYAGE' THEN 'En nettoyage'
 WHEN EXISTS(SELECT 1 FROM reservation r WHERE r.chambre_id=h.id AND r.statut IN ('EN_ATTENTE','CONFIRMEE') AND CURRENT_DATE>=r.date_arrivee AND CURRENT_DATE<r.date_depart) THEN 'Réservée'
 ELSE 'Disponible' END disponibilite
 FROM chambre h JOIN categorie_chambre c ON c.id=h.categorie_id
 LEFT JOIN tarif_saisonnier t ON t.categorie_id=c.id AND CURRENT_DATE>=t.date_debut AND CURRENT_DATE<t.date_fin;
```
