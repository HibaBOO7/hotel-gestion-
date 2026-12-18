package com.example.hotel.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import com.example.hotel.enums.Statut;

/** Projection ordonnée des champs lus par JDBC. */
public class Ligne extends java.util.LinkedHashMap<String,Object> {
    public String texte(String cle){return get(cle)==null?"":get(cle).toString();}
    public int entier(String cle){return Integer.parseInt(texte(cle));}
    public int id(){return entier("id");}
    public LocalDate date(String cle){return LocalDate.parse(texte(cle).substring(0,10));}
    public BigDecimal montant(String cle){return new BigDecimal(texte(cle));}
    public Statut statut(){return Statut.valueOf(texte("statut"));}
    @Override public String toString(){return texte("libelle");}
}
