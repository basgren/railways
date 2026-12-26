package net.bitpot.railways.gui;

import com.intellij.openapi.actionSystem.ActionGroup;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionPopupMenu;
import com.intellij.ui.PopupHandler;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;

/**
 * Shows the context menu of routes. A row is selected before that, unless it's already a part of the
 * selection.
 */
class RoutesPopupHandler extends PopupHandler {

    private final JTable table;


    RoutesPopupHandler(@NotNull JTable table) {
        this.table = table;
    }


    @Override
    public void mousePressed(MouseEvent e) {
        updateSelection(e);
        super.mousePressed(e);
    }


    @Override
    public void mouseReleased(MouseEvent e) {
        updateSelection(e);
        super.mouseReleased(e);
    }


    private void updateSelection(MouseEvent e) {
        if (!SwingUtilities.isRightMouseButton(e) || !e.isPopupTrigger())
            return;

        int row = table.rowAtPoint(e.getPoint());
        if (row >= 0 && !table.isRowSelected(row))
            table.setRowSelectionInterval(row, row);
    }


    @Override
    public void invokePopup(Component comp, int x, int y) {
        ActionManager actionManager = ActionManager.getInstance();
        ActionGroup group = (ActionGroup) actionManager.getAction("railways.PopupMenu");

        ActionPopupMenu popupMenu = actionManager.createActionPopupMenu("RailwaysPopupMenu", group);
        popupMenu.getComponent().show(comp, x, y);
    }
}
