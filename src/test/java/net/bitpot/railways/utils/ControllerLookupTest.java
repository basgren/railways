package net.bitpot.railways.utils;

import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.progress.EmptyProgressIndicator;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDocumentManager;
import net.bitpot.railways.RailsTestCase;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.routes.SimpleRoute;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.classes.RClass;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.methods.RMethod;

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static com.intellij.util.concurrency.AppExecutorUtil.getAppScheduledExecutorService;

/**
 * Tests lookup of controller methods.
 */
public class ControllerLookupTest extends RailsTestCase {

    @Override
    protected void createFiles() {
        addModule("FirstActions", "first", "common");
        addModule("SecondActions", "second", "common");
        addModule("ThirdActions", "third", "listed");
        addModule("FourthActions", "fourth", "listed");

        addController("ParentController", "class ParentController\n  def inherited\n  end\nend\n");
        addController("BooksController", """
                class BooksController < ParentController
                  include FirstActions
                  include SecondActions
                  include ThirdActions, FourthActions
                  include()

                  def index
                  end
                end
                """);

        addController("BaseController", "class BaseController\n  def top\n  end\nend\n");
        addController("TopController", "class TopController < ::ParentController\nend\n");
        myFixture.addFileToProject("app/controllers/concerns/admin/rel_actions.rb",
                "module Admin\n  module RelActions\n    def from_nested_module\n    end\n  end\nend\n");
        myFixture.addFileToProject("app/controllers/admin/base_controller.rb",
                "module Admin\n  class BaseController < BaseController\n    def nested\n    end\n  end\nend\n");
        myFixture.addFileToProject("app/controllers/admin/rel_controller.rb", """
                module Admin
                  class RelController < BaseController
                    include RelActions
                    include ::FirstActions
                  end
                end
                """);

        addController("DynamicController", """
                DynamicActions = Module.new do
                  def dynamic
                  end
                end
                LIMIT = 5

                class DynamicController
                  include FirstActions
                  include DynamicActions
                  include LIMIT
                end
                """);
        addController("DynamicParentController",
                "DynamicParent = Class.new(ParentController)\nclass DynamicParentController < DynamicParent\nend\n");

        // Such code is possible while it is being typed.
        addController("BrokenController", "class BrokenController\n  include ::\nend\n");
        addController("SelfController", "class SelfController < SelfController\nend\n");
        addController("PingController", "class PingController < PongController\nend\n");
        addController("PongController", "class PongController < PingController\nend\n");
    }


    public void testOwnAndInheritedMethods() {
        assertMethodIn("BooksController", "index", "books_controller.rb");
        assertMethodIn("BooksController", "inherited", "parent_controller.rb");
        assertMethodIn("BooksController", "unknown", null);
    }


    public void testMethodsFromSeveralModules() {
        assertMethodIn("BooksController", "first", "first_actions.rb");
        assertMethodIn("BooksController", "second", "second_actions.rb");
    }


    public void testMethodsFromModulesInSingleInclude() {
        assertMethodIn("BooksController", "third", "third_actions.rb");
        assertMethodIn("BooksController", "fourth", "fourth_actions.rb");
    }


    public void testMethodPriority() {
        // The module which is included later overrides the previous one...
        assertMethodIn("BooksController", "common", "second_actions.rb");

        // ... but when they are listed in a single call, the first one has a priority.
        assertMethodIn("BooksController", "listed", "third_actions.rb");
    }


    public void testCyclicInheritance() {
        assertMethodIn("SelfController", "index", null);
        assertMethodIn("PingController", "index", null);
    }


    /**
     * Ruby searches for a class in the enclosing modules at first.
     */
    public void testShortNamesInsideOfModule() {
        assertMethodIn("Admin::RelController", "nested", "base_controller.rb");
        assertMethodIn("Admin::RelController", "top", "base_controller.rb");
        assertMethodIn("Admin::RelController", "from_nested_module", "rel_actions.rb");
    }


    public void testNamesFromTopLevel() {
        assertMethodIn("TopController", "inherited", "parent_controller.rb");
        assertMethodIn("Admin::RelController", "first", "first_actions.rb");
    }


    public void testUnfinishedInclude() {
        assertMethodIn("BrokenController", "index", null);
    }


    /**
     * Constants are in the same index as classes and modules.
     */
    public void testConstantsInsteadOfClasses() {
        assertMethodIn("DynamicController", "unknown", null);
        assertMethodIn("DynamicController", "first", "first_actions.rb");
        assertMethodIn("DynamicParentController", "unknown", null);
    }


    public void testInheritedActionIsOverridden() {
        SimpleRoute route = new SimpleRoute(getModule(), RequestMethods.GET, "/books", "books", "books", "inherited");
        assertEquals("parent_controller.rb", updateAndGetMethodFile(route));

        VirtualFile file = myFixture.findFileInTempDir("app/controllers/books_controller.rb");
        WriteCommandAction.runWriteCommandAction(getProject(), () -> {
            Document document = FileDocumentManager.getInstance().getDocument(file);
            document.insertString(document.getText().indexOf("  def index"), "  def inherited\n  end\n\n");
            PsiDocumentManager.getInstance(getProject()).commitDocument(document);
        });

        assertEquals("books_controller.rb", updateAndGetMethodFile(route));
    }


    private String updateAndGetMethodFile(SimpleRoute route) {
        return ReadAction.compute(() -> {
            route.updateActionStatus(RailsApp.fromModule(getModule()));
            return route.getActionInfo().getPsiMethod().getContainingFile().getName();
        });
    }


    private void assertMethodIn(String controller, String method, @Nullable String expectedFile) {
        // Stops the search if it never ends.
        EmptyProgressIndicator indicator = new EmptyProgressIndicator();
        ScheduledFuture<?> timeout = getAppScheduledExecutorService()
                .schedule(indicator::cancel, 5, TimeUnit.SECONDS);

        try {
            String actualFile = ProgressManager.getInstance().runProcess(
                    () -> ReadAction.compute(() -> findMethodFile(controller, method)), indicator);
            assertEquals(controller + "#" + method, expectedFile, actualFile);
        } catch (ProcessCanceledException e) {
            fail("Search is not finished: " + controller + "#" + method);
        } finally {
            timeout.cancel(false);
        }
    }


    @Nullable
    private String findMethodFile(String controller, String method) {
        RailsApp app = RailsApp.fromModule(getModule());
        RClass psiClass = RailwaysPsiUtils.findControllerClass(app, controller);
        assertNotNull(controller, psiClass);

        RMethod psiMethod = RailwaysPsiUtils.findControllerMethod(app, psiClass, method);
        return psiMethod == null ? null : psiMethod.getContainingFile().getName();
    }


    private void addModule(String name, String... methods) {
        StringBuilder code = new StringBuilder("module " + name + "\n");
        for (String method : methods)
            code.append("  def ").append(method).append("\n  end\n");

        myFixture.addFileToProject("app/controllers/concerns/" + toFileName(name), code + "end\n");
    }


    private void addController(String name, String code) {
        myFixture.addFileToProject("app/controllers/" + toFileName(name), code);
    }


    private static String toFileName(String className) {
        return className.replaceAll("(?<!^)([A-Z])", "_$1").toLowerCase() + ".rb";
    }
}
