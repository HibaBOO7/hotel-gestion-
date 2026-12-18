CREATE DATABASE hotel_management CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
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

USE hotel_management;
SET NAMES utf8mb4;
START TRANSACTION;
SET @h='$2a$10$oaxVIU5Rd4o1MdS9I41VLeeFsWU6PuNp0Ist9P3VcIzpj3Og8zKOC';
INSERT INTO utilisateur(nom,prenom,email,mot_de_passe,role) VALUES
('Benali','Amine','admin@hotelia.ma',@h,'ADMINISTRATEUR'),
('Idrissi','Salma','direction@hotelia.ma',@h,'ADMINISTRATEUR'),
('Alaoui','Mehdi','accueil@hotelia.ma',@h,'RECEPTIONNISTE'),
('Amrani','Ghita','soir@hotelia.ma',@h,'RECEPTIONNISTE'),
('Bennani','Yassine','matin@hotelia.ma',@h,'RECEPTIONNISTE');
INSERT INTO client(cin_passeport,nom,prenom,telephone,email,adresse,nationalite) VALUES
('AB120000','Benali','Amine','0600000010','amine@example.org','1 rue des Orangers, Rabat','Marocaine'),
('AB120001','Idrissi','Salma','0600000011','salma@example.org','2 rue des Orangers, Casa','Marocaine'),
('AB120002','Alaoui','Mehdi','0600000012','mehdi@example.org','3 rue des Orangers, Meknès','Marocaine'),
('AB120003','Amrani','Ghita','0600000013','ghita@example.org','4 rue des Orangers, Fès','Marocaine'),
('AB120004','Bennani','Yassine','0600000014','yassine@example.org','5 rue des Orangers, Tanger','Marocaine'),
('AB120005','Rami','Imane','0600000015','imane@example.org','6 rue des Orangers, Rabat','Marocaine'),
('AB120006','Chraibi','Omar','0600000016','omar@example.org','7 rue des Orangers, Casa','Marocaine'),
('AB120007','Ouazzani','Lina','0600000017','lina@example.org','8 rue des Orangers, Meknès','Marocaine'),
('AB120008','Tazi','Nabil','0600000018','nabil@example.org','9 rue des Orangers, Fès','Marocaine'),
('AB120009','Filali','Sara','0600000019','sara@example.org','10 rue des Orangers, Tanger','Marocaine'),
('AB120010','Elmansouri','Karim','0600000020','karim@example.org','11 rue des Orangers, Rabat','Marocaine'),
('AB120011','Lahlou','Fatima','0600000021','fatima@example.org','12 rue des Orangers, Casa','Marocaine'),
('AB120012','Saidi','Anas','0600000022','anas@example.org','13 rue des Orangers, Meknès','Marocaine'),
('AB120013','Kadiri','Kenza','0600000023','kenza@example.org','14 rue des Orangers, Fès','Marocaine'),
('AB120014','Berrada','Rachid','0600000024','rachid@example.org','15 rue des Orangers, Tanger','Marocaine'),
('AB120015','Ziani','Amal','0600000025','amal@example.org','16 rue des Orangers, Rabat','Marocaine'),
('AB120016','Kabbaj','Hamza','0600000026','hamza@example.org','17 rue des Orangers, Casa','Marocaine'),
('AB120017','Alami','Yasmina','0600000027','yasmina@example.org','18 rue des Orangers, Meknès','Marocaine'),
('AB120018','Sabri','Hicham','0600000028','hicham@example.org','19 rue des Orangers, Fès','Marocaine'),
('AB120019','Belkadi','Meryem','0600000029','meryem@example.org','20 rue des Orangers, Tanger','Marocaine'),
('AB120020','Lamrani','Adil','0600000030','adil@example.org','21 rue des Orangers, Rabat','Marocaine'),
('AB120021','Aziz','Soukaina','0600000031','soukaina@example.org','22 rue des Orangers, Casa','Marocaine'),
('AB120022','Elhaj','Ismail','0600000032','ismail@example.org','23 rue des Orangers, Meknès','Marocaine'),
('AB120023','Mansouri','Nora','0600000033','nora@example.org','24 rue des Orangers, Fès','Marocaine'),
('AB120024','Bahri','Ayoub','0600000034','ayoub@example.org','25 rue des Orangers, Tanger','Marocaine'),
('AB120025','Drissi','Nadia','0600000035','nadia@example.org','26 rue des Orangers, Rabat','Marocaine'),
('AB120026','Mouline','Zakaria','0600000036','zakaria@example.org','27 rue des Orangers, Casa','Marocaine'),
('AB120027','Chakir','Leila','0600000037','leila@example.org','28 rue des Orangers, Meknès','Marocaine'),
('AB120028','Amine','Reda','0600000038','reda@example.org','29 rue des Orangers, Fès','Marocaine'),
('AB120029','Hilali','Houda','0600000039','houda@example.org','30 rue des Orangers, Tanger','Marocaine');
INSERT INTO categorie_chambre VALUES
(1,'Standard','Vue patio',2,450,'Wi-Fi, douche'),
(2,'Double','Deux lits',2,650,'Bureau, TV'),
(3,'Deluxe','Vue jardin',3,900,'Balcon, minibar'),
(4,'Suite','Salon privé',4,1450,'Terrasse, baignoire'),
(5,'Suite Présidentielle','Dernier étage',6,3200,'Salon, jacuzzi');
INSERT INTO chambre SELECT id,100*ceil(id/10)+1+mod(id-1,10),ceil(id/10),CURRENT_DATE-INTERVAL 2 YEAR,if(id=29,'NETTOYAGE','PRETE'),if(id<=28,1+mod(id-1,4),5) FROM client;
INSERT INTO maintenance VALUES(1,30,CURRENT_DATE-INTERVAL 3 DAY,CURRENT_DATE+INTERVAL 5 DAY,'Peinture');
INSERT INTO tarif_saisonnier SELECT id,id,'Haute saison',CURRENT_DATE+INTERVAL 2 DAY,CURRENT_DATE+INTERVAL 32 DAY,prix_base*1.25 FROM categorie_chambre;
INSERT INTO service(nom,categorie,prix_unitaire) VALUES
('Petit-déjeuner','RESTAURANT',75),
('Déjeuner','RESTAURANT',150),
('Dîner','RESTAURANT',200),
('Service en chambre','RESTAURANT',60),
('Boissons','RESTAURANT',25),
('Massage','SPA',350),
('Hammam','SPA',190),
('Sauna','SPA',120),
('Lavage','BLANCHISSERIE',50),
('Repassage','BLANCHISSERIE',35),
('Nettoyage à sec','BLANCHISSERIE',80),
('Transport aéroport','AUTRES',250),
('Lit supplémentaire','AUTRES',180),
('Minibar','AUTRES',55),
('Excursion','AUTRES',400);
INSERT INTO reservation(id,reference,client_id,chambre_id,date_reservation,date_arrivee,date_depart,nombre_personnes,statut,taxe,devise)
SELECT i,concat('R-',1000+i),1+mod(i+3,30),ch,CURRENT_DATE-INTERVAL if(i BETWEEN 41 AND 45,0,25) DAY,
CURRENT_DATE+INTERVAL debut DAY,CURRENT_DATE+INTERVAL (debut+3) DAY,2,
CASE WHEN i<=30 THEN 'TERMINEE' WHEN i<=40 THEN 'EN_COURS' WHEN i>58 THEN 'ANNULEE' WHEN i>55 THEN 'EN_ATTENTE' ELSE 'CONFIRMEE' END,10,'MAD'
FROM (SELECT i,1+mod(i-1,30) ch,CASE WHEN i<=30 THEN -6-mod(i,10) WHEN i<=33 THEN -3 WHEN i<=40 THEN -1 WHEN i<=45 THEN 0 ELSE 1+mod(i,8) END debut
FROM (SELECT id i FROM client UNION ALL SELECT id+30 FROM client) a) b;
INSERT INTO nuitee
SELECT r.id,date_add(r.date_arrivee,INTERVAL d DAY),ifnull(t.prix_nuit,c.prix_base),ifnull(t.nom_saison,'Base')
FROM reservation r JOIN chambre h ON h.id=r.chambre_id JOIN categorie_chambre c ON c.id=h.categorie_id
CROSS JOIN (SELECT 0 d UNION ALL SELECT 1 UNION ALL SELECT 2) jours
LEFT JOIN tarif_saisonnier t ON t.categorie_id=c.id AND r.date_arrivee+INTERVAL d DAY>=t.date_debut AND r.date_arrivee+INTERVAL d DAY<t.date_fin;
INSERT INTO sejour SELECT id,id,date_arrivee+INTERVAL 14 HOUR,if(id<=30,date_depart+INTERVAL 10 HOUR,NULL),if(id<=30,'TERMINE','EN_COURS') FROM reservation WHERE id<=40;
INSERT INTO consommation(sejour_id,service_id,quantite,prix_unitaire_applique,date_consommation,libelle)
SELECT s.id,v.id,2,v.prix_unitaire,s.date_checkin+INTERVAL 2 HOUR,v.nom FROM sejour s JOIN service v ON v.id=1+mod(s.id,15);
INSERT INTO facture
SELECT id,concat('F-',1000+id),id,date_checkout,nuits,prestations,round((nuits+prestations)*0.1,2),round((nuits+prestations)*1.1,2),
if(mod(id,5)=0,'PARTIELLEMENT_PAYEE','PAYEE'),'Hôtelia | 12 avenue des Roses, Marrakech | +212 524 000 000',client,numero FROM dossier WHERE id<=30;
INSERT INTO paiement(reservation_id,facture_id,montant,date_paiement,type_paiement,mode_paiement,reference)
SELECT id,id,if(mod(id,5)=0,500,montant_total),date_facture,if(mod(id,5)=0,'PARTIEL','SOLDE'),'CARTE',concat('P-',id) FROM facture;
INSERT INTO paiement(reservation_id,montant,date_paiement,type_paiement,mode_paiement,reference)
SELECT id,300,date_reservation,'ACOMPTE','VIREMENT',concat('P-',id) FROM reservation WHERE id BETWEEN 31 AND 45;
COMMIT;

SELECT (SELECT COUNT(*) FROM reservation) AS reservations, (SELECT COUNT(*) FROM parc) AS chambres, (SELECT COUNT(*) FROM facture) AS factures;