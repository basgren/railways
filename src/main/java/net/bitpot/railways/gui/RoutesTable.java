package net.bitpot.railways.gui;

import com.intellij.openapi.actionSystem.*;
import com.intellij.ui.PopupHandler;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ArrayUtil;
import com.intellij.util.ui.JBUI;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteTableModel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;


/**
 * We should add some behavior to default JTable to be able copy custom data.
 *
 * Our component (JTable) should implement UiDataProvider interface. In this
 * case when action is invoked in context of this component, we will be able to
 * pass our own data to the action handler.
 */
public class RoutesTable extends JBTable implements UiDataProvider {

    private static final int MIN_ROW_HEIGHT = 28;
    private static final int ROW_PADDING = 10; // Sum of paddings above and below the text.

    /**
     * Constructs a default <code>JTable</code> that is initialized with a default
     * data model, a default column model, and a default selection
     * model.
     */
    RoutesTable() {
        super();

        addMouseListener(new MyPopupHandler());

        // Paint selected row as a solid line.
        setIntercellSpacing(new Dimension(0, 0));
    }


    /**
     * Is called when the table is created and every time when theme, font or scale of the IDE is changed.
     */
    @Override
    public void updateUI() {
        super.updateUI();

        int textHeight = getFontMetrics(getFont()).getHeight();
        setRowHeight(Math.max(JBUI.scale(MIN_ROW_HEIGHT), textHeight + JBUI.scale(ROW_PADDING)));
    }


    /**
     * Provides selected routes to the actions that are invoked in context of this table.
     *
     * @param sink Sink that receives the data.
     */
    @Override
    public void uiDataSnapshot(@NotNull DataSink sink) {
        sink.set(PlatformDataKeys.SELECTED_ITEMS, getSelectedRoutes());
        sink.set(PlatformDataKeys.SELECTED_ITEM, getSelectedRoute());
    }


    @Nullable
    private Route getSelectedRoute() {
        int selectedId = convertRowIndexToModel(getSelectedRow());
        if (selectedId < 0)
            return null;

        return ((RouteTableModel) getModel()).getRoute(selectedId);
    }


    @NotNull
    private Route[] getSelectedRoutes() {
        RouteTableModel model = (RouteTableModel) getModel();
        int[] selectedRows = getSelectedRows();

        Route[] selectedRoutes = new Route[selectedRows.length];

        for(int i = 0; i < selectedRows.length; i++) {
            selectedRoutes[i] =
                    model.getRoute(convertRowIndexToModel(selectedRows[i]));
        }

        return selectedRoutes;
    }


    private class MyPopupHandler extends PopupHandler {

        @Override
        public void mousePressed(MouseEvent e) {
            handleRightClick(e);
            super.mousePressed(e);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            handleRightClick(e);
            super.mouseReleased(e);
        }

        private void handleRightClick(MouseEvent e) {
            if (!SwingUtilities.isRightMouseButton(e) || !e.isPopupTrigger())
                return;

            // Before showing the popup, we should update selection properly:
            //  * if right-clicked on existing selection - do nothing.
            //  * if clicked outside current selection - clear it and select
            //    only item that was clicked.
            int clickedRowIndex = rowAtPoint(e.getPoint());
            boolean isSelectionClicked =
                    ArrayUtil.indexOf(getSelectedRows(), clickedRowIndex) >= 0;

            if (!isSelectionClicked && clickedRowIndex >= 0 &&
                    clickedRowIndex < getRowCount()) {
                setRowSelectionInterval(clickedRowIndex, clickedRowIndex);
            }
        }

        @Override
        public void invokePopup(Component comp, int x, int y) {
            ActionManager actMgr = ActionManager.getInstance();
            ActionGroup group = (ActionGroup) ActionManager.getInstance().getAction("railways.PopupMenu");

            ActionPopupMenu popupMenu = actMgr.createActionPopupMenu("RailwaysPopupMenu", group);
            popupMenu.getComponent().show(comp, x, y);
        }
    }
}