package com.example.hotel.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import com.example.hotel.exception.Refus;

public final class Format {
    public static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/uuuu");
    public static String afficher(Object x){
        if(x==null)return "";
        if(x instanceof LocalDate d)return DATE.format(d);
        if(x instanceof java.sql.Date d)return DATE.format(d.toLocalDate());
        if(x instanceof java.sql.Timestamp t)return afficher(t.toLocalDateTime());
        if(x instanceof LocalDateTime t)return t.format(DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm"));
        if(x instanceof Boolean b)return b?"Oui":"Non";
        return switch(x.toString()){
            case "EN_ATTENTE" -> "En attente";
            case "EN_COURS" -> "En cours";
            case "ANNULEE" -> "Annulée";
            case "CONFIRMEE" -> "Confirmée";
            case "TERMINEE" -> "Terminée";
            case "TERMINE" -> "Terminé";
            case "PRETE" -> "Prête";
            case "PAYEE" -> "Payée";
            case "NON_PAYEE" -> "Non payée";
            case "PARTIELLEMENT_PAYEE" -> "Partiellement payée";
            case "ESPECES" -> "Espèces";
            case "RECEPTIONNISTE" -> "Réceptionniste";
            default -> x.toString().replace('_',' ');
        };
    }
    public static BigDecimal argent(String s){
        try{return new BigDecimal(s.strip().replace(',','.')).setScale(2,java.math.RoundingMode.UNNECESSARY);}
        catch(Exception e){throw new Refus("Montant attendu avec deux décimales au maximum.");}
    }
    public static int entier(String s){
        try{return Integer.parseInt(s.strip());}
        catch(Exception e){throw new Refus("Saisissez un nombre entier.");}
    }
}
