package net.bitpot.railways.parser;


import net.bitpot.railways.models.RailsEngine;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteList;
import net.bitpot.railways.models.routes.EngineRoute;
import net.bitpot.railways.models.routes.InlineHandlerRoute;
import net.bitpot.railways.models.routes.RedirectRoute;
import net.bitpot.railways.models.routes.SimpleRoute;
import net.bitpot.railways.utils.RailwaysPsiUtils;
import net.bitpot.railways.utils.TestUtils;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.Assert.*;


/**
 * Tests for RailsRoutesParser.
 */
public class RailsRoutesParserTest
{
    private RailsRoutesParser parser = null;

    @Before
    public void setUp() {
        parser = new RailsRoutesParser();
    }


    @Test
    public void testParse() throws Exception
    {
        RouteList routes = parser.parseFile(TestUtils.getTestDataPath("parserTest_1.txt"));

        assertNotNull(routes);
        assertEquals(routes.size(), 6);
    }


    /**
     * The sample is the output of test-apps/rails-8, see test-apps/README.md.
     */
    @Test
    public void testParseRails81Routes() throws IOException
    {
        RouteList routes = parser.parse(TestUtils.readTestData("rails_8.1_routes.txt"), null);

        // 46 lines with routes, one of them has two request methods.
        assertEquals(47, routes.size());

        assertRoute(routes, "/", "root", "GET", "books#index");
        assertRoute(routes, "/books/:id/preview(.:format)", "preview_book", "GET", "books#preview");
        assertRoute(routes, "/up(.:format)", "rails_health_check", "GET", "rails/health#show");
        assertRoute(routes, "/api/books(.:format)", "api_books", "GET", "api/books#index");
        assertRoute(routes, "/archive/:year(.:format)", "archive", "GET", "books#archive");
        assertRoute(routes, "(/:locale)/about(.:format)", "about", "GET", "books#about");
        assertRoute(routes, "/unnamed/:id(.:format)", "", "GET", "books#show");
        assertRoute(routes, "/signIn(.:format)", "signIn", "GET", "books#about");
        assertEquals("books#file", findRoute(routes, "/*unmatched(.:format)").getActionTitle());
        assertEquals(RequestMethods.ANY,
                findRoute(routes, "/any-method(.:format)").getRequestMethod());

        assertRoute(routes, "/options-only(.:format)", "options_only", "OPTIONS", "books#search");
        assertEquals("OPTIONS /options-only",
                findRoute(routes, "/options-only(.:format)").getPathWithMethod());

        assertEquals(RedirectRoute.class, findRoute(routes, "/old-books(.:format)").getClass());
        assertEquals(RedirectRoute.class, findRoute(routes, "/old-books/:id(.:format)").getClass());
        assertEquals(RedirectRoute.class, findRoute(routes, "/block-redirect(.:format)").getClass());
        assertEquals(EngineRoute.class, findRoute(routes, "/rack").getClass());

        // Proc or lambda has neither a controller nor a class to navigate to.
        Route lambda = findRoute(routes, "/lambda(.:format)");
        assertEquals("Inline handler (Proc/Lambda)", lambda.getActionTitle());
        assertEquals("Inline handler (Proc/Lambda)", lambda.getQualifiedActionTitle());
        assertEquals(InlineHandlerRoute.class, lambda.getClass());
        assertFalse(lambda.canNavigate());

        // Routes of a mounted engine are placed right after the route which mounts it.
        int engineIndex = routes.indexOf(findRoute(routes, "/blog"));
        assertEquals("/blog/posts(.:format)", routes.get(engineIndex + 2).getPath());
        assertEquals("Blog::Engine",
                routes.get(engineIndex + 2).getParentEngine().getRubyClassName());
    }


    private static Route findRoute(RouteList routes, String path) {
        for (Route route : routes)
            if (route.getPath().equals(path))
                return route;

        throw new AssertionError("Route is not found: " + path);
    }


    private static void assertRoute(RouteList routes, String path, String name, String method,
                                    String action) {
        Route route = findRoute(routes, path);
        assertEquals(SimpleRoute.class, route.getClass());
        assertEquals(name, route.getRouteName());
        assertEquals(method, route.getRequestMethod().getName());

        String[] parts = action.split("#");
        assertEquals(parts[1], route.getActionTitle().replaceAll(".*#", ""));
        assertEquals(RailwaysPsiUtils.getControllerClassNameByShortName(parts[0]) + "#" + parts[1],
                route.getQualifiedActionTitle());
    }


    @Test
    public void testStrErrorParsing() throws IOException
    {
        String stdErr = TestUtils.readTestData("sample_stderr.txt");

        parser.parseErrors(stdErr);
        String stack = parser.getErrorStacktrace();

        assertTrue(stack.length() > 0);
        assertEquals(RailsRoutesParser.ERROR_GENERAL, parser.getErrorCode());
        assertTrue(parser.isErrorReported());
        assertFalse("Rake error wasn't cleaned from unnecessary text.",
                stack.contains("rake aborted!"));
    }


    @Test
    public void testStdErrorParserRemovesRakeMessages()
    {
        String s = "** Invoke routes (first_time)\n" +
                   "** Invoke environment (first_time)";

        parser.parseErrors(s);
        String stack = parser.getErrorStacktrace();

        assertEquals(stack.length(), 0);
        assertFalse(parser.isErrorReported());
        assertEquals(RailsRoutesParser.NO_ERRORS, parser.getErrorCode());
    }


    @Test
    public void testWrongRakeTaskCall() {
        String s = "rake aborted!\n" +
                "    Don't know how to build task 'xroutes'";

        parser.parse("", s);

        assertEquals(RailsRoutesParser.ERROR_RAKE_TASK_NOT_FOUND, parser.getErrorCode());
        assertTrue(parser.isErrorReported());
    }


    @Test
    public void testConstraintsParsing()
    {
        String rails3routeConstraints = "           GET    /users/:id(.:format)                   users#show {:id=>/[A-Za-z]{3,}/}";

        // Test constraints parsing
        List<Route> routeList = parser.parseLine(rails3routeConstraints);
        Route route = routeList.get(0);

        assertEquals(route.getActionTitle(), "users#show");
    }


    @Test
    public void testIsInvalidRouteLine()
    {
        String rails4routeHeader = "   Prefix Verb   URI Pattern               Controller#Action";
        String rails4routeLine = "edit_user GET    /users/:id/edit(.:format) users#edit";
        assertTrue(parser.parseSpecialLine(rails4routeHeader));
        assertFalse(parser.parseSpecialLine(rails4routeLine));
    }


    @Test
    public void testParsingMultipleRouteTypesInASingleLine() {
        String line = "  test GET|POST /test(.:format)             clients#show  ";

        List<Route> routes = parser.parseLine(line);
        assertEquals("Resulting routes count", 2, routes.size());


        // Test first route
        Route expected = new SimpleRoute(null, RequestMethods.GET,
                "/test(.:format)", "test", "clients", "show");
        Route actual = routes.get(0);

        TestUtils.assertRouteEquals(expected, actual);


        // Test second route
        expected = new SimpleRoute(null, RequestMethods.POST,
                "/test(.:format)", "test", "clients", "show");
        actual = routes.get(1);

        TestUtils.assertRouteEquals(expected, actual);
    }


    @Test
    public void testParsingEngineRoutes() throws Exception {
        parser.parseFile(TestUtils.getTestDataPath("engine_routes_parsing.data.txt"));

        List<RailsEngine> enginesList = parser.getMountedEngines();
        assertEquals(2, enginesList.size());

        RailsEngine engine = enginesList.get(0);
        assertEquals("RailsAdmin::Engine", engine.getRubyClassName());
        assertEquals("/admin", engine.getRootPath());

        engine = enginesList.get(1);
        assertEquals("RailsSettingsUi::Engine", engine.getRubyClassName());
        assertEquals("/settings", engine.getRootPath());
    }


    @Test
    public void testParsingEngineRoutesOrderAndContents() throws Exception {
        RouteList routes = parser.parseFile(TestUtils.getTestDataPath("engine_routes_parsing.data.txt"));

        // Engine routes should follow parent engine route which mounts them
        Route route = routes.get(0);
        assertEquals("RailsAdmin::Engine", route.getActionTitle());

        route = routes.get(1);
        assertEquals("rails_admin/main#dashboard", route.getActionTitle());
        assertEquals("/admin", route.getPath());

        route = routes.get(2);
        assertEquals("rails_admin/main#index", route.getActionTitle());
        assertEquals("/admin/:model_name(.:format)", route.getPath());

        route = routes.get(3);
        assertEquals("RailsSettingsUi::Engine", route.getActionTitle());

        route = routes.get(4);
        assertEquals("rails_settings_ui/settings#index", route.getActionTitle());
        assertEquals("/settings", route.getPath());

        route = routes.get(5);
        assertEquals("rails_settings_ui/settings#update_all", route.getActionTitle());
        assertEquals("/settings/update_all(.:format)", route.getPath());
    }


    @Test
    public void testParsingEngineRoutesComputedProperties() throws Exception {
        RouteList routes = parser.parseFile(TestUtils.getTestDataPath("engine_routes_parsing.data.txt"));

        // Engine routes should follow parent engine route which mounts them
        Route route = routes.get(1);

        assertEquals("RailsAdmin::MainController#dashboard",
                route.getQualifiedActionTitle());

        assertEquals("rails_admin.dashboard",
                route.getRouteName());
    }


    @Test
    public void testParsingRedirectToConstant() {
        List<Route> routes = parser.parseLine(
                "  redirect_301 GET    /redirect_301(.:format)   redirect(301, /books)");
        Route actual = routes.get(0);

        assertEquals(RedirectRoute.class, actual.getClass());
        assertEquals("redirect to /books", actual.getActionTitle());
    }

    @Test
    public void testParsingRedirectWithOptions() {
        List<Route> routes = parser.parseLine(
                "      stories GET    /stories(.:format)  redirect(301, /posts#test)");
        Route actual = routes.get(0);

        assertEquals(RedirectRoute.class, actual.getClass());
        assertEquals("redirect to /posts#test", actual.getActionTitle());
    }


    @Test
    public void testParsingProcRedirect() {
        String line = " redirect_proc GET    /redirect_proc(.:format)  redirect(301)";

        List<Route> routes = parser.parseLine(line);
        Route actual = routes.get(0);

        assertEquals(RedirectRoute.class, actual.getClass());
        assertEquals("[redirect]", actual.getActionTitle());
        assertEquals("[runtime defined redirect]", actual.getQualifiedActionTitle());
    }

    @Test
    public void testParsingRackObject() {
        Route actual = parser.parseLine("                  /cable                 " +
                "#<ActionCable::Server::Base:0x000079c3 @config=#<ActionCable::Server::Configuration:0x00007b " +
                "@log_tags=[], @cable={\"adapter\" => \"async\"}>, @mutex=#<Monitor:0x00007c>, @pubsub=nil>").get(0);

        assertEquals(EngineRoute.class, actual.getClass());
        assertEquals("/cable", actual.getPath());
        assertEquals("ActionCable::Server::Base", actual.getQualifiedActionTitle());
    }

    @Test
    public void testParsingLambdaOfPreviousRailsVersions() {
        Route actual = parser.parseLine("     lambda GET    /lambda(.:format)      " +
                "#<Proc:0x000055d5 /home/user/app/config/routes.rb:5 (lambda)>").get(0);

        assertEquals(InlineHandlerRoute.class, actual.getClass());
        assertEquals("Inline handler (Proc/Lambda)", actual.getQualifiedActionTitle());
    }

    @Test
    public void testParsingEngineMountedToRoot() {
        List<Route> routes = parser.parse("""
                       Prefix Verb URI Pattern Controller#Action
                         blog      /           Blog::Engine

                Routes for Blog::Engine:
                         root GET  /                 blog/posts#index
                        posts GET  /posts(.:format)  blog/posts#index
                """, null);

        assertEquals(List.of("/", "/", "/posts(.:format)"), routes.stream().map(Route::getPath).toList());
    }

    @Test
    public void testParsingInvalidLines() {
        String line = "do bundle exec /home/user/.rvm/rubies/ruby-2.2.7/bin/ruby /home/user/test-app/bin/rake routes --trace ";

        List<Route> routes = parser.parseLine(line);
        assertTrue("Line should not be treated as valid route line", routes.isEmpty());
    }

    @Test
    public void testParsingInvalidLinesWithPaths() {
        String[] lines = {
                "/home/user/app/config/routes.rb:3: warning: already initialized constant API",
                "Loading /home/user/app/config/settings.rb with defaults",
                "Deprecated (since 8.1) use another option"
        };

        for (String line : lines)
            assertTrue(line, parser.parseLine(line).isEmpty());
    }

    @Test
    public void testParsingInvalidLines2() {
        String line = "do /home/user/test-project/bin/bundle exec /home/user/.rvm/rubies/ruby-2.4.1/bin/ruby /home/user/test-project/bin/rake routes --trace";

        List<Route> routes = parser.parseLine(line);
        assertTrue("Line should not be treated as valid route line", routes.isEmpty());
    }
}
