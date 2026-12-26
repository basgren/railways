package net.bitpot.railways.gui;

import com.intellij.ui.PopupHandler;
import com.intellij.ui.scale.JBUIScale;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.NamedColorUtil;
import net.bitpot.railways.gui.RouteColumns.Column;
import net.bitpot.railways.routesView.RoutesView;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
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
    private final boolean isTree;
    private final Supplier<RoutesView.State> settings;

    private final Map<Column, TableColumn> allColumns = new EnumMap<>(Column.class);
    private List<Column> visibleColumns;


    /**
     * @param table Table which model has the same columns as RouteColumns.Column.
     * @param isTree True if the table shows the tree of routes. Only the tree has the order column.
     */
    RouteColumnsController(@NotNull JTable table, boolean isTree, @NotNull Supplier<RoutesView.State> settings) {
        this.table = table;
        this.isTree = isTree;
        this.settings = settings;

        // Otherwise hidden columns are shown again when the structure of the model is changed.
        table.setAutoCreateColumnsFromModel(false);

        for (Column column : Column.values()) {
            if (column == Column.ORDER && !isTree)
                continue;

            TableColumn tableColumn = new TableColumn(column.ordinal());
            tableColumn.setHeaderValue(column.title);
            if (column == Column.ORDER)
                tableColumn.setHeaderRenderer(RouteColumnsController::renderRightAlignedHeader);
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
        header.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int column = header.columnAtPoint(e.getPoint());
                header.setToolTipText(column >= 0 && visibleColumns.get(column) == Column.ORDER ?
                        RouteColumns.ORDER_TOOLTIP : null);
            }
        });
        header.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                saveWidths();
            }
        });
    }


    // Is aligned in the same way as numbers in the column.
    private static Component renderRightAlignedHeader(JTable table, Object value, boolean isSelected,
                                                      boolean hasFocus, int row, int column) {
        Component component = table.getTableHeader().getDefaultRenderer()
                .getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        if (!(component instanceof JLabel label))
            return component;

        JLabel result = new JLabel(label.getText(), SwingConstants.RIGHT);
        result.setFont(label.getFont());
        result.setForeground(NamedColorUtil.getInactiveTextColor());
        result.setBorder(JBUI.Borders.emptyRight(12));
        return result;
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
        if (state.orderColumn && isTree)
            result.add(Column.ORDER);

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
