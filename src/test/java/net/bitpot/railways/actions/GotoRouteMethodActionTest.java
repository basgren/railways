package net.bitpot.railways.actions;

import com.intellij.ide.actions.GotoActionBase;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionPlaces;
import com.intellij.openapi.actionSystem.ActionUiKind;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.impl.SimpleDataContext;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowManager;
import com.intellij.testFramework.ServiceContainerUtil;
import com.intellij.toolWindow.ToolWindowHeadlessManagerImpl;
import com.intellij.ui.content.ContentManager;
import net.bitpot.railways.RailsTestCase;
import net.bitpot.railways.navigation.ChooseByRouteRegistry;
import net.bitpot.railways.routesView.RoutesViewToolWindowFactory;
import org.jetbrains.annotations.NotNull;

/**
 * Tests "Go to route action" popup.
 */
public class GotoRouteMethodActionTest extends RailsTestCase {

    private GotoRouteMethodAction action;


    @Override
    protected void createFiles() {
        myFixture.addFileToProject("config/routes.rb", "Rails.application.routes.draw do\nend\n");
    }


    @Override
    protected void setUp() throws Exception {
        super.setUp();

        action = (GotoRouteMethodAction) ActionManager.getInstance().getAction("railways.gotoRouteAction");
    }


    @Override
    protected void tearDown() throws Exception {
        try {
            ActionState.set(null);
        } finally {
            super.tearDown();
        }
    }


    /**
     * The IDE reports an error if the action is performed while its popup is opened.
     */
    public void testIsDisabledWhilePopupIsOpened() {
        assertTrue(isEnabled());

        ActionState.set(GotoRouteMethodAction.class);
        assertFalse(isEnabled());
    }


    /**
     * The IDE creates contents of a tool window only when it's opened for the first time.
     */
    public void testRoutesAreLoadedWithoutOpenedPanel() {
        LazyToolWindow toolWindow = new LazyToolWindow();
        ServiceContainerUtil.replaceService(getProject(), ToolWindowManager.class,
                new ToolWindowHeadlessManagerImpl(getProject()) {
                    @Override
                    public ToolWindow getToolWindow(String id) {
                        return "Routes".equals(id) ? toolWindow : super.getToolWindow(id);
                    }
                }, getTestRootDisposable());
        assertEmpty(ChooseByRouteRegistry.getInstance(getProject()).getRouteContributors());

        ApplicationManager.getApplication().invokeAndWait(() -> action.actionPerformed(createEvent()));

        assertSize(1, ChooseByRouteRegistry.getInstance(getProject()).getRouteContributors());
        assertTrue("The panel shows that routes are being loaded", toolWindow.isActivated);
        assertTrue("The action can be performed again", isEnabled());
    }


    private boolean isEnabled() {
        AnActionEvent event = createEvent();
        ReadAction.run(() -> action.update(event));
        return event.getPresentation().isEnabled();
    }


    private AnActionEvent createEvent() {
        return AnActionEvent.createEvent(SimpleDataContext.getSimpleContext(CommonDataKeys.PROJECT, getProject()),
                action.getTemplatePresentation().clone(), ActionPlaces.UNKNOWN, ActionUiKind.NONE, null);
    }


    /**
     * Creates its contents in the same way as the IDE does.
     */
    private class LazyToolWindow extends ToolWindowHeadlessManagerImpl.MockToolWindow {
        private boolean isCreated = false;
        private boolean isActivated = false;

        LazyToolWindow() {
            super(GotoRouteMethodActionTest.this.getProject());
        }

        @Override
        public @NotNull ContentManager getContentManager() {
            if (!isCreated) {
                isCreated = true;
                new RoutesViewToolWindowFactory().createToolWindowContent(getProject(), this);
            }

            return super.getContentManager();
        }

        @Override
        public void activate(Runnable runnable) {
            isActivated = true;
        }
    }


    // Gives access to the state which is shared by all actions of this kind.
    private static class ActionState extends GotoActionBase {
        static void set(Class<?> runningAction) {
            myInAction = runningAction;
        }

        @Override
        protected void gotoActionPerformed(@NotNull AnActionEvent e) {
        }
    }
}
