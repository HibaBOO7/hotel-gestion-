package com.example.hotel.controller;

import com.example.hotel.dao.Liste;
import com.example.hotel.enums.Statut;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.math.BigDecimal;
import java.time.Year;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.Month;
import com.example.hotel.service.Statistiques;
import static com.example.hotel.util.Format.*;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tooltip;
import javafx.scene.control.Spinner;
import javafx.scene.layout.Priority;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import static com.example.hotel.controller.Vue.*;
import javafx.scene.chart.*;
import javafx.scene.shape.Circle;
import java.time.format.TextStyle;
import java.util.stream.Collectors;

record Indicateurs(Bureau bureau){
    Node afficherMois(boolean planning){
        var mois=choix(Arrays.stream(Month.values()).map(m->m.getDisplayName(TextStyle.FULL,Locale.FRANCE)).toArray(String[]::new));
        mois.getSelectionModel().select(LocalDate.now().getMonthValue()-1);
        var an=new Spinner<Integer>(1900,2200,Year.now().getValue());
        an.setPrefWidth(115);
        var corps=new VBox(16);
        Runnable maj=()->{
            var periode=YearMonth.of(an.getValue(),mois.getSelectionModel().getSelectedIndex()+1);
            corps.getChildren().setAll(planning?planning(periode):dashboard(periode));
        };
        mois.setOnAction(e->essayer(maj));an.valueProperty().addListener((o,a,b)->essayer(maj));
        maj.run();
        var filtres=new HBox(12,mois,an,principal("Nouvelle réservation",()->new Operations(bureau).reserver(null)));
        VBox.setVgrow(corps,Priority.ALWAYS);
        return new VBox(16,filtres,corps);
    }
    Node planning(YearMonth m){
        var g=new GridPane();g.setHgap(3);g.setVgap(4);
        var dossiers=bureau.session.liste(Liste.RESERVATION);
        var travaux=bureau.session.liste(Liste.MAINTENANCE);
        for(int i=1;i<=m.lengthOfMonth();i++)g.add(label(" "+i,"muted"),i,0);
        int y=1;
        for(var h:bureau.session.liste(Liste.CHAMBRE)){
            g.add(label("N° "+h.texte("numero")+"   ","muted"),0,y);
            for(int i=1;i<=m.lengthOfMonth();i++){
                var j=m.atDay(i);
                var caseJour=label("·","vert");
                for(var t:travaux)if(t.entier("chambre_id")==h.id() && !j.isBefore(t.date("date_debut")) && j.isBefore(t.date("date_fin")))
                    caseJour=label("M","gris");
                for(var r:dossiers)if(r.entier("chambre_id")==h.id() && r.statut()!=Statut.ANNULEE &&
                        !j.isBefore(r.date("date_arrivee")) && j.isBefore(r.date("date_depart"))){
                    caseJour=label("●",switch(r.statut()){case EN_COURS->"rouge";case EN_ATTENTE->"orange";default->"bleu";});
                    caseJour.setTooltip(new Tooltip(r.texte("client")+" • "+afficher(r.statut())));
                    caseJour.setOnMouseClicked(e->essayer(()->new Operations(bureau).details(r)));
                }
                caseJour.setPrefSize(34,28);caseJour.setAlignment(Pos.CENTER);g.add(caseJour,i,y);
            }
            y++;
        }
        var s=new ScrollPane(g);VBox.setVgrow(s,Priority.ALWAYS);
        return new VBox(10,new HBox(8,label("Libre","vert"),label("Réservée / terminée","bleu"),label("En cours","rouge"),label("En attente","orange"),label("Maintenance","gris")),s);
    }
    private VBox carte(String titre,Node n){
        var v=new VBox(8,label(titre,"muted"),n);v.getStyleClass().add("carte");v.setPadding(new Insets(15));
        v.setMinWidth(0);v.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(v,Priority.ALWAYS);return v;
    }
    private String taux(List<Statistiques.Jour> jours,boolean prevu){
        return String.format("%.1f %%",Statistiques.taux(jours,prevu));
    }
    Node dashboard(YearMonth m){
        var jours=new Statistiques(bureau.session).mois(m);
        var parc=bureau.session.liste(Liste.CHAMBRE);
        var etats=parc.stream().collect(Collectors.groupingBy(h->h.texte("disponibilite"),TreeMap::new,Collectors.counting()));
        var rs=bureau.session.liste(Liste.RESERVATION);
        var j=LocalDate.now();
        var entrees=rs.stream().filter(r->r.statut()==Statut.CONFIRMEE && r.date("date_arrivee").equals(j)).toList();
        var sorties=rs.stream().filter(r->r.statut()==Statut.EN_COURS && r.date("date_depart").equals(j)).toList();
        var ventes=jours.stream().map(Statistiques.Jour::ventes).reduce(BigDecimal.ZERO,BigDecimal::add);
        var grille=new GridPane();grille.setHgap(14);grille.setVgap(14);
        String[] titres={"Chambres","Disponibles","Occupées","Réservations du jour","Arrivées prévues","Départs prévus","CA du mois · "+bureau.devise,"Occupation du mois"};
        Object[] valeurs={parc.size(),etats.getOrDefault("Disponible",0L),etats.getOrDefault("Occupée",0L),
            rs.stream().filter(r->r.date("date_reservation").equals(j)&&r.statut()!=Statut.ANNULEE).count(),
            entrees.size(),sorties.size(),ventes,taux(jours,false)};
        for(int i=0;i<8;i++){
            if(i<4){var c=new ColumnConstraints();c.setPercentWidth(25);grille.getColumnConstraints().add(c);}
            int cible=i<3?2:i==5?7:i==6?10:5;
            var k=carte(titres[i],label(valeurs[i].toString(),"chiffre"));
            k.setOnMouseClicked(e->bureau.aller(cible));grille.add(k,i%4,i/4);
        }
        var courbe=new LineChart<Number,Number>(new NumberAxis(1,m.lengthOfMonth(),5),new NumberAxis(0,100,25));
        var barres=new BarChart<String,Number>(new CategoryAxis(),new NumberAxis());
        var reel=new XYChart.Series<Number,Number>();reel.setName("Réel");
        var prevu=new XYChart.Series<Number,Number>();prevu.setName("Prévu");
        var ca=new XYChart.Series<String,Number>();
        for(var jour:jours){
            int n=jour.date().getDayOfMonth();
            if(jour.date().isBefore(j))reel.getData().add(new XYChart.Data<>(n,Statistiques.taux(List.of(jour),false)));
            prevu.getData().add(new XYChart.Data<>(n,Statistiques.taux(List.of(jour),true)));
            ca.getData().add(new XYChart.Data<>(""+n,jour.ventes()));
        }
        courbe.setCreateSymbols(false);courbe.getData().add(reel);courbe.getData().add(prevu);
        barres.setCategoryGap(1);barres.setLegendVisible(false);barres.getData().add(ca);
        var pie=new PieChart();pie.setLabelsVisible(false);
        etats.forEach((k,v)->pie.getData().add(new PieChart.Data(k+" "+v,v)));
        for(Chart c:List.of(courbe,barres,pie)){c.setAnimated(false);c.setMinWidth(0);c.setPrefSize(350,230);}
        var trou=new Circle(38,javafx.scene.paint.Color.WHITE);trou.setMouseTransparent(true);
        var anneau=new StackPane(pie,trou);trou.setTranslateY(-24);
        var graphes=new HBox(14,carte("Occupation %   •   Prévu "+taux(jours,true),courbe),carte("Facturation quotidienne",barres),carte("Parc aujourd’hui",anneau));
        var contenu=new VBox(16,grille,graphes);
        var onglets=new TabPane();
        onglets.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        int i=0;
        for(var lignes:List.of(rs.stream().limit(12).toList(),entrees,sorties)){
            var t=tableau(lignes,"reference","client","numero","date_arrivee","date_depart","statut");
            t.setPrefHeight(240);
            t.setOnMouseClicked(e->{if(e.getClickCount()==2)essayer(()->new Operations(bureau).details(selection(t)));});
            onglets.getTabs().add(new Tab(List.of("Réservations récentes","Arrivées du jour","Départs du jour").get(i++),t));
        }
        contenu.getChildren().add(onglets);return defiler(contenu);
    }
}
