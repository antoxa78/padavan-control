package com.example.padavancontrol.data

/**
 * Static routes are a Padavan `RouterConfig` group list. The firmware field
 * for the metric is spelled `sr_matric_x` (sic), not `sr_metric_x`.
 */
internal fun buildAddStaticRouteFields(
    dest: String,
    mask: String,
    gw: String,
    metric: Int,
    iface: String
): Map<String, String> = mapOf(
    "action_mode" to " Add ",
    "action_script" to "",
    "current_page" to "Advanced_GWStaticRoute_Content.asp",
    "next_page" to "",
    "sid_list" to "RouterConfig;",
    "group_id" to "GWStatic",
    "sr_ipaddr_x_0" to dest,
    "sr_netmask_x_0" to mask,
    "sr_gateway_x_0" to gw,
    "sr_matric_x_0" to metric.toString(),
    "sr_if_x_0" to iface
)

internal fun buildDeleteStaticRouteFields(index: Int): Map<String, String> = mapOf(
    "action_mode" to " Del ",
    "action_script" to "",
    "current_page" to "Advanced_GWStaticRoute_Content.asp",
    "next_page" to "",
    "sid_list" to "RouterConfig;",
    "group_id" to "GWStatic",
    "GWStatic" to "",
    "GWStatic_s" to index.toString()
)

/**
 * An Add/Del only edits the running group table. A stock Restart request with
 * the same group is what makes the firmware apply the routes and commit NVRAM.
 * `sr_enable_x` is deliberately omitted so an unsaved toggle in the UI cannot
 * be overwritten with a stale cached value.
 */
internal fun buildStaticRouteRestartFields(): Map<String, String> = mapOf(
    "action_mode" to " Restart ",
    "action_script" to "",
    "current_page" to "Advanced_GWStaticRoute_Content.asp",
    "next_page" to "",
    "sid_list" to "RouterConfig;",
    "group_id" to "GWStatic"
)
