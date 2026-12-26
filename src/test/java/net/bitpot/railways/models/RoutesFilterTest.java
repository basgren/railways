package net.bitpot.railways.models;

import net.bitpot.railways.parser.RailsRoutesParser;
import net.bitpot.railways.utils.TestUtils;
import org.junit.Before;
import org.junit.Test;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Tests selection of routes by text and request method.
 */
public class RoutesFilterTest {

    private RoutesFilter filter;
    private RouteTableModel model;


    @Before
    public void setUp() throws Exception {
        filter = new RoutesFilter();
        model = new RouteTableModel(filter);

        try (InputStream is = new FileInputStream(TestUtils.getTestDataPath("rails_8.1_routes.txt"))) {
            model.setRoutes(new RailsRoutesParser().parse(is));
        }
    }


    @Test
    public void testMethodPrefix() {
        filter.setFilterText("post /books");

        assertEquals(List.of("POST /books/:book_id/comments", "POST /books"), getFoundRoutes());
    }


    @Test
    public void testMethodPrefixOnly() {
        filter.setFilterText("POST ");

        assertEquals(List.of("POST /books/:book_id/comments", "POST /books", "POST /get-or-post"),
                getFoundRoutes());
    }


    @Test
    public void testMethodWithoutSpaceIsText() {
        filter.setFilterText("get");

        assertEquals(List.of("GET /get-or-post", "POST /get-or-post"), getFoundRoutes());
    }


    @Test
    public void testPrefixOverridesMenu() {
        filter.setMethods(Set.of(RequestMethods.GET));
        filter.setFilterText("POST /books");

        assertEquals(List.of("POST /books/:book_id/comments", "POST /books"), getFoundRoutes());
    }


    @Test
    public void testSeveralMethods() {
        filter.setMethods(Set.of(RequestMethods.PUT, RequestMethods.PATCH));

        assertEquals(List.of("PATCH /books/:id", "PUT /books/:id", "PATCH /profile", "PUT /profile"),
                getFoundRoutes());
    }


    @Test
    public void testAnyMethod() {
        filter.setMethods(Set.of(RequestMethods.ANY));
        assertEquals(List.of("/any-method", "/blog", "/rack", "/*unmatched"), getFoundRoutes());

        filter.setMethods(Set.of());
        filter.setFilterText("any /b");
        assertEquals(List.of("/blog"), getFoundRoutes());
    }


    @Test
    public void testOtherMethod() {
        filter.setMethods(Set.of(RequestMethods.OTHER));

        assertEquals(List.of("OPTIONS /options-only"), getFoundRoutes());
    }


    @Test
    public void testRareMethodPrefix() {
        filter.setFilterText("OPTIONS /");
        assertEquals(List.of("OPTIONS /options-only"), getFoundRoutes());

        filter.setFilterText("HEAD /");
        assertEquals(List.of(), getFoundRoutes());
    }


    @Test
    public void testCopiedFullPath() {
        filter.setFilterText("GET /books/:id");

        assertEquals("GET /books/:id/preview", getFoundRoutes().get(0));
        assertTrue(getFoundRoutes().contains("GET /books/:id"));
        assertFalse(getFoundRoutes().contains("DELETE /books/:id"));
    }


    @Test
    public void testFormatIsIgnored() {
        filter.setFilterText("format");

        assertEquals(List.of(), getFoundRoutes());
    }


    @Test
    public void testMethodPrefixIsNotHighlighted() {
        filter.setFilterText("POST /Books");

        assertEquals("/books", filter.getSearchText());
        assertEquals("/books", filter.findMatchedString("/books/:id"));
    }


    @Test
    public void testHiddenEnginesAreNotFilter() {
        int total = model.getTotalRoutesCount();
        filter.setMountedRoutesVisible(false);

        assertFalse(filter.isActive());
        assertEquals(total - 3, model.getTotalRoutesCount());
        assertEquals(total - 3, model.getRowCount());
    }


    @Test
    public void testClear() {
        filter.setMethods(Set.of(RequestMethods.GET));
        filter.setFilterText("books");
        assertTrue(filter.isActive());

        AtomicInteger changes = new AtomicInteger();
        filter.addListener(changes::incrementAndGet);
        filter.clear();

        assertFalse(filter.isActive());
        assertEquals("", filter.getFilterText());
        assertEquals(model.getTotalRoutesCount(), model.getRowCount());
        assertEquals("Routes are filtered once", 1, changes.get());

        filter.clear();
        assertEquals("Nothing is changed", 1, changes.get());
    }


    private List<String> getFoundRoutes() {
        return IntStream.range(0, model.getRowCount())
                .mapToObj(i -> model.getRoute(i).getPathWithMethod())
                .toList();
    }
}
