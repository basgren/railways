package net.bitpot.railways.navigation;

import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import net.bitpot.railways.models.RequestMethods;
import net.bitpot.railways.models.Route;
import net.bitpot.railways.models.requestMethods.RequestMethod;

public class GotoRouteMethodModelTest extends BasePlatformTestCase {

    /**
     * Routes which method is absent in the filter would never be shown.
     */
    public void testEveryMethodIsPresentInFilter() {
        GotoRouteMethodModel model = new GotoRouteMethodModel(getProject());

        for (String name : new String[]{"GET", "PATCH", "", "HEAD", "OPTIONS"}) {
            Route route = new Route(getModule(), RequestMethods.get(name), "/books", "books");
            RequestMethod value = model.filterValueFor(route);

            assertTrue(name, RequestMethods.getAllRequestMethods().contains(value));
        }
    }
}
