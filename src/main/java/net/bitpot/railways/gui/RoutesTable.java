package net.bitpot.railways.gui;

import com.intellij.ide.ui.UISettings;
import com.intellij.openapi.actionSystem.*;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ui.JBUI;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteKey;
import net.bitpot.railways.models.RouteTableModel;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.TableModelEvent;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


/**
 * We should add some behavior to default JTable to be able copy custom data.
 *
 * Our component (JTable) should implement UiDataProvider interface. In this
 * case when action is invoked in context of this component, we will be able to
 * pass our own data to the action handler.
 */
public class RoutesTable extends JBTable implements UiDataProvider, RoutesComponent {

    private static final int MIN_ROW_HEIGHT = 28;
    private static final int ROW_PADDING = 10; // Sum of paddings above and below the text.
    private static final int COMPACT_MODE_REDUCTION = 2; // The same as in trees of the IDE.

    // The model already has new data when the selection is reset, so selected routes are remembered
    // beforehand. Is null while the superclass is being constructed.
    private List<RouteKey> selectedKeys = List.of();
    private boolean isDataChanging = false;

    /**
     * Constructs a default <code>JTable</code> that is initialized with a default
     * data model, a default column model, and a default selection
     * model.
     */
    RoutesTable() {
        super();

        addMouseListener(new RoutesPopupHandler(this));

        // Paint selected row as a solid line.
        setIntercellSpacing(new Dimension(0, 0));
    }


    /**
     * Is called when the table is created and every time when theme, font, scale or density
     * of the IDE is changed.
     */
    @Override
    public void updateUI() {
        super.updateUI();

        setRowHeight(calculateRowHeight(this));
    }


    /**
     * Returns height of a row for the current font, scale and density of the IDE.
     */
    static int calculateRowHeight(@NotNull JTable table) {
        int textHeight = table.getFontMetrics(table.getFont()).getHeight();
        int reduction = UISettings.getInstance().getCompactMode() ? COMPACT_MODE_REDUCTION : 0;

        return Math.max(JBUI.scale(MIN_ROW_HEIGHT - reduction), textHeight + JBUI.scale(ROW_PADDING - reduction));
    }


    @Override
    public void valueChanged(ListSelectionEvent e) {
        super.valueChanged(e);

        if (!isDataChanging)
            selectedKeys = getSelectedRoutes().stream().map(RouteKey::of).toList();
    }


    /**
     * Keeps selection when routes are filtered or refreshed.
     */
    @Override
    public void tableChanged(TableModelEvent e) {
        boolean isAllDataChanged = e == null || e.getLastRow() == Integer.MAX_VALUE;
        if (!isAllDataChanged || selectedKeys == null || selectedKeys.isEmpty()) {
            super.tableChanged(e);
            return;
        }

        List<RouteKey> keys = selectedKeys;
        isDataChanging = true;
        try {
            super.tableChanged(e);
            restoreSelection(keys);
        } finally {
            isDataChanging = false;
        }

        selectedKeys = getSelectedRoutes().stream().map(RouteKey::of).toList();
    }


    private void restoreSelection(List<RouteKey> keys) {
        // Several routes can have the same key, so only the first one is selected.
        Set<RouteKey> remaining = new HashSet<>(keys);
        RouteTableModel model = (RouteTableModel) getModel();

        for (int row = 0; row < getRowCount() && !remaining.isEmpty(); row++)
            if (remaining.remove(RouteKey.of(model.getRoute(convertRowIndexToModel(row)))))
                addRowSelectionInterval(row, row);

        if (getSelectedRow() >= 0)
            scrollRectToVisible(getCellRect(getSelectedRow(), 0, true));
    }


    /**
     * Provides selected routes to the actions that are invoked in context of this table.
     *
     * @param sink Sink that receives the data.
     */
    @Override
    public void uiDataSnapshot(@NotNull DataSink sink) {
        List<Route> routes = getSelectedRoutes();

        sink.set(PlatformDataKeys.SELECTED_ITEMS, routes.toArray());
        sink.set(PlatformDataKeys.SELECTED_ITEM, routes.isEmpty() ? null : routes.get(0));
    }


    @NotNull
    @Override
    public JBTable getTable() {
        return this;
    }


    @NotNull
    @Override
    public List<Route> getSelectedRoutes() {
        RouteTableModel model = (RouteTableModel) getModel();

        return Arrays.stream(getSelectedRows())
                .mapToObj(row -> model.getRoute(convertRowIndexToModel(row)))
                .toList();
    }


    @Override
    public boolean selectRoute(@NotNull RouteKey key) {
        RouteTableModel model = (RouteTableModel) getModel();

        for (int row = 0; row < getRowCount(); row++)
            if (key.equals(RouteKey.of(model.getRoute(convertRowIndexToModel(row))))) {
                setRowSelectionInterval(row, row);
                scrollRectToVisible(getCellRect(row, 0, true));
                return true;
            }

        return false;
    }


    @Override
    public void open(int row) {
        if (row >= 0 && row < getRowCount())
            ((RouteTableModel) getModel()).getRoute(convertRowIndexToModel(row)).navigate(false);
    }


    @Override
    public boolean isRouteClicked(@NotNull MouseEvent e) {
        return rowAtPoint(e.getPoint()) >= 0;
    }
}
