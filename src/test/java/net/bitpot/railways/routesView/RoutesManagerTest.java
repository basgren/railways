package net.bitpot.railways.routesView;

import com.intellij.execution.ExecutionException;
import com.intellij.execution.process.ProcessOutput;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.util.io.FileUtil;
import net.bitpot.railways.RailsTestCase;
import net.bitpot.railways.parser.RailsRoutesParser;

import java.io.File;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

/**
 * Tests update of the route list. Rails is not started.
 */
public class RoutesManagerTest extends RailsTestCase {

    // Makes background tasks asynchronous, the same way as in the IDE.
    private static final String ASYNC_TASKS_PROPERTY = "intellij.progress.task.ignoreHeadless";

    private final AtomicInteger startedCount = new AtomicInteger();
    private volatile boolean isLoadingAllowed = true;

    private RoutesManager manager;


    @Override
    protected void createFiles() {
        myFixture.addFileToProject("config/routes.rb", "Rails.application.routes.draw do\nend\n");
    }


    @Override
    protected void setUp() throws Exception {
        super.setUp();
        System.setProperty(ASYNC_TASKS_PROPERTY, "true");

        manager = new RoutesManager(getModule());

        // Every next update returns a route with the next number.
        setLoader(() -> createOutput("route" + startedCount.get() + " GET /books  books#index\n", "", 0));
    }


    @Override
    protected void tearDown() throws Exception {
        try {
            isLoadingAllowed = true;
            waitFor("update is finished", () -> !manager.isUpdating());
        } catch (Throwable e) {
            addSuppressedException(e);
        } finally {
            System.clearProperty(ASYNC_TASKS_PROPERTY);
            super.tearDown();
        }
    }


    public void testSecondUpdateIsNotStarted() {
        isLoadingAllowed = false;

        runInUIThread(() -> {
            assertTrue(manager.updateRouteList());
            assertTrue(manager.isUpdating());
            assertFalse(manager.updateRouteList());
        });

        isLoadingAllowed = true;
        waitForState(RoutesManager.UPDATED);
        assertEquals(1, startedCount.get());
    }


    public void testChangesDuringUpdateCauseAnotherUpdate() {
        isLoadingAllowed = false;
        runInUIThread(() -> manager.updateRouteList());
        waitFor("first update is started", () -> startedCount.get() == 1);

        runInUIThread(() -> {
            manager.requestRouteListUpdate();
            manager.requestRouteListUpdate();
        });
        isLoadingAllowed = true;

        waitFor("second update is finished", () -> startedCount.get() == 2 && !manager.isUpdating());
        assertEquals(RoutesManager.UPDATED, manager.getRoutesState());
        assertEquals("route2", manager.getRouteList().get(0).getRouteName());
        assertEquals(2, startedCount.get());
    }


    public void testCancelledUpdateKeepsRoutes() {
        runInUIThread(() -> manager.updateRouteList());
        waitForState(RoutesManager.UPDATED);

        isLoadingAllowed = false;
        runInUIThread(() -> manager.updateRouteList());
        waitFor("second update is started", () -> startedCount.get() == 2);
        runInUIThread(() -> {
            manager.requestRouteListUpdate();
            manager.cancelRoutesUpdate();
        });

        waitForState(RoutesManager.UPDATED);
        assertEquals("route1", manager.getRouteList().get(0).getRouteName());
        assertFalse(manager.isUpdating());
        assertEquals(2, startedCount.get());
    }


    public void testUpdateIsCancelledBeforeStart() {
        runInUIThread(() -> {
            manager.updateRouteList();
            manager.cancelRoutesUpdate();
        });

        waitForState(RoutesManager.UPDATED);
        assertEquals(0, startedCount.get());
    }


    public void testRoutesAreNotLoadedAfterCancel() {
        runInUIThread(() -> {
            manager.updateRouteList();
            manager.cancelRoutesUpdate();
        });

        waitForState(RoutesManager.UPDATED);
        assertFalse(manager.hasLoadedRoutes());
        assertEquals(PanelState.NOT_LOADED, PanelState.of(manager));
    }


    public void testFailedUpdateKeepsRoutes() {
        runInUIThread(() -> manager.updateRouteList());
        waitForState(RoutesManager.UPDATED);

        setLoader(() -> createOutput("Could not find gem 'rails'\n", "", 7));
        runInUIThread(() -> manager.updateRouteList());

        waitForState(RoutesManager.ERROR);
        assertEquals(1, manager.getRouteList().size());
        assertEquals("route1", manager.getRouteList().get(0).getRouteName());
        assertTrue(manager.hasLoadedRoutes());
        assertEquals(PanelState.REFRESH_ERROR, PanelState.of(manager));
    }


    public void testUnknownTask() {
        // The output of Rails 8.1.
        setLoader(() -> createOutput("\u001B[1mUnrecognized command \"nosuch\" " +
                "(\u001B[1;4mRails::Command::UnrecognizedCommandError\u001B[m\u001B[1m)\u001B[m\n", "", 1));
        runInUIThread(() -> manager.updateRouteList());

        waitForState(RoutesManager.ERROR);
        assertEquals(RailsRoutesParser.ERROR_RAKE_TASK_NOT_FOUND, manager.getParserErrorCode());
    }


    public void testErrorInStdOut() {
        setLoader(() -> createOutput("Could not find gem 'rails'\n", "", 7));
        runInUIThread(() -> manager.updateRouteList());

        waitForState(RoutesManager.ERROR);
        assertEquals(RailsRoutesParser.ERROR_GENERAL, manager.getParserErrorCode());
        assertEquals("Could not find gem 'rails'", manager.getParseErrorStackTrace());
    }


    public void testTaskCannotBeStarted() {
        setLoader(() -> {
            throw new ExecutionException("SDK is not set");
        });
        runInUIThread(() -> manager.updateRouteList());

        waitForState(RoutesManager.ERROR);
        assertEquals("SDK is not set", manager.getParseErrorStackTrace());
        assertFalse(manager.isUpdating());
    }


    public void testApplicationWithoutRoutes() {
        setLoader(() -> createOutput("You don't have any routes defined!\n", "", 0));
        runInUIThread(() -> manager.updateRouteList());

        waitForState(RoutesManager.UPDATED);
        assertEmpty(manager.getRouteList());
        assertTrue(manager.hasLoadedRoutes());
    }


    public void testApplicationWithoutRoutesPrintsWarnings() {
        runInUIThread(() -> manager.updateRouteList());
        waitForState(RoutesManager.UPDATED);

        setLoader(() -> createOutput("You don't have any routes defined!\n",
                "DEPRECATION WARNING: something is deprecated\n", 0));
        runInUIThread(() -> manager.updateRouteList());

        waitFor("routes are removed", () -> manager.getRouteList().isEmpty());
        assertEquals(PanelState.NO_ROUTES, PanelState.of(manager));
    }


    public void testLastModifiedFile() throws Exception {
        File oldFile = FileUtil.createTempFile("old", ".rb");
        File newFile = FileUtil.createTempFile("new", ".rb");
        long now = 1_700_000_000_000L;

        // The difference in milliseconds doesn't fit into int.
        assertTrue(oldFile.setLastModified(now - TimeUnit.DAYS.toMillis(30)));
        assertTrue(newFile.setLastModified(now));

        assertEquals(now, RoutesManager.getLastModified(Stream.of(oldFile, newFile)));
        assertEquals(now, RoutesManager.getLastModified(Stream.of(newFile, oldFile)));
        assertEquals(0, RoutesManager.getLastModified(Stream.empty()));
    }


    private interface OutputProvider {
        ProcessOutput get() throws ExecutionException;
    }


    private void setLoader(OutputProvider provider) {
        manager.setRoutesLoader((module, taskName, environment) -> {
            startedCount.incrementAndGet();

            while (!isLoadingAllowed) {
                ProgressManager.checkCanceled();
                sleep();
            }

            return provider.get();
        });
    }


    private static ProcessOutput createOutput(String stdOut, String stdErr, int exitCode) {
        return new ProcessOutput(stdOut, stdErr, exitCode, false, false);
    }


    private void waitForState(int state) {
        waitFor("state is " + state, () -> manager.getRoutesState() == state);
    }


    private static void waitFor(String message, BooleanSupplier condition) {
        long deadline = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < deadline) {
            boolean[] result = new boolean[1];
            runInUIThread(() -> result[0] = condition.getAsBoolean());
            if (result[0])
                return;

            sleep();
        }

        fail("Timeout: " + message);
    }


    private static void sleep() {
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }


    private static void runInUIThread(Runnable runnable) {
        ApplicationManager.getApplication().invokeAndWait(runnable);
    }
}
