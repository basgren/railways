package net.bitpot.railways.gui;

import com.intellij.ui.ColoredTableCellRenderer;
import com.intellij.ui.SimpleTextAttributes;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import net.bitpot.railways.models.RoutesFilter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;

public class FilterHighlightRenderer extends ColoredTableCellRenderer {

    // Contains formatted text.
    private final RoutesFilter filter;


    FilterHighlightRenderer(@NotNull RoutesFilter filter) {
        this.filter = filter;
    }


    RoutesFilter getFilter() {
        return filter;
    }


    @Override
    protected void customizeCellRenderer(@NotNull JTable table, @Nullable Object value,
                                         boolean selected, boolean hasFocus, int row, int column) {
        // Value can be null in older JDKs (below 1.7, I suppose).
        // Info: http://stackoverflow.com/questions/3054775/jtable-strange-behavior-from-getaccessiblechild-method-resulting-in-null-point
        if (value == null)
            return;

        initCell();
        setBackground(UIUtil.getTableBackground(selected, table.hasFocus()));
        setForeground(UIUtil.getTableForeground(selected, table.hasFocus()));

        String text = value.toString();

        if (selected) {
            append(text, SimpleTextAttributes.REGULAR_ATTRIBUTES);
        } else {
            appendHighlighted(text, filter.findMatchedString(text));
        }
    }


    /**
     * Sets common look of table cells. Paddings are set instead of a border, because a border
     * doesn't move an icon.
     */
    protected void initCell() {
        setBorder(null);
        setIpad(JBUI.insets(0, 8));
    }


    /**
     * Appends passed string, highlighting passed substring.
     *
     * @param value Value to be displayed.
     * @param highlight Substring of value to be highlighted.
     */
    private void appendHighlighted(String value, String highlight) {
        appendHighlighted(value, highlight,
                SimpleTextAttributes.REGULAR_ATTRIBUTES);
    }


    /**
     * Appends passed string, highlighting passed substring.
     *
     * @param value Value to be displayed.
     * @param highlight Substring of value to be highlighted.
     * @param textAttrs Attributes of not highlighted text.
     */
    private void appendHighlighted(String value, String highlight,
                                   SimpleTextAttributes textAttrs) {
        if (highlight.equals("")) {
            append(value, textAttrs);
            return;
        }

        int fromIndex = 0;
        int pos;
        String lowCaseValue = value.toLowerCase();

        while ((pos = lowCaseValue.indexOf(highlight, fromIndex)) >= 0) {
            append(value.substring(fromIndex, pos), textAttrs);

            // Highlighted part must be taken from the value as its character
            // case can differ from highlight parameter.
            append(value.substring(pos, pos + highlight.length()),
                    RailwaysColors.getRegularAttributes(true));

            fromIndex = pos + highlight.length();
        }

        append(value.substring(fromIndex), textAttrs);
    }
}
