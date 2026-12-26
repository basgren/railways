package net.bitpot.railways;

import com.intellij.facet.impl.FacetUtil;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.testFramework.IndexingTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import net.bitpot.railways.gui.RailwaysIcons;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.RouteList;
import net.bitpot.railways.models.routes.EngineRoute;
import net.bitpot.railways.models.routes.SimpleRoute;
import net.bitpot.railways.utils.RailwaysUtils;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;
import org.jetbrains.plugins.ruby.rails.facet.RailsFacetUtil;
import org.jetbrains.plugins.ruby.rails.facet.versions.BaseRailsFacet;

import javax.swing.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * The IDE doesn't allow to read code from UI events without a read action and reports slow
 * operations in UI thread as errors. These tests call the plugin the same way as Swing does.
 */
public class RoutesThreadingTest extends BasePlatformTestCase {

    private Route route;


    @Override
    protected boolean runInDispatchThread() {
        return false;
    }


    @Override
    protected void setUp() throws Exception {
        super.setUp();

        myFixture.addFileToProject("app/controllers/books_controller.rb",
                "class BooksController\n  def index\n  end\n\n  private\n\n  def hidden\n  end\nend\n");
        myFixture.addFileToProject("lib/users_controller.rb",
                "module Auth\n  class UsersController\n    def show\n    end\n  end\nend\n");
        myFixture.addFileToProject("lib/blog_engine.rb", "module Blog\n  class Engine\n  end\nend\n");

        VirtualFile root = myFixture.getTempDirFixture().findOrCreateDir(".");
        WriteAction.runAndWait(() -> RailsFacetUtil.configureRailsFacet(root, getModule()));

        IndexingTestUtil.waitUntilIndexesAreReady(getProject());

        route = createRoute("index");
    }


    @Override
    protected void tearDown() throws Exception {
        try {
            // The project is shared between test classes.
            WriteAction.runAndWait(() -> FacetUtil.deleteFacet(BaseRailsFacet.getInstance(getModule())));
        } catch (Throwable e) {
            addSuppressedException(e);
        } finally {
            super.tearDown();
        }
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
