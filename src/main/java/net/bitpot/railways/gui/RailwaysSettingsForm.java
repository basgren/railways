package net.bitpot.railways.gui;

import com.intellij.openapi.module.Module;
import com.intellij.openapi.options.UnnamedConfigurable;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.ui.TextFieldWithAutoCompletion;
import com.intellij.ui.TextFieldWithAutoCompletionListProvider;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.util.ui.FormBuilder;
import com.intellij.util.ui.JBUI;
import kotlin.sequences.SequencesKt;
import net.bitpot.railways.routesView.RoutesManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.plugins.ruby.rails.RailsUtil;
import org.jetbrains.plugins.ruby.rake.workspace.storage.ExtensionsKt;
import org.jetbrains.plugins.ruby.rake.workspace.storage.RakeTaskEntity;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


/**
 * Settings of a Rails module.
 */
public class RailwaysSettingsForm implements UnnamedConfigurable {
    private static final int FIELD_WIDTH = 250;

    private final Module myModule;

    private final TextFieldWithAutoCompletion<RakeTaskEntity> routesTaskEdit;
    private final ComboBox<String> environmentCombo = new ComboBox<>(JBUI.scale(FIELD_WIDTH));
    private final JBCheckBox autoUpdateChk = new JBCheckBox("Auto update route list on routes.rb change");
    private final JBCheckBox liveActionHighlightingChk =
            new JBCheckBox("Enable live check of route actions availability");


    public RailwaysSettingsForm(@NotNull Module module) {
        myModule = module;
        routesTaskEdit = createRakeTaskNamesEdit();
        routesTaskEdit.setPreferredWidth(JBUI.scale(FIELD_WIDTH));
    }


    private TextFieldWithAutoCompletion<RakeTaskEntity> createRakeTaskNamesEdit() {

        TextFieldWithAutoCompletionListProvider<RakeTaskEntity> listProvider =
                new TextFieldWithAutoCompletionListProvider<RakeTaskEntity>(null) {
                    @Override
                    protected Icon getIcon(@NotNull RakeTaskEntity rakeTask) {
                        return RailwaysIcons.RAKE;
                    }

                    @NotNull
                    @Override
                    protected String getLookupString(@NotNull RakeTaskEntity rakeTask) {
                        return rakeTask.getName();
                    }

                    @Override
                    protected String getTailText(@NotNull RakeTaskEntity rakeTask) {
                        return " " + rakeTask.getDescription();
                    }

                    @Nullable
                    @Override
                    protected String getTypeText(@NotNull RakeTaskEntity rakeTask) {
                        return null;
                    }

                    @Override
                    public int compare(RakeTaskEntity rakeTask, RakeTaskEntity rakeTask2) {
                        return StringUtil.compare(rakeTask.getName(),
                                rakeTask2.getName(), false);
                    }
                };


        TextFieldWithAutoCompletion<RakeTaskEntity> field = new TextFieldWithAutoCompletion<>(
                myModule.getProject(), listProvider, true, null);

        listProvider.setItems(SequencesKt.toList(ExtensionsKt.getRakeTasks(myModule)));

        return field;
    }


    @Override
    public JComponent createComponent() {
        return FormBuilder.createFormBuilder()
                .addLabeledComponent("Rake task name:", alignLeft(routesTaskEdit))
                .addLabeledComponent("Environment:", alignLeft(environmentCombo))
                .addComponent(autoUpdateChk)
                .addComponent(liveActionHighlightingChk)
                .addComponentFillVertically(new JPanel(), 0)
                .getPanel();
    }


    // Otherwise the field is stretched to the whole page.
    private static JComponent alignLeft(JComponent field) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(field, BorderLayout.WEST);
        return panel;
    }


    @Override
    public boolean isModified() {
        RoutesManager.State settings = getSettings();

        return !routesTaskEdit.getText().equals(settings.routesTaskName) ||
                !Objects.equals(getEnvironment(), settings.environment) ||
                autoUpdateChk.isSelected() != settings.autoUpdate ||
                liveActionHighlightingChk.isSelected() != settings.liveActionHighlighting;
    }


    /**
     * Resets form components to contain corresponding project settings.
     */
    @Override
    public void reset() {
        RoutesManager.State settings = getSettings();

        routesTaskEdit.setText(settings.routesTaskName);
        initRailsEnvsComboBox(settings.environment, environmentCombo, myModule);
        autoUpdateChk.setSelected(settings.autoUpdate);
        liveActionHighlightingChk.setSelected(settings.liveActionHighlighting);
    }


    /**
     * Sets project settings from corresponding form component values.
     */
    @Override
    public void apply() {
        RoutesManager.State settings = getSettings();

        settings.routesTaskName = routesTaskEdit.getText();
        settings.environment = getEnvironment();
        settings.autoUpdate = autoUpdateChk.isSelected();
        settings.liveActionHighlighting = liveActionHighlightingChk.isSelected();
    }


    /**
     * Returns selected environment or null for the default one.
     */
    @Nullable
    private String getEnvironment() {
        return environmentCombo.getSelectedIndex() <= 0 ? null : (String) environmentCombo.getSelectedItem();
    }


    private void initRailsEnvsComboBox(@Nullable String value,
                                       @NotNull JComboBox<String> combo,
                                       @Nullable Module module) {
        List<String> items = new ArrayList<>(List.of("Default"));
        items.addAll(List.of(RailsUtil.getAllEnvironments(module)));
        // The environment could have been removed from the application. It should not be reset silently.
        if (value != null && items.lastIndexOf(value) <= 0)
            items.add(value);

        combo.setModel(new DefaultComboBoxModel<>(items.toArray(String[]::new)));
        combo.setSelectedIndex(value == null ? 0 : items.lastIndexOf(value));
    }


    private RoutesManager.State getSettings() {
        RoutesManager mgr = myModule.getService(RoutesManager.class);
        return mgr.getState();
    }
}
