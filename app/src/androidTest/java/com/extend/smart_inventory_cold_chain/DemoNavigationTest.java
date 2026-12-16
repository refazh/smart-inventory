package com.extend.smart_inventory_cold_chain;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.LinearLayout;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.extend.smart_inventory_cold_chain.ui.activities.MainActivity;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class DemoNavigationTest {
    private void visit(String role, int expectedTabCount) {
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences session = app.getSharedPreferences("session", Context.MODE_PRIVATE);
        SharedPreferences prefs = app.getSharedPreferences("prefs", Context.MODE_PRIVATE);
        String previous = session.getString("uid", null);
        boolean asked = prefs.getBoolean("asked", false);

        session.edit().putString("uid", role).commit();
        prefs.edit().putBoolean("asked", true).commit();

        try (ActivityScenario<MainActivity> scene = ActivityScenario.launch(MainActivity.class)) {
            scene.onActivity(activity -> {
                LinearLayout nav = activity.findViewById(R.id.nav);
                assertEquals(expectedTabCount, nav.getChildCount());
                activity.navController.navigate(R.id.settingsFragment);
                int destId = activity.navController.getCurrentDestination().getId();
                assertEquals(expectedTabCount == 4 ? R.id.settingsFragment : R.id.dashboardFragment, destId);

                activity.navController.navigate(R.id.stokFragment);
                assertEquals(R.id.stokFragment, activity.navController.getCurrentDestination().getId());

                activity.navController.navigate(R.id.historyFragment);
                assertEquals(R.id.historyFragment, activity.navController.getCurrentDestination().getId());
            });
            scene.recreate();
            scene.onActivity(activity -> {
                assertEquals(R.id.historyFragment, activity.navController.getCurrentDestination().getId());
            });
        } finally {
            session.edit().putString("uid", previous).commit();
            prefs.edit().putBoolean("asked", asked).commit();
        }
    }

    @Test
    public void staffNavigation() {
        visit("Staf Gudang", 3);
    }

    @Test
    public void adminNavigation() {
        visit("Admin", 4);
    }
}
