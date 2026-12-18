package com.example.hotel;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.concurrent.*;
import com.example.hotel.model.Reservation;
import com.example.hotel.service.Accueil;
import com.example.hotel.service.Session;
import com.example.hotel.enums.Statut;
import com.example.hotel.exception.Refus;

public class Concurrence {
    public static void main(String[] args) throws Exception {
        var s=Session.connecter("admin@hotelia.ma","Hotelia!2026");
        var a=new Accueil(s);
        var j=LocalDate.now().plusDays(60);
        var r=new Reservation(1,1,j,j.plusDays(2),2);
        var devis=a.estimer(r,0);
        var depart=new CyclicBarrier(2);
        Callable<Integer> achat=()->{
            depart.await(10,TimeUnit.SECONDS);
            try{
                return a.reserver(0,r,Statut.CONFIRMEE,"Concurrence",BigDecimal.ZERO,"CARTE",devis);
            }catch(Refus e){
                if(!e.getMessage().contains("indisponible"))throw e;
                return 0;
            }
        };
        try(var pool=Executors.newFixedThreadPool(2)){
            var premier=pool.submit(achat);
            var second=pool.submit(achat);
            int x=premier.get(30,TimeUnit.SECONDS),y=second.get(30,TimeUnit.SECONDS);
            Scenarios.exiger((x==0)!=(y==0));
            a.annuler(x+y,"CARTE");
        }
        System.out.println("Concurrence validée : une seule vente sur deux demandes");
    }
}
