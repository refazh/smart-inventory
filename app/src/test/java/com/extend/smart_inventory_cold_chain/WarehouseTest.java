package com.extend.smart_inventory_cold_chain;

import com.extend.smart_inventory_cold_chain.database.DemoAccounts;
import com.extend.smart_inventory_cold_chain.model.ColdChainRules;
import com.extend.smart_inventory_cold_chain.model.SensorReading;
import com.extend.smart_inventory_cold_chain.model.TemperatureEvent;
import com.extend.smart_inventory_cold_chain.model.User;
import com.extend.smart_inventory_cold_chain.model.WarehouseSettings;
import org.junit.Test;

import static org.junit.Assert.*;

public class WarehouseTest {
    private final long now = 1_800_000_000_000L;

    @Test
    public void accessAndRoles() {
        assertNull(DemoAccounts.authenticate("admin@contoh.com", "bad"));
        assertNull(DemoAccounts.authenticate("nobody@contoh.com", "demo1234"));

        User staff = DemoAccounts.authenticate("staf@contoh.com", "demo1234");
        assertNotNull(staff);
        assertEquals(User.ROLE_STAFF, staff.getRole());
        assertFalse(staff.isAdmin());

        User admin = DemoAccounts.authenticate("admin@contoh.com", "demo1234");
        assertNotNull(admin);
        assertEquals(User.ROLE_ADMIN, admin.getRole());
        assertTrue(admin.isAdmin());

        assertThrows(IllegalArgumentException.class, () -> ColdChainRules.requireRole("", false));
        assertThrows(IllegalArgumentException.class, () -> ColdChainRules.requireRole(User.ROLE_STAFF, true));
    }

    @Test
    public void settingsValidation() {
        WarehouseSettings valid = WarehouseSettings.defaults();
        ColdChainRules.validateSettings(valid);

        for (int i : new int[]{0, 2, 3, 4, 5, 8}) {
            int[] v = valid.toArray();
            v[i] = i == 0 ? 0 : i == 2 ? 101 : i == 3 ? 0 : 130;
            WarehouseSettings invalid = WarehouseSettings.fromArray(v);
            assertThrows(IllegalArgumentException.class, () -> ColdChainRules.validateSettings(invalid));
        }

        int[] updated = valid.toArray();
        updated[8] = 20;
        WarehouseSettings s20 = WarehouseSettings.fromArray(updated);
        ColdChainRules.validateSettings(s20);
        assertEquals(20, s20.getLoadingDurationMin());
    }

    @Test
    public void amountParsingAndFormatting() {
        assertThrows(IllegalArgumentException.class, () -> ColdChainRules.parseAmount("2.5", "pak"));
        assertThrows(IllegalArgumentException.class, () -> ColdChainRules.parseAmount("-1", "kg"));
        assertThrows(IllegalArgumentException.class, () -> ColdChainRules.parseAmount("", "kg"));
        assertEquals(1250L, ColdChainRules.parseAmount("1,25", "kg"));
        assertEquals("1,25", ColdChainRules.formatAmount(1250L));
        assertEquals("12", ColdChainRules.formatAmount(12000L));
    }

    @Test
    public void sensorQualityStages() {
        SensorReading fresh = new SensorReading(1, now, -13, 78, true);
        TemperatureEvent waspada = new TemperatureEvent("KS-008", now - 60_000L, 0L, 1, -13, 78, "pintu dibuka", 0L, null, true);

        assertEquals(ColdChainRules.STAGE_WASPADA,
                ColdChainRules.computeSensorQuality(fresh, waspada, ColdChainRules.STAGE_WASPADA, now + 120_000L));
        assertEquals(ColdChainRules.STAGE_STALE,
                ColdChainRules.computeSensorQuality(fresh, waspada, ColdChainRules.STAGE_WASPADA, now + 121_000L));
        assertEquals(ColdChainRules.STAGE_NORMAL,
                ColdChainRules.computeSensorQuality(new SensorReading(2, now, -19, 66, true), null, ColdChainRules.STAGE_NORMAL, now));
        assertEquals(ColdChainRules.STAGE_INVALID,
                ColdChainRules.computeSensorQuality(new SensorReading(3, now, 99, 0, false), null, ColdChainRules.STAGE_INVALID, now));
        assertEquals(ColdChainRules.STAGE_WAITING,
                ColdChainRules.computeSensorQuality(null, null, ColdChainRules.STAGE_WAITING, now));
    }
}
