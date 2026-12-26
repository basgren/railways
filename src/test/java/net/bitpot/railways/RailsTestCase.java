package net.bitpot.railways;

import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.testFramework.IndexingTestUtil;
import com.intellij.testFramework.LightProjectDescriptor;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import org.jetbrains.plugins.ruby.rails.facet.RailsFacetUtil;

/**
 * Base class for tests that need a Rails application. The tests are run outside of UI thread and
 * have no read access by default, the same way as background tasks of the plugin.
 */
public abstract class RailsTestCase extends BasePlatformTestCase {

    // The IDE reuses a project while the descriptor is the same. Rails cannot be configured twice in
    // the same module, so every test needs a separate project.
    private final LightProjectDescriptor projectDescriptor = new LightProjectDescriptor();


    @Override
    protected LightProjectDescriptor getProjectDescriptor() {
        return projectDescriptor;
    }


    /**
     * Adds files of the application to the project.
     */
    protected abstract void createFiles();


    @Override
    protected boolean runInDispatchThread() {
        return false;
    }


    @Override
    protected void setUp() throws Exception {
        super.setUp();

        createFiles();

        VirtualFile root = myFixture.getTempDirFixture().findOrCreateDir(".");
        WriteAction.runAndWait(() -> RailsFacetUtil.configureRailsFacet(root, getModule()));

        IndexingTestUtil.waitUntilIndexesAreReady(getProject());
    }

}
