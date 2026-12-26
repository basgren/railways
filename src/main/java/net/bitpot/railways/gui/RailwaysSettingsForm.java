package net.bitpot.railways.gui;

import com.intellij.openapi.module.Module;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.ui.LanguageTextField;
import com.intellij.ui.TextFieldWithAutoCompletion;
import com.intellij.ui.TextFieldWithAutoCompletionListProvider;
import kotlin.sequences.SequencesKt;
import net.bitpot.railways.routesView.RoutesManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.plugins.ruby.rails.RailsUtil;
import org.jetbrains.plugins.ruby.rake.workspace.storage.ExtensionsKt;
import org.jetbrains.plugins.ruby.rake.workspace.storage.RakeTaskEntity;

import javax.swing.*;


public class RailwaysSettingsForm {
    private JPanel rootPanel;

    // Autocomplete field is inherited from LanguageTextField, but doesn't have
    // default constructor, so we'd better use parent class LanguageTextField.
    private LanguageTextField routesTaskEdit;
    private JComboBox<String> environmentCombo;
    private JCheckBox autoUpdateChk;
    private JCheckBox liveActionHighlightingChk;

    private final Module myModule;

    public RailwaysSettingsForm(Module module) {
        myModule = module;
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


    public JComponent rootPanel() {
        return rootPanel;
    }



    /**
     * Resets form components to contain corresponding project settings.
     */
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
    public void apply() {
        RoutesManager.State settings = getSettings();

        settings.routesTaskName = routesTaskEdit.getText();
        settings.environment = environmentCombo.getSelectedIndex() == 0 ? null :
                (String)(environmentCombo.getSelectedItem());
        settings.autoUpdate = autoUpdateChk.isSelected();
        settings.liveActionHighlighting = liveActionHighlightingChk.isSelected();
    }


    private void initRailsEnvsComboBox(@Nullable String value,
                                       @NotNull JComboBox<String> combo,
                                       @Nullable Module module) {
        String[] envs = RailsUtil.getAllEnvironments(module);
        String[] strings = new String[envs.length + 1];
        strings[0] = "Default";
        System.arraycopy(envs, 0, strings, 1, envs.length);
        combo.setModel(new DefaultComboBoxModel<>(strings));
        combo.setSelectedItem(value == null ? "Default" : value);
    }


    private RoutesManager.State getSettings() {
        RoutesManager mgr = myModule.getService(RoutesManager.class);
        return mgr.getState();
    }


    private void createUIComponents() {
        routesTaskEdit = createRakeTaskNamesEdit();
    }
}
