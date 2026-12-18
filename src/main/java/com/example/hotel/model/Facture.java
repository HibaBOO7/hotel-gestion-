package com.example.hotel.model;

import java.math.*;
import static com.example.hotel.exception.Refus.verifier;

public record Facture(BigDecimal nuits,BigDecimal services,BigDecimal taux,BigDecimal verse){
    public static Facture de(Ligne r){
        return new Facture(r.montant("nuits"),r.montant("prestations"),r.montant("taxe"),r.montant("verse"));
    }
    public static BigDecimal prestation(BigDecimal prix,int q){
        verifier(q>0,"Quantité strictement positive requise.");
        return prix.multiply(BigDecimal.valueOf(q));
    }
    public BigDecimal ht(){return nuits.add(services);}
    public BigDecimal taxes(){return ht().multiply(taux).movePointLeft(2).setScale(2,RoundingMode.HALF_UP);}
    public BigDecimal total(){return ht().add(taxes());}
    public BigDecimal reste(){return total().subtract(verse);}
    public void valider(BigDecimal somme){
        verifier(somme.signum()>0 && somme.scale()<=2 && somme.compareTo(reste())<=0,"Montant invalide ou supérieur au reste dû.");
    }
    public String statut(){return reste().signum()==0?"PAYEE":verse.signum()>0?"PARTIELLEMENT_PAYEE":"NON_PAYEE";}
}
