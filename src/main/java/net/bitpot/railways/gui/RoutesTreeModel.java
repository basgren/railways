package net.bitpot.railways.gui;

import com.intellij.ui.treeStructure.treetable.TreeTableModel;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RoutesFilter;
import net.bitpot.railways.models.tree.RouteTreeNode;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import javax.swing.event.TreeModelEvent;
import javax.swing.event.TreeModelListener;
import javax.swing.tree.TreePath;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tree of routes which match the filter. The filter doesn't change the structure of the tree, it only
 * hides nodes without found routes.
 */
class RoutesTreeModel implements TreeTableModel {

    /**
     * Node which is shown.
     *
     * @param children Shown children.
     * @param routeCount Number of found routes in the whole branch.
     */
    private record VisibleNode(List<RouteTreeNode> children, int routeCount) {}


    private final RoutesFilter filter;
    private final List<TreeModelListener> listeners = new ArrayList<>();

    private RouteTreeNode root;
    private Map<RouteTreeNode, VisibleNode> visibleNodes = Map.of();


    RoutesTreeModel(@NotNull RoutesFilter filter, @NotNull RouteTreeNode root) {
        this.filter = filter;
        this.root = root;
        findVisibleNodes();
    }


    /**
     * Shows another tree or applies changes of the filter if the tree is the same.
     */
    void update(@NotNull RouteTreeNode newRoot) {
        root = newRoot;
        findVisibleNodes();

        TreeModelEvent event = new TreeModelEvent(this, new TreePath(root));
        for (TreeModelListener listener : List.copyOf(listeners))
            listener.treeStructureChanged(event);
    }


    private void findVisibleNodes() {
        visibleNodes = new IdentityHashMap<>();
        findVisibleNodes(root);
    }


    private int findVisibleNodes(RouteTreeNode node) {
        List<RouteTreeNode> children = new ArrayList<>();
        int count = isFound(node) ? 1 : 0;

        for (RouteTreeNode child : node.getChildren()) {
            int childCount = findVisibleNodes(child);
            if (childCount > 0)
                children.add(child);

            count += childCount;
        }

        visibleNodes.put(node, new VisibleNode(children, count));
        return count;
    }


    /**
     * Returns true if the node has a route which matches the filter. Otherwise the node is shown
     * only because there are found routes inside of it.
     */
    boolean isFound(@NotNull RouteTreeNode node) {
        Route route = node.getRoute();
        return route != null && filter.match(route);
    }


    @NotNull
    List<RouteTreeNode> getVisibleChildren(@NotNull RouteTreeNode node) {
        VisibleNode visibleNode = visibleNodes.get(node);
        return visibleNode == null ? List.of() : visibleNode.children();
    }


    int getVisibleRouteCount(@NotNull RouteTreeNode node) {
        VisibleNode visibleNode = visibleNodes.get(node);
        return visibleNode == null ? 0 : visibleNode.routeCount();
    }


    @Override
    public RouteTreeNode getRoot() {
        return root;
    }


    @Override
    public RouteTreeNode getChild(Object parent, int index) {
        return getVisibleChildren((RouteTreeNode) parent).get(index);
    }


    @Override
    public int getChildCount(Object parent) {
        return getVisibleChildren((RouteTreeNode) parent).size();
    }


    @Override
    public boolean isLeaf(Object node) {
        return node != root && getChildCount(node) == 0;
    }


    @Override
    public int getIndexOfChild(Object parent, Object child) {
        return parent == null ? -1 : getVisibleChildren((RouteTreeNode) parent).indexOf(child);
    }


    @Override
    public void valueForPathChanged(TreePath path, Object newValue) {
    }


    @Override
    public void addTreeModelListener(TreeModelListener listener) {
        listeners.add(listener);
    }


    @Override
    public void removeTreeModelListener(TreeModelListener listener) {
        listeners.remove(listener);
    }


    @Override
    public int getColumnCount() {
        return RouteColumns.Column.values().length;
    }


    @Override
    public String getColumnName(int column) {
        return RouteColumns.Column.values()[column].title;
    }


    @Override
    public Class<?> getColumnClass(int column) {
        return column == RouteColumns.Column.PATH.ordinal() ? TreeTableModel.class : RouteTreeNode.class;
    }


    @Override
    public Object getValueAt(Object node, int column) {
        return node;
    }


    @Override
    public boolean isCellEditable(Object node, int column) {
        return false;
    }


    @Override
    public void setValueAt(Object value, Object node, int column) {
    }


    @Override
    public void setTree(JTree tree) {
    }
}
