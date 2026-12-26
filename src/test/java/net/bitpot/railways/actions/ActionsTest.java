package net.bitpot.railways.actions;

import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionPlaces;
import com.intellij.openapi.actionSystem.ActionUiKind;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.PlatformDataKeys;
import com.intellij.openapi.actionSystem.impl.SimpleDataContext;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.routes.SimpleRoute;
import net.bitpot.railways.models.tree.RouteTreeBuilder;
import net.bitpot.railways.models.tree.RouteTreeNode;
import net.bitpot.railways.routesView.RoutesView;

import java.awt.datatransfer.DataFlavor;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Actions can be invoked by a shortcut from any place of the IDE, not only from the Routes panel.
 */
public class ActionsTest extends BasePlatformTestCase {

    private static final String[] COPY_ACTIONS = {
            "railways.copyRouteName", "railways.copyRoutePath", "railways.copyFullRoutePath"
    };


    public void testCopySelectedRoutes() {
        DataContext context = createContext(createRoute("books"), createRoute("users"));

        assertCopied("railways.copyRouteName", context, "books\nusers");
        assertCopied("railways.copyRoutePath", context, "/books\n/users");
        assertCopied("railways.copyFullRoutePath", context, "GET /books\nGET /users");
    }


    public void testCopyIsDisabledForOtherItems() {
        for (String id : COPY_ACTIONS) {
            assertFalse(id, isEnabled(id, createContext("Not a route")));
            assertFalse(id, isEnabled(id, DataContext.EMPTY_CONTEXT));
        }
    }


    public void testCopySkipsOtherItems() {
        DataContext context = createContext(createRoute("books"), "Not a route");

        assertCopied("railways.copyRouteName", context, "books");
    }


    public void testCopyNameSkipsRoutesWithoutName() {
        Route unnamed = new SimpleRoute(getModule(), RequestMethods.POST, "/books", "", "books", "create");

        assertFalse(isEnabled("railways.copyRouteName", createContext(unnamed)));
        assertTrue(isEnabled("railways.copyRoutePath", createContext(unnamed)));
        assertCopied("railways.copyRouteName", createContext(unnamed, createRoute("users")), "users");
    }


    public void testOnlyPathOfGroupIsCopied() {
        RouteTreeNode books = RouteTreeBuilder.build(List.of(
                new SimpleRoute(getModule(), RequestMethods.GET, "/books/:book_id/comments(.:format)", "", "a", "a"),
                new SimpleRoute(getModule(), RequestMethods.POST, "/books/:book_id/comments(.:format)", "", "a", "b")),
                route -> true, false).getChildren().get(0);
        DataContext context = createContext(books);

        assertCopied("railways.copyRoutePath", context, "/books/:book_id/comments");
        assertFalse(isEnabled("railways.copyRouteName", context));
        assertFalse(isEnabled("railways.copyFullRoutePath", context));
        assertFalse(isEnabled("railways.goToAction", context));
        assertFalse(isEnabled("railways.showInOtherView", context));
    }


    public void testGoToAction() {
        AtomicInteger openedCount = new AtomicInteger();
        Route route = new Route(getModule(), RequestMethods.GET, "/books", "books") {
            @Override
            public boolean canNavigate() {
                return true;
            }

            @Override
            public void navigate(boolean requestFocus) {
                openedCount.incrementAndGet();
            }
        };

        assertTrue(isEnabled("railways.goToAction", createContext(route)));
        getAction("railways.goToAction").actionPerformed(createEvent("railways.goToAction", createContext(route)));
        assertEquals(1, openedCount.get());

        assertFalse("Two routes", isEnabled("railways.goToAction", createContext(route, route)));
        assertFalse("Nothing to open", isEnabled("railways.goToAction", createContext(createRoute("books"))));
        assertFalse("Not a route", isEnabled("railways.goToAction", createContext("Not a route")));
    }


    public void testShowInOtherView() {
        String id = "railways.showInOtherView";
        DataContext context = createContext(createRoute("books"));
        RoutesView view = RoutesView.getInstance(getProject());
        view.setViewMode(RoutesView.ViewMode.LIST);

        assertEquals("Show in Tree", getText(id, context));
        getAction(id).actionPerformed(createEvent(id, context));
        assertEquals(RoutesView.ViewMode.TREE, view.getViewMode());

        assertEquals("Show in List", getText(id, context));
        getAction(id).actionPerformed(createEvent(id, context));
        assertEquals(RoutesView.ViewMode.LIST, view.getViewMode());

        assertFalse(isEnabled(id, createContext(createRoute("a"), createRoute("b"))));
    }


    private static String getText(String actionId, DataContext context) {
        AnActionEvent event = createEvent(actionId, context);
        getAction(actionId).update(event);
        return event.getPresentation().getText();
    }


    public void testActionsWithoutProject() {
        for (String id : new String[]{"railways.settingsAction", "railways.UpdateRoutesList",
                "railways.gotoRouteAction"}) {
            AnActionEvent event = createEvent(id, DataContext.EMPTY_CONTEXT);
            getAction(id).update(event);

            assertFalse(id, event.getPresentation().isEnabled());
            getAction(id).actionPerformed(event);
        }
    }


    private void assertCopied(String actionId, DataContext context, String expected) {
        assertTrue(actionId, isEnabled(actionId, context));
        getAction(actionId).actionPerformed(createEvent(actionId, context));

        assertEquals(actionId, expected,
                CopyPasteManager.getInstance().<String>getContents(DataFlavor.stringFlavor));
    }


    private static boolean isEnabled(String actionId, DataContext context) {
        AnActionEvent event = createEvent(actionId, context);
        getAction(actionId).update(event);
        return event.getPresentation().isEnabled();
    }


    private static AnAction getAction(String id) {
        return ActionManager.getInstance().getAction(id);
    }


    private static AnActionEvent createEvent(String actionId, DataContext context) {
        return AnActionEvent.createEvent(getAction(actionId), context, null,
                ActionPlaces.KEYBOARD_SHORTCUT, ActionUiKind.NONE, null);
    }


    private DataContext createContext(Object... items) {
        return SimpleDataContext.builder()
                .add(PlatformDataKeys.PROJECT, getProject())
                .add(PlatformDataKeys.SELECTED_ITEM, items[0])
                .add(PlatformDataKeys.SELECTED_ITEMS, items)
                .build();
    }


    private Route createRoute(String name) {
        return new SimpleRoute(getModule(), RequestMethods.GET, "/" + name + "(.:format)", name,
                name, "index");
    }
}
