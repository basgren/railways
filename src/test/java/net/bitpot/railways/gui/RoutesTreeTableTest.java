package net.bitpot.railways.gui;

import com.intellij.openapi.actionSystem.CustomizedDataContext;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.DataKey;
import com.intellij.openapi.actionSystem.PlatformDataKeys;
import com.intellij.testFramework.PlatformTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.ui.SimpleColoredComponent;
import com.intellij.ui.SimpleTextAttributes;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteKey;
import net.bitpot.railways.models.RouteList;
import net.bitpot.railways.models.RoutesFilter;
import net.bitpot.railways.models.routes.RedirectRoute;
import net.bitpot.railways.models.routes.SimpleRoute;
import net.bitpot.railways.models.tree.RouteTreeNode;
import net.bitpot.railways.parser.RailsRoutesParser;
import net.bitpot.railways.routesView.RoutesView;
import net.bitpot.railways.utils.TestUtils;

import javax.swing.event.ListSelectionListener;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tests the tree of routes.
 */
public class RoutesTreeTableTest extends BasePlatformTestCase {

    private static final List<String> TOP_LEVEL =
            List.of("/", "/api/books", "/blog", "/books", "/no-method", "/old-books", "/*unmatched");

    private final RoutesFilter filter = new RoutesFilter();
    private final RoutesView.State settings = new RoutesView.State();
    private RoutesTreeTable table;


    @Override
    protected void setUp() throws Exception {
        super.setUp();

        table = new RoutesTreeTable(filter, () -> settings);
        filter.addListener(table::update);
    }


    /**
     * Hidden columns should not appear again, otherwise the tree cannot be used in a narrow panel.
     */
    public void testColumnsCanBeHidden() throws Exception {
        showExample();
        resize(380);
        assertEquals(List.of("Path", "Action", "#"), getColumns());

        filter.setFilterText("books");
        assertEquals(List.of("Path", "Action", "#"), getColumns());

        table.updateUI();
        showExample();
        assertEquals(List.of("Path", "Action", "#"), getColumns());
        assertEquals(28, table.getRowHeight());
        assertEquals(28, table.getTree().getRowHeight());

        resize(600);
        assertEquals(List.of("Path", "Action", "Name", "#"), getColumns());
    }


    public void testSmallTreeIsExpanded() throws Exception {
        showExample();
        assertEquals(21, table.getRowCount());

        RouteList routes = new RouteList();
        for (int i = 0; i < 75; i++) {
            routes.add(createRoute("/r" + i));
            routes.add(createRoute("/r" + i + "/new"));
        }
        table.setRoutes(routes, "Another module");
        assertEquals(75, getRows().size());
    }


    public void testFilterKeepsParents() throws Exception {
        showExample();
        filter.setFilterText("comments");

        assertEquals(List.of("/books", "/:book_id/comments", "GET", "POST"), getRows());
        assertEquals("/books  2 routes", getText(0, 0));
        assertEquals("/:book_id/comments  2 routes", getText(1, 0));
        assertSelected("GET /books/:book_id/comments");

        filter.setFilterText("comments#create");
        assertEquals("/books  1 route", getText(0, 0));
    }


    public void testFilterExpandsCollapsedNodes() throws Exception {
        showExample();
        table.collapseAll();
        assertEquals(TOP_LEVEL, getRows());

        filter.setFilterText("comments");
        assertEquals(List.of("/books", "/:book_id/comments", "GET", "POST"), getRows());
    }


    public void testExpansionIsRestored() throws Exception {
        showExample();
        table.collapseAll();
        table.getTree().expandRow(2);

        filter.setFilterText("post");
        filter.setFilterText("POST /books");
        assertSelected("POST /books");

        filter.clear();
        // Parents of the selected route are expanded too.
        assertEquals(List.of("/", "/api/books", "/blog", "ANY", "/posts", "/books", "GET", "POST", "/new",
                "/:book_id/comments", "/:id", "/no-method", "/old-books", "/*unmatched"), getRows());
        assertSelected("POST /books");
    }


    public void testRefreshKeepsState() throws Exception {
        showExample();
        table.getTree().collapseRow(2);
        filter.setFilterText("books");
        assertTrue(table.selectRoute(key("DELETE", "/books/:id(.:format)", "books#destroy")));
        Route route = table.getSelectedRoutes().get(0);

        showExample();
        assertSelected("DELETE /books/:id");
        assertNotSame(route, table.getSelectedRoutes().get(0));

        filter.clear();
        assertSelected("DELETE /books/:id");
        assertFalse("/blog is still collapsed", getRows().contains("/posts"));
        assertTrue(getRows().contains("/:id"));
    }


    public void testMethodRowsAreDistinguished() throws Exception {
        showExample();

        for (String[] item : new String[][]{{"GET", "books#show"}, {"PATCH", "books#update"},
                {"PUT", "books#update"}, {"DELETE", "books#destroy"}}) {
            assertTrue(table.selectRoute(key(item[0], "/books/:id(.:format)", item[1])));
            assertSelected(item[0] + " /books/:id");
        }

        assertFalse(table.selectRoute(key("GET", "/nothing", "")));
    }


    public void testStateIsKeptForEveryModule() throws Exception {
        showExample();
        table.collapseAll();

        table.setRoutes(parse("rails_8.1_routes.txt"), "Another module");
        table.expandAll();
        int expandedCount = table.getRowCount();
        assertTrue(expandedCount > 40);

        showExample();
        assertEquals(TOP_LEVEL, getRows());

        table.setRoutes(parse("rails_8.1_routes.txt"), "Another module");
        assertEquals(expandedCount, table.getRowCount());
    }


    public void testHiddenEngines() throws Exception {
        showExample();
        filter.setMountedRoutesVisible(false);

        assertEquals(19, table.getRowCount());
        assertEquals("17", getText(18, RouteColumns.Column.ORDER.ordinal()));

        filter.setMountedRoutesVisible(true);
        assertEquals(21, table.getRowCount());
    }


    public void testGroupIsSelected() throws Exception {
        showExample();
        table.setRowSelectionInterval(5, 5);

        RouteTreeNode node = table.getSelectedNode();
        assertEquals("/books", node.getPath());
        assertEquals(List.of(), table.getSelectedRoutes());

        // Actions of the context menu work with the group.
        assertSame(node, getData(PlatformDataKeys.SELECTED_ITEM));
        assertEquals(List.of(node), List.of(getData(PlatformDataKeys.SELECTED_ITEMS)));

        // Groups are skipped if several rows are selected.
        table.setRowSelectionInterval(5, 6);
        assertEquals(table.getSelectedRoutes(), List.of(getData(PlatformDataKeys.SELECTED_ITEMS)));
        table.setRowSelectionInterval(5, 5);

        showExample();
        assertEquals("/books", table.getSelectedNode().getPath());
        assertNotSame(node, table.getSelectedNode());
    }


    public void testCells() throws Exception {
        showExample();
        resize(600);

        assertEquals(List.of("/blog  2 routes", "", "", ""), getTexts(2));
        assertEquals(List.of("ANY", "Blog::Engine", "blog", "15"), getTexts(3));
        assertEquals(List.of("/books  10 routes", "", "", ""), getTexts(5));
        assertEquals(List.of("GET", "books#index", "books", "2"), getTexts(6));

        // The name is shown near the path only if it doesn't have a column.
        filter.setFilterText("book_comments");
        assertEquals("GET", getText(2, 0));
        resize(380);
        assertEquals("GET  book_comments", getText(2, 0));
    }


    /**
     * A request method is not a part of the path, so it should differ from the segments around it.
     */
    public void testMethodLabelsAreGray() throws Exception {
        showExample();

        assertEquals("GET", getText(6, 0));
        assertEquals(SimpleTextAttributes.GRAYED_ATTRIBUTES, getPathAttributes(6));
        assertEquals("/new", getText(8, 0));
        assertNotSame(SimpleTextAttributes.GRAYED_ATTRIBUTES, getPathAttributes(8));
    }


    public void testArrowsDoNotTouchEdge() throws Exception {
        showExample();

        assertEquals(8, table.getTree().getInsets().left);
        table.updateUI();
        assertEquals(8, table.getTree().getInsets().left);
    }


    private SimpleTextAttributes getPathAttributes(int row) {
        SimpleColoredComponent cell = (SimpleColoredComponent) table.getTree().getCellRenderer()
                .getTreeCellRendererComponent(table.getTree(), table.getNode(row), false, true, false, row, false);
        SimpleColoredComponent.ColoredIterator iterator = cell.iterator();
        iterator.next();
        return iterator.getTextAttributes();
    }


    /**
     * A route which is shown only as a parent of found routes should not be opened by Enter.
     */
    public void testParentIsNotSelectedInsteadOfFoundRoute() {
        RouteList routes = new RouteList();
        routes.add(createRoute("/users"));
        routes.add(createRoute("/users/export"));
        table.setRoutes(routes, "Module");

        filter.setFilterText("users");
        assertSelected("GET /users");

        filter.setFilterText("users/exp");
        assertEquals(List.of("/users", "/export"), getRows());
        assertSelected("GET /users/export");
    }


    public void testSelectedGroupIsKeptWhenFilteredRoutesAreRefreshed() throws Exception {
        showExample();
        filter.setFilterText("comments");
        table.setRowSelectionInterval(1, 1);

        showExample();
        assertEquals("/books/:book_id/comments", table.getSelectedNode().getPath());
    }


    /**
     * The tree doesn't become smaller by itself, ex. when the presentation mode is turned off.
     */
    public void testRowHeightIsReduced() {
        table.setRowHeight(49);
        table.getTree().setRowHeight(49);

        table.updateUI();
        assertEquals(28, table.getRowHeight());
        assertEquals(28, table.getTree().getRowHeight());
    }


    public void testTooltips() throws Exception {
        showExample();
        resize(600);

        assertEquals("Cannot find controller declaration", getTooltip(1, RouteColumns.Column.ACTION));
        // The platform remembers a tooltip of the last painted path as a tooltip of the whole table.
        table.setToolTipText("GET /another");

        assertNull("Name of the same route", getTooltip(1, RouteColumns.Column.NAME));
        assertNull("Order of the same route", getTooltip(1, RouteColumns.Column.ORDER));
        assertNull("Engine", getTooltip(3, RouteColumns.Column.ACTION));
        assertNull("Group", getTooltip(5, RouteColumns.Column.ACTION));
    }


    private String getTooltip(int row, RouteColumns.Column column) {
        Rectangle cell = table.getCellRect(row, table.convertColumnIndexToView(column.ordinal()), false);
        table.doLayout();
        return table.getToolTipText(new MouseEvent(table, MouseEvent.MOUSE_MOVED, 0, 0,
                cell.x + cell.width / 2, cell.y + cell.height / 2, 0, false));
    }


    public void testBigTree() throws Exception {
        RouteList routes = new RouteList();
        for (int i = 0; i < 300; i++)
            for (String path : new String[]{"", "/new", "/:id", "/:id/edit", "/:id/comments"})
                routes.add(createRoute("/resource" + i + path));

        long start = System.currentTimeMillis();
        table.setRoutes(routes, null);
        for (String text : new String[]{"r", "re", "res", "resource2", "", "edit"})
            filter.setFilterText(text);

        long time = System.currentTimeMillis() - start;
        assertEquals(900, getRows().size());
        assertTrue("7 updates of 1500 routes took " + time + " ms", time < 7000);
    }


    private <D> D getData(DataKey<D> key) {
        return CustomizedDataContext.withSnapshot(DataContext.EMPTY_CONTEXT, table::uiDataSnapshot).getData(key);
    }


    /**
     * Every node with nested ones is a group, so it can always be expanded by a double click.
     */
    public void testParentIsExpandedInsteadOfBeingOpened() {
        RouteList routes = new RouteList();
        routes.add(new RedirectRoute(getModule(), RequestMethods.GET, "/old-books", "", "/books"));
        routes.add(new RedirectRoute(getModule(), RequestMethods.GET, "/old-books/:id", "", "/books/%{id}"));
        table.setRoutes(routes, "Module");
        assertEquals(List.of("/old-books", "GET", "/:id"), getRows());
        assertEquals("/old-books  2 routes", getText(0, 0));

        table.open(0);
        assertEquals(List.of("/old-books"), getRows());

        table.open(0);
        assertEquals(List.of("/old-books", "GET", "/:id"), getRows());
    }


    /**
     * Details of the selected route are updated by every event, so the IDE hangs if there is an event for
     * every selected row.
     */
    public void testManySelectedRoutes() {
        RouteList routes = new RouteList();
        for (int i = 0; i < 100; i++)
            for (String suffix : new String[]{"", "/new", "/edit"})
                routes.add(createRoute("/r" + i + suffix));

        table.setRoutes(routes, "Big module");
        table.expandAll();

        assertSelectionEvents("filter", () -> filter.setFilterText("r"));
        // Groups are not selected while something is being searched for.
        assertEquals(300, table.getSelectedRowCount());

        assertSelectionEvents("refresh", () -> table.setRoutes(routes, "Big module"));
        assertEquals(400, table.getSelectedRowCount());

        filter.setFilterText("");
        assertSelectionEvents("collapse", table::collapseAll);
        assertEquals(100, table.getSelectedRowCount());

        assertSelectionEvents("expand", table::expandAll);
        assertEquals(100, table.getSelectedRowCount());
    }


    private void assertSelectionEvents(String message, Runnable change) {
        table.selectAll();

        int[] count = new int[1];
        ListSelectionListener listener = e -> count[0] += e.getValueIsAdjusting() ? 0 : 1;
        table.getSelectionModel().addListSelectionListener(listener);
        change.run();
        table.getSelectionModel().removeListSelectionListener(listener);

        assertTrue(message + ": " + count[0], count[0] <= 5);
    }


    public void testCollapseSelectsParent() throws Exception {
        showExample();
        table.selectRoute(key("GET", "/books/:id/edit(.:format)", "books#edit"));
        table.collapseAll();

        assertEquals(TOP_LEVEL, getRows());
        assertEquals(1, table.getSelectedRowCount());
        assertEquals("/books", getRows().get(table.getSelectedRow()));
    }


    public void testGroupsFirst() throws Exception {
        showExample();
        table.getTree().collapseRow(getRows().indexOf("/blog"));
        assertTrue(table.selectRoute(key("GET", "/no-method(.:format)", "books#no_method")));

        settings.groupsFirst = true;
        table.update();
        assertEquals(List.of("/blog", "/books"), getRows().subList(0, 2));
        assertSelected("GET /no-method");

        settings.groupsFirst = false;
        table.update();
        assertEquals("/", getRows().get(0));
        assertSelected("GET /no-method");
    }


    private void showExample() throws Exception {
        table.setRoutes(parse("treeview/design_example.txt"), "Module");
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue();
    }


    private RouteList parse(String fileName) throws Exception {
        return new RailsRoutesParser(getModule()).parse(TestUtils.readTestData(fileName), null);
    }


    private void resize(int width) {
        table.setSize(width, 800);
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue();
    }


    private List<Object> getColumns() {
        return Collections.list(table.getColumnModel().getColumns()).stream()
                .map(TableColumn::getHeaderValue).toList();
    }


    private List<String> getRows() {
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue();

        List<String> result = new ArrayList<>();
        for (int row = 0; row < table.getRowCount(); row++)
            result.add(table.getNode(row).getLabel());
        return result;
    }


    private List<String> getTexts(int row) {
        List<String> result = new ArrayList<>();
        for (RouteColumns.Column column : RouteColumns.Column.values())
            result.add(getText(row, column.ordinal()));
        return result;
    }


    private String getText(int row, int modelColumn) {
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue();

        RouteTreeNode node = table.getNode(row);
        SimpleColoredComponent cell = modelColumn == 0 ?
                (SimpleColoredComponent) table.getTree().getCellRenderer().getTreeCellRendererComponent(
                        table.getTree(), node, false, true, false, row, false) :
                (SimpleColoredComponent) table.getDefaultRenderer(RouteTreeNode.class).getTableCellRendererComponent(
                        table, node, false, false, row, table.convertColumnIndexToView(modelColumn));
        return cell.getCharSequence(false).toString();
    }


    private void assertSelected(String... expected) {
        assertEquals(List.of(expected),
                table.getSelectedRoutes().stream().map(Route::getPathWithMethod).toList());
    }


    private static RouteKey key(String method, String path, String action) {
        return new RouteKey(method, path, action);
    }


    private Route createRoute(String path) {
        return new SimpleRoute(getModule(), RequestMethods.GET, path, "", "books", "index");
    }
}
