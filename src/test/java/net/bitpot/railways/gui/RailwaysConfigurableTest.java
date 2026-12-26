package net.bitpot.railways.gui;

import com.intellij.openapi.module.Module;
import com.intellij.openapi.module.ModuleManager;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.options.ConfigurableEP;
import com.intellij.openapi.options.ex.ConfigurableWrapper;
import com.intellij.openapi.application.WriteAction;
import com.intellij.ui.components.JBList;
import com.intellij.util.ui.UIUtil;
import net.bitpot.railways.SeveralModulesTestCase;
import net.bitpot.railways.routesView.RoutesManager;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Tests the page of the plugin in the settings of the IDE.
 */
public class RailwaysConfigurableTest extends SeveralModulesTestCase {

    private RailwaysConfigurable configurable;
    private JComponent page;


    @Override
    protected void setUp() throws Exception {
        super.setUp();
        configurable = new RailwaysConfigurable(getProject());
    }


    @Override
    protected void tearDown() throws Exception {
        try {
            configurable.disposeUIResources();
        } finally {
            super.tearDown();
        }
    }


    public void testPageIsRegistered() {
        ConfigurableEP<Configurable> extension = Configurable.PROJECT_CONFIGURABLE.getExtensions(getProject())
                .stream().filter(item -> RailwaysConfigurable.ID.equals(item.id)).findFirst().orElseThrow();

        assertEquals("Railways", extension.getDisplayName());
        assertEquals("language", extension.groupId);
        assertTrue(extension.canCreateConfigurable());
        RailwaysConfigurable created = ConfigurableWrapper.cast(RailwaysConfigurable.class,
                ConfigurableWrapper.wrapConfigurable(extension));
        assertNotNull(created);
        assertEquals(RailwaysConfigurable.ID, created.getId());
    }


    public void testPageIsHiddenWithoutRails() {
        RailwaysConfigurable.Provider provider = new RailwaysConfigurable.Provider(getProject());
        assertTrue(provider.canCreateConfigurable());

        removeModules(first, shop);
        assertFalse(provider.canCreateConfigurable());
    }


    public void testOnlyRailsModulesAreListed() {
        open(null);

        assertEquals(List.of("first", "shop"), getModuleNames());
        assertFalse(configurable.isModified());
    }


    public void testModuleIsSelected() {
        open(shop);
        assertSame(shop, getModuleList().getSelectedValue());

        // The page can be already created.
        configurable.selectModule(first);
        assertSame(first, getModuleList().getSelectedValue());
    }


    public void testListIsNotShownForSingleModule() {
        removeModules(shop);
        open(first);

        assertNull(getModuleList());
        assertFalse(configurable.isModified());
        getAutoUpdate().doClick();
        assertTrue(configurable.isModified());
    }


    public void testSettingsAreAppliedToSelectedModule() throws Exception {
        open(shop);
        getAutoUpdate().doClick();
        assertTrue(configurable.isModified());
        assertFalse("Not applied yet", getSettings(shop).autoUpdate);

        configurable.apply();
        assertFalse(configurable.isModified());
        assertTrue(getSettings(shop).autoUpdate);
        assertFalse(getSettings(first).autoUpdate);
    }


    public void testReset() {
        open(shop);
        getAutoUpdate().doClick();

        configurable.reset();
        assertFalse(configurable.isModified());
        assertFalse(getAutoUpdate().isSelected());
    }


    /**
     * The environment can be removed from the application, but it should not be replaced silently.
     */
    public void testUnknownEnvironmentIsKept() throws Exception {
        getSettings(shop).environment = "staging";
        open(shop);
        assertFalse(configurable.isModified());

        getAutoUpdate().doClick();
        configurable.apply();
        assertEquals("staging", getSettings(shop).environment);
    }


    private void removeModules(Module... modules) {
        for (Module module : modules)
            WriteAction.run(() -> ModuleManager.getInstance(getProject()).disposeModule(module));
    }


    private void open(Module module) {
        configurable.selectModule(module);
        page = configurable.createComponent();
        configurable.reset();
    }


    @SuppressWarnings("unchecked")
    private JBList<Module> getModuleList() {
        return UIUtil.findComponentOfType(page, JBList.class);
    }


    private List<String> getModuleNames() {
        List<String> result = new ArrayList<>();
        ListModel<Module> model = getModuleList().getModel();
        for (int i = 0; i < model.getSize(); i++)
            result.add(model.getElementAt(i).getName());
        return result;
    }


    private JCheckBox getAutoUpdate() {
        // Pages of other modules are hidden.
        return UIUtil.findComponentsOfType(page, JCheckBox.class).stream()
                .filter(box -> box.getText().startsWith("Auto update") && isShown(box))
                .findFirst().orElseThrow();
    }


    private boolean isShown(JComponent component) {
        for (java.awt.Component c = component; c != null && c != page; c = c.getParent())
            if (!c.isVisible())
                return false;
        return true;
    }


    private static RoutesManager.State getSettings(Module module) {
        return module.getService(RoutesManager.class).getState();
    }
}
