package net.bitpot.railways.gui;

import com.intellij.openapi.editor.DefaultLanguageHighlighterColors;
import com.intellij.openapi.editor.colors.EditorColors;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.editor.markup.TextAttributes;
import com.intellij.ui.JBColor;
import com.intellij.ui.SimpleTextAttributes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.*;

/**
 * Colors of routes. They are the same as in the editor, so they are taken from the current color
 * scheme every time: a user can change the scheme or the theme at any moment.
 */
public class RailwaysColors {

    // Names of colors can be found in the "colorSchemes" directory of the Ruby plugin.
    private static final TextAttributesKey PARAMETER_KEY = TextAttributesKey.find("RUBY_SYMBOL");
    private static final TextAttributesKey METHOD_KEY = TextAttributesKey.find("RUBY_METHOD_NAME");


    @NotNull
    public static SimpleTextAttributes getRegularAttributes(boolean isHighlighted) {
        return createAttributes(null, isHighlighted);
    }


    /**
     * Returns attributes of a parameter in a path, ex. ":id".
     */
    @NotNull
    public static SimpleTextAttributes getParameterAttributes(boolean isHighlighted) {
        Color color = getSchemeAttributes(PARAMETER_KEY).getForegroundColor();
        // Light schemes don't have a color of Ruby symbols.
        if (color == null)
            color = getSchemeAttributes(DefaultLanguageHighlighterColors.INSTANCE_FIELD).getForegroundColor();

        return createAttributes(color, isHighlighted);
    }


    /**
     * Returns attributes of an optional part of a path.
     */
    @NotNull
    public static SimpleTextAttributes getOptionalAttributes(boolean isHighlighted) {
        return createAttributes(JBColor.GRAY, isHighlighted);
    }


    /**
     * Returns attributes of a method of a controller.
     */
    @NotNull
    public static SimpleTextAttributes getMethodAttributes(boolean isHighlighted) {
        return createAttributes(getSchemeAttributes(METHOD_KEY).getForegroundColor(), isHighlighted);
    }


    /**
     * Returns attributes of a controller or a method which doesn't exist.
     */
    @NotNull
    public static SimpleTextAttributes getMissingItemAttributes(boolean isHighlighted) {
        return createAttributes(JBColor.GRAY, isHighlighted);
    }


    @NotNull
    private static TextAttributes getSchemeAttributes(@NotNull TextAttributesKey key) {
        TextAttributes attributes = EditorColorsManager.getInstance().getGlobalScheme().getAttributes(key);
        return attributes == null ? new TextAttributes() : attributes;
    }


    /**
     * @param color Color of the text or null to use the default one.
     * @param isHighlighted True if the text matches the filter.
     */
    private static SimpleTextAttributes createAttributes(@Nullable Color color, boolean isHighlighted) {
        if (!isHighlighted)
            return new SimpleTextAttributes(SimpleTextAttributes.STYLE_PLAIN, color);

        // Transparent components, ex. trees, paint only opaque background.
        return new SimpleTextAttributes(getSchemeAttributes(EditorColors.TEXT_SEARCH_RESULT_ATTRIBUTES)
                .getBackgroundColor(), color, null, SimpleTextAttributes.STYLE_OPAQUE);
    }
}
