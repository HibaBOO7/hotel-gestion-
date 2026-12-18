package com.example.hotel.enums;

public enum Statut {
    EN_ATTENTE, CONFIRMEE, ANNULEE, EN_COURS, TERMINEE;
    public boolean accepte(Statut suite){
        return switch(this){
            case EN_ATTENTE -> suite==CONFIRMEE || suite==ANNULEE;
            case CONFIRMEE -> suite==EN_COURS || suite==ANNULEE;
            case EN_COURS -> suite==TERMINEE;
            default -> false;
        };
    }
}
