# Recette et résultats

## Contrôles exécutés dans le poste de développement
- JDK 21.0.8, compilation directe avec javac du domaine, de la configuration, du DAO, des services, des formats et des scénarios hors interface. Le contrôle a utilisé temporairement les sources jBCrypt avec le nom de paquet de la dépendance.
- Exécution directe de Scenarios. Cinq groupes réussis sur les intervalles et capacités, les saisons et le nombre de nuits, les montants et le solde, l’occupation et les transitions.
- MySQL 8.0.46, instance temporaire indépendante avec réseau désactivé. Création et chargement du schéma et du jeu initial. Les 60 réservations, 30 chambres, 30 factures et les cinq états des chambres ont été constatés.
- Parcours et Concurrence exécutés via une adaptation temporaire de l’interface JDBC au client mysql en mémoire partagée. Cette adaptation transmet les instructions à une véritable instance MySQL dans une connexion par transaction. Elle n’est pas livrée avec le logiciel. Les contrôles ont couvert l’authentification, les restrictions, les listes, le client, les saisons, les travaux, la réservation et son changement, l’annulation, le remboursement, le séjour, la correction, les prix historiques, la clôture, le refus du trop-perçu, le solde et les statistiques. Une seule réservation acceptée sur deux demandes concurrentes. Zéro écart relevé entre les factures et leurs lignes.
- Lecture XML de pom.xml et des cinq FXML, comparaison des noms des actions et des champs déclarés avec les sources Java, présence des inclusions et contrôle des accolades CSS. Cela ne vérifie pas l’affichage.

## Vérifications restantes
La commande Maven a échoué lors du téléchargement de Maven, avec UnknownHostException pour repo.maven.apache.org. La compilation directe de l’ensemble nécessite également les bibliothèques absentes. La compilation intégrale, JUnit, Connector/J, le chargement réel avec FXMLLoader, Ikonli, le rendu CSS, la navigation, les PDF et l’impression n’ont pas été validés. Les scénarios lancés directement ne constituent pas un rapport Surefire.

Une deuxième tentative a échoué avec SocketException et Permission denied lors de la connexion. Aucun test Maven n’a démarré.

## Rejouer la recette sur Windows
Depuis la racine, avec les variables MySQL du README et un écran disponible, lancer la commande suivante.

```powershell
.\mvnw.cmd clean test
```

Le test graphique charge les cinq vues. Les tests de règles sont indépendants de la base. Pour intégrer MySQL et le PDF, préparer une **base jetable vierge** avec des copies du schéma et des données. Les commandes suivantes produisent les copies en UTF-8 sans changer les scripts originaux.

```powershell
New-Item -Type Directory -Force target/recette
foreach ($nom in 'schema','seed') {
    $sql = [IO.File]::ReadAllText("$PWD/database/$nom.sql")
    [IO.File]::WriteAllText("$PWD/target/recette/$nom.sql", $sql.Replace('hotel_management','hotel_management_test'))
}
```

Exécuter dans Workbench les deux copies de target/recette, schéma puis jeu de données. Accorder les mêmes droits de manipulation à l’utilisateur technique sur la base de test. Le test modifie les données et nécessite un jeu neuf à chaque exécution. Le lancer le jour de l’importation.

```powershell
$origine = $env:HOTEL_URL
try {
    $env:HOTEL_URL = 'jdbc:mysql://localhost:3306/hotel_management_test'
    $env:HOTEL_TEST = 'OUI'
    .\mvnw.cmd test
} finally {
    $env:HOTEL_URL = $origine
    Remove-Item Env:HOTEL_TEST -ErrorAction SilentlyContinue
}
```

Consulter target/surefire-reports puis lancer l’application. Tester les deux comptes du guide. Vérifier les menus, la navigation au clavier, les dialogues, les listes déroulantes et les graphiques à 1366 × 768 et 1920 × 1080. Comparer le solde du PDF à la note puis imprimer une page de test. Contrôler la persistance après déconnexion et redémarrage.
