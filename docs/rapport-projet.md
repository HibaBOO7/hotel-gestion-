# Hôtelia — Système de gestion hôtelière
**Sujet 3 • Réservations, séjours et services**

## Introduction générale
Un établissement vend des nuitées, accueille des personnes et fournit des prestations au cours de leur séjour. Ces événements suivent des calendriers différents. Une avance peut être reçue avant l’arrivée et une facture peut rester partiellement réglée après le départ. Hôtelia organise ces informations dans une application de bureau et une base relationnelle commune.

## Contexte et problématique
À la réception, deux agents peuvent proposer la même chambre au même moment. Un tarif peut aussi changer entre la réservation et le départ. Comment garantir une seule vente pour une chambre et une nuit, conserver le montant annoncé et calculer le revenu et l’occupation à partir d’événements vérifiables ?

## Objectifs
L’application doit raccourcir la recherche de disponibilité, tracer les opérations financières et permettre à la direction d’expliquer les écarts entre prévisions et fréquentation. L’étude préalable de [PMS](analyse.md) a permis de retenir un découpage JavaFX, services et DAO, puis de l’adapter au domaine hôtelier.

## Cahier des charges
### Besoins fonctionnels
La réception tient le fichier des voyageurs, estime un séjour, bloque une chambre, perçoit les avances et suit les prestations. Elle vérifie l’identité du voyageur à l’arrivée et présente une note détaillée au départ. La direction configure l’établissement, les tarifs, le parc, les comptes et les indicateurs mensuels.

### Besoins non fonctionnels
Le poste cible fonctionne sous Windows. Les formulaires sont en français et les dates affichées au format jour/mois/année. Les écritures interdépendantes sont atomiques. Les données monétaires associent DECIMAL et BigDecimal. Les mots de passe sont hachés et l’accès au serveur est configuré hors du code. La vérification visuelle sur les deux résolutions reste une étape de recette.

## Règles de gestion
Le séjour de deux nuits du 30 avril au 2 mai utilise le 30 avril et le 1er mai. La chambre peut être revendue à partir du 2 mai. Le contrôle porte à la fois sur la catégorie, les dates, les travaux prévus et les réservations actives. Les [règles détaillées](regles-gestion.md) décrivent aussi les départs décalés et le report de solde.

## Dictionnaire de données
Le [dictionnaire complet](dictionnaire-donnees.md) spécifie chaque attribut, sa taille et sa nullabilité. La référence est l’identifiant présenté au voyageur. La clé technique entière sert aux jointures. Le numéro de chambre est une chaîne pour accepter un suffixe. La date de nuitée représente une journée civile et les opérations sont horodatées.

## Modélisation Merise
### MCD
Le [diagramme conceptuel](MCD.md) sépare une classe de confort de ses chambres physiques. Une réservation associe un client et une chambre. Le séjour existe à l’arrivée. La consommation relie le séjour au service en portant l’instant, la quantité et le prix. Un même service peut ainsi être consommé plusieurs fois.

### MLD
Dans le [schéma logique](MLD.md), les associations de type un à plusieurs introduisent la clé étrangère du parent. L’unicité de reservation_id dans sejour puis de sejour_id dans facture traduit la cardinalité maximale de un. La clé de nuitee associe le dossier au jour. La facture facultative du paiement autorise les avances.

### MPD
Le [modèle physique](MPD.md) utilise MySQL 8 et ses contraintes de domaine. Les index des intervalles commencent par la chambre ou la catégorie. La vue dossier additionne séparément les nuitées, prestations et paiements pour éviter les produits cartésiens. Les montants et libellés historiques sont volontairement conservés, même lorsque le catalogue évolue.

## Architecture logicielle et technologies
```mermaid
flowchart LR
  A[FXML et CSS] --> B[Contrôleurs JavaFX]
  B --> C[Session et services]
  C --> D[Modèles et calculs]
  C --> E[DAO JDBC]
  E --> F[(MySQL 8)]
  B --> G[PDFBox]
```

Maven rassemble le JDK 21, JavaFX, Ikonli, jBCrypt, Connector/J, PDFBox et JUnit. Les contrôleurs mutualisent les champs de saisie et les tableaux. Les services contrôlent les droits avant les écritures. Le DAO lie les paramètres, parcourt les résultats et ferme les ressources. La couche Base choisit la validation ou l’annulation de la transaction.

## Réalisation
### Parcours de réservation
Après sélection d’une période, une requête exclut les chambres incompatibles. L’agent compare les prix par nuit. La confirmation reprend le calcul après verrouillage et refuse un prix devenu différent. Une réservation en attente immobilise aussi la chambre. Une annulation entraîne l’enregistrement d’une restitution si un acompte a été encaissé.

### Facturation
Pour deux nuits à 450 et 562,50 MAD et deux petits-déjeuners à 75 MAD, la base est 1 162,50 MAD. À 10 %, les taxes valent 116,25 MAD. Le total TTC est 1 278,75 MAD et un acompte de 300 MAD laisse 978,75 MAD. La clôture crée la facture et marque la chambre en nettoyage dans la même transaction. La production du PDF intervient après validation pour permettre une réédition en cas d’échec de l’imprimante.

### Tableau de bord
Le calendrier récursif construit chaque journée du mois. Une nuit du 31 janvier appartient à janvier même si le client repart en février. Pour 30 chambres en service sur 31 jours avec 10 nuits de travaux, l’offre est de 920 nuitées. Si 460 sont écoulées et occupées, le taux réel est de 50 %. Le prévisionnel repose sur les dates réservées.

## Scénarios de test
Les contrôles ciblent les limites de période, la capacité, les tarifs adjacents, le refus de deux achats concurrents et la stabilité des montants. Le scénario de dépassement du solde vérifie l’absence de facture résiduelle après annulation de la transaction. Le [compte rendu de recette](tests.md) distingue les contrôles exécutés et ceux à terminer sur le poste cible.

## Conclusion et perspectives
Les essais isolés confirment le comportement des règles et des transactions sur les données de démonstration. La livraison doit encore passer la recette avec les dépendances Maven et la pile graphique réelles. Une évolution pour plusieurs hôtels demanderait un cloisonnement par établissement et des verrous plus fins. La gestion des prolongations, la facturation multidevise et un journal d’audit nominatif sont trois prolongements possibles.
