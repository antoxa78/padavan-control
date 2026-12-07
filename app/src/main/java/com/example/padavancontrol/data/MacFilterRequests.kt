package com.example.padavancontrol.data

import com.example.padavancontrol.network.toPadavanMac

/**
 * Builds the form posted by the device-map Block button. This mirrors
 * `/device-map/clients.asp` in the Padavan firmware.
 *
 * MAC addresses must be sent in the firmware's 12-character form. See
 * [toPadavanMac] for why the colon-separated display form silently fails.
 */
internal fun buildBlockClientFields(macAddress: String): Map<String, String> = mapOf(
    "current_page" to "/device-map/clients.asp",
    "next_page" to "/device-map/clients.asp",
    "modified" to "0",
    "action_mode" to " Add ",
    "action_wait" to "5",
    "sid_list" to "FirewallConfig;General;",
    "group_id" to "MFList",
    // 2 = reject list (block listed MACs). 1 would switch to
    // whitelist mode and block every other client instead.
    "macfilter_enable_x" to "2",
    "macfilter_list_x_0" to toPadavanMac(macAddress),
    "macfilter_time_x_0" to "00002359",
    "macfilter_date_x_0" to "1111111"
)

/**
 * Builds the form posted by the device-map Unblock button. The firmware
 * removes the entry whose index is in the `MFList_s` field.
 */
internal fun buildUnblockClientFields(index: Int): Map<String, String> = mapOf(
    "current_page" to "/device-map/clients.asp",
    "next_page" to "/device-map/clients.asp",
    "modified" to "0",
    "action_mode" to " Del ",
    "action_wait" to "5",
    "sid_list" to "FirewallConfig;General;",
    "group_id" to "MFList",
    "macfilter_enable_x" to "2",
    "MFList_s" to index.toString()
)

/**
 * Finishes a block/unblock. A group Add/Del only changes the running NVRAM
 * table; the stock `submit_macfilter()` request is a Restart, which makes the
 * firmware rebuild the firewall rules and commit the change.
 */
internal fun buildClientMacFilterRestartFields(): Map<String, String> = mapOf(
    "current_page" to "/device-map/clients.asp",
    "next_page" to "/device-map/clients.asp",
    "action_mode" to " Restart ",
    "sid_list" to "FirewallConfig;General;",
    "group_id" to "MFList",
    "macfilter_enable_x" to "2"
)

/**
 * Same activation step for the advanced MAC filter page. The current
 * `macfilter_enable_x` mode is intentionally not posted, so adding or deleting
 * a rule never switches the filter between accept and reject mode.
 */
internal fun buildAdvancedMacFilterRestartFields(): Map<String, String> = mapOf(
    "current_page" to "Advanced_MACFilter_Content.asp",
    "next_page" to "",
    "action_mode" to " Restart ",
    "sid_list" to "FirewallConfig;",
    "group_id" to "MFList"
)
