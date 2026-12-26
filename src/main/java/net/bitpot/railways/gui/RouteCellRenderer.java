package net.bitpot.railways.gui;

import com.intellij.util.ui.UIUtil;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteTableModel;
import net.bitpot.railways.models.requestMethods.RequestMethod;
import net.bitpot.railways.models.RoutesFilter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;


public class RouteCellRenderer extends FilterHighlightRenderer {


    RouteCellRenderer(@NotNull RoutesFilter filter) {
        super(filter);

        setTransparentIconBackground(true);
    }


    @Override
    protected void customizeCellRenderer(@NotNull JTable table, @Nullable Object value,
                                         boolean selected, boolean hasFocus, int row, int column) {
        // Value can be null in older JDKs (below 1.7, I suppose).
        // Info: http://stackoverflow.com/questions/3054775/jtable-strange-behavior-from-getaccessiblechild-method-resulting-in-null-point
        if (value == null)
            return;

        Route route = (Route) value;

        initCell();
        setBackground(UIUtil.getTableBackground(selected, table.hasFocus()));
        setForeground(UIUtil.getTableForeground(selected, table.hasFocus()));

        int modelCol = table.convertColumnIndexToModel(column);

        if (modelCol == RouteTableModel.COL_ACTION) {
            renderRouteAction(route);
        } else {
            renderRoutePath(table, route);
        }
    }


    private void renderRouteAction(Route route) {
        setIcon(route.getActionIcon());
        setToolTipText(RouteTextPainter.getActionTooltip(route));
        RouteTextPainter.appendAction(this, route, getFilter());
    }


    private void renderRoutePath(JTable table, Route route) {
        boolean isActionVisible = table.convertColumnIndexToView(RouteTableModel.COL_ACTION) >= 0;
        boolean isNameVisible = table.convertColumnIndexToView(RouteTableModel.COL_NAME) >= 0;

        RequestMethod method = route.getRequestMethod();
        setIcon(method.getIcon());
        setToolTipText((method == RequestMethods.ANY ? "Any method" : method.getName()) + " " + route.getShortPath());
        RouteTextPainter.appendPath(this, route, getFilter(), isActionVisible, isNameVisible);
    }
}
