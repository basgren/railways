package net.bitpot.railways.gui;

import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.intellij.ui.SimpleColoredComponent;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.RouteList;
import net.bitpot.railways.models.RouteTableModel;
import net.bitpot.railways.models.RoutesFilter;
import net.bitpot.railways.models.routes.SimpleRoute;

/**
 * Tests text in the cells of the route list.
 */
public class RouteCellRendererTest extends BasePlatformTestCase {

    public void testFormatIsNotShown() {
        RoutesFilter filter = new RoutesFilter();
        RouteTableModel model = new RouteTableModel(filter);
        RoutesTable table = new RoutesTable();
        table.setModel(model);

        RouteList routes = new RouteList();
        routes.add(new SimpleRoute(getModule(), RequestMethods.GET, "/books/:id(.:format)", "book", "books", "show"));
        model.setRoutes(routes);

        SimpleColoredComponent cell = (SimpleColoredComponent) new RouteCellRenderer(filter)
                .getTableCellRendererComponent(table, routes.get(0), false, false, 0, RouteTableModel.COL_PATH);

        assertEquals("/books/:id", cell.getCharSequence(false).toString());
        assertEquals("GET /books/:id", cell.getToolTipText());
    }
}
