package net.bitpot.railways.gui;

import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.ui.HyperlinkLabel;
import com.intellij.ui.SimpleColoredComponent;
import com.intellij.util.ui.UIUtil;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.routes.EngineRoute;
import net.bitpot.railways.models.routes.SimpleRoute;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Tests information about selected routes.
 */
public class RouteDetailsPanelTest extends BasePlatformTestCase {

    private RouteDetailsPanel details;


    @Override
    protected void setUp() throws Exception {
        super.setUp();
        details = new RouteDetailsPanel();
    }


    public void testRoute() {
        details.showRoutes(List.of(createRoute("book")), 43);

        assertLines("GET /books/:id", "#43", "BooksController#show", "Name: book");
    }


    public void testRouteWithoutName() {
        details.showRoutes(List.of(createRoute("")), 43);

        assertLines("GET /books/:id", "#43", "BooksController#show", "No name");
    }


    /**
     * A long path is cut, but the order is always visible.
     */
    public void testOrderIsVisibleInNarrowPanel() {
        for (int width : new int[]{120, 600}) {
            details.showRoutes(List.of(createRoute("book")), 43);
            details.setSize(width, 100);
            UIUtil.uiTraverser(details).traverse().forEach(Component::doLayout);

            SimpleColoredComponent path = getLabel("GET /books/:id");
            SimpleColoredComponent order = getLabel("#43");
            assertEquals(order.getPreferredSize().width, order.getWidth());
            assertTrue(order.getX() + order.getWidth() <= order.getParent().getWidth());
            assertEquals("The order is right after the path", path.getX() + path.getWidth(), order.getX());
            assertEquals(width == 600, path.getWidth() == path.getPreferredSize().width);
        }
    }


    private SimpleColoredComponent getLabel(String text) {
        return UIUtil.findComponentsOfType(details, SimpleColoredComponent.class).stream()
                .filter(label -> text.contentEquals(label.getCharSequence(false))).findFirst().orElseThrow();
    }


    public void testNothingIsSelected() {
        details.showRoutes(List.of(), 0);

        assertLines("No route selected");
    }


    public void testSeveralRoutes() {
        details.showRoutes(List.of(createRoute("a"), createRoute("b"), createRoute("c")), 0);

        assertLines("3 routes selected");
    }


    public void testGroup() {
        details.showGroup("/books/:book_id/comments", 10);
        assertLines("/books/:book_id/comments", "10 routes");

        details.showGroup("/books", 1);
        assertLines("/books", "1 route");
    }


    public void testEngineCanBeOpened() {
        Route route = new EngineRoute(getModule(), RequestMethods.ANY, "/blog", "blog", "Blog::Engine");

        assertTrue(route.canNavigate());
        details.showRoutes(List.of(route), 41);
        assertLines("ANY /blog", "#41", "Blog::Engine", "Name: blog");
    }


    private SimpleRoute createRoute(String name) {
        return new SimpleRoute(getModule(), RequestMethods.GET, "/books/:id(.:format)", name, "books", "show");
    }


    private void assertLines(String... expected) {
        List<String> lines = new ArrayList<>();
        UIUtil.uiTraverser(details).traverse().forEach(component -> {
            String text = component instanceof SimpleColoredComponent label ? label.getCharSequence(false).toString() :
                    component instanceof HyperlinkLabel link ? link.getText() : "";
            if (text != null && !text.isEmpty())
                lines.add(text);
        });

        assertEquals(List.of(expected), lines);
    }
}
