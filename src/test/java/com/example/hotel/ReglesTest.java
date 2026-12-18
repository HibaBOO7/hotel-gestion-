package com.example.hotel;

import org.junit.jupiter.api.Test;

class ReglesTest {
    @Test void chevauchementContiguiteEtCapacite(){Scenarios.dates();}
    @Test void nuitsEtSaisons(){Scenarios.tarifs();}
    @Test void consommationTaxesAcompteSolde(){Scenarios.facture();}
    @Test void moisBissextileEtMaintenance(){Scenarios.occupation();}
    @Test void arriveeEtDepart(){Scenarios.transitions();}
}
