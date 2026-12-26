package net.bitpot.railways.routesView;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiManager;
import com.intellij.testFramework.IndexingTestUtil;
import com.intellij.testFramework.PlatformTestUtil;
import com.intellij.toolWindow.ToolWindowHeadlessManagerImpl;
import net.bitpot.railways.SeveralModulesTestCase;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.routes.SimpleRoute;
import net.bitpot.railways.utils.RailwaysPsiUtils;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.classes.RClass;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.methods.RMethod;

/**
 * Tests a project with two Rails applications, see also test-apps/README.md.
 */
public class SeveralModulesTest extends SeveralModulesTestCase {

    public void testControllersOfTheSameModuleAreFound() {
        for (Module module : new Module[]{first, shop}) {
            RailsApp app = RailsApp.fromModule(module);
            assertNotNull(module.getName(), app);

            RClass books = RailwaysPsiUtils.findControllerClass(app, "BooksController");
            assertIn(module, books.getContainingFile().getVirtualFile());

            RMethod method = RailwaysPsiUtils.findControllerMethod(app, books, "concern_action");
            assertIn(module, method.getContainingFile().getVirtualFile());
        }
    }


    /**
     * Engines can be separate modules, so other modules are not ignored.
     */
    public void testControllerIsFoundInAnotherModuleIfThereIsNoOther() {
        for (Module module : new Module[]{first, shop}) {
            RClass comments = RailwaysPsiUtils.findControllerClass(RailsApp.fromModule(module), "CommentsController");
            assertIn(first, comments.getContainingFile().getVirtualFile());
        }
    }


    /**
     * Such files are used by "draw" in routes.rb. They can be added while the project is opened.
     */
    public void testChangesOfNewRoutesFile() throws Exception {
        RoutesView view = new RoutesView(getProject());
        Disposer.register(getTestRootDisposable(), view);
        view.initToolWindow(new ToolWindowHeadlessManagerImpl.MockToolWindow(getProject()));

        RoutesViewPane pane = view.getPanes().stream().filter(p -> p.getModule() == first).findFirst().orElseThrow();
        pane.getRoutesManager().getState().autoUpdate = true;

        appendText(write(getRoot("first").resolve("app/models/book.rb"), "class Book\nend\n"));
        appendText(write(getRoot("shop").resolve("config/routes/admin.rb"), "get '/admin', to: 'admin#index'\n"));
        assertFalse(pane.isRoutesInvalidated());

        appendText(write(getRoot("first").resolve("config/routes/admin.rb"), "get '/admin', to: 'admin#index'\n"));
        assertTrue(pane.isRoutesInvalidated());
    }


    /**
     * Rules are declared by "inflect.acronym", they can be different in every application.
     */
    public void testControllersWithAcronyms() throws Exception {
        write(getRoot("first").resolve("config/initializers/inflections.rb"),
                "ActiveSupport::Inflector.inflections(:en) do |inflect|\n" +
                "  inflect.acronym 'HTML'\n  inflect.acronym 'API'\nend\n");
        write(getRoot("first").resolve("app/controllers/api/html_pages_controller.rb"),
                "class API::HTMLPagesController\n  def index\n  end\nend\n");
        write(getRoot("shop").resolve("app/controllers/html_pages_controller.rb"),
                "class HtmlPagesController\n  def index\n  end\nend\n");
        IndexingTestUtil.waitUntilIndexesAreReady(getProject());

        assertEquals("API::HTMLPagesController#index", findAction(first, "api/html_pages"));
        assertEquals("HtmlPagesController#index", findAction(shop, "html_pages"));
    }


    private static String findAction(Module module, String controller) {
        SimpleRoute route = new SimpleRoute(module, RequestMethods.GET, "/", "", controller, "index");

        // Rules cannot be read in UI thread.
        PlatformTestUtil.waitForFuture(ApplicationManager.getApplication().executeOnPooledThread(() ->
                ReadAction.run(() -> route.updateActionStatus(RailsApp.fromModule(module)))), 10_000);

        assertNotNull(controller, route.getActionInfo().getPsiMethod());
        return route.getQualifiedActionTitle();
    }


    private void appendText(VirtualFile file) {
        // There are no events about changes until the code is parsed, which is always done by the editor.
        assertNotNull(PsiManager.getInstance(getProject()).findFile(file).getFirstChild());

        WriteCommandAction.runWriteCommandAction(getProject(), () -> {
            Document document = FileDocumentManager.getInstance().getDocument(file);
            document.insertString(document.getTextLength(), "get '/new', to: 'new#index'\n");
            PsiDocumentManager.getInstance(getProject()).commitDocument(document);
        });
    }


    private static void assertIn(Module module, VirtualFile file) {
        assertTrue(file.getPath(), file.getPath().contains("/apps/" + module.getName() + "/"));
    }
}
