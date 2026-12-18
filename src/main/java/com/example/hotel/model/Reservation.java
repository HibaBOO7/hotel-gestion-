package com.example.hotel.model;

import java.time.LocalDate;
import static com.example.hotel.exception.Refus.verifier;

public record Reservation(int chambre,int client,LocalDate arrivee,LocalDate depart,int personnes){
    public Reservation {
        verifier(arrivee!=null && depart!=null && depart.isAfter(arrivee),"Vérifiez les dates du séjour.");
        verifier(personnes>0,"Nombre de personnes invalide.");
    }
    public void controler(int capacite){verifier(personnes<=capacite,"Capacité insuffisante.");}
    public boolean croise(LocalDate debut,LocalDate fin){
        return arrivee.isBefore(fin) && depart.isAfter(debut);
    }
}
