package net.bitpot.railways.models;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.table.AbstractTableModel;
import java.util.List;

/**
 * Table models.
 */
public class RouteTableModel extends AbstractTableModel {

    public final static int COL_PATH        = 0;
    public final static int COL_ACTION      = 1;
    public final static int COL_NAME        = 2;

    private RouteList myRouteList;
    private List<Route> orderedRoutes = List.of();
    private boolean alphabetical = false;
    private final RouteList filteredRoutes;
    private final RoutesFilter filter;
    private int totalRoutesCount = 0;
    private int hiddenMatchesCount = 0;


    public RouteTableModel(@NotNull RoutesFilter filter) {
        myRouteList = new RouteList();
        filteredRoutes = new RouteList();

        this.filter = filter;
        filter.addListener(this::filterChanged);
    }


    public void setRoutes(@Nullable RouteList routes) {
        if (routes == null)
            routes = new RouteList();

        this.myRouteList = routes;
        updateOrder();
    }


    /**
     * Sets the order of routes.
     *
     * @param value True to sort routes by paths, false to show them in the order of declaration.
     */
    public void setAlphabetical(boolean value) {
        if (alphabetical == value)
            return;

        alphabetical = value;
        updateOrder();
    }


    private void updateOrder() {
        orderedRoutes = alphabetical ? RouteSorter.sort(myRouteList) : myRouteList;
        filterChanged();
    }


    @Override
    public String getColumnName(int column) {
        switch (column) {
            case COL_PATH:
                return "Path";
            case COL_ACTION:
                return "Action";
            case COL_NAME:
                return "Name";
            default:
                return super.getColumnName(column);
        }
    }


    @Override
    public int getRowCount() {
        return filteredRoutes.size();
    }


    @Override
    public int getColumnCount() {
        return 3;
    }


    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Route route = filteredRoutes.get(rowIndex);

        switch (columnIndex) {
            case COL_PATH:
            case COL_ACTION:
                return route;

            case COL_NAME:
                return route.getRouteName();
        }

        return "";
    }


    @Override
    public Class<?> getColumnClass(int columnIndex) {
        if ((columnIndex == COL_PATH) || (columnIndex == COL_ACTION))
            return Route.class;

        return super.getColumnClass(columnIndex);
    }


    public RoutesFilter getFilter() {
        return filter;
    }


    private void filterChanged() {
        filteredRoutes.clear();
        totalRoutesCount = 0;
        hiddenMatchesCount = 0;

        for (Route route : orderedRoutes) {
            if (filter.isShown(route))
                totalRoutesCount++;

            if (filter.match(route))
                filteredRoutes.add(route);
            else if (filter.matchSearch(route))
                hiddenMatchesCount++;
        }

        this.fireTableDataChanged();
    }

    /**
     * Returns route object associated with specified row.
     *
     * @param rowIndex Row index in model.
     */
    public Route getRoute(int rowIndex) {
        return filteredRoutes.get(rowIndex);
    }


    /**
     * Returns number of routes which match the filter, but are hidden together with all routes of
     * mounted engines.
     */
    public int getHiddenMatchesCount() {
        return hiddenMatchesCount;
    }


    /**
     * Returns number of routes which are shown if nothing is searched for. Hidden routes of mounted
     * engines are not counted.
     */
    public int getTotalRoutesCount() {
        return totalRoutesCount;
    }
}
