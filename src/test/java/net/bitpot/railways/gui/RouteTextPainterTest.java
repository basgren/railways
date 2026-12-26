package net.bitpot.railways.gui;

import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.ui.SimpleColoredComponent;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RoutesFilter;
import net.bitpot.railways.models.routes.RedirectRoute;
import net.bitpot.railways.models.routes.SimpleRoute;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Tests text of routes in the list.
 */
public class RouteTextPainterTest extends BasePlatformTestCase {

    private final RoutesFilter filter = new RoutesFilter();
    private SimpleColoredComponent cell;


    @Override
    protected void setUp() throws Exception {
        super.setUp();
        cell = new SimpleColoredComponent();
    }


    public void testNameIsShownIfOnlyHiddenNameMatches() {
        filter.setFilterText("_book");

        RouteTextPainter.appendPath(cell, createRoute(), filter, true, false);
        assertEquals("/books/new  new_book", getText());
        assertEquals(List.of("_book"), getHighlighted());
    }


    public void testNameIsNotShownInPathIfItHasColumn() {
        filter.setFilterText("_book");

        RouteTextPainter.appendPath(cell, createRoute(), filter, true, true);
        assertEquals("/books/new", getText());
    }


    public void testActionIsShownIfOnlyHiddenActionMatches() {
        filter.setFilterText("s#n");

        RouteTextPainter.appendPath(cell, createRoute(), filter, false, false);
        assertEquals("/books/new  books#new", getText());
        assertEquals(List.of("s#n"), getHighlighted());
    }


    public void testHiddenActionIsNotShownIfVisibleNameMatches() {
        filter.setFilterText("book");
        SimpleRoute route = new SimpleRoute(getModule(), RequestMethods.GET, "/old", "old_book", "books", "old");

        RouteTextPainter.appendPath(cell, route, filter, false, true);
        assertEquals("/old", getText());

        cell.clear();
        RouteTextPainter.appendPath(cell, route, filter, false, false);
        assertEquals("One reason is enough", "/old  books#old", getText());
    }


    public void testNameIsNotShownIfPathOrActionMatches() {
        filter.setFilterText("new");
        RouteTextPainter.appendPath(cell, createRoute(), filter, true, false);
        assertEquals("/books/new", getText());
        assertEquals(List.of("new"), getHighlighted());

        cell.clear();
        filter.setFilterText("s#n");
        RouteTextPainter.appendPath(cell, createRoute(), filter, true, false);
        assertEquals("/books/new", getText());
    }


    public void testNameIsNotShownWithoutFilter() {
        RouteTextPainter.appendPath(cell, createRoute(), filter, false, false);
        assertEquals("/books/new", getText());

        cell.clear();
        filter.setFilterText("GET ");
        RouteTextPainter.appendPath(cell, createRoute(), filter, false, false);
        assertEquals("/books/new", getText());
    }


    public void testAction() {
        filter.setFilterText("Books#N");

        RouteTextPainter.appendAction(cell, createRoute(), filter);
        assertEquals("books#new", getText());
        assertEquals("books#n", String.join("", getHighlighted()));
    }


    public void testRedirect() {
        filter.setFilterText("redirect");
        Route route = new RedirectRoute(getModule(), RequestMethods.GET, "/old-books", "old_books", "/books");

        assertTrue(filter.match(route));
        RouteTextPainter.appendAction(cell, route, filter);
        assertEquals("redirect to /books", getText());
    }


    private String getText() {
        return cell.getCharSequence(false).toString();
    }


    private List<String> getHighlighted() {
        List<String> result = new ArrayList<>();
        SimpleColoredComponent.ColoredIterator iterator = cell.iterator();
        while (iterator.hasNext()) {
            iterator.next();
            Color background = iterator.getTextAttributes().getBgColor();
            if (background != null) {
                // Transparent components, ex. trees, paint only opaque background.
                assertTrue(iterator.getTextAttributes().isOpaque());
                result.add(iterator.getFragment());
            }
        }
        return result;
    }


    private SimpleRoute createRoute() {
        return new SimpleRoute(getModule(), RequestMethods.GET, "/books/new(.:format)", "new_book", "books", "new");
    }
}
