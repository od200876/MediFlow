package mediflow.soins;

import static mediflow.soins.SoinsFixtures.PARACETAMOL;
import static mediflow.soins.SoinsFixtures.WARFARINE;
import static mediflow.soins.SoinsFixtures.ligne;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class StockPharmacieTest {

    @Test
    void reserverRetireLesQuantites() {
        StockPharmacie stock = SoinsFixtures.stock();

        stock.reserver(List.of(ligne(PARACETAMOL, 4)));

        assertEquals(16, stock.quantite("PARA"));
        assertEquals(0, stock.quantite("INCONNU"));
    }

    @Test
    void manquantsAgregueLesLignesDuMemeMedicament() {
        StockPharmacie stock = SoinsFixtures.stock();

        List<String> manquants = stock.manquants(List.of(ligne(WARFARINE, 1), ligne(WARFARINE, 1)));

        assertEquals(1, manquants.size());
        assertTrue(manquants.get(0).contains("demandé 2, disponible 1"), manquants.get(0));
    }

    @Test
    void uneReservationImpossibleNeRetireRien() {
        StockPharmacie stock = SoinsFixtures.stock();

        StockInsuffisantException e = assertThrows(StockInsuffisantException.class,
                () -> stock.reserver(List.of(ligne(PARACETAMOL, 5), ligne(WARFARINE, 2))));

        assertEquals(1, e.manquants().size());
        assertEquals(20, stock.quantite("PARA"), "Le paracétamol ne doit pas avoir été retiré");
        assertEquals(1, stock.quantite("WARF"));
    }

    @Test
    void reapprovisionnerAugmenteLeStock() {
        StockPharmacie stock = SoinsFixtures.stock();
        stock.reapprovisionner("WARF", 4);
        assertEquals(5, stock.quantite("WARF"));
        assertThrows(IllegalArgumentException.class, () -> stock.reapprovisionner("WARF", 0));
        assertEquals(5, stock.instantane().get("WARF"));
    }

    @Test
    void unStockInitialNegatifEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> new StockPharmacie(Map.of("X", -1)));
    }

    @Test
    void desReservationsSimultaneesNeFontJamaisDescendreLeStockSousZero() throws Exception {
        StockPharmacie stock = new StockPharmacie(Map.of("PARA", 20));
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<Boolean>> resultats = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            resultats.add(pool.submit(() -> {
                depart.await();
                try {
                    stock.reserver(List.of(ligne(PARACETAMOL, 1)));
                    return true;
                } catch (StockInsuffisantException e) {
                    return false;
                }
            }));
        }
        depart.countDown();
        long reussies = 0;
        for (Future<Boolean> f : resultats) {
            if (f.get(30, TimeUnit.SECONDS)) {
                reussies++;
            }
        }
        pool.shutdown();

        assertEquals(20, reussies);
        assertEquals(0, stock.quantite("PARA"));
    }
}
