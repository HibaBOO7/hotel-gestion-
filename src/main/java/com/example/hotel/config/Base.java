package com.example.hotel.config;

import java.sql.*;
import com.example.hotel.dao.HotelDao;
import com.example.hotel.exception.Refus;

public final class Base {
    public interface Operation<T>{T appliquer(HotelDao dao) throws SQLException;}
    public static <T> T transaction(Operation<T> action){
        var env=System.getenv();
        try(Connection c=DriverManager.getConnection(env.getOrDefault("HOTEL_URL",
            "jdbc:mysql://localhost:3306/hotel_management?connectTimeout=4000&socketTimeout=15000"),
            env.getOrDefault("HOTEL_USER","hotelia"),env.getOrDefault("HOTEL_PASSWORD",""))){
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try{
                T resultat=action.appliquer(new HotelDao(c));
                c.commit();
                return resultat;
            }catch(RuntimeException | SQLException e){
                c.rollback();
                throw e;
            }
        }catch(SQLException e){
            System.err.println("Erreur JDBC "+e.getSQLState()+" / "+e.getErrorCode());
            throw new Refus(switch(e.getErrorCode()){
                case 1062 -> "Valeur déjà utilisée. Vérifiez le numéro, le document ou le courriel.";
                case 1451,1452 -> "Cette fiche est liée à un autre dossier.";
                case 3819,1264,1406,1292 -> "Valeur hors limites. Vérifiez la longueur et les montants.";
                case 1205,1213 -> "Opération simultanée. Réessayez.";
                default -> "Accès MySQL impossible. Vérifiez la configuration et le schéma (code "+e.getErrorCode()+").";
            });
        }
    }
}
