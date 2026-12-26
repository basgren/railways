package net.bitpot.railways.gui;

import com.intellij.ui.PopupHandler;
import com.intellij.ui.scale.JBUIScale;
import net.bitpot.railways.gui.RouteColumns.Column;
import net.bitpot.railways.routesView.RoutesView;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Shows and hides columns of a table when its width or the settings are changed, and remembers
 * widths of columns which were changed by a user.
 */
class RouteColumnsController {

    private final JTable table;
    private final Supplier<RoutesView.State> settings;

    private final Map<Column, TableColumn> allColumns = new EnumMap<>(Column.class);
    private List<Column> visibleColumns;


    /**
     * @param table Table which model has the same columns as RouteColumns.Column.
     */
    RouteColumnsController(@NotNull JTable table, @NotNull Supplier<RoutesView.State> settings) {
        this.table = table;
        this.settings = settings;

        // Otherwise hidden columns are shown again when the structure of the model is changed.
        table.setAutoCreateColumnsFromModel(false);

        for (Column column : Column.values()) {
            TableColumn tableColumn = new TableColumn(column.ordinal());
            tableColumn.setHeaderValue(column.title);
            allColumns.put(column, tableColumn);
        }
        setVisibleColumns(new ArrayList<>(allColumns.keySet()));

        table.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                update();
            }
        });

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        PopupHandler.installPopupMenu(header, "railways.columnsMenu", MainPanel.COLUMNS_MENU_PLACE);
        header.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                saveWidths();
            }
        });
    }


    private void setVisibleColumns(List<Column> columns) {
        visibleColumns = columns;

        TableColumnModel model = table.getColumnModel();
        for (TableColumn column : Collections.list(model.getColumns()))
            model.removeColumn(column);
        for (Column column : columns)
            model.addColumn(allColumns.get(column));
    }


    /**
     * Updates columns according to the current width and settings.
     */
    void update() {
        if (table.getWidth() <= 0)
            return;

        RoutesView.State state = settings.get();
        List<Column> columns = RouteColumns.visible(Math.round(table.getWidth() / JBUIScale.scale(1f)),
                visibleColumns, getEnabledColumns(state));
        if (!columns.equals(visibleColumns))
            setVisibleColumns(columns);

        int[] widths = RouteColumns.widths(columns, table.getWidth(),
                RouteColumns.parseShares(state.columnWidths.get(RouteColumns.getKey(columns))));
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        table.doLayout();
        table.repaint();
    }


    private Set<Column> getEnabledColumns(RoutesView.State state) {
        Set<Column> result = EnumSet.of(Column.PATH);
        if (state.actionColumn)
            result.add(Column.ACTION);
        if (state.nameColumn)
            result.add(Column.NAME);

        return result;
    }


    private void saveWidths() {
        int[] expected = RouteColumns.widths(visibleColumns, table.getWidth(), RouteColumns.parseShares(
                settings.get().columnWidths.get(RouteColumns.getKey(visibleColumns))));

        boolean isChanged = false;
        int[] widths = new int[expected.length];
        for (int i = 0; i < widths.length; i++) {
            widths[i] = table.getColumnModel().getColumn(i).getWidth();
            isChanged |= Math.abs(widths[i] - expected[i]) > 1;
        }

        if (isChanged)
            settings.get().columnWidths.put(RouteColumns.getKey(visibleColumns),
                    RouteColumns.formatShares(visibleColumns, widths));
    }
}
