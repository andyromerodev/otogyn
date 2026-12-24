package com.tamayoclinic.otogyn.features.dashboard.presentation

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardMetricColumnsTest {
    @Test
    fun metrics_useOneColumn_onlyWithVeryLargeText() {
        assertEquals(2, metricColumns(1f))
        assertEquals(2, metricColumns(1.3f))
        assertEquals(1, metricColumns(1.5f))
        assertEquals(1, metricColumns(2f))
    }
}
