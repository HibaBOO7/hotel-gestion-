# [Version Python par défaut](README-Python.md)

Ouvrir Lancer-Hotelia.cmd. Pour la version Java ci-dessous, utiliser Lancer-Hotelia-Java.cmd et Installer-Hotelia-Java.cmd.

# Hôtelia — Système de gestion hôtelière
Sujet 3 • Application de bureau en français pour la réception et la direction d’un établissement hôtelier au Maroc.

Hôtelia réunit les clients, chambres, tarifs de saison, réservations, séjours, prestations, encaissements et factures. Le tableau de bord sépare l’occupation réelle des nuitées réservées. Le planning et la recherche tiennent compte des périodes de maintenance.

## Prérequis Windows
- Installer un JDK 21 complet en 64 bits. Définir JAVA_HOME sur son dossier racine et ajouter son répertoire bin au Path.
- Installer MySQL Server 8.0.16 ou ultérieur dans la série 8, avec InnoDB, et MySQL Workbench. Démarrer le service MySQL80. Aligner les horloges et fuseaux du poste et du serveur.
- Autoriser l’accès à Maven Central lors du premier lancement. Le Wrapper télécharge Maven 3.8.5. Les dépendances incluent JavaFX 21.0.6, Connector/J 8.4, Ikonli, PDFBox, jBCrypt et JUnit 5. JavaFX est fourni par Maven.
- Utiliser une session Windows graphique pour les tests JavaFX. Fermer l'application avant un nettoyage Maven.

Ouvrir PowerShell dans le dossier qui contient ce README et le pom.xml de Hôtelia.

```powershell
java -version
javac -version
.\mvnw.cmd -v
```

## Installation des données
1. Dans Workbench, ouvrir une connexion d’administration à localhost, port 3306.
2. Sur une installation vierge, ouvrir puis exécuter entièrement [database/schema.sql](database/schema.sql) avec le bouton éclair. La base hotel_management est créée. Le script ne supprime aucune base.
3. Ouvrir et exécuter une seule fois [database/seed.sql](database/seed.sql). Les identifiants de démonstration supposent des tables vierges. Les dates sont relatives au jour d’importation. Le jeu de données est destiné à une démonstration.
4. Créer un compte local dédié dans Administration → Users and Privileges. Choisir le nom hotelia, limiter l’hôte à localhost et définir un mot de passe personnel. Dans Schema Privileges, accorder SELECT, INSERT, UPDATE et DELETE sur hotel_management. Le compte de l’application n’a pas besoin de droits de création de tables.
5. Contrôler l’importation dans Workbench.

```sql
USE hotel_management;
SELECT COUNT(*) FROM reservation;
SELECT disponibilite,COUNT(*) FROM parc GROUP BY disponibilite;
SELECT COUNT(*) FROM facture;
```

Attendu juste après importation : 60 réservations, 30 chambres et 30 factures.

## Paramétrage et lancement
Dans PowerShell, dans le même terminal que celui qui lancera Maven, saisir le secret MySQL à l'invite. Il reste dans l'environnement du processus pendant la session. Ne jamais le placer dans le dépôt.

```powershell
$env:HOTEL_URL = 'jdbc:mysql://localhost:3306/hotel_management?connectTimeout=4000&socketTimeout=15000'
$env:HOTEL_USER = 'hotelia'
$env:HOTEL_PASSWORD = (Get-Credential -UserName 'hotelia' -Message 'Accès MySQL local').GetNetworkCredential().Password
.\mvnw.cmd clean test
.\mvnw.cmd clean javafx:run
```

Dans cmd.exe, avec ces variables déjà définies, la commande est `mvnw.cmd clean javafx:run`. Pour effacer le secret dans PowerShell à la fin, exécuter `Remove-Item Env:HOTEL_PASSWORD`. Ne pas confondre l’utilisateur technique MySQL et les comptes applicatifs.

## Comptes de démonstration
Le mot de passe commun est **Hotelia!2026**. Seule l’empreinte BCrypt est enregistrée en base.

Profil | Courriels
---|---
Administration | admin@hotelia.ma, direction@hotelia.ma
Réception | accueil@hotelia.ma, matin@hotelia.ma, soir@hotelia.ma

Changer les mots de passe et retirer les données fictives avant tout usage réel. La taxe de 10 % est un exemple pédagogique. La devise et le taux sont réglables dans Paramètres.

## IntelliJ IDEA
Ouvrir le pom.xml racine comme projet Maven. Sélectionner le SDK 21 pour le projet, l’importateur et le lanceur Maven. Choisir le Wrapper du projet. Recharger les dépendances. Créer une configuration Maven avec le répertoire racine, les objectifs `clean javafx:run` et les trois variables ci-dessus. Éviter de partager la configuration contenant le mot de passe. La classe Launcher démarre Main sans descripteur modulaire. Les fichiers FXML peuvent être ouverts dans Scene Builder 21.

## Organisation
```text
.mvn/wrapper/                   Distribution Maven
database/                       Schéma et démonstration
docs/                           Merise, guide et rapport
src/main/java/com/example/hotel/
  Main.java, Launcher.java      Démarrage
  controller/                   Navigation, formulaires, graphiques
  model/, enums/                Objets métier et états
  dao/, config/                 Requêtes, connexions et transactions
  service/                      Autorisations, ventes et indicateurs
  util/, exception/             Formats, PDF et refus métier
src/main/resources/com/example/hotel/
  views/, styles/, icons/, config/
src/test/java/com/example/hotel/ Contrôles unitaires et parcours
reference-project/              Projet étudié, hors compilation
```

## Tests et dépannage
- ` .\mvnw.cmd clean compile` compile les sources principales. ` .\mvnw.cmd test` exécute les règles et le chargement graphique. Le test MySQL est conditionnel. Voir [protocole et résultats](docs/tests.md).
- En cas de JAVA_HOME invalide, vérifier que le dossier contient bin\javac.exe. Si le Wrapper ne peut écrire dans son cache, définir `$env:MAVEN_USER_HOME = "$HOME\.m2"` dans un répertoire accessible.
- Une erreur UnknownHostException au premier téléchargement signale un problème de DNS, d'accès réseau ou de proxy. Vérifier l'accès à repo.maven.apache.org avant de relancer.
- Pour les codes MySQL 1045 ou 1049, contrôler les variables du processus, les droits, le nom de base et le port. Pour un échec de connexion, vérifier MySQL80 dans services.msc. Ne pas désactiver TLS pour contourner un problème de certificat.
- Si le projet de stationnement s’ouvre, sélectionner le pom.xml du répertoire parent. Pour une erreur de composants JavaFX manquants, exécuter l’objectif javafx:run.
- Si un départ a réussi mais que l’impression échoue, rouvrir la facture dans Factures. Éviter de saisir un second règlement.

Lire le [guide](docs/guide-utilisation.md), le [rapport](docs/rapport-projet.md) et les [règles](docs/regles-gestion.md).

