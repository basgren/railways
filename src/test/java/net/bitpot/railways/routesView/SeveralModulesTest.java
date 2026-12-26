package net.bitpot.railways.routesView;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiManager;
import com.intellij.toolWindow.ToolWindowHeadlessManagerImpl;
import net.bitpot.railways.SeveralModulesTestCase;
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
