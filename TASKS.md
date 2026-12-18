# Plan de réalisation — Hôtelia
Chaque case concerne la réalisation. Les résultats des essais sont consignés séparément.

- [x] 01 Étudier la référence et définir les couches
- [x] 02 Modéliser les données et les contraintes Merise
- [x] 03 Préparer Maven et le démarrage
- [x] 04 Construire les modèles, l'accès JDBC et les règles
- [x] 05 Sécuriser la session et la navigation
- [x] 06 Calculer et afficher les indicateurs
- [x] 07 Gérer les fiches et les chambres
- [x] 08 Réserver, modifier et planifier
- [x] 09 Traiter les séjours et les prestations
- [x] 10 Facturer, encaisser et imprimer
- [ ] 11 Compiler, exécuter les tests et corriger
- [x] 12 Documenter et vérifier les fichiers livrés

## Recette de la phase 11
- [x] Compiler les couches métier avec javac et lancer cinq groupes de règles
- [x] Importer le schéma et les données sur MySQL 8 isolé
- [x] Exécuter le parcours transactionnel et les ventes simultanées avec adaptateur de test
- [x] Comparer les 55 fichiers de référence aux empreintes GitHub
- [x] Contrôler le XML, les inclusions et les noms des actions
- [ ] Compiler le projet complet avec Maven, puis exécuter JUnit et Connector/J
- [ ] Exécuter l’interface aux deux résolutions, générer et imprimer un PDF

Le réseau a bloqué le téléchargement de Maven. Consulter [le protocole](docs/tests.md).
