package net.bitpot.railways.gui;

import net.bitpot.railways.gui.RouteColumns.Column;
import org.junit.Test;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static net.bitpot.railways.gui.RouteColumns.Column.*;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * Tests which columns are shown and how wide they are.
 */
public class RouteColumnsTest {

    private static final List<Column> ONE = List.of(PATH);
    private static final List<Column> TWO = List.of(PATH, ACTION);
    private static final List<Column> THREE = List.of(PATH, ACTION, NAME);
    private static final List<Column> PATH_AND_NAME = List.of(PATH, NAME);


    @Test
    public void testColumnsAppear() {
        assertEquals(ONE, getListColumns(299, ONE));
        assertEquals(TWO, getListColumns(300, ONE));
        assertEquals(TWO, getListColumns(519, TWO));
        assertEquals(THREE, getListColumns(520, TWO));
    }


    @Test
    public void testColumnsDisappearLaterThanAppear() {
        assertEquals(THREE, getListColumns(504, THREE));
        assertEquals(TWO, getListColumns(503, THREE));
        assertEquals(TWO, getListColumns(284, TWO));
        assertEquals(ONE, getListColumns(283, TWO));
    }


    @Test
    public void testNameCanBeSwitchedOff() {
        assertEquals(TWO, RouteColumns.visible(600, THREE, EnumSet.of(PATH, ACTION)));
    }


    @Test
    public void testActionCanBeSwitchedOff() {
        Set<Column> enabled = EnumSet.of(PATH, NAME);
        assertEquals("The name takes the place of the action", PATH_AND_NAME, RouteColumns.visible(300, ONE, enabled));
        assertEquals(PATH_AND_NAME, RouteColumns.visible(284, PATH_AND_NAME, enabled));
        assertEquals(ONE, RouteColumns.visible(283, PATH_AND_NAME, enabled));

        assertEquals(List.of(PATH, NAME, ORDER), RouteColumns.visible(600, THREE, EnumSet.of(PATH, NAME, ORDER)));
        assertEquals(List.of(PATH, ORDER), RouteColumns.visible(300, ONE, EnumSet.of(PATH, ORDER)));
        assertEquals(List.of(PATH, ORDER), RouteColumns.visible(284, List.of(PATH, ORDER), EnumSet.of(PATH, ORDER)));
        assertEquals("Only routes", ONE, RouteColumns.visible(1000, THREE, EnumSet.of(PATH)));
    }


    @Test
    public void testOrderIsShownInTree() {
        Set<Column> all = EnumSet.allOf(Column.class);
        assertEquals(List.of(PATH, ACTION, ORDER), RouteColumns.visible(380, TWO, all));
        assertEquals(List.of(PATH, ACTION, NAME, ORDER), RouteColumns.visible(600, TWO, all));
        assertEquals(TWO, RouteColumns.visible(380, TWO, EnumSet.of(PATH, ACTION, NAME)));
        assertEquals("There is no place for the order", ONE, RouteColumns.visible(260, TWO, all));
    }


    @Test
    public void testWidths() {
        assertArrayEquals(new int[]{213, 167}, RouteColumns.widths(TWO, 380, null));
        assertArrayEquals(new int[]{186, 150, 44}, RouteColumns.widths(List.of(PATH, ACTION, ORDER), 380, null));
        assertArrayEquals(new int[]{420, 340, 240}, RouteColumns.widths(THREE, 1000, null));
        assertArrayEquals(new int[]{260}, RouteColumns.widths(ONE, 260, null));
        assertArrayEquals(new int[]{600, 400}, RouteColumns.widths(PATH_AND_NAME, 1000, null));
        assertArrayEquals(new int[]{956, 44}, RouteColumns.widths(List.of(PATH, ORDER), 1000, null));
    }


    @Test
    public void testSavedWidths() {
        assertArrayEquals(new int[]{100, 300}, RouteColumns.widths(TWO, 400, new double[]{0.25, 0.75}));
        assertArrayEquals("Wrong number of columns", new int[]{224, 176},
                RouteColumns.widths(TWO, 400, new double[]{0.2, 0.3, 0.5}));
    }


    @Test
    public void testColumnsFillTable() {
        for (List<Column> columns : List.of(ONE, TWO, THREE, PATH_AND_NAME, List.of(PATH, NAME, ORDER),
                List.of(PATH, ORDER), List.of(PATH, ACTION, NAME, ORDER)))
            for (int width = 200; width < 1500; width += 7)
                assertEquals(width, Arrays.stream(RouteColumns.widths(columns, width, null)).sum());
    }


    @Test
    public void testSharesAreStoredAsText() {
        assertEquals("PATH,ACTION", RouteColumns.getKey(TWO));
        assertEquals("0.2500,0.7500", RouteColumns.formatShares(TWO, new int[]{100, 300}));
        assertEquals("Width of the order is fixed", "0.2500,0.7500",
                RouteColumns.formatShares(List.of(PATH, ACTION, ORDER), new int[]{100, 300, 44}));

        assertArrayEquals(new double[]{0.25, 0.75}, RouteColumns.parseShares("0.2500,0.7500"), 0.0001);
        for (String wrong : new String[]{null, "", "a,b", "0.5,0.1", "-1,2", "NaN,1"})
            assertEquals(wrong, null, RouteColumns.parseShares(wrong));
    }


    private static List<Column> getListColumns(int width, List<Column> current) {
        return RouteColumns.visible(width, current, EnumSet.of(PATH, ACTION, NAME));
    }
}
