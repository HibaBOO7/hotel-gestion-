package com.example.hotel;

import com.example.hotel.model.Reservation;
import com.example.hotel.model.Nuitee;
import com.example.hotel.model.Facture;
import com.example.hotel.model.Ligne;
import com.example.hotel.exception.Refus;
import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;

import static com.example.hotel.enums.Statut.*;
import static com.example.hotel.service.Statistiques.*;

public class Scenarios {
    static void exiger(boolean ok){if(!ok)throw new AssertionError();}
    static void refuse(Runnable r){
        try{r.run();throw new AssertionError("Refus attendu");}
        catch(Refus attendu){exiger(!attendu.getMessage().startsWith("Accès MySQL"));}
    }
    static BigDecimal prix(String texte){return new BigDecimal(texte);}
    static void dates(){
        var j=LocalDate.of(2024,2,28);
        var r=new Reservation(1,1,j,j.plusDays(3),2);
        exiger(r.croise(j.plusDays(1),j.plusDays(4)));
        exiger(!r.croise(j.plusDays(3),j.plusDays(4)));
        exiger(!r.croise(j.minusDays(2),j));
        refuse(()->r.controler(1));r.controler(2);
        refuse(()->new Reservation(1,1,j,j,1));
    }
    static Ligne saison(LocalDate j,String p){
        var l=new Ligne();l.put("date_debut",j);l.put("date_fin",j.plusDays(1));l.put("prix_nuit",prix(p));return l;
    }
    static void tarifs(){
        var j=LocalDate.of(2024,2,28);
        var r=new Reservation(1,1,j,j.plusDays(3),2);
        var n=Nuitee.calculer(r,prix("100"),List.of(saison(j,"200"),saison(j.plusDays(1),"250")));
        exiger(n.size()==3 && n.getLast().prix().intValue()==100);
        exiger(n.stream().mapToInt(x->x.prix().intValue()).sum()==550);
    }
    static void facture(){
        var service=Facture.prestation(prix("15.50"),3);
        exiger(service.equals(prix("46.50")));
        var f=new Facture(prix("550"),service,prix("10"),prix("200"));
        exiger(f.total().equals(prix("656.15")) && f.reste().equals(prix("456.15")));
        f.valider(f.reste());refuse(()->f.valider(prix("457")));refuse(()->f.valider(prix("-2")));
        exiger(f.statut().equals("PARTIELLEMENT_PAYEE"));
    }
    static void occupation(){
        var j=LocalDate.of(2024,2,1);
        var mois=j.datesUntil(j.plusMonths(1)).map(d->new Jour(d,d.equals(j)?1:2,1,1,BigDecimal.ZERO)).toList();
        exiger(Math.abs(taux(mois,false)-2900.0/57)<0.0001);
        exiger(taux(List.of(),false)==0);
    }
    static void transitions(){
        exiger(CONFIRMEE.accepte(EN_COURS) && EN_COURS.accepte(TERMINEE));
        exiger(!ANNULEE.accepte(EN_COURS) && !EN_ATTENTE.accepte(EN_COURS));
        exiger(!TERMINEE.accepte(TERMINEE) && !EN_COURS.accepte(EN_COURS));
    }
    public static void main(String[] args){
        dates();tarifs();facture();occupation();transitions();System.out.println("5 groupes de règles validés");
    }
}
