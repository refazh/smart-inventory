package com.extend.smart_inventory_cold_chain;

import android.content.Context;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.extend.smart_inventory_cold_chain.database.DemoDataSeeder;
import com.extend.smart_inventory_cold_chain.database.AppDatabase;
import com.extend.smart_inventory_cold_chain.repository.StockRepository;
import com.extend.smart_inventory_cold_chain.repository.TemperatureRepository;
import com.extend.smart_inventory_cold_chain.model.LoadingMode;
import com.extend.smart_inventory_cold_chain.model.Product;
import com.extend.smart_inventory_cold_chain.model.StockTransaction;
import com.extend.smart_inventory_cold_chain.model.TemperatureEvent;
import com.extend.smart_inventory_cold_chain.model.User;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class RoomPersistenceTest {
    private AppDatabase db;
    private TemperatureRepository sensorRepo;
    private StockRepository inventoryRepo;
    private final long now = 1_800_000_000_000L;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).build();
        DemoDataSeeder.seedIfEmpty(db, now);
        sensorRepo = new TemperatureRepository(context);
        inventoryRepo = new StockRepository(db, sensorRepo);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void atomicStockBalanceAndIdempotency() {
        inventoryRepo.saveProduct(User.ROLE_ADMIN, null, "Test Item", "TST-01", "pak", 10_000L, 2_000L);
        Product p = null;
        for (var entity : db.productDao().getAllSync()) {
            if ("TST-01".equals(entity.code)) {
                p = inventoryRepo.getProductById(entity.id);
            }
        }
        assertNotNull(p);

        inventoryRepo.submitTransaction("key-a", User.ROLE_STAFF, p.getId(), true, 5_000L, "", "", null, now);
        inventoryRepo.submitTransaction("key-b", User.ROLE_STAFF, p.getId(), false, 3_000L, "Penjualan", "", null, now);
        // Duplicate idempotency key must not double-deduct
        inventoryRepo.submitTransaction("key-b", User.ROLE_STAFF, p.getId(), false, 3_000L, "Penjualan", "", null, now);

        Product after = inventoryRepo.getProductById(p.getId());
        assertEquals(12_000L, after.getStock());

        String pid = p.getId();
        assertThrows(IllegalArgumentException.class, () ->
                inventoryRepo.submitTransaction("key-c", User.ROLE_STAFF, pid, false, 13_000L, "Penjualan", "", null, now));
        assertEquals(12_000L, inventoryRepo.getProductById(pid).getStock());
    }

    @Test
    public void concurrentWithdrawalsOnlyOneSucceeds() throws Exception {
        inventoryRepo.saveProduct(User.ROLE_ADMIN, null, "Race Item", "RACE-01", "pak", 10_000L, 1_000L);
        String pid = db.productDao().findByCodeSync("RACE-01").id;

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> task = () -> {
                try {
                    inventoryRepo.submitTransaction(java.util.UUID.randomUUID().toString(),
                            User.ROLE_STAFF, pid, false, 7_000L, "Penjualan", "", null, now);
                    return true;
                } catch (IllegalArgumentException ex) {
                    return false;
                }
            };
            Future<Boolean> f1 = pool.submit(task);
            Future<Boolean> f2 = pool.submit(task);
            assertNotEquals(f1.get(), f2.get());
            assertEquals(3_000L, inventoryRepo.getProductById(pid).getStock());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void loadingModeAndEventAcknowledgePersist() {
        sensorRepo.startLoading(User.ROLE_STAFF, 15, now);
        LoadingMode mode = sensorRepo.getLoadingModeSync();
        assertTrue(mode.isActiveAt(now + 1000L));
        assertEquals(now + 15 * 60_000L, mode.getEndTime());

        TemperatureEvent active = sensorRepo.getActiveEventSync();
        assertNotNull(active);
        sensorRepo.acknowledgeEvent(User.ROLE_STAFF, active.getId(), now);
        TemperatureEvent acked = sensorRepo.getEventById(active.getId());
        assertTrue(acked.isActive());
        assertTrue(acked.isChecked());
        assertEquals(User.ROLE_STAFF, acked.getCheckedBy());
    }
}
