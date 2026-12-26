package net.bitpot.railways.models;

import net.bitpot.railways.parser.RailsRoutesParser;
import net.bitpot.railways.utils.TestUtils;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Tests alphabetical order of routes.
 */
public class RouteSorterTest {

    @Test
    public void testSplitPath() {
        assertEquals(List.of("/"), RouteSorter.splitPath("/"));
        assertEquals(List.of("/books", "/:id", "/edit"),
                RouteSorter.splitPath("/books/:id/edit(.:format)"));
        assertEquals(List.of("(/:locale)", "/about"),
                RouteSorter.splitPath("(/:locale)/about(.:format)"));
        assertEquals(List.of("/files", "/*path"), RouteSorter.splitPath("/files/*path(.:format)"));
        assertEquals(List.of("/a(/b(/c))", "/d"), RouteSorter.splitPath("/a(/b(/c))/d"));
        assertEquals(List.of("/settings"), RouteSorter.splitPath("/settings"));
    }


    @Test
    public void testSortedRoutes() throws Exception {
        RouteList routes = new RailsRoutesParser().parse(TestUtils.readTestData("treeview/design_example.txt"), null);

        assertEquals(List.of("GET /", "GET /api/books", "Any /blog", "GET /blog/posts",
                        "GET /books", "POST /books", "GET /books/new",
                        "GET /books/:book_id/comments", "POST /books/:book_id/comments",
                        "GET /books/:id", "PATCH /books/:id", "PUT /books/:id", "DELETE /books/:id",
                        "GET /books/:id/edit", "GET /no-method", "GET /old-books", "Any /*unmatched"),
                RouteSorter.sort(routes).stream()
                        .map(route -> route.getRequestMethod().getName() + " " + route.getShortPath()).toList());
        assertEquals("The original list is not changed", "/books", routes.get(1).getShortPath());
    }


    @Test
    public void testSegmentsAreCompared() {
        RouteList routes = new RailsRoutesParser().parse(" GET /api-x  a#a\n GET /api/books  a#b\n GET /API  a#c\n", null);

        assertEquals(List.of("/API", "/api/books", "/api-x"),
                RouteSorter.sort(routes).stream().map(Route::getShortPath).toList());
    }
}
