package net.bitpot.railways.gui;

import com.intellij.application.options.ModuleAwareProjectConfigurable;
import com.intellij.openapi.module.Module;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.options.ConfigurableProvider;
import com.intellij.openapi.options.ShowSettingsUtil;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Splitter;
import com.intellij.ui.components.JBList;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import net.bitpot.railways.utils.RailwaysUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.plugins.ruby.rails.facet.RailsApp;

import javax.swing.*;

/**
 * Page of the plugin in the settings of the IDE. Every Rails module has its own settings. The list of
 * modules is shown only if there are several ones.
 */
public class RailwaysConfigurable extends ModuleAwareProjectConfigurable<RailwaysSettingsForm> {

    // The same as in plugin.xml.
    static final String ID = "railways.settings";


    /**
     * Hides the page if there are no Rails applications in the project.
     */
    public static class Provider extends ConfigurableProvider {
        private final Project project;

        public Provider(@NotNull Project project) {
            this.project = project;
        }


        @Override
        public boolean canCreateConfigurable() {
            return RailwaysUtils.hasRailsModules(project);
        }


        @NotNull
        @Override
        public Configurable createConfigurable() {
            return new RailwaysConfigurable(project);
        }
    }


    // Module to be selected when the page is created.
    @Nullable private Module selectedModule;
    // Is null until the page is created or if there is only one module.
    @Nullable private JBList<?> moduleList;


    RailwaysConfigurable(@NotNull Project project) {
        super(project, "Railways", null);
    }


    /**
     * Opens settings of the IDE on this page.
     *
     * @param module Module which settings should be shown, or null to show the first one.
     */
    public static void show(@NotNull Project project, @Nullable Module module) {
        ShowSettingsUtil.getInstance().showSettingsDialog(project, RailwaysConfigurable.class,
                configurable -> configurable.selectModule(module));
    }


    void selectModule(@Nullable Module module) {
        selectedModule = module;
        if (moduleList != null && module != null)
            moduleList.setSelectedValue(module, true);
    }


    @NotNull
    @Override
    public String getId() {
        return ID;
    }


    @Override
    protected boolean isSuitableForModule(@NotNull Module module) {
        return RailsApp.fromModule(module) != null;
    }


    @NotNull
    @Override
    protected RailwaysSettingsForm createModuleConfigurable(Module module) {
        return new RailwaysSettingsForm(module);
    }


    @Override
    public JComponent createComponent() {
        JComponent component = super.createComponent();

        if (component instanceof Splitter splitter) {
            splitter.getSecondComponent().setBorder(JBUI.Borders.emptyLeft(12));
            moduleList = UIUtil.findComponentOfType(splitter.getFirstComponent(), JBList.class);
            selectModule(selectedModule);
        }

        return component;
    }


    @Override
    public void disposeUIResources() {
        super.disposeUIResources();
        moduleList = null;
    }
}
