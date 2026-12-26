package net.bitpot.railways.gui;

import com.intellij.openapi.editor.DefaultLanguageHighlighterColors;
import com.intellij.openapi.editor.colors.EditorColors;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.openapi.editor.colors.EditorColorsScheme;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.editor.markup.TextAttributes;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import net.bitpot.railways.parser.route.RoutePathParser;

import java.awt.*;

/**
 * Colors should follow the current scheme, as a user can change a theme at any moment.
 */
public class RailwaysColorsTest extends BasePlatformTestCase {

    private static final TextAttributesKey[] KEYS = {TextAttributesKey.find("RUBY_SYMBOL"),
            TextAttributesKey.find("RUBY_METHOD_NAME"), EditorColors.TEXT_SEARCH_RESULT_ATTRIBUTES};

    private final TextAttributes[] savedAttributes = new TextAttributes[KEYS.length];
    private EditorColorsScheme scheme;


    @Override
    protected void setUp() throws Exception {
        super.setUp();

        scheme = EditorColorsManager.getInstance().getGlobalScheme();
        for (int i = 0; i < KEYS.length; i++)
            savedAttributes[i] = scheme.getAttributes(KEYS[i]);
    }


    @Override
    protected void tearDown() throws Exception {
        try {
            for (int i = 0; i < KEYS.length; i++)
                scheme.setAttributes(KEYS[i], savedAttributes[i]);
        } catch (Throwable e) {
            addSuppressedException(e);
        } finally {
            super.tearDown();
        }
    }


    public void testColorsFollowScheme() {
        for (Color color : new Color[]{Color.MAGENTA, Color.CYAN}) {
            for (TextAttributesKey key : KEYS)
                scheme.setAttributes(key, new TextAttributes(color, color, null, null, Font.PLAIN));

            assertEquals(color, RailwaysColors.getParameterAttributes(false).getFgColor());
            assertEquals(color, RailwaysColors.getMethodAttributes(false).getFgColor());
            assertEquals(color, RailwaysColors.getRegularAttributes(true).getBgColor());
            assertNull(RailwaysColors.getRegularAttributes(false).getBgColor());

            // Chunks of routes are cached, but their colors are not.
            assertEquals(color, RoutePathParser.getInstance().parse("/:id").get(1).getTextAttrs().getFgColor());
        }
    }


    /**
     * Light schemes don't have a color of Ruby symbols, but parameters should differ from other parts
     * of a path in any theme.
     */
    public void testParameterColorIsNotSetInScheme() {
        scheme.setAttributes(KEYS[0], new TextAttributes());

        Color expected = scheme.getAttributes(DefaultLanguageHighlighterColors.INSTANCE_FIELD).getForegroundColor();
        assertNotNull(expected);
        assertEquals(expected, RailwaysColors.getParameterAttributes(false).getFgColor());
    }
}
