package com.example.hotel.service;

import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
public record Statistiques(Session session){
    public record Jour(LocalDate date,int offre,int occupe,int prevu,BigDecimal ventes){}
    public static double taux(List<Jour> jours,boolean projection){
        int offre=jours.stream().mapToInt(Jour::offre).sum();
        return offre==0?0:100.0*jours.stream().mapToInt(j->projection?j.prevu:j.occupe).sum()/offre;
    }
    public List<Jour> mois(YearMonth mois){
        return session.agir(true,false,d->{
            var debut=mois.atDay(1);
            var fin=debut.plusMonths(1);
            var lignes=d.lire("""
                WITH RECURSIVE calendrier AS (
                  SELECT CAST(? AS DATE) j UNION ALL SELECT j+INTERVAL 1 DAY FROM calendrier WHERE j+INTERVAL 1 DAY<?
                )
                SELECT j,
                  (SELECT count(*) FROM chambre h WHERE h.mise_en_service<=j AND NOT EXISTS
                    (SELECT 1 FROM maintenance m WHERE m.chambre_id=h.id AND m.date_debut<=j AND m.date_fin>j)) offre,
                  (SELECT count(DISTINCT r.chambre_id) FROM sejour s JOIN reservation r ON r.id=s.reservation_id
                    WHERE date(s.date_checkin)<=j AND j<coalesce(date(s.date_checkout),CURRENT_DATE)
                    AND r.statut IN ('EN_COURS','TERMINEE') AND NOT EXISTS
                    (SELECT 1 FROM maintenance m WHERE m.chambre_id=r.chambre_id AND m.date_debut<=j AND m.date_fin>j)) occupe,
                  (SELECT count(DISTINCT chambre_id) FROM reservation WHERE statut<>'ANNULEE' AND date_arrivee<=j AND date_depart>j) prevu,
                  (SELECT coalesce(sum(f.montant_total),0) FROM facture f JOIN sejour s ON s.id=f.sejour_id
                    JOIN reservation r ON r.id=s.reservation_id JOIN parametre p ON p.devise=r.devise WHERE date(f.date_facture)=j) ventes
                FROM calendrier ORDER BY j
                """,debut,fin);
            return lignes.stream().map(l->new Jour(l.date("j"),l.entier("offre"),l.entier("occupe"),l.entier("prevu"),l.montant("ventes"))).toList();
        });
    }
}
