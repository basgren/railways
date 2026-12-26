package net.bitpot.railways;

import com.intellij.facet.impl.FacetUtil;
import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.testFramework.IndexingTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import org.jetbrains.plugins.ruby.rails.facet.RailsFacetUtil;
import org.jetbrains.plugins.ruby.rails.facet.versions.BaseRailsFacet;

/**
 * Base class for tests that need a Rails application. The tests are run outside of UI thread and
 * have no read access by default, the same way as background tasks of the plugin.
 */
public abstract class RailsTestCase extends BasePlatformTestCase {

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
}
