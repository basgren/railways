package net.bitpot.railways;

import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.testFramework.HeavyPlatformTestCase;
import com.intellij.testFramework.IndexingTestUtil;
import com.intellij.testFramework.PsiTestUtil;
import org.jetbrains.plugins.ruby.rails.facet.RailsFacetUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Base class for tests that need a project with two Rails applications. The project also has a
 * module without Rails, which is created by the superclass.
 */
public abstract class SeveralModulesTestCase extends HeavyPlatformTestCase {

    protected Module first;
    protected Module shop;


    @Override
    protected void setUp() throws Exception {
        super.setUp();

        first = addApplication("first");
        shop = addApplication("shop");
        write(getRoot("first").resolve("app/controllers/comments_controller.rb"), "class CommentsController\nend\n");
        IndexingTestUtil.waitUntilIndexesAreReady(getProject());
    }


    protected Path getRoot(String name) {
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


    protected static VirtualFile write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
        return LocalFileSystem.getInstance().refreshAndFindFileByNioFile(file);
    }
}
