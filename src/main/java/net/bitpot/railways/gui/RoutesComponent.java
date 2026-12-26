package net.bitpot.railways.gui;

import com.intellij.ui.table.JBTable;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteKey;
import org.jetbrains.annotations.NotNull;

import java.awt.event.MouseEvent;
import java.util.List;

/**
 * View of routes. All views show the same routes and use the same filter.
 */
interface RoutesComponent {

    @NotNull
    JBTable getTable();


    @NotNull
    List<Route> getSelectedRoutes();


    /**
     * Selects the route and scrolls to it.
     *
     * @return False if the route is not found among the shown ones.
     */
    boolean selectRoute(@NotNull RouteKey key);


    /**
     * Opens action of the route. If there is no route in the row, expands or collapses it.
     *
     * @param row Index of the row, does nothing if there is no such row.
     */
    void open(int row);


    /**
     * Returns true if a double click should open the row.
     */
    boolean isRouteClicked(@NotNull MouseEvent e);
}
