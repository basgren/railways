package net.bitpot.railways.routesView;

import com.intellij.execution.process.ProcessOutput;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.ModuleListener;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.util.JDOMUtil;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowAnchor;
import com.intellij.openapi.wm.ToolWindowManager;
import com.intellij.openapi.wm.ex.ToolWindowManagerListener;
import com.intellij.toolWindow.ToolWindowHeadlessManagerImpl;
import com.intellij.util.concurrency.AppExecutorUtil;
import com.intellij.util.ui.UIUtil;
import com.intellij.util.xmlb.XmlSerializer;
import kotlin.Unit;
import net.bitpot.railways.RailsTestCase;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.utils.RailwaysUtils;
import net.bitpot.railways.utils.TestUtils;
import org.jdom.Element;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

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
            view.getState().viewMode = RoutesView.ViewMode.TREE;
            view.getState().actionColumn = false;
            view.getState().nameColumn = false;
            view.getState().orderColumn = false;
            view.getState().listAlphabetical = true;
            view.getState().groupsFirst = true;
            view.getState().detailsAtSide = false;
            view.getState().detailsAtBottom = true;
            view.getState().columnWidths.put("PATH,ACTION", "0.7,0.3");

            Element xml = XmlSerializer.serialize(view.getState());
            RoutesView restoredView = createView();
            restoredView.loadState(XmlSerializer.deserialize(xml, RoutesView.State.class));
            restoredView.initToolWindow(createToolWindow());

            assertFalse(restoredView.isMountedRoutesVisible());

            RoutesView.State state = restoredView.getState();
            assertEquals(RoutesView.ViewMode.TREE, state.viewMode);
            assertFalse(state.actionColumn);
            assertFalse(state.nameColumn);
            assertFalse(state.orderColumn);
            assertTrue(state.listAlphabetical);
            assertTrue(state.groupsFirst);
            assertFalse(state.detailsAtSide);
            assertTrue(state.detailsAtBottom);
            assertEquals(Map.of("PATH,ACTION", "0.7,0.3"), state.columnWidths);
        });
    }


    public void testStateOfPreviousVersion() throws Exception {
        Element xml = JDOMUtil.load("<State><option name=\"selectedTabId\" value=\"1\"/>" +
                "<option name=\"hideMountedRoutes\" value=\"true\"/></State>");
        RoutesView.State state = XmlSerializer.deserialize(xml, RoutesView.State.class);

        assertTrue(state.hideMountedRoutes);
        assertEquals(RoutesView.ViewMode.LIST, state.viewMode);
        assertTrue(state.actionColumn);
        assertTrue(state.nameColumn);
        assertTrue(state.orderColumn);
        assertFalse(state.listAlphabetical);
        assertFalse(state.groupsFirst);
        assertTrue(state.detailsAtSide);
        assertFalse(state.detailsAtBottom);
        assertTrue(state.columnWidths.isEmpty());
    }


    public void testDetailsAreShownSeparatelyForEveryOrientation() {
        runInUIThread(() -> {
            ToolWindowAnchor[] anchor = {ToolWindowAnchor.RIGHT};
            ToolWindow toolWindow = new ToolWindowHeadlessManagerImpl.MockToolWindow(getProject()) {
                @Override
                public @NotNull ToolWindowAnchor getAnchor() {
                    return anchor[0];
                }
            };

            RoutesView view = createView();
            view.initToolWindow(toolWindow);
            assertTrue(view.isVertical());
            assertTrue(view.isDetailsVisible());

            view.setDetailsVisible(false);
            assertFalse(view.isDetailsVisible());

            anchor[0] = ToolWindowAnchor.BOTTOM;
            view.updateToolWindowOrientation(toolWindow);
            assertFalse(view.isVertical());
            assertFalse(view.isDetailsVisible());

            view.setDetailsVisible(true);
            assertTrue(view.getState().detailsAtBottom);
            assertFalse(view.getState().detailsAtSide);
        });
    }


    /**
     * The IDE sends this event very often, ex. when the tool window gets the focus. If the panel is
     * rebuilt, it loses the focus and clicks.
     */
    public void testPanelIsNotRebuiltWhenToolWindowIsActivated() {
        runInUIThread(() -> {
            ToolWindowManager manager = ToolWindowManager.getInstance(getProject());
            ToolWindow toolWindow = manager.getToolWindow("Routes");
            if (toolWindow == null)
                toolWindow = manager.registerToolWindow("Routes", builder -> Unit.INSTANCE);

            RoutesView view = createView();
            view.initToolWindow(toolWindow);

            JComponent content = view.getPanes().get(0).getContent().getComponent();
            List<JComponent> components = UIUtil.findComponentsOfType(content, JComponent.class);

            getProject().getMessageBus().syncPublisher(ToolWindowManagerListener.TOPIC).stateChanged(manager);

            assertEquals(components, UIUtil.findComponentsOfType(content, JComponent.class));
        });
    }


    public void testToolbarActions() throws Exception {
        String output = TestUtils.readTestData("rails_8.1_routes.txt");
        RoutesView view = RoutesView.getInstance(getProject());
        runInUIThread(() -> view.initToolWindow(createToolWindow()));

        RoutesManager manager = view.getCurrentRoutesManager();
        waitFor("cached or failed routes are processed", () -> !manager.isUpdating());
        manager.setRoutesLoader((module, taskName, environment) -> new ProcessOutput(output, "", 0, false, false));

        JTable table = UIUtil.findComponentOfType(view.getPanes().get(0).getContent().getComponent(), JTable.class);
        runInUIThread(() -> RailwaysUtils.invokeAction("railways.UpdateRoutesList", getProject()));
        waitFor("routes are shown", () -> table.getRowCount() == 47);

        runInUIThread(() -> RailwaysUtils.invokeAction("railways.showEngineRoutes", getProject()));
        waitFor("engine routes are hidden", () -> table.getRowCount() == 44);
        assertTrue(view.getState().hideMountedRoutes);

        runInUIThread(() -> RailwaysUtils.invokeAction("railways.showEngineRoutes", getProject()));
        waitFor("engine routes are shown", () -> table.getRowCount() == 47);

        runInUIThread(() -> {
            RailwaysUtils.invokeAction("railways.showActionColumn", getProject());
            RailwaysUtils.invokeAction("railways.showNameColumn", getProject());
            RailwaysUtils.invokeAction("railways.showOrderColumn", getProject());
            assertFalse(view.getState().actionColumn);
            assertFalse(view.getState().nameColumn);
            assertFalse(view.getState().orderColumn);

            RailwaysUtils.invokeAction("railways.sortList", getProject());
            RailwaysUtils.invokeAction("railways.groupsFirst", getProject());
            assertTrue(view.getState().listAlphabetical);
            assertTrue(view.getState().groupsFirst);
            assertEquals("/admin", ((Route) table.getValueAt(1, 0)).getShortPath());

            RailwaysUtils.invokeAction("railways.showTree", getProject());
            assertEquals(RoutesView.ViewMode.TREE, view.getViewMode());

            RailwaysUtils.invokeAction("railways.showList", getProject());
            assertEquals(RoutesView.ViewMode.LIST, view.getViewMode());
        });
    }


    private static void waitFor(String message, BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 10_000;
        boolean[] result = new boolean[1];

        while (!result[0]) {
            assertTrue("Timeout: " + message, System.currentTimeMillis() < deadline);
            Thread.sleep(20);
            runInUIThread(() -> result[0] = condition.getAsBoolean());
        }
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
