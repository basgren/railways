package net.bitpot.railways;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.ActionGroup;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.Separator;
import com.intellij.openapi.actionSystem.Shortcut;
import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.testFramework.PlatformTestUtil;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.toolWindow.ToolWindowHeadlessManagerImpl;
import net.bitpot.railways.gui.RailwaysIcons;
import net.bitpot.railways.gui.RailwaysSettingsForm;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.requestMethods.RequestMethod;
import net.bitpot.railways.routesView.RoutesView;
import net.bitpot.railways.routesView.RoutesViewToolWindowFactory;
import net.bitpot.railways.utils.RailwaysUtils;
import org.jetbrains.plugins.ruby.rails.facet.RailsFacetUtil;

import javax.swing.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Checks parts of the plugin that depend on the running IDE and the Ruby plugin. API that still
 * exists but doesn't work anymore cannot be detected by the compiler or Plugin Verifier.
 */
public class RailwaysPlatformTest extends BasePlatformTestCase {

    public void testActionsAreRegistered() {
        for (String id : new String[]{"railways.UpdateRoutesList", "railways.gotoRouteAction",
                "railways.settingsAction", "railways.copyRouteName",
                "railways.copyRoutePath", "railways.copyFullRoutePath", "railways.MainToolbar",
                "railways.PopupMenu", "railways.ViewToolbar", "railways.showDetails",
                "railways.showList", "railways.showTree", "railways.viewOptions", "railways.showNameColumn",
                "railways.showActionColumn", "railways.columnsMenu",
                "railways.sortList", "railways.groupsFirst",
                "railways.showOrderColumn", "railways.showEngineRoutes", "railways.goToAction",
                "railways.showInOtherView"})
            assertNotNull(id, ActionManager.getInstance().getAction(id));
    }


    public void testSettingsAreLastInToolbar() {
        ActionGroup toolbar = (ActionGroup) ActionManager.getInstance().getAction("railways.ViewToolbar");
        AnAction settings = ActionManager.getInstance().getAction("railways.settingsAction");

        assertEquals("Route Settings…", settings.getTemplateText());
        assertSame(AllIcons.General.GearPlain, settings.getTemplatePresentation().getIcon());
        assertSame(settings, List.of(toolbar.getChildren(null)).getLast());
    }


    public void testRouteIsOpenedByStandardShortcut() {
        Shortcut[] expected = ActionManager.getInstance().getAction("EditSource").getShortcutSet().getShortcuts();
        Shortcut[] actual = ActionManager.getInstance().getAction("railways.goToAction").getShortcutSet().getShortcuts();

        assertTrue(expected.length > 0);
        assertOrderedEquals(actual, expected);
    }


    public void testViewOptions() {
        ActionGroup group = (ActionGroup) ActionManager.getInstance().getAction("railways.viewOptions");

        assertTrue(group.isPopup());
        assertEquals(List.of("Show", "Action Column", "Name Column", "Order Column in Tree", "Engine Routes",
                        "Sort", "List Alphabetically", "Groups First in Tree"),
                Arrays.stream(group.getChildren(null)).map(action -> action instanceof Separator separator ?
                        separator.getText() : action.getTemplateText()).toList());
    }


    public void testIconsAreLoaded() {
        assertTrue(RailwaysIcons.UPDATE.getIconWidth() > 1);
        assertTrue(RailwaysIcons.SUSPEND.getIconWidth() > 1);
        assertTrue(RailwaysIcons.RAKE.getIconWidth() > 1);
        assertTrue(RailwaysIcons.NODE_ROUTE_ACTION.getIconWidth() > 1);
        assertTrue(RailwaysIcons.NODE_INLINE_HANDLER.getIconWidth() > 1);
        assertEquals(16, RailwaysIcons.NODE_REDIRECT.getIconWidth());
        assertEquals(16, RailwaysIcons.NODE_UNKNOWN.getIconWidth());
        for (String name : new String[]{"redirect", "unknown"})
            for (String suffix : new String[]{".svg", "_dark.svg"})
                assertNotNull(name, getClass().getResource("/net/bitpot/railways/icons/" + name + suffix));

        for (RequestMethod method : RequestMethods.getAllRequestMethods())
            assertEquals(method.getName(), 16, method.getIcon().getIconWidth());
    }


    public void testActionIconsFromPluginXmlAreLoaded() {
        for (String id : new String[]{"railways.UpdateRoutesList", "railways.showList",
                "railways.showTree", "railways.showDetails", "railways.viewOptions"}) {
            Icon icon = ActionManager.getInstance().getAction(id).getTemplatePresentation().getIcon();
            assertNotNull(id, icon);
            assertEquals(id, 16, icon.getIconWidth());
        }
    }


    public void testIconsForNewUI() throws Exception {
        // Every new icon should be mapped to an existing icon with the same name in all variants.
        String mappings = new String(getClass().getResourceAsStream("/RailwaysIconMappings.json")
                .readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(mappings.contains("net/bitpot/railways/icons/railwaysToolWindow.svg"));

        String root = "/net/bitpot/railways/icons/";
        for (String name : new String[]{"railwaysToolWindow", "railwaysToolWindow_dark",
                "expui/railwaysToolWindow", "expui/railwaysToolWindow_dark",
                "expui/railwaysToolWindow@20x20", "expui/railwaysToolWindow@20x20_dark"})
            assertNotNull(name, getClass().getResource(root + name + ".svg"));
    }


    public void testSettingsFormIsCreated() {
        assertNotNull(new RailwaysSettingsForm(getModule()).createComponent());
    }


    public void testToolWindowBecomesAvailableWhenRailsIsDetectedLater() throws Exception {
        Module module = getModule();
        RoutesViewToolWindowFactory factory = new RoutesViewToolWindowFactory();

        assertFalse(RailwaysUtils.hasRailsModules(getProject()));
        assertFalse(factory.shouldBeAvailable(getProject()));

        // Tool window content created before Rails is detected has no panes.
        factory.createToolWindowContent(getProject(),
                new ToolWindowHeadlessManagerImpl.MockToolWindow(getProject()));
        assertNull(RoutesView.getInstance(getProject()).getCurrentRoutesManager());

        VirtualFile root = myFixture.getTempDirFixture().findOrCreateDir(".");
        WriteAction.runAndWait(() -> RailsFacetUtil.configureRailsFacet(root, module));
        PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue();

        assertTrue(RailwaysUtils.hasRailsModules(getProject()));
        assertTrue(factory.shouldBeAvailable(getProject()));
        assertNotNull(RoutesView.getInstance(getProject()).getCurrentRoutesManager());
    }
}
