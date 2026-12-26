package net.bitpot.railways.gui;

import com.intellij.ide.ui.UIDensity;
import com.intellij.ide.ui.UISettings;
import com.intellij.ide.util.PropertiesComponent;
import com.intellij.openapi.actionSystem.ActionGroup;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionToolbar;
import com.intellij.openapi.actionSystem.ActionUiKind;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DefaultActionGroup;
import com.intellij.openapi.actionSystem.impl.SimpleDataContext;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.editor.colors.EditorColorsScheme;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.editor.markup.TextAttributes;
import com.intellij.openapi.util.Disposer;
import com.intellij.testFramework.PlatformTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.ui.EditorNotificationPanel;
import com.intellij.ui.HyperlinkLabel;
import com.intellij.ui.PopupHandler;
import com.intellij.ui.SearchTextField;
import com.intellij.ui.SimpleColoredComponent;
import com.intellij.util.ui.UIUtil;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteKey;
import net.bitpot.railways.models.RouteList;
import net.bitpot.railways.models.RouteTableModel;
import net.bitpot.railways.parser.RailsRoutesParser;
import net.bitpot.railways.routesView.PanelState;
import net.bitpot.railways.routesView.RoutesView;
import net.bitpot.railways.utils.TestUtils;

import javax.swing.*;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Tests states and layout of the Routes panel.
 */
public class MainPanelTest extends BasePlatformTestCase {

    private MainPanel panel;


    @Override
    protected void setUp() throws Exception {
        super.setUp();
        panel = new MainPanel(getProject(), getTestRootDisposable());
    }


    /**
     * Actions of the toolbar use RoutesView, which doesn't exist until its panel is created.
     */
    public void testActionsAreNotUpdatedWhilePanelIsCreated() {
        for (ActionToolbar toolbar : getToolbars())
            assertEmpty(toolbar.getActions());
    }


    public void testMessages() {
        assertMessage(PanelState.LOADING, "Loading routes…");
        assertMessage(PanelState.LOAD_ERROR, "Failed to load routes");
        assertMessage(PanelState.TASK_NOT_FOUND, "Rake task 'routes' is not found");
        assertMessage(PanelState.NOT_LOADED, "Routes are not loaded");
        assertMessage(PanelState.NO_ROUTES, "No routes in this application");
    }


    public void testNothingIsFound() throws Exception {
        showExample(PanelState.LOADED);
        getFilterField().setText("invoices");

        assertEquals("No routes match “invoices”", getMessage());
        assertEquals("0/17", getCounter().getText());
        assertFalse(getTable().getEmptyText().toString().contains("Show engine routes"));
    }


    public void testNothingIsFoundByMethod() throws Exception {
        showExample(PanelState.LOADED);
        panel.getRouteFilter().setMethods(Set.of(RequestMethods.OTHER));

        assertEquals("No routes match the selected methods", getMessage());
    }


    public void testRoutesAreFoundOnlyInHiddenEngines() throws Exception {
        showExample(PanelState.LOADED);
        panel.getRouteFilter().setMountedRoutesVisible(false);
        getFilterField().setText("posts");

        assertEquals("No routes match “posts”", getMessage());
        assertTrue(getTable().getEmptyText().toString().contains("Show engine routes"));
    }


    public void testSelectionDuringSearch() throws Exception {
        showExample(PanelState.LOADED);
        getTable().setRowSelectionInterval(9, 9);
        assertSelected("GET /books/:book_id/comments");

        getFilterField().setText("comments");
        assertSelected("GET /books/:book_id/comments");

        getFilterField().setText("edit");
        assertSelected("GET /books/:id/edit");

        getFilterField().setText("invoices");
        assertSelected();

        getFilterField().setText("POST /books");
        assertSelected("POST /books");

        getFilterField().setText("");
        assertSelected("POST /books");
    }


    public void testNothingIsSelectedWithoutSearch() throws Exception {
        showExample(PanelState.LOADED);
        assertSelected();
    }


    public void testRefreshKeepsSelectionAndFilter() throws Exception {
        showExample(PanelState.LOADED);
        getFilterField().setText("POST ");
        getTable().setRowSelectionInterval(1, 1);
        Route route = getTable().getSelectedRoutes().get(0);

        showExample(PanelState.LOADED);
        assertSelected("POST /books/:book_id/comments");
        assertNotSame(route, getTable().getSelectedRoutes().get(0));
        assertEquals("POST ", getFilterField().getText());
        assertEquals("2/17", getCounter().getText());
    }


    public void testRepaintKeepsSeveralSelectedRoutes() throws Exception {
        showExample(PanelState.LOADED);
        getTable().setRowSelectionInterval(1, 3);

        panel.refresh();
        assertSelected("GET /books", "POST /books", "GET /books/new");

        showExample(PanelState.LOADED);
        assertSelected("GET /books", "POST /books", "GET /books/new");
    }


    public void testKeys() throws Exception {
        showExample(PanelState.LOADED);

        // Letters typed in the table go to the filter.
        press(getTable(), KeyEvent.VK_UNDEFINED, 'p');
        press(getTable(), KeyEvent.VK_UNDEFINED, 'o');
        assertEquals("po", getFilterField().getText());

        press(getTable(), KeyEvent.VK_UNDEFINED, '\n');
        assertEquals("po", getFilterField().getText());
    }


    private void press(JComponent component, int keyCode, char keyChar) {
        KeyEvent event = new KeyEvent(component, KeyEvent.KEY_TYPED, 0, 0, keyCode, keyChar);
        for (KeyListener listener : component.getKeyListeners())
            listener.keyTyped(event);
    }


    private void assertSelected(String... expected) {
        assertEquals(List.of(expected),
                getTable().getSelectedRoutes().stream().map(Route::getPathWithMethod).toList());
    }


    public void testRoutesAreKeptDuringRefreshAndAfterError() throws Exception {
        showExample(PanelState.LOADED);
        assertFalse(isErrorShown());

        panel.showState(PanelState.REFRESHING);
        assertEquals(17, getTable().getRowCount());
        assertFalse(isErrorShown());

        panel.showState(PanelState.REFRESH_ERROR);
        assertEquals(17, getTable().getRowCount());
        assertTrue(isErrorShown());

        panel.showState(PanelState.LOADED);
        assertFalse(isErrorShown());
    }


    public void testRefreshErrorTellsWhatToDo() throws Exception {
        showExample(PanelState.REFRESH_ERROR);
        assertEquals("Could not refresh routes", getErrorPanel().getText());
        assertEquals(List.of("Show details"), getErrorLinks());

        // There are no details in this case, so the only help is to open the settings.
        panel.showState(PanelState.REFRESH_TASK_NOT_FOUND);
        assertTrue(isErrorShown());
        assertEquals(17, getTable().getRowCount());
        assertEquals("Rake task 'routes' is not found", getErrorPanel().getText());
        assertEquals(List.of("Configure…"), getErrorLinks());
    }


    public void testProgressIsShownOverRoutes() throws Exception {
        showExample(PanelState.LOADED);
        assertFalse(panel.isProgressShown());

        for (PanelState state : new PanelState[]{PanelState.REFRESHING, PanelState.LOADING}) {
            panel.showState(state);
            assertTrue(state.name(), panel.isProgressShown());

            panel.showState(PanelState.LOADED);
            assertFalse(panel.isProgressShown());
        }
    }


    public void testFilterIsAlwaysEnabled() throws Exception {
        for (PanelState state : PanelState.values()) {
            showExample(state);
            assertTrue(state.name(), getFilterField().isEnabled());
        }
    }


    public void testCounter() throws Exception {
        showExample(PanelState.LOADED);
        assertEquals("17", getCounter().getText());
        assertEquals("All routes", getCounter().getToolTipText());

        getFilterField().setText("_book");
        assertEquals("4/17", getCounter().getText());
        assertEquals("Found routes / all routes", getCounter().getToolTipText());

        panel.showState(PanelState.REFRESHING);
        assertEquals("", getCounter().getText());
        assertNotNull(getCounter().getIcon());

        panel.showState(PanelState.LOAD_ERROR);
        assertFalse(getCounter().isVisible());

        panel.showState(PanelState.LOADED);
        assertTrue(getCounter().isVisible());
        assertEquals("4/17", getCounter().getText());
        assertNull(getCounter().getIcon());
    }


    public void testOrientationIsChanged() throws Exception {
        showExample(PanelState.LOADED);
        getFilterField().setText("comments");
        getTable().setRowSelectionInterval(1, 1);

        for (boolean vertical : new boolean[]{false, true}) {
            panel.setOrientation(vertical);

            assertEquals("comments", getFilterField().getText());
            assertEquals(1, getTable().getSelectedRow());
            for (ActionToolbar toolbar : getToolbars())
                assertEquals(vertical ? SwingConstants.HORIZONTAL : SwingConstants.VERTICAL,
                        toolbar.getOrientation());
        }
    }


    public void testRegisteredGroupIsNotChanged() {
        DefaultActionGroup group = (DefaultActionGroup) ActionManager.getInstance().getAction("railways.MainToolbar");
        int count = group.getChildrenCount();

        new MainPanel(getProject(), getTestRootDisposable());
        assertEquals(count, group.getChildrenCount());
    }


    public void testDetailsAreHiddenUntilRoutesAreLoaded() throws Exception {
        showExample(PanelState.LOADING);
        assertFalse(getDetails().isVisible());

        panel.showState(PanelState.LOADED);
        assertTrue(getDetails().isVisible());

        panel.showState(PanelState.LOAD_ERROR);
        assertFalse(getDetails().isVisible());
    }


    public void testDetailsCanBeHidden() throws Exception {
        showExample(PanelState.LOADED);

        panel.setDetailsVisible(false);
        assertFalse(getDetails().isVisible());

        panel.showState(PanelState.REFRESHING);
        assertFalse(getDetails().isVisible());

        panel.setDetailsVisible(true);
        assertTrue(getDetails().isVisible());

        panel.showState(PanelState.LOAD_ERROR);
        panel.setDetailsVisible(true);
        assertFalse("There is nothing to describe", getDetails().isVisible());
    }


    public void testDetailsFollowColorScheme() throws Exception {
        TextAttributesKey key = TextAttributesKey.find("RUBY_SYMBOL");
        EditorColorsScheme scheme = EditorColorsManager.getInstance().getGlobalScheme();
        TextAttributes saved = scheme.getAttributes(key);

        showExample(PanelState.LOADED);
        getTable().setRowSelectionInterval(4, 4);
        try {
            scheme.setAttributes(key, new TextAttributes(Color.MAGENTA, null, null, null, Font.PLAIN));
            ApplicationManager.getApplication().getMessageBus().syncPublisher(EditorColorsManager.TOPIC)
                    .globalSchemeChange(scheme);

            SimpleColoredComponent path = UIUtil.findComponentOfType(getDetails(), SimpleColoredComponent.class);
            SimpleColoredComponent.ColoredIterator iterator = path.iterator();
            List<Color> colors = new ArrayList<>();
            while (iterator.hasNext()) {
                iterator.next();
                colors.add(iterator.getTextAttributes().getFgColor());
            }
            assertTrue(colors.toString(), colors.contains(Color.MAGENTA));
        } finally {
            scheme.setAttributes(key, saved);
        }
    }


    public void testColumnsDependOnWidth() throws Exception {
        showExample(PanelState.LOADED);
        getTable().setRowSelectionInterval(4, 4);

        resizeTable(600);
        assertEquals(List.of("Path", "Action", "Name"), getColumns());

        resizeTable(380);
        assertEquals(List.of("Path", "Action"), getColumns());
        assertEquals(213, getTable().getColumnModel().getColumn(0).getWidth());
        assertSelected("GET /books/:id");

        resizeTable(260);
        assertEquals(List.of("Path"), getColumns());

        // New data doesn't bring hidden columns back.
        showExample(PanelState.LOADED);
        getFilterField().setText("books");
        assertEquals(List.of("Path"), getColumns());
    }


    public void testColumnSettings() throws Exception {
        RoutesView.State settings = new RoutesView.State();
        settings.nameColumn = false;
        settings.columnWidths.put("PATH,ACTION", "0.2500,0.7500");
        panel.setSettings(settings);
        showExample(PanelState.LOADED);

        resizeTable(600);
        assertEquals(List.of("Path", "Action"), getColumns());
        assertEquals(150, getTable().getColumnModel().getColumn(0).getWidth());

        settings.nameColumn = true;
        panel.updateColumns();
        assertEquals(List.of("Path", "Action", "Name"), getColumns());

        settings.actionColumn = false;
        panel.updateColumns();
        assertEquals(List.of("Path", "Name"), getColumns());

        settings.nameColumn = false;
        panel.updateColumns();
        assertEquals(List.of("Path"), getColumns());
    }


    public void testSortedList() throws Exception {
        RoutesView.State settings = new RoutesView.State();
        panel.setSettings(settings);
        showExample(PanelState.LOADED);
        getTable().setRowSelectionInterval(12, 12);
        assertSelected("GET /no-method");

        settings.listAlphabetical = true;
        panel.updateSorting();
        assertEquals(List.of("/", "/api/books", "/blog", "/blog/posts", "/books"), getPaths().subList(0, 5));
        assertSelected("GET /no-method");
        assertTrue("The order is the same as in routes.rb", getDetailTexts().contains("#13"));

        showExample(PanelState.LOADED);
        getFilterField().setText("new");
        getFilterField().setText("/books");
        assertEquals(List.of("/api/books", "/books", "/books", "/books/new"), getPaths().subList(0, 4));

        getFilterField().setText("");
        settings.listAlphabetical = false;
        panel.updateSorting();
        assertEquals(List.of("/", "/books", "/books", "/books/new"), getPaths().subList(0, 4));
        assertEquals("/*unmatched", getPaths().get(16));
    }


    private List<String> getPaths() {
        RouteTableModel model = (RouteTableModel) getTable().getModel();
        return IntStream.range(0, model.getRowCount()).mapToObj(row -> model.getRoute(row).getShortPath()).toList();
    }


    /**
     * The menu is opened by a right click on the header, the order is offered only in the tree.
     */
    public void testColumnsMenu() {
        assertEquals(List.of("Action Column", "Name Column"), getColumnsMenu());

        RoutesView.getInstance(getProject()).setViewMode(RoutesView.ViewMode.TREE);
        try {
            assertEquals(List.of("Action Column", "Name Column", "Order Column"), getColumnsMenu());
        } finally {
            RoutesView.getInstance(getProject()).setViewMode(RoutesView.ViewMode.LIST);
        }

        for (JTable table : List.of(getTable(), getTree()))
            assertTrue(Arrays.stream(table.getTableHeader().getMouseListeners())
                    .anyMatch(PopupHandler.class::isInstance));
    }


    private List<String> getColumnsMenu() {
        ActionGroup group = (ActionGroup) ActionManager.getInstance().getAction("railways.columnsMenu");
        return Arrays.stream(group.getChildren(null)).map(action -> {
            AnActionEvent event = AnActionEvent.createEvent(action, SimpleDataContext.getProjectContext(getProject()),
                    null, MainPanel.COLUMNS_MENU_PLACE, ActionUiKind.POPUP, null);
            action.update(event);
            return event.getPresentation().isEnabledAndVisible() ? event.getPresentation().getText() : null;
        }).filter(Objects::nonNull).toList();
    }


    public void testSearchHistory() throws Exception {
        // The history is shared by all panels, including the ones of other tests.
        PropertiesComponent.getInstance().unsetValue(MainPanel.HISTORY_KEY);
        Disposer.register(getTestRootDisposable(),
                () -> PropertiesComponent.getInstance().unsetValue(MainPanel.HISTORY_KEY));
        panel = new MainPanel(getProject(), getTestRootDisposable());
        showExample(PanelState.LOADED);

        getFilterField().setText("books");
        getFilterField().setText("comments");
        assertEquals("Texts are not stored while a user is typing", List.of(), getFilterField().getHistory());

        KeyEvent enter = new KeyEvent(getFilterField().getTextEditor(), KeyEvent.KEY_PRESSED, 0, 0,
                KeyEvent.VK_ENTER, '\n');
        for (KeyListener listener : getFilterField().getTextEditor().getKeyListeners())
            listener.keyPressed(enter);
        assertEquals(List.of("comments"), getFilterField().getHistory());

        MainPanel another = new MainPanel(getProject(), getTestRootDisposable());
        SearchTextField field = UIUtil.findComponentOfType(another.getRootPanel(), SearchTextField.class);
        assertEquals("History is restored", List.of("comments"), field.getHistory());
        assertEquals("", field.getText());
    }


    public void testCompactMode() {
        assertRowHeight(28);

        UISettings settings = UISettings.getInstance();
        UIDensity density = settings.getUiDensity();
        try {
            settings.setUiDensity(UIDensity.COMPACT);
            SwingUtilities.updateComponentTreeUI(panel.getRootPanel());
            assertRowHeight(26);
        } finally {
            settings.setUiDensity(density);
        }

        SwingUtilities.updateComponentTreeUI(panel.getRootPanel());
        assertRowHeight(28);
    }


    private void assertRowHeight(int expected) {
        assertEquals(expected, getTable().getRowHeight());
        assertEquals(expected, getTree().getRowHeight());
        assertEquals(expected, getTree().getTree().getRowHeight());
    }


    public void testSwitchKeepsSelection() throws Exception {
        showExample(PanelState.LOADED);
        getTable().setRowSelectionInterval(7, 7);
        assertSelected("DELETE /books/:id");

        panel.setViewMode(RoutesView.ViewMode.TREE);
        assertTrue(getTree().getParent().getParent().isVisible());
        assertEquals(List.of("DELETE /books/:id"),
                getTree().getSelectedRoutes().stream().map(Route::getPathWithMethod).toList());

        getTree().selectRoute(new RouteKey("PUT", "/books/:id(.:format)", "books#update"));
        panel.setViewMode(RoutesView.ViewMode.LIST);
        assertSelected("PUT /books/:id");
        assertFalse(getTree().getParent().getParent().isVisible());
    }


    public void testDetailsOfGroup() throws Exception {
        panel.setViewMode(RoutesView.ViewMode.TREE);
        showExample(PanelState.LOADED);
        getTree().setRowSelectionInterval(5, 5);

        assertEquals("/books", getTree().getSelectedNode().getPath());
        assertEquals(List.of("/books", "10 routes"), getDetailTexts());

        assertTrue(getTree().selectRoute(new RouteKey("GET", "/no-method(.:format)", "books#no_method")));
        assertTrue(getDetailTexts().contains("#13"));
    }


    private List<String> getDetailTexts() {
        return UIUtil.findComponentsOfType(getDetails(), SimpleColoredComponent.class).stream()
                .map(label -> label.getCharSequence(false).toString()).filter(text -> !text.isEmpty()).toList();
    }


    public void testMessagesInTree() throws Exception {
        panel.setViewMode(RoutesView.ViewMode.TREE);
        showExample(PanelState.LOADED);
        getFilterField().setText("invoices");

        assertEquals(0, getTree().getRowCount());
        assertTrue(getTree().getEmptyText().toString().startsWith("No routes match “invoices”"));
        assertEquals("0/17", getCounter().getText());
    }


    public void testSelectionIsKeptForEveryModule() throws Exception {
        RouteList first = new RailsRoutesParser(getModule())
                .parse(TestUtils.readTestData("treeview/design_example.txt"), null);
        RouteList second = new RailsRoutesParser(getModule())
                .parse(TestUtils.readTestData("treeview/3_route_nodes_sorting.txt"), null);

        panel.showState(PanelState.LOADED);
        panel.setRoutes(first, "First");
        getTable().setRowSelectionInterval(4, 4);
        panel.setRoutes(second, "Second");
        assertSelected();

        panel.setRoutes(first, "First");
        assertSelected("GET /books/:id");
    }


    private RoutesTreeTable getTree() {
        return UIUtil.findComponentOfType(panel.getRootPanel(), RoutesTreeTable.class);
    }


    private void resizeTable(int width) {
        getTable().setSize(width, 500);
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue();
        getTable().doLayout();
    }


    private List<Object> getColumns() {
        return Collections.list(getTable().getColumnModel().getColumns()).stream()
                .map(TableColumn::getHeaderValue).toList();
    }


    private void showExample(PanelState state) throws Exception {
        RouteList routes = new RailsRoutesParser(getModule())
                .parse(TestUtils.readTestData("treeview/design_example.txt"), null);
        panel.setRoutes(routes, null);
        panel.showState(state);
    }


    private void assertMessage(PanelState state, String expected) {
        panel.showState(state);
        assertEquals(expected, getMessage());
    }


    private String getMessage() {
        return getTable().getEmptyText().toString().lines().findFirst().orElse("");
    }


    private RoutesTable getTable() {
        return UIUtil.findComponentOfType(panel.getRootPanel(), RoutesTable.class);
    }


    private SearchTextField getFilterField() {
        return UIUtil.findComponentOfType(panel.getRootPanel(), SearchTextField.class);
    }


    private RouteDetailsPanel getDetails() {
        return UIUtil.findComponentOfType(panel.getRootPanel(), RouteDetailsPanel.class);
    }


    private JLabel getCounter() {
        return UIUtil.findComponentsOfType(panel.getRootPanel(), JLabel.class).stream()
                .filter(label -> MainPanel.COUNTER_NAME.equals(label.getName()))
                .findFirst().orElseThrow();
    }


    private List<ActionToolbar> getToolbars() {
        List<ActionToolbar> toolbars = UIUtil.findComponentsOfType(panel.getRootPanel(), JComponent.class)
                .stream().filter(ActionToolbar.class::isInstance).map(ActionToolbar.class::cast)
                .filter(toolbar -> MainPanel.TOOLBAR_PLACE.equals(toolbar.getPlace())).toList();
        assertNotEmpty(toolbars);
        return toolbars;
    }


    private EditorNotificationPanel getErrorPanel() {
        return UIUtil.findComponentOfType(panel.getRootPanel(), EditorNotificationPanel.class);
    }


    private boolean isErrorShown() {
        return getErrorPanel().isVisible();
    }


    private List<String> getErrorLinks() {
        return UIUtil.findComponentsOfType(getErrorPanel(), HyperlinkLabel.class).stream()
                .filter(Component::isVisible).map(HyperlinkLabel::getText).toList();
    }
}
