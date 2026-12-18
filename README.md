# Hôtélia pour Windows · Python

Ouvrir Lancer-Hotelia.cmd. Ce poste utilise déjà un environnement local .venv.
Sur un autre poste, installer Python 3.10 ou plus récent avec Tcl/Tk, puis exécuter Installer-Python.cmd.

## Connexion
- Premier champ : mot de passe MySQL de hotelia@localhost, base hotel_management sur le port 3306. Le programme ne conserve pas ce mot de passe sur disque.
- Deuxième et troisième champs : compte applicatif. Pour la démonstration, admin@hotelia.ma ou accueil@hotelia.ma avec Hotelia!2026.
- L'option de mémorisation enregistre uniquement le courriel dans .hotelia-email dans le dossier personnel.
- Si MySQL refuse le compte, utiliser Users and Privileges dans Workbench pour modifier le mot de passe de hotelia@localhost. Les droits nécessaires sur hotel_management sont SELECT, INSERT, UPDATE et DELETE.
- Sur une base déjà installée, ne pas relancer les scripts SQL. Pour une installation vierge uniquement, exécuter database/schema.sql puis database/seed.sql dans MySQL 8 et créer le compte décrit ci-dessus.
- Les données et identifiants fournis servent à une démonstration. Avant un usage réel, remplacer les comptes et données de test.

## Utilisation
Dans Réservations, saisir les dates au format AAAA-MM-JJ puis choisir une chambre et confirmer le devis. Sélectionner une ligne pour les opérations. Le départ crée une facture et met la chambre en nettoyage. Les paiements et remboursements sont des écritures locales sans transfert bancaire.
Dans Factures, sélectionner une ligne pour exporter le PDF. L'impression nécessite un lecteur PDF Windows avec la commande Imprimer et une imprimante configurée. L'impression génère une copie dans le dossier temporaire Windows.

## Tests
Depuis PowerShell à la racine du projet, lancer
```powershell
.\.venv\Scripts\python.exe hotelia_python\test_hotel.py
```
Le test utilise une instance MySQL 8 temporaire sur un port local aléatoire et supprime son propre répertoire à la fin. Si nécessaire, définir MYSQLD avec le chemin de mysqld.exe. Ne pas utiliser le mode Python -O qui désactive les assertions.


## Structure
- [Application](hotelia_python/app.py), [interface](hotelia_python/design.py) et [rapports](hotelia_python/reports.py)
- [Gestion hôtelière et transactions MySQL](hotelia_python/hotel.py)
- [Guide de réception](docs/guide-utilisation.md), [rapport](docs/rapport-projet.md), [tests](docs/tests.md)
