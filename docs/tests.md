# Recette Python
Depuis la racine dans PowerShell, après installation, exécuter les deux commandes suivantes.

```powershell
.\.venv\Scripts\python.exe hotelia_python\check_layout.py
.\.venv\Scripts\python.exe hotelia_python\test_hotel.py
```

Le premier contrôle vérifie les dimensions de connexion, les boutons, le tri et la navigation. Le second initialise une instance temporaire de MySQL 8 sur la boucle locale et importe le schéma et les données de démonstration. Il vérifie les droits, les réservations simultanées, les tarifs, la maintenance, les paiements, les prestations, les écrans et l’export PDF.

Le test ne valide ni les identifiants de la base locale existante ni le pilote d’impression. Pour ces vérifications, utiliser le lanceur et une facture autorisée.
