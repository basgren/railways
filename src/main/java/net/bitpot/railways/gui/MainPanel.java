package net.bitpot.railways.gui;

import com.intellij.icons.AllIcons;
import com.intellij.ide.CommonActionsManager;
import com.intellij.ide.TreeExpander;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionToolbar;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.DefaultActionGroup;
import com.intellij.openapi.actionSystem.IdeActions;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.IdeFocusManager;
import com.intellij.ui.AnimatedIcon;
import com.intellij.ui.DocumentAdapter;
import com.intellij.ui.EditorNotificationPanel;
import com.intellij.ui.HyperlinkLabel;
import com.intellij.ui.JBColor;
import com.intellij.ui.JBSplitter;
import com.intellij.ui.OnePixelSplitter;
import com.intellij.ui.ScrollPaneFactory;
import com.intellij.ui.SearchTextField;
import com.intellij.ui.SimpleTextAttributes;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.ProgressBarLoadingDecorator;
import com.intellij.ui.components.SearchFieldWithExtension;
import com.intellij.ui.table.JBTable;
import com.intellij.util.ui.JBDimension;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.NamedColorUtil;
import com.intellij.util.ui.StatusText;
import net.bitpot.railways.actions.MethodFilterGroup;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteKey;
import net.bitpot.railways.models.RouteList;
import net.bitpot.railways.models.RouteTableModel;
import net.bitpot.railways.models.RoutesFilter;
import net.bitpot.railways.models.tree.RouteTreeNode;
import net.bitpot.railways.routesView.PanelState;
import net.bitpot.railways.routesView.RoutesManager;
import net.bitpot.railways.routesView.RoutesView;
import net.bitpot.railways.routesView.RoutesView.ViewMode;
import net.bitpot.railways.routesView.RoutesViewPane;
import net.bitpot.railways.utils.RailwaysUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.TestOnly;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Contents of the Routes tool window. The toolbar is above the routes if the tool window is on the
 * left or on the right, and to the left of them if it's at the bottom.
 */
public class MainPanel {

    /**
     * Menu which is opened by a right click on headers of columns.
     */
    public static final String COLUMNS_MENU_PLACE = "RailwaysColumnsMenu";

    static final String COUNTER_NAME = "Railways.RoutesCounter";

    // Texts are stored by the platform and are the same in all projects.
    static final String HISTORY_KEY = "Railways.SearchHistory";
    private static final int HISTORY_SIZE = 10;

    static final String TOOLBAR_PLACE = "RailwaysToolbar";
    private static final String FILTER_PLACE = "RailwaysFilter";
    private static final String DETAILS_PROPORTION_KEY = "Railways.DetailsProportion";
    private static final float DEFAULT_DETAILS_PROPORTION = 0.73f;
    private static final int MIN_DETAILS_WIDTH = 200;
    private static final int MIN_ROUTES_WIDTH = 350;

    private final Project project;

    private final RoutesFilter filter = new RoutesFilter();
    private final RouteTableModel tableModel = new RouteTableModel(filter);
    private final RoutesTable routesTable = new RoutesTable();

    private final JPanel rootPanel = new JPanel(new BorderLayout());
    private final JPanel routesPanel = new JPanel(new BorderLayout());
    private final SearchTextField filterField = new SearchTextField(HISTORY_KEY);
    private final JBLabel counterLabel = new JBLabel();
    private final EditorNotificationPanel errorPanel =
            new EditorNotificationPanel(EditorNotificationPanel.Status.Error);
    private final HyperlinkLabel errorDetailsLink =
            errorPanel.createActionLabel("Show details", this::showErrorDetails);
    private final HyperlinkLabel errorSettingsLink =
            errorPanel.createActionLabel("Configure…", this::openSettings);
    private final JPanel errorPanelWrapper = new JPanel(new BorderLayout());
    private final RouteDetailsPanel detailsPanel = new RouteDetailsPanel();

    // Thin strip above the routes, the same as in the Git log.
    private final ProgressBarLoadingDecorator progress;

    private final JPanel tablePanel = new JPanel(new CardLayout());
    private final RoutesTreeTable routesTree;
    private final RouteColumnsController tableColumns;

    private final TreeExpander treeExpander;
    private final AnAction expandAllAction;
    private final AnAction collapseAllAction;

    private ViewMode viewMode = ViewMode.LIST;
    private RoutesView.State settings = new RoutesView.State();

    @Nullable private ActionToolbar toolbar;
    @Nullable private ActionToolbar viewToolbar;
    @Nullable private Boolean isVertical;
    private boolean isDetailsVisible = true;

    // A pane that is used as a data source for the Routes panel.
    @Nullable private RoutesViewPane dataSource;
    @Nullable private RouteList routes;
    @Nullable private Object routesOwner;
    private final Map<Object, RouteKey> selectedRoutes = new WeakHashMap<>();
    private PanelState state = PanelState.NOT_LOADED;

    // Errors of these managers were closed by a user, so they are not shown until the next update.
    private final Set<RoutesManager> closedErrors = Collections.newSetFromMap(new WeakHashMap<>());


    public MainPanel(@NotNull Project project, @NotNull Disposable parentDisposable) {
        this.project = project;

        progress = new ProgressBarLoadingDecorator(tablePanel, parentDisposable, 0);
        progress.setLoadingText("");

        routesTable.setModel(tableModel);
        routesTable.setDefaultRenderer(Route.class, new RouteCellRenderer(filter));
        routesTable.setDefaultRenderer(Object.class, new FilterHighlightRenderer(filter));
        tableColumns = new RouteColumnsController(routesTable, false, () -> settings);
        routesTree = new RoutesTreeTable(filter, () -> settings);

        treeExpander = new RoutesTreeExpander();
        expandAllAction = CommonActionsManager.getInstance().createExpandAllAction(treeExpander, rootPanel);
        collapseAllAction = CommonActionsManager.getInstance().createCollapseAllAction(treeExpander, rootPanel);

        tablePanel.setOpaque(false);
        for (RoutesComponent component : getComponents()) {
            tablePanel.add(ScrollPaneFactory.createScrollPane(component.getTable(), true), getCard(component));
            initComponent(component);
        }

        initFilterField();
        initErrorPanel();
        initRoutesPanel();

        initKeyboard(parentDisposable);

        filter.addListener(this::onFilterChanged);

        // Text of the details is not created again by itself, unlike cells of the tables.
        ApplicationManager.getApplication().getMessageBus().connect(parentDisposable)
                .subscribe(EditorColorsManager.TOPIC, scheme -> refresh());

        setOrientation(true);
        applyState();
    }


    private List<RoutesComponent> getComponents() {
        return List.of(routesTable, routesTree);
    }


    @NotNull
    private RoutesComponent getCurrentComponent() {
        return viewMode == ViewMode.TREE ? routesTree : routesTable;
    }


    private String getCard(RoutesComponent component) {
        return (component == routesTree ? ViewMode.TREE : ViewMode.LIST).name();
    }


    private void initComponent(RoutesComponent component) {
        JBTable table = component.getTable();

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e) && component.isRouteClicked(e))
                    component.open(table.rowAtPoint(e.getPoint()));
            }
        });

        table.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    component.open(table.getSelectedRow());
                    e.consume();
                }
            }

            // Text typed in the table goes to the filter.
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (e.isControlDown() || e.isAltDown() || e.isMetaDown() || c == KeyEvent.CHAR_UNDEFINED ||
                        Character.isISOControl(c) || Character.isWhitespace(c))
                    return;

                filterField.setText(filterField.getText() + c);
                filterField.requestFocusInWindow();
                e.consume();
            }
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && component == getCurrentComponent())
                updateDetails();
        });
    }


    private void initFilterField() {
        filterField.setHistorySize(HISTORY_SIZE);
        filterField.getTextEditor().getEmptyText().setText("Path, action or name");
        filterField.addDocumentListener(new DocumentAdapter() {
            @Override
            protected void textChanged(@NotNull DocumentEvent e) {
                filter.setFilterText(filterField.getText());
            }
        });

        counterLabel.setName(COUNTER_NAME);
        counterLabel.setForeground(NamedColorUtil.getInactiveTextColor());
        counterLabel.setBorder(JBUI.Borders.empty(0, 4));
    }


    private void initKeyboard(Disposable parentDisposable) {
        DumbAwareAction.create(e -> filterField.requestFocusInWindow())
                .registerCustomShortcutSet(ActionManager.getInstance().getAction(IdeActions.ACTION_FIND)
                        .getShortcutSet(), rootPanel, parentDisposable);

        filterField.addKeyboardListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                JBTable table = getCurrentComponent().getTable();

                if (e.getKeyCode() == KeyEvent.VK_DOWN && table.getRowCount() > 0) {
                    if (table.getSelectedRow() < 0)
                        table.setRowSelectionInterval(0, 0);

                    table.requestFocusInWindow();
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    // It's also added by the field itself when the focus is lost.
                    filterField.addCurrentTextToHistory();
                    getCurrentComponent().open(table.getSelectedRow());
                    e.consume();
                }
            }
        });
    }


    private void onFilterChanged() {
        // The tree is updated only when it's shown.
        if (viewMode == ViewMode.TREE)
            routesTree.update();

        // The first found route can be opened at once by Enter.
        if (filter.isActive() && routesTable.getSelectedRow() < 0 && routesTable.getRowCount() > 0)
            routesTable.setRowSelectionInterval(0, 0);

        updateDetails();
        updateMessages();
    }


    private void initErrorPanel() {
        errorPanel.setCloseAction(() -> {
            RoutesManager manager = getRoutesManager();
            if (manager != null)
                closedErrors.add(manager);

            setErrorVisible(false);
        });

        errorPanelWrapper.setBorder(JBUI.Borders.empty(0, 8, 8, 8));
        errorPanelWrapper.setOpaque(false);
        errorPanelWrapper.add(errorPanel, BorderLayout.CENTER);
    }


    private void setErrorVisible(boolean visible) {
        errorPanel.setVisible(visible);
        errorPanelWrapper.setVisible(visible);
    }


    private void initRoutesPanel() {
        JPanel filterPanel = new JPanel(new BorderLayout());
        filterPanel.setBorder(JBUI.Borders.empty(4, 8));
        filterPanel.setOpaque(false);
        filterPanel.add(new SearchFieldWithExtension(createMethodFilter(), filterField), BorderLayout.CENTER);
        filterPanel.add(counterLabel, BorderLayout.EAST);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);
        topPanel.add(filterPanel, BorderLayout.NORTH);
        topPanel.add(errorPanelWrapper, BorderLayout.CENTER);

        routesPanel.setOpaque(false);
        routesPanel.add(topPanel, BorderLayout.NORTH);
        routesPanel.add(progress.getComponent(), BorderLayout.CENTER);
        routesPanel.setMinimumSize(new JBDimension(MIN_ROUTES_WIDTH, 0));

        detailsPanel.setMinimumSize(new JBDimension(MIN_DETAILS_WIDTH, 0));
    }


    /**
     * Arranges the components. Can be called very often, so it does nothing if the orientation is
     * the same: components lose the focus and mouse clicks when they are added again.
     *
     * @param isVertical True if the tool window is on the left or on the right.
     */
    public void setOrientation(boolean isVertical) {
        if (this.isVertical != null && this.isVertical == isVertical)
            return;

        this.isVertical = isVertical;
        Component focusOwner = IdeFocusManager.getInstance(project).getFocusOwner();
        boolean restoreFocus = focusOwner != null && SwingUtilities.isDescendingFrom(focusOwner, routesPanel);

        rootPanel.removeAll();

        JPanel toolbarPanel = new JPanel(new BorderLayout());
        toolbarPanel.setOpaque(false);

        if (isVertical) {
            toolbar = createToolbar(true, "railways.MainToolbar");
            viewToolbar = createToolbar(true, "railways.ViewToolbar");
            toolbarPanel.add(toolbar.getComponent(), BorderLayout.CENTER);
            toolbarPanel.add(viewToolbar.getComponent(), BorderLayout.EAST);

            toolbarPanel.setBorder(JBUI.Borders.empty(0, 5));
            detailsPanel.setBorder(JBUI.Borders.compound(
                    JBUI.Borders.customLineTop(JBColor.border()), JBUI.Borders.empty(8, 12)));

            rootPanel.add(toolbarPanel, BorderLayout.NORTH);
            rootPanel.add(routesPanel, BorderLayout.CENTER);
            rootPanel.add(detailsPanel, BorderLayout.SOUTH);
        } else {
            toolbar = createToolbar(false, "railways.MainToolbar", "railways.ViewToolbar");
            viewToolbar = null;
            toolbarPanel.add(toolbar.getComponent(), BorderLayout.CENTER);

            toolbarPanel.setBorder(JBUI.Borders.customLineRight(JBColor.border()));
            detailsPanel.setBorder(JBUI.Borders.empty(8, 12));

            JBSplitter splitter = new OnePixelSplitter(false, DEFAULT_DETAILS_PROPORTION);
            splitter.setAndLoadSplitterProportionKey(DETAILS_PROPORTION_KEY);
            splitter.setHonorComponentsMinimumSize(true);
            splitter.setFirstComponent(routesPanel);
            splitter.setSecondComponent(detailsPanel);

            rootPanel.add(toolbarPanel, BorderLayout.WEST);
            rootPanel.add(splitter, BorderLayout.CENTER);
        }

        rootPanel.revalidate();
        rootPanel.repaint();

        if (restoreFocus)
            focusOwner.requestFocusInWindow();
    }


    private JComponent createMethodFilter() {
        ActionToolbar result = ActionManager.getInstance().createActionToolbar(FILTER_PLACE,
                new DefaultActionGroup(new MethodFilterGroup(filter)), true);
        result.setTargetComponent(rootPanel);
        result.setMinimumButtonSize(new JBDimension(22, 22));
        result.setReservePlaceAutoPopupIcon(false);

        JComponent component = result.getComponent();
        component.setBorder(JBUI.Borders.empty());
        component.setOpaque(false);
        return component;
    }


    private ActionToolbar createToolbar(boolean isHorizontal, String... groupIds) {
        ActionManager actionManager = ActionManager.getInstance();

        // Registered groups are shared by all projects, so they are not changed.
        DefaultActionGroup group = new DefaultActionGroup();
        for (String id : groupIds) {
            group.addSeparator();
            group.add(actionManager.getAction(id));

            // They are visible only if the tree is shown.
            if (id.equals("railways.MainToolbar")) {
                group.addSeparator();
                group.add(expandAllAction);
                group.add(collapseAllAction);
            }
        }

        ActionToolbar result = actionManager.createActionToolbar(TOOLBAR_PLACE, group, isHorizontal);
        result.setTargetComponent(rootPanel);
        result.setReservePlaceAutoPopupIcon(false);
        return result;
    }


    /**
     * Sets settings of the view. They are stored by RoutesView.
     */
    public void setSettings(@NotNull RoutesView.State settings) {
        this.settings = settings;
        updateColumns();
        updateSorting();
        setViewMode(settings.viewMode);
    }


    /**
     * Shows routes as a list or as a tree. The same route stays selected.
     */
    public void setViewMode(@NotNull ViewMode newMode) {
        if (viewMode == newMode)
            return;

        RoutesComponent previous = getCurrentComponent();
        List<Route> selected = previous.getSelectedRoutes();
        boolean isFocused = previous.getTable().isFocusOwner();

        viewMode = newMode;
        if (viewMode == ViewMode.TREE && routes != null)
            routesTree.setRoutes(routes, routesOwner);

        RoutesComponent current = getCurrentComponent();
        ((CardLayout) tablePanel.getLayout()).show(tablePanel, getCard(current));
        if (selected.size() == 1)
            current.selectRoute(RouteKey.of(selected.get(0)));
        if (isFocused)
            current.getTable().requestFocusInWindow();

        updateDetails();
        updateToolbars();
    }


    /**
     * Should be called when settings of columns are changed.
     */
    public void updateColumns() {
        tableColumns.update();
        routesTree.updateColumns();
    }


    /**
     * Should be called when settings of sorting are changed.
     */
    public void updateSorting() {
        tableModel.setAlphabetical(settings.listAlphabetical);

        // Otherwise the tree is built when it's shown.
        if (viewMode == ViewMode.TREE)
            routesTree.update();
    }


    public JPanel getRootPanel() {
        return rootPanel;
    }


    @NotNull
    public RoutesFilter getRouteFilter() {
        return filter;
    }


    /**
     * Sets RoutesViewPane as a source of all data that should be displayed in
     * the tool window.
     *
     * @param dataSource A pane which data should be displayed in the tool window.
     */
    public void setDataSource(@NotNull RoutesViewPane dataSource) {
        this.dataSource = dataSource;
    }


    @Nullable
    private RoutesManager getRoutesManager() {
        return dataSource == null ? null : dataSource.getRoutesManager();
    }


    /**
     * Shows routes. Selection is kept if the same route is in the new list.
     *
     * @param owner Module the routes belong to.
     */
    public void setRoutes(@NotNull RouteList newRoutes, @Nullable Object owner) {
        if (routes == newRoutes)
            return;

        RouteKey selected = null;
        if (owner != routesOwner) {
            // Every module has its own selected route.
            RoutesComponent current = getCurrentComponent();
            List<Route> previous = current.getSelectedRoutes();
            selectedRoutes.put(routesOwner, previous.size() == 1 ? RouteKey.of(previous.get(0)) : null);
            selected = selectedRoutes.get(owner);
            current.getTable().clearSelection();
        }

        routes = newRoutes;
        routesOwner = owner;
        tableModel.setRoutes(newRoutes);
        if (viewMode == ViewMode.TREE)
            routesTree.setRoutes(newRoutes, owner);
        if (selected != null)
            getCurrentComponent().selectRoute(selected);

        updateDetails();
        updateMessages();
    }


    /**
     * Shows what happens with the list of routes.
     */
    public void showState(@NotNull PanelState newState) {
        state = newState;
        applyState();
        updateToolbars();
    }


    // Doesn't update the toolbars, as their actions use RoutesView, which can be still being created.
    private void applyState() {
        RoutesManager manager = getRoutesManager();
        if (state.isUpdating())
            closedErrors.remove(manager);

        boolean isTaskNotFound = state == PanelState.REFRESH_TASK_NOT_FOUND;
        errorPanel.setText(isTaskNotFound ? getTaskNotFoundMessage() : "Could not refresh routes");
        errorSettingsLink.setVisible(isTaskNotFound);
        errorDetailsLink.setVisible(!isTaskNotFound);
        setErrorVisible(state.isRefreshError() && !closedErrors.contains(manager));

        if (state.isUpdating())
            progress.startLoading(false);
        else
            progress.stopLoading();

        detailsPanel.setVisible(isDetailsVisible && state.hasRoutes());
        updateMessages();
    }


    private void updateToolbars() {
        if (toolbar != null)
            toolbar.updateActionsAsync();
        if (viewToolbar != null)
            viewToolbar.updateActionsAsync();
    }


    /**
     * Shows or hides details of the selected route. They are always hidden if there are no routes.
     */
    public void setDetailsVisible(boolean value) {
        if (isDetailsVisible == value)
            return;

        isDetailsVisible = value;
        detailsPanel.setVisible(isDetailsVisible && state.hasRoutes());
    }


    @TestOnly
    boolean isProgressShown() {
        return progress.isLoading();
    }


    /**
     * Repaints routes after their actions are found or changed.
     */
    public void refresh() {
        // Use fireTableRowsUpdated to avoid full refresh and to keep selection.
        if (tableModel.getRowCount() > 0)
            tableModel.fireTableRowsUpdated(0, tableModel.getRowCount() - 1);

        routesTree.repaint();

        // Icon and title of the selected route could have changed too.
        updateDetails();
    }


    private void updateDetails() {
        RouteTreeNode node = viewMode == ViewMode.TREE ? routesTree.getSelectedNode() : null;

        if (node != null && node.getRoute() == null)
            detailsPanel.showGroup(node.getPath(), routesTree.getVisibleRouteCount(node));
        else
            showSelectedRoutes(getCurrentComponent().getSelectedRoutes());
    }


    private void showSelectedRoutes(List<Route> selected) {
        // The list can be sorted, so the order is taken from the original one.
        int order = selected.size() == 1 && routes != null ? routes.indexOf(selected.get(0)) + 1 : 0;
        detailsPanel.showRoutes(selected, order);
    }


    private void updateMessages() {
        updateCounter();
        updateEmptyText();
    }


    private void updateCounter() {
        counterLabel.setVisible(state.isUpdating() || state.hasRoutes());

        if (state.isUpdating()) {
            counterLabel.setIcon(AnimatedIcon.Default.INSTANCE);
            counterLabel.setText("");
            counterLabel.setToolTipText("Loading");
            return;
        }

        int total = tableModel.getTotalRoutesCount();

        counterLabel.setIcon(null);
        counterLabel.setText(filter.isActive() ? tableModel.getRowCount() + "/" + total : String.valueOf(total));
        counterLabel.setToolTipText(filter.isActive() ? "Found routes / all routes" : "All routes");
    }


    /**
     * Updates the message that is shown if the table is empty.
     */
    private void updateEmptyText() {
        for (RoutesComponent component : getComponents()) {
            fillEmptyText(component.getTable().getEmptyText());
            component.getTable().repaint();
        }
    }


    private void fillEmptyText(StatusText text) {
        text.clear();

        switch (state) {
            case LOADING -> {
                String environment = getSettings().environment;
                text.appendLine("Loading routes…");
                text.appendLine("Environment: " + (environment == null ? "Default" : environment));
                appendLink(text, "Cancel", this::cancelLoading);
            }

            case LOAD_ERROR -> {
                text.appendLine(AllIcons.General.Error, "Failed to load routes",
                        StatusText.DEFAULT_ATTRIBUTES, null);
                appendLink(text, "Show details", this::showErrorDetails);
                appendLink(text, "Configure…", this::openSettings);
            }

            case TASK_NOT_FOUND -> {
                text.appendLine(AllIcons.General.Error, getTaskNotFoundMessage(),
                        StatusText.DEFAULT_ATTRIBUTES, null);
                appendLink(text, "Configure…", this::openSettings);
            }

            case NOT_LOADED -> {
                text.appendLine("Routes are not loaded");
                appendLink(text, "Load routes", this::loadRoutes);
            }

            case NO_ROUTES -> text.appendLine("No routes in this application");

            case LOADED, REFRESHING, REFRESH_ERROR, REFRESH_TASK_NOT_FOUND -> {
                if (filter.isActive()) {
                    text.appendLine(filter.getFilterText().isBlank() ?
                            "No routes match the selected methods" :
                            "No routes match “" + filter.getFilterText().trim() + "”");
                    appendLink(text, "Clear filter", this::clearFilter);

                    if (tableModel.getHiddenMatchesCount() > 0)
                        appendLink(text, "Show engine routes",
                                () -> RoutesView.getInstance(project).setMountedRoutesVisible(true));
                } else
                    text.appendLine("No routes in this application");
            }
        }
    }


    private String getTaskNotFoundMessage() {
        return "Rake task '" + getSettings().routesTaskName + "' is not found";
    }


    private static void appendLink(StatusText text, String title, Runnable action) {
        text.appendLine(title, SimpleTextAttributes.LINK_PLAIN_ATTRIBUTES, e -> action.run());
    }


    @NotNull
    private RoutesManager.State getSettings() {
        RoutesManager manager = getRoutesManager();
        return manager == null ? new RoutesManager.State() : manager.getState();
    }


    private void loadRoutes() {
        RoutesManager manager = getRoutesManager();
        if (manager != null)
            manager.updateRouteList();
    }


    private void cancelLoading() {
        RoutesManager manager = getRoutesManager();
        if (manager != null)
            manager.cancelRoutesUpdate();
    }


    private void showErrorDetails() {
        RoutesManager manager = getRoutesManager();
        if (manager != null)
            RailwaysUtils.showErrorInfo(manager);
    }


    private void openSettings() {
        RailwaysUtils.invokeAction("railways.settingsAction", project);
    }


    private void clearFilter() {
        filterField.setText("");
        filter.clear();
    }


    private class RoutesTreeExpander implements TreeExpander {
        @Override
        public void expandAll() {
            routesTree.expandAll();
        }

        @Override
        public boolean canExpand() {
            return viewMode == ViewMode.TREE;
        }

        @Override
        public void collapseAll() {
            routesTree.collapseAll();
        }

        @Override
        public boolean canCollapse() {
            return viewMode == ViewMode.TREE;
        }

        @Override
        public boolean isExpandAllVisible() {
            return viewMode == ViewMode.TREE;
        }

        @Override
        public boolean isCollapseAllVisible() {
            return viewMode == ViewMode.TREE;
        }
    }
}
