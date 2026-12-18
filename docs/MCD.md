# Modèle conceptuel
Chaque lien se lit du parent vers ses occurrences. Un séjour appartient à une seule réservation. La consommation est un événement répétable portant quantité, prix appliqué, libellé et instant. L'utilisateur et les paramètres sont indépendants des dossiers.
```mermaid
erDiagram
    categorie_chambre ||--o{ chambre : categorie
    chambre ||--o{ maintenance : chambre
    categorie_chambre ||--o{ tarif_saisonnier : categorie
    client ||--o{ reservation : client
    chambre ||--o{ reservation : chambre
    reservation ||--|{ nuitee : reservation
    reservation ||--o| sejour : reservation
    sejour ||--o{ consommation : sejour
    service ||--o{ consommation : service
    sejour ||--o| facture : sejour
    reservation ||--o{ paiement : reservation
    facture |o--o{ paiement : facture
    utilisateur {
        int id
        string role
    }
    parametre {
        int id
        string devise
    }
    consommation {
        int quantite
        decimal prix_unitaire_applique
        datetime date_consommation
    }
```
Les nuitées dépendent de la réservation et du jour. Un paiement peut précéder la facture. Une chambre dépend d'une catégorie et peut connaître plusieurs périodes de maintenance.
