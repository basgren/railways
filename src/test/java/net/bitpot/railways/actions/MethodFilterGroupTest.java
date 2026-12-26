package net.bitpot.railways.actions;

import com.intellij.openapi.actionSystem.ActionPlaces;
import com.intellij.openapi.actionSystem.ActionUiKind;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.KeepPopupOnPerform;
import com.intellij.openapi.actionSystem.Separator;
import com.intellij.openapi.actionSystem.Toggleable;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.RoutesFilter;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Tests the menu that filters routes by request methods.
 */
public class MethodFilterGroupTest extends BasePlatformTestCase {

    private final RoutesFilter filter = new RoutesFilter();
    private MethodFilterGroup group;


    @Override
    protected void setUp() throws Exception {
        super.setUp();
        group = new MethodFilterGroup(filter);
    }


    public void testItems() {
        List<String> titles = Arrays.stream(group.getChildren((AnActionEvent) null))
                .map(action -> action instanceof Separator separator ? separator.getText() : action.getTemplateText())
                .filter(Objects::nonNull).toList();

        assertEquals(List.of("Show Only", "GET", "POST", "PATCH", "PUT", "DELETE", "ANY", "Other", "All Methods"),
                titles);
    }


    public void testSeveralMethodsCanBeSelected() {
        invoke("PUT");
        invoke("PATCH");
        assertEquals(Set.of(RequestMethods.PUT, RequestMethods.PATCH), filter.getMethods());
        assertTrue(isSelected("PUT"));
        assertFalse(isSelected("GET"));

        invoke("PUT");
        assertEquals(Set.of(RequestMethods.PATCH), filter.getMethods());

        invoke("All Methods");
        assertEquals(Set.of(), filter.getMethods());
    }


    public void testMenuStaysOpen() {
        assertEquals(KeepPopupOnPerform.Always, find("GET").getTemplatePresentation().getKeepPopupOnPerform());
    }


    private AnAction find(String title) {
        return Arrays.stream(group.getChildren((AnActionEvent) null))
                .filter(action -> title.equals(action.getTemplateText())).findFirst().orElseThrow();
    }


    private void invoke(String title) {
        AnAction action = find(title);
        action.actionPerformed(createEvent(action));
    }


    private boolean isSelected(String title) {
        AnAction action = find(title);
        AnActionEvent event = createEvent(action);
        action.update(event);
        return Toggleable.isSelected(event.getPresentation());
    }


    private static AnActionEvent createEvent(AnAction action) {
        return AnActionEvent.createEvent(action, DataContext.EMPTY_CONTEXT, null,
                ActionPlaces.UNKNOWN, ActionUiKind.NONE, null);
    }
}
