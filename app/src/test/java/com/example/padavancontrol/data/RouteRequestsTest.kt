package com.example.padavancontrol.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RouteRequestsTest {

    @Test
    fun addStaticRouteUsesFirmwareMetricFieldName() {
        val fields = buildAddStaticRouteFields(
            dest = "192.168.10.0",
            mask = "255.255.255.0",
            gw = "192.168.2.1",
            metric = 2,
            iface = "LAN"
        )

        assertEquals(" Add ", fields["action_mode"])
        assertEquals("GWStatic", fields["group_id"])
        assertEquals("RouterConfig;", fields["sid_list"])
        assertEquals("2", fields["sr_matric_x_0"])
        assertFalse(fields.containsKey("sr_metric_x_0"))
    }

    @Test
    fun deleteStaticRouteUsesSelectedIndices() {
        val fields = buildDeleteStaticRouteFields(3)

        assertEquals(" Del ", fields["action_mode"])
        assertEquals("3", fields["GWStatic_s"])
    }

    @Test
    fun restartDoesNotOverwriteUnsavedEnableToggles() {
        val fields = buildStaticRouteRestartFields()

        assertEquals(" Restart ", fields["action_mode"])
        assertEquals("GWStatic", fields["group_id"])
        // sr_enable_x / dr_enable_x are deliberately omitted: validate_cgi
        // skips absent fields and preserves the router's current values.
        assertFalse(fields.containsKey("sr_enable_x"))
        assertFalse(fields.containsKey("dr_enable_x"))
    }
}
