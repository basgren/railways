package net.bitpot.railways.routesView;

import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.testFramework.HeavyPlatformTestCase;
import com.intellij.testFramework.IndexingTestUtil;
import com.intellij.testFramework.PsiTestUtil;
import net.bitpot.railways.utils.RailwaysPsiUtils;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;
import org.jetbrains.plugins.ruby.rails.facet.RailsFacetUtil;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.classes.RClass;
import org.jetbrains.plugins.ruby.ruby.lang.psi.controlStructures.methods.RMethod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Tests a project with two Rails applications, see also test-apps/README.md.
 */
public class SeveralModulesTest extends HeavyPlatformTestCase {

    private Module first;
    private Module shop;


    @Override
    protected void setUp() throws Exception {
        super.setUp();

        first = addApplication("first");
        shop = addApplication("shop");
        write(getRoot("first").resolve("app/controllers/comments_controller.rb"), "class CommentsController\nend\n");
        IndexingTestUtil.waitUntilIndexesAreReady(getProject());
    }


    private Path getRoot(String name) {
        return getTempDir().createDir().getParent().resolve("apps").resolve(name);
    }


    private Module addApplication(String name) throws IOException {
        Path root = getRoot(name);
        write(root.resolve("config/routes.rb"), "Rails.application.routes.draw do\nend\n");
        write(root.resolve("app/controllers/books_controller.rb"),
                "class BooksController\n  include ConcernActions\n\n  def index\n  end\nend\n");
        write(root.resolve("app/controllers/concerns/concern_actions.rb"),
                "module ConcernActions\n  def concern_action\n  end\nend\n");

        VirtualFile file = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(root);
        return WriteAction.compute(() -> {
            Module module = ModuleManager.getInstance(getProject())
                    .newModule(root.resolve(name + ".iml"), getModule().getModuleTypeName());
            PsiTestUtil.addContentRoot(module, file);
            RailsFacetUtil.configureRailsFacet(file, module);
            return module;
        });
    }


    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
        LocalFileSystem.getInstance().refreshAndFindFileByNioFile(file);
    }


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


    private static void assertIn(Module module, VirtualFile file) {
        assertTrue(file.getPath(), file.getPath().contains("/apps/" + module.getName() + "/"));
    }
}
