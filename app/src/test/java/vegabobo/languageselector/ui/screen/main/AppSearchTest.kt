package vegabobo.languageselector.ui.screen.main

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSearchTest {
    private val regular = AppInfo("Reader", "example.reader")
    private val modified = AppInfo("Clock", "example.clock", listOf(AppLabels.MODIFIED))
    private val system = AppInfo("System Reader", "android.reader", listOf(AppLabels.SYSTEM_APP, AppLabels.MODIFIED))
    private val apps = listOf(regular, modified, system)

    @Test fun blankQueryStillHonorsFilters() {
        assertEquals(listOf(modified), filterApps(apps, " ", listOf(AppLabels.MODIFIED)))
    }

    @Test fun matchesNameOrPackageWithoutChangingOrder() {
        assertEquals(listOf(regular, system), filterApps(apps, " READER ", listOf(AppLabels.SYSTEM_APP)))
        assertEquals(listOf(modified), filterApps(apps, "example.clock", emptyList()))
    }
}
