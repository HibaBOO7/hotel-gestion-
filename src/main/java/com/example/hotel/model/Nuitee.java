package com.example.hotel.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record Nuitee(LocalDate jour,BigDecimal prix,String saison){
    public static List<Nuitee> calculer(Reservation r,BigDecimal base,List<Ligne> tarifs){
        return r.arrivee().datesUntil(r.depart()).map(j->{
            for(Ligne t:tarifs)
                if(!j.isBefore(t.date("date_debut")) && j.isBefore(t.date("date_fin")))
                    return new Nuitee(j,t.montant("prix_nuit"),t.texte("nom_saison"));
            return new Nuitee(j,base,"Base");
        }).toList();
    }
}
