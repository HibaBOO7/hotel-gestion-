# Analyse des besoins
La réception doit trouver une chambre disponible pour chaque nuit du séjour et annoncer un prix avant de confirmer. Une seconde vente peut intervenir pendant la consultation du devis. Hôtélia reprend donc le calcul dans une transaction et vérifie les disponibilités avant toute écriture.

La direction configure les catégories, les tarifs et les comptes. Le tableau de bord distingue les périodes réservées des séjours réels. La maintenance réduit le nombre de nuitées offertes.

L’interface Tkinter délègue les contrôles et transactions à la classe Hotel. Les vues MySQL parc et dossier alimentent les listes et les rapports. Les prix enregistrés avec chaque nuitée et prestation préservent les factures après modification du catalogue.
