package net.bitpot.railways.routesView;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.ModuleListener;
import com.intellij.openapi.util.Disposer;
import com.intellij.toolWindow.ToolWindowHeadlessManagerImpl;
import com.intellij.util.concurrency.AppExecutorUtil;
import com.intellij.util.xmlb.XmlSerializer;
import net.bitpot.railways.RailsTestCase;
import org.jdom.Element;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tests lifecycle of the tool window contents.
 */
public class RoutesViewTest extends RailsTestCase {

    @Override
    protected void createFiles() {
        myFixture.addFileToProject("config/routes.rb", "Rails.application.routes.draw do\nend\n");
    }


    public void testStateIsPersisted() {
        runInUIThread(() -> {
            RoutesView view = createView();
            view.setMountedRoutesVisible(false);

            Element xml = XmlSerializer.serialize(view.getState());
            RoutesView restoredView = createView();
            restoredView.loadState(XmlSerializer.deserialize(xml, RoutesView.State.class));
            restoredView.initToolWindow(createToolWindow());

            assertFalse(restoredView.isMountedRoutesVisible());
        });
    }


    public void testPanesAreDisposedTogetherWithView() {
        AtomicBoolean paneDisposed = new AtomicBoolean();

        runInUIThread(() -> {
            RoutesView view = createView();
            view.initToolWindow(createToolWindow());

            assertSize(1, view.getPanes());
            Disposer.register(view.getPanes().get(0), () -> paneDisposed.set(true));

            Disposer.dispose(view);
        });

        assertTrue("Pane keeps a closed project in memory", paneDisposed.get());
    }


    public void testModuleIsRemovedInBackground() throws Exception {
        AtomicBoolean disposedInUIThread = new AtomicBoolean();
        RoutesView view = RoutesView.getInstance(getProject());

        runInUIThread(() -> {
            view.initToolWindow(createToolWindow());
            Disposer.register(view.getPanes().get(0), () -> disposedInUIThread.set(
                    ApplicationManager.getApplication().isDispatchThread()));
        });
        assertNotNull(view.getCurrentRoutesManager());

        AppExecutorUtil.getAppExecutorService().submit(() -> getProject().getMessageBus()
                .syncPublisher(ModuleListener.TOPIC).moduleRemoved(getProject(), getModule()))
                .get(10, TimeUnit.SECONDS);

        // Wait for the event to be processed.
        runInUIThread(() -> {});

        assertEmpty(view.getPanes());
        assertNull(view.getCurrentRoutesManager());
        assertTrue("UI is changed outside of UI thread", disposedInUIThread.get());
    }


    private RoutesView createView() {
        RoutesView view = new RoutesView(getProject());
        Disposer.register(getTestRootDisposable(), view);
        return view;
    }


    private ToolWindowHeadlessManagerImpl.MockToolWindow createToolWindow() {
        return new ToolWindowHeadlessManagerImpl.MockToolWindow(getProject());
    }


    private static void runInUIThread(Runnable runnable) {
        ApplicationManager.getApplication().invokeAndWait(runnable);
    }
}
