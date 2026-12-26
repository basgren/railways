package net.bitpot.railways;

import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.vfs.VirtualFile;
import net.bitpot.railways.gui.RailwaysIcons;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteList;
import net.bitpot.railways.models.routes.EngineRoute;
import net.bitpot.railways.models.routes.SimpleRoute;
import net.bitpot.railways.utils.RailwaysUtils;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;

import javax.swing.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * The IDE doesn't allow to read code from UI events without a read action and reports slow
 * operations in UI thread as errors. These tests call the plugin the same way as Swing does.
 */
public class RoutesThreadingTest extends RailsTestCase {

    private Route route;


    @Override
    protected void createFiles() {
        myFixture.addFileToProject("app/controllers/books_controller.rb",
                "class BooksController\n  def index\n  end\n\n  private\n\n  def hidden\n  end\nend\n");
        myFixture.addFileToProject("lib/users_controller.rb",
                "module Auth\n  class UsersController\n    def show\n    end\n  end\nend\n");
        myFixture.addFileToProject("lib/blog_engine.rb", "module Blog\n  class Engine\n  end\nend\n");
    }


    @Override
    protected void setUp() throws Exception {
        super.setUp();

        route = createRoute("index");
    }


    public void testRouteIsRenderedWithoutReadAction() throws Exception {
        Route hidden = createRoute("hidden");
        Route missing = createRoute("missing");

        SwingUtilities.invokeAndWait(() -> {
            assertSame(RailwaysIcons.NODE_ROUTE_ACTION, route.getActionIcon());
            assertSame(RailwaysIcons.NODE_METHOD, hidden.getActionIcon());
            assertSame(RailwaysIcons.NODE_CONTROLLER, missing.getActionIcon());
            assertEquals("BooksController#index", route.getQualifiedActionTitle());
            assertTrue(route.canNavigate());
        });
    }


    public void testActionsAreFoundInBackground() throws Exception {
        // This class is written as nested in modules and is located outside of app/controllers.
        Route nested = new SimpleRoute(getModule(), RequestMethods.GET, "/users", "users",
                "auth/users", "show");
        RouteList routes = new RouteList();
        routes.add(nested);

        CountDownLatch updated = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(() -> RailwaysUtils.updateActionsStatus(getModule(), routes,
                getTestRootDisposable(), updated::countDown));

        assertTrue(updated.await(10, TimeUnit.SECONDS));
        assertEquals("Auth::UsersController#show", nested.getQualifiedActionTitle());
        assertSame(RailwaysIcons.NODE_ROUTE_ACTION, nested.getActionIcon());
    }


    public void testNavigateToAction() throws Exception {
        SwingUtilities.invokeAndWait(() -> route.navigate(true));
        waitForOpenedFile("books_controller.rb");
    }


    public void testNavigateToEngine() throws Exception {
        Route engine = new EngineRoute(getModule(), RequestMethods.ANY, "/blog", "blog", "Blog::Engine");

        SwingUtilities.invokeAndWait(() -> engine.navigate(true));
        waitForOpenedFile("blog_engine.rb");
    }


    private Route createRoute(String action) {
        Route result = new SimpleRoute(getModule(), RequestMethods.GET, "/books", "books", "books", action);
        ReadAction.run(() -> result.updateActionStatus(RailsApp.fromModule(getModule())));
        return result;
    }


    private void waitForOpenedFile(String name) throws Exception {
        long deadline = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < deadline) {
            for (VirtualFile file : FileEditorManager.getInstance(getProject()).getOpenFiles())
                if (file.getName().equals(name))
                    return;

            Thread.sleep(50);
        }

        fail("File is not opened: " + name);
    }
}
