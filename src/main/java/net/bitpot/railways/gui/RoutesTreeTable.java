package net.bitpot.railways.gui;

import com.intellij.openapi.actionSystem.DataSink;
import com.intellij.openapi.actionSystem.PlatformDataKeys;
import com.intellij.openapi.actionSystem.UiDataProvider;
import com.intellij.ui.ColoredTableCellRenderer;
import com.intellij.ui.ColoredTreeCellRenderer;
import com.intellij.ui.SimpleTextAttributes;
import com.intellij.ui.table.JBTable;
import com.intellij.ui.treeStructure.treetable.TreeTable;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteKey;
import net.bitpot.railways.models.RoutesFilter;
import net.bitpot.railways.models.tree.RouteTreeBuilder;
import net.bitpot.railways.models.tree.RouteTreeNode;
import net.bitpot.railways.routesView.RoutesView;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.tree.TreePath;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Shows routes grouped by segments of their paths. The columns are the same as in the list.
 */
public class RoutesTreeTable extends TreeTable implements UiDataProvider, RoutesComponent {

    // Bigger trees are collapsed when they are shown for the first time.
    private static final int MAX_EXPANDED_ROWS = 100;

    private static final Object DEFAULT_OWNER = new Object();


    /**
     * Selected node. It's found again after the tree is built from new routes.
     */
    private record NodeKey(@NotNull String path, @Nullable RouteKey route) {
        static NodeKey of(RouteTreeNode node) {
            return new NodeKey(node.getPath(), node.getRoute() == null ? null : RouteKey.of(node.getRoute()));
        }
    }


    private final RoutesFilter filter;
    private final RoutesTreeModel model;
    private final RouteColumnsController columns;

    private List<Route> routes = List.of();
    private final Supplier<RoutesView.State> settings;

    // Values which were used to build the shown tree.
    private boolean mountedRoutesVisible = true;
    private boolean groupsFirst = false;

    // Paths of nodes expanded by a user in the tree of every module. They are not changed while
    // something is being searched for, as all branches are expanded then.
    private final Map<Object, Set<String>> expandedPaths = new WeakHashMap<>();
    private Object owner = DEFAULT_OWNER;
    private boolean isUpdating = false;


    RoutesTreeTable(@NotNull RoutesFilter filter, @NotNull Supplier<RoutesView.State> settings) {
        this(filter, new RoutesTreeModel(filter, RouteTreeBuilder.build(List.of(), filter::isShown, false)), settings);
    }


    private RoutesTreeTable(RoutesFilter filter, RoutesTreeModel model, Supplier<RoutesView.State> settings) {
        super(model);

        this.filter = filter;
        this.model = model;
        this.settings = settings;

        setRootVisible(false);
        getTree().setShowsRootHandles(true);
        // A double click opens routes, groups are expanded by this class.
        getTree().setToggleClickCount(0);

        setTreeCellRenderer(new PathRenderer());
        setDefaultRenderer(RouteTreeNode.class, new CellRenderer());
        setIntercellSpacing(new Dimension(0, 0));
        updateAppearance();

        columns = new RouteColumnsController(this, true, settings);
        addMouseListener(new RoutesPopupHandler(this));

        getTree().addTreeExpansionListener(new TreeExpansionListener() {
            @Override
            public void treeExpanded(TreeExpansionEvent event) {
                onExpansionChanged(event, true);
            }

            @Override
            public void treeCollapsed(TreeExpansionEvent event) {
                onExpansionChanged(event, false);
            }
        });
    }


    @Override
    public void updateUI() {
        super.updateUI();

        // Is null while the superclass is being constructed.
        if (columns != null)
            updateAppearance();
    }


    // The theme resets these properties every time when it's changed.
    private void updateAppearance() {
        int rowHeight = RoutesTable.calculateRowHeight(this);
        setRowHeight(rowHeight);
        // The table only increases the height of the tree.
        getTree().setRowHeight(rowHeight);
        // Aligns arrows with the header of the column.
        getTree().setBorder(JBUI.Borders.emptyLeft(8));
    }


    private void onExpansionChanged(TreeExpansionEvent event, boolean isExpanded) {
        if (isUpdating || filter.isActive())
            return;

        String path = ((RouteTreeNode) event.getPath().getLastPathComponent()).getPath();
        if (isExpanded)
            getExpandedPaths().add(path);
        else
            getExpandedPaths().remove(path);
    }


    private Set<String> getExpandedPaths() {
        return expandedPaths.computeIfAbsent(owner, key -> new HashSet<>());
    }


    /**
     * Shows routes.
     *
     * @param routes All routes in the order of declaration.
     * @param owner Module the routes belong to. Expanded nodes are remembered for every module.
     */
    void setRoutes(@NotNull List<Route> routes, @Nullable Object owner) {
        this.routes = routes;
        this.owner = owner == null ? DEFAULT_OWNER : owner;

        update(buildTree(), node -> true);
    }


    private RouteTreeNode buildTree() {
        mountedRoutesVisible = filter.isMountedRoutesVisible();
        groupsFirst = settings.get().groupsFirst;

        return RouteTreeBuilder.build(routes, filter::isShown, groupsFirst);
    }


    /**
     * Should be called when the filter or the order of nodes is changed.
     */
    void update() {
        // Routes of engines are hidden from the tree itself, not only from the view, so chains of
        // segments are merged properly.
        boolean isTreeChanged = mountedRoutesVisible != filter.isMountedRoutesVisible() ||
                groupsFirst != settings.get().groupsFirst;

        // Parents of found routes are not selected, otherwise Enter opens a route which doesn't match.
        update(isTreeChanged ? buildTree() : model.getRoot(),
                node -> !filter.isActive() || model.isFound(node));
    }


    /**
     * @param canBeSelected Checks whether a node, which was selected before the update, can stay selected.
     */
    private void update(RouteTreeNode root, Predicate<RouteTreeNode> canBeSelected) {
        Set<NodeKey> selected = getSelectedNodes().stream().map(NodeKey::of).collect(Collectors.toSet());
        // Otherwise the tree selects all these rows again every time when a node is expanded.
        clearSelection();

        isUpdating = true;
        try {
            model.update(root);
            restoreExpansion();
        } finally {
            isUpdating = false;
        }

        restoreSelection(selected, canBeSelected);
    }


    private void restoreExpansion() {
        List<TreePath> paths = new ArrayList<>();
        TreePath rootPath = new TreePath(model.getRoot());

        if (filter.isActive())
            collectPaths(rootPath, node -> true, paths);
        else {
            // There is nothing to remember until routes are loaded.
            if (!expandedPaths.containsKey(owner) && !routes.isEmpty()) {
                collectPaths(rootPath, node -> true, paths);
                if (countRows(model.getRoot()) > MAX_EXPANDED_ROWS)
                    paths.clear();

                for (TreePath path : paths)
                    getExpandedPaths().add(getLastNode(path).getPath());
            } else {
                Set<String> expanded = expandedPaths.getOrDefault(owner, Set.of());
                collectPaths(rootPath, node -> expanded.contains(node.getPath()), paths);
            }
        }

        getTree().expandPaths(paths);
    }


    /**
     * Collects paths of nodes with children. Skips the whole branch if its parent is not accepted.
     */
    private void collectPaths(TreePath parent, Predicate<RouteTreeNode> accepted, List<TreePath> result) {
        for (RouteTreeNode node : model.getVisibleChildren(getLastNode(parent)))
            if (!model.isLeaf(node) && accepted.test(node)) {
                TreePath path = parent.pathByAddingChild(node);
                result.add(path);
                collectPaths(path, accepted, result);
            }
    }


    private int countRows(RouteTreeNode node) {
        return model.getVisibleChildren(node).stream().mapToInt(child -> 1 + countRows(child)).sum();
    }


    private void restoreSelection(Set<NodeKey> keys, Predicate<RouteTreeNode> canBeSelected) {
        List<TreePath> paths = new ArrayList<>();
        if (!keys.isEmpty())
            collectSelectedPaths(new TreePath(model.getRoot()), new HashSet<>(keys), canBeSelected, paths);

        // The first found route can be opened at once by Enter.
        if (paths.isEmpty() && filter.isActive()) {
            TreePath path = findPath(new TreePath(model.getRoot()), model::isFound);
            if (path != null)
                paths = List.of(path);
        }

        select(paths);
    }


    private void collectSelectedPaths(TreePath parent, Set<NodeKey> keys, Predicate<RouteTreeNode> canBeSelected,
                                      List<TreePath> result) {
        for (RouteTreeNode node : model.getVisibleChildren(getLastNode(parent))) {
            TreePath path = parent.pathByAddingChild(node);
            // Only the first one is selected if there are several nodes with the same key.
            if (keys.remove(NodeKey.of(node)) && canBeSelected.test(node))
                result.add(path);

            collectSelectedPaths(path, keys, canBeSelected, result);
        }
    }


    /**
     * Selects nodes by a single event, as details of the selected route are updated by every one.
     */
    private void select(List<TreePath> paths) {
        clearSelection();
        getTree().expandPaths(paths.stream().map(TreePath::getParentPath).distinct().toList());

        getSelectionModel().setValueIsAdjusting(true);
        try {
            for (TreePath path : paths) {
                int row = getTree().getRowForPath(path);
                if (row >= 0)
                    addRowSelectionInterval(row, row);
            }
        } finally {
            getSelectionModel().setValueIsAdjusting(false);
        }

        if (getSelectedRow() >= 0)
            scrollRectToVisible(getCellRect(getSelectedRow(), 0, true));
    }


    @Nullable
    private TreePath findPath(TreePath parent, Predicate<RouteTreeNode> condition) {
        for (RouteTreeNode node : model.getVisibleChildren(getLastNode(parent))) {
            TreePath path = parent.pathByAddingChild(node);
            TreePath found = condition.test(node) ? path : findPath(path, condition);
            if (found != null)
                return found;
        }

        return null;
    }


    private static RouteTreeNode getLastNode(TreePath path) {
        return (RouteTreeNode) path.getLastPathComponent();
    }


    void expandAll() {
        List<TreePath> selected = getSelectedPaths();
        clearSelection();

        List<TreePath> paths = new ArrayList<>();
        collectPaths(new TreePath(model.getRoot()), node -> true, paths);
        getTree().expandPaths(paths);

        select(selected);
    }


    void collapseAll() {
        List<TreePath> paths = new ArrayList<>();
        collectPaths(new TreePath(model.getRoot()), node -> true, paths);

        // Selected routes are replaced by the rows they are hidden in.
        List<TreePath> selected = getSelectedPaths().stream().map(RoutesTreeTable::getTopLevelPath).distinct().toList();
        clearSelection();

        // Nested nodes should be collapsed before their parents.
        getTree().collapsePaths(paths.reversed());

        select(selected);
    }


    private List<TreePath> getSelectedPaths() {
        return Arrays.stream(getSelectedRows()).mapToObj(getTree()::getPathForRow).toList();
    }


    private static TreePath getTopLevelPath(TreePath path) {
        TreePath result = path;
        while (result.getPathCount() > 2)
            result = result.getParentPath();

        return result;
    }


    /**
     * Should be called when settings of columns are changed.
     */
    void updateColumns() {
        columns.update();
    }


    @NotNull
    RouteTreeNode getNode(int row) {
        return getLastNode(getTree().getPathForRow(row));
    }


    @NotNull
    private List<RouteTreeNode> getSelectedNodes() {
        List<RouteTreeNode> result = new ArrayList<>();
        for (int row : getSelectedRows()) {
            TreePath path = getTree().getPathForRow(row);
            if (path != null)
                result.add(getLastNode(path));
        }

        return result;
    }


    /**
     * Returns selected node if it's the only one.
     */
    @Nullable
    RouteTreeNode getSelectedNode() {
        List<RouteTreeNode> nodes = getSelectedNodes();
        return nodes.size() == 1 ? nodes.get(0) : null;
    }


    int getVisibleRouteCount(@NotNull RouteTreeNode node) {
        return model.getVisibleRouteCount(node);
    }


    @NotNull
    @Override
    public JBTable getTable() {
        return this;
    }


    @NotNull
    @Override
    public List<Route> getSelectedRoutes() {
        return getSelectedNodes().stream().map(RouteTreeNode::getRoute).filter(Objects::nonNull).toList();
    }


    @Override
    public boolean selectRoute(@NotNull RouteKey key) {
        TreePath path = findPath(new TreePath(model.getRoot()),
                node -> node.getRoute() != null && key.equals(RouteKey.of(node.getRoute())));
        if (path == null)
            return false;

        select(List.of(path));
        return true;
    }


    @Override
    public void open(int row) {
        if (row < 0 || row >= getRowCount())
            return;

        Route route = getNode(row).getRoute();
        if (route != null)
            route.navigate(false);
        else if (getTree().isExpanded(row))
            getTree().collapseRow(row);
        else
            getTree().expandRow(row);
    }


    /**
     * Returns false if a user clicks the arrow which expands a node or the space before it.
     */
    @Override
    public boolean isRouteClicked(@NotNull MouseEvent e) {
        int row = rowAtPoint(e.getPoint());
        int column = columnAtPoint(e.getPoint());
        if (row < 0 || convertColumnIndexToModel(column) != RouteColumns.Column.PATH.ordinal())
            return row >= 0;

        Rectangle bounds = getTree().getRowBounds(row);
        return bounds != null && e.getX() - getCellRect(row, column, false).x >= bounds.x;
    }


    /**
     * The platform sets a tooltip of the last painted path to the whole table, so it should not be used
     * for other columns.
     */
    @Override
    public String getToolTipText(@NotNull MouseEvent e) {
        int row = rowAtPoint(e.getPoint());
        int column = columnAtPoint(e.getPoint());
        if (row < 0 || column < 0)
            return null;

        if (convertColumnIndexToModel(column) == RouteColumns.Column.PATH.ordinal())
            return super.getToolTipText(e);

        Component cell = prepareRenderer(getCellRenderer(row, column), row, column);
        return cell instanceof JComponent component ? component.getToolTipText() : null;
    }


    @Override
    public void uiDataSnapshot(@NotNull DataSink sink) {
        RouteTreeNode node = getSelectedNode();
        List<?> selected = node != null && node.getRoute() == null ? List.of(node) : getSelectedRoutes();

        sink.set(PlatformDataKeys.SELECTED_ITEMS, selected.toArray());
        sink.set(PlatformDataKeys.SELECTED_ITEM, selected.isEmpty() ? null : selected.get(0));
    }


    private boolean isColumnVisible(RouteColumns.Column column) {
        return convertColumnIndexToView(column.ordinal()) >= 0;
    }


    private class PathRenderer extends ColoredTreeCellRenderer {
        PathRenderer() {
            setIconTextGap(JBUI.scale(6));
        }

        @Override
        public void customizeCellRenderer(@NotNull JTree tree, Object value, boolean selected, boolean expanded,
                                          boolean leaf, int row, boolean hasFocus) {
            if (!(value instanceof RouteTreeNode node))
                return;

            Route route = node.getRoute();
            setIcon(route == null ? null : route.getRequestMethod().getIcon());
            setToolTipText(route == null ? node.getPath() : route.getPathWithMethod());

            // A method is not a part of the path, so it differs from the segments around it.
            if (node.isMethodNode())
                append(node.getLabel(), SimpleTextAttributes.GRAYED_ATTRIBUTES);
            else
                RouteTextPainter.appendLabel(this, node.getLabel(), filter,
                        filter.isActive() && !model.isFound(node));

            if (route == null)
                append("  " + RouteTextPainter.formatRouteCount(model.getVisibleRouteCount(node)),
                        SimpleTextAttributes.GRAYED_ATTRIBUTES);
            else if (model.isFound(node))
                RouteTextPainter.appendHiddenMatch(this, route, filter,
                        isColumnVisible(RouteColumns.Column.ACTION), isColumnVisible(RouteColumns.Column.NAME));
        }
    }


    /**
     * Renders all columns except the path.
     */
    private class CellRenderer extends ColoredTableCellRenderer {
        CellRenderer() {
            // Otherwise the background of a selected row is not painted under the icon.
            setTransparentIconBackground(true);
        }

        @Override
        protected void customizeCellRenderer(@NotNull JTable table, @Nullable Object value, boolean selected,
                                             boolean hasFocus, int row, int column) {
            setBorder(null);
            setIpad(JBUI.insets(0, 8));
            setIconTextGap(JBUI.scale(6));
            setTextAlign(SwingConstants.LEFT);
            setBackground(UIUtil.getTableBackground(selected, table.hasFocus()));
            setForeground(UIUtil.getTableForeground(selected, table.hasFocus()));
            setToolTipText(null);

            Route route = value instanceof RouteTreeNode node ? node.getRoute() : null;
            if (route == null)
                return;

            switch (RouteColumns.Column.values()[table.convertColumnIndexToModel(column)]) {
                case ACTION -> {
                    setIcon(route.getActionIcon());
                    setToolTipText(RouteTextPainter.getActionTooltip(route));
                    RouteTextPainter.appendAction(this, route, filter);
                }

                case NAME -> RouteTextPainter.appendName(this, route, filter);

                case ORDER -> {
                    setTextAlign(SwingConstants.RIGHT);
                    setIpad(JBUI.insets(0, 0, 0, 12));
                    append(String.valueOf(((RouteTreeNode) value).getOrder()), SimpleTextAttributes.GRAYED_ATTRIBUTES);
                }

                case PATH -> {
                    // Is rendered by the tree.
                }
            }
        }
    }
}
