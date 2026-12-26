package net.bitpot.railways.models.tree;

import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteList;
import net.bitpot.railways.models.RouteSorter;
import net.bitpot.railways.parser.RailsRoutesParser;
import net.bitpot.railways.utils.TestUtils;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Tests grouping of routes by path segments. Trees are compared as text: label, request method and
 * position of a route, or number of routes in a group.
 */
public class RouteTreeBuilderTest {

    @Test
    public void testDesignExample() throws Exception {
        assertTree(buildFromFile("treeview/design_example.txt"), """
                / GET #1
                /api/books GET #12
                /blog (2)
                  ANY Any #15
                  /posts GET #16
                /books (10)
                  GET GET #2
                  POST POST #3
                  /new GET #4
                  /:book_id/comments (2)
                    GET GET #10
                    POST POST #11
                  /:id (5)
                    GET GET #5
                    PATCH PATCH #6
                    PUT PUT #7
                    DELETE DELETE #8
                    /edit GET #9
                /no-method GET #13
                /old-books GET #14
                /*unmatched Any #17
                """);
    }


    @Test
    public void testRails81() throws Exception {
        RouteTreeNode root = buildFromFile("rails_8.1_routes.txt");

        assertTree(findNode(root, "/books"), """
                GET GET #7
                POST POST #8
                /new GET #9
                /search GET #3
                /:book_id/comments (3)
                  GET GET #4
                  POST POST #5
                  /:id DELETE #6
                /:id (6)
                  GET GET #11
                  PATCH PATCH #12
                  PUT PUT #13
                  DELETE DELETE #14
                  /edit GET #10
                  /preview GET #2
                """);
        assertNotNull(findNode(root, "(/:locale)/about").getRoute());
    }


    @Test
    public void testEngineRootWithSamePath() throws Exception {
        RouteTreeNode blog = findNode(buildFromFile("rails_8.1_routes.txt"), "/blog");

        assertNull(blog.getRoute());
        assertTree(blog, """
                ANY Any #41
                GET GET #42
                /posts (2)
                  GET GET #43
                  /:id GET #44
                """);
        assertEquals("Blog::Engine", blog.getChildren().get(0).getRoute().getActionTitle());
        assertEquals("blog/posts#index", blog.getChildren().get(1).getRoute().getActionTitle());
    }


    @Test
    public void testEngineInNestedPath() {
        assertTree(build("""
                 users GET /users  users#index
                 blog  /tools/blog  Blog::Engine

                Routes for Blog::Engine:
                 posts GET /posts  blog/posts#index
                """), """
                /tools/blog (2)
                  ANY Any #2
                  /posts GET #3
                /users GET #1
                """);
    }


    @Test
    public void testTwoEngines() throws Exception {
        assertTree(buildFromFile("treeview/4_engine_routes.txt"), """
                /admin (3)
                  ANY Any #1
                  GET GET #2
                  /:model_name GET #3
                /clients GET #5
                /settings Any #4
                """);
    }


    @Test
    public void testNestedRoutes() throws Exception {
        assertTree(buildFromFile("treeview/2_simple_nested_routes.txt"), """
                / GET #1
                /clients (3)
                  GET GET #2
                  /new GET #3
                  /:id/edit GET #4
                """);
    }


    @Test
    public void testSorting() throws Exception {
        assertTree(buildFromFile("treeview/3_route_nodes_sorting.txt"), """
                /clients (5)
                  GET GET #1
                  /new GET #3
                  /search GET #2
                  /:id (2)
                    GET GET #5
                    /edit GET #4
                """);
    }


    @Test
    public void testSortingOfSegmentKinds() {
        assertTree(build("""
                 GET /*path  a#glob
                 GET /:id  a#param
                 GET (/:locale)/about  a#optional
                 GET /Zoo  a#zoo
                 GET /ant  a#ant
                """), """
                /ant GET #5
                /Zoo GET #4
                (/:locale)/about GET #3
                /:id GET #2
                /*path GET #1
                """);
    }


    @Test
    public void testGroupsFirst() throws Exception {
        assertTree(RouteTreeBuilder.build(parseFile("treeview/design_example.txt"),
                route -> route.getParentEngine() == null, true), """
                /books (10)
                  GET GET #2
                  POST POST #3
                  /:book_id/comments (2)
                    GET GET #10
                    POST POST #11
                  /:id (5)
                    GET GET #5
                    PATCH PATCH #6
                    PUT PUT #7
                    DELETE DELETE #8
                    /edit GET #9
                  /new GET #4
                / GET #1
                /api/books GET #12
                /blog Any #15
                /no-method GET #13
                /old-books GET #14
                /*unmatched Any #17
                """);
    }


    /**
     * A chain is a group if there are several routes at the end of it.
     */
    @Test
    public void testMergedChainIsGroup() {
        RouteList routes = new RailsRoutesParser().parse("""
                 GET /a  a#a
                 GET|POST /b/c  a#b
                """, null);
        assertTree(RouteTreeBuilder.build(routes, route -> true, true), """
                /b/c (2)
                  GET GET #2
                  POST POST #3
                /a GET #1
                """);
    }


    @Test
    public void testSortingOfMergedChains() {
        assertTree(build(" GET /api-x  a#a\n GET /api/books  a#b\n"), """
                /api/books GET #2
                /api-x GET #1
                """);
    }


    /**
     * Routes in the sorted list have the same order as in the tree.
     */
    @Test
    public void testSortedList() throws Exception {
        for (String file : List.of("treeview/design_example.txt", "rails_8.1_routes.txt")) {
            List<Route> expected = new ArrayList<>();
            collectRoutes(buildFromFile(file), expected);

            List<Route> sorted = RouteSorter.sort(parseFile(file));
            assertEquals(expected.stream().map(Route::getPathWithMethod).toList(),
                    sorted.stream().map(Route::getPathWithMethod).toList());
        }
    }


    private static void collectRoutes(RouteTreeNode node, List<Route> result) {
        if (node.getRoute() != null)
            result.add(node.getRoute());
        for (RouteTreeNode child : node.getChildren())
            collectRoutes(child, result);
    }


    @Test
    public void testSortingOfMethods() {
        assertTree(build("""
                 OPTIONS /a  a#a
                    /a  a#a
                 DELETE|PUT|PATCH|POST|GET /a  a#a
                """), """
                /a (7)
                  GET GET #7
                  POST POST #6
                  PATCH PATCH #5
                  PUT PUT #4
                  DELETE DELETE #3
                  ANY Any #2
                  OPTIONS OPTIONS #1
                """);
    }


    @Test
    public void testDuplicatedRoutes() {
        assertTree(build("""
                 GET /admin  a#index {subdomain: "a"}
                 GET /admin  b#index {subdomain: "b"}
                """), """
                /admin (2)
                  GET GET #1
                  GET GET #2
                """);
    }


    @Test
    public void testSingleRouteWithChildren() {
        assertTree(build(" GET /a  a#a\n GET /a/b  a#b\n"), """
                /a (2)
                  GET GET #1
                  /b GET #2
                """);
    }


    @Test
    public void testChainIsMerged() {
        RouteTreeNode root = build(" GET /a/b/c  a#c\n");

        assertTree(root, "/a/b/c GET #1\n");
        assertEquals("/a/b/c", root.getChildren().get(0).getPath());
    }


    @Test
    public void testChainStopsAtRoute() {
        assertTree(build(" GET /a/b  a#b\n GET /a/b/c  a#c\n"), """
                /a/b (2)
                  GET GET #1
                  /c GET #2
                """);
    }


    @Test
    public void testHiddenEngineKeepsOrder() throws Exception {
        RouteTreeNode root = RouteTreeBuilder.build(parseFile("treeview/design_example.txt"),
                route -> route.getParentEngine() == null, false);

        assertTrue(findNode(root, "/blog").getChildren().isEmpty());
        assertEquals("Blog::Engine", findNode(root, "/blog").getRoute().getActionTitle());
        assertEquals(17, findNode(root, "/*unmatched").getOrder());
    }


    @Test
    public void testEmptyList() {
        RouteTreeNode root = RouteTreeBuilder.build(new RouteList(), route -> true, false);

        assertTree(root, "");
        assertNull(root.getRoute());
        assertNull(root.getParent());
    }


    @Test
    public void testNodeProperties() throws Exception {
        RouteTreeNode root = buildFromFile("treeview/design_example.txt");
        RouteTreeNode group = findNode(findNode(root, "/books"), "/:book_id/comments");
        RouteTreeNode post = group.getChildren().get(1);

        assertEquals("/books/:book_id/comments", group.getPath());
        assertEquals(0, group.getOrder());
        assertEquals(group.getPath(), post.getPath());
        assertTrue(post.isMethodNode());
        assertSame(RequestMethods.POST, post.getRoute().getRequestMethod());
        assertSame(group, post.getParent());
        assertEquals("/books", group.getParent().getPath());
        assertSame(root, group.getParent().getParent());
        assertEquals("Own route is counted too", 2, findNode(root, "/blog").getRouteCount());
    }


    private static RouteList parseFile(String fileName) throws IOException {
        return new RailsRoutesParser().parse(TestUtils.readTestData(fileName), null);
    }


    private static RouteTreeNode buildFromFile(String fileName) throws IOException {
        return RouteTreeBuilder.build(parseFile(fileName), route -> true, false);
    }


    private static RouteTreeNode build(String output) {
        return RouteTreeBuilder.build(new RailsRoutesParser().parse(output, null), route -> true, false);
    }


    private static RouteTreeNode findNode(RouteTreeNode parent, String label) {
        return parent.getChildren().stream()
                .filter(node -> node.getLabel().equals(label))
                .findFirst().orElseThrow(() -> new AssertionError("No node " + label));
    }


    private static void assertTree(RouteTreeNode parent, String expected) {
        StringBuilder text = new StringBuilder();
        dump(parent, "", text);
        assertEquals(expected, text.toString());
    }


    private static void dump(RouteTreeNode parent, String indent, StringBuilder text) {
        for (RouteTreeNode node : parent.getChildren()) {
            text.append(indent).append(node.getLabel());

            if (node.getRoute() == null)
                text.append(" (").append(node.getRouteCount()).append(")");
            else
                text.append(' ').append(node.getRoute().getRequestMethod().getName())
                        .append(" #").append(node.getOrder());

            text.append('\n');
            dump(node, indent + "  ", text);
        }
    }
}
