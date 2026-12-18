package com.example.hotel.exception;

public class Refus extends RuntimeException {
    public Refus(String message){super(message);}
    public static void verifier(boolean ok,String message){if(!ok) throw new Refus(message);}
}
