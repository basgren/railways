package net.bitpot.railways.routesView;

import net.bitpot.railways.parser.RailsRoutesParser;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Tests which state the panel shows depending on the state of RoutesManager.
 */
public class PanelStateTest {

    @Test
    public void testUpdating() {
        assertState(PanelState.LOADING, RoutesManager.UPDATING, false, false);
        assertState(PanelState.LOADING, RoutesManager.UPDATING, true, false);
        assertState(PanelState.REFRESHING, RoutesManager.UPDATING, true, true);
    }


    @Test
    public void testUpdated() {
        assertState(PanelState.LOADED, RoutesManager.UPDATED, true, true);
        assertState(PanelState.NO_ROUTES, RoutesManager.UPDATED, true, false);
    }


    @Test
    public void testNotLoaded() {
        assertState(PanelState.NOT_LOADED, RoutesManager.UPDATED, false, false);
        assertState(PanelState.NOT_LOADED, RoutesManager.DEFAULT, false, false);
    }


    @Test
    public void testError() {
        assertState(PanelState.LOAD_ERROR, RoutesManager.ERROR, false, false);
        assertState(PanelState.REFRESH_ERROR, RoutesManager.ERROR, true, true);
    }


    @Test
    public void testTaskNotFound() {
        int code = RailsRoutesParser.ERROR_RAKE_TASK_NOT_FOUND;

        assertEquals(PanelState.TASK_NOT_FOUND, PanelState.of(RoutesManager.ERROR, false, false, code));
        assertEquals(PanelState.REFRESH_TASK_NOT_FOUND, PanelState.of(RoutesManager.ERROR, true, true, code));
    }


    private static void assertState(PanelState expected, int managerState, boolean loaded, boolean hasRoutes) {
        assertEquals(expected, PanelState.of(managerState, loaded, hasRoutes, RailsRoutesParser.ERROR_GENERAL));
    }
}
