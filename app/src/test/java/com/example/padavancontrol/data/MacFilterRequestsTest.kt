package com.example.padavancontrol.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MacFilterRequestsTest {

    @Test
    fun blockClientSendsMacInFirmwareFormat() {
        val fields = buildBlockClientFields("AA:BB:CC:DD:EE:FF")

        // Padavan's mac_conv() ignores 17-character values, so the firewall
        // rule is never generated unless the MAC is posted bare.
        assertEquals("AABBCCDDEEFF", fields["macfilter_list_x_0"])
        assertEquals(" Add ", fields["action_mode"])
        assertEquals("MFList", fields["group_id"])
        assertEquals("2", fields["macfilter_enable_x"])
    }

    @Test
    fun blockClientAcceptsLowercaseDashFormattedMac() {
        val fields = buildBlockClientFields("aa-bb-cc-dd-ee-ff")

        assertEquals("AABBCCDDEEFF", fields["macfilter_list_x_0"])
    }

    @Test
    fun unblockClientSendsEntryIndex() {
        val fields = buildUnblockClientFields(4)

        assertEquals("4", fields["MFList_s"])
        assertEquals(" Del ", fields["action_mode"])
        assertEquals("MFList", fields["group_id"])
        assertFalse(fields.containsKey("macfilter_list_x_0"))
    }

    @Test
    fun blockAndUnblockAreActivatedByAStockRestart() {
        val fields = buildClientMacFilterRestartFields()

        assertEquals(" Restart ", fields["action_mode"])
        assertEquals("MFList", fields["group_id"])
        // clients.asp forces reject-list mode for the block/unblock buttons.
        assertEquals("2", fields["macfilter_enable_x"])
    }

    @Test
    fun advancedMacFilterRestartNeverSwitchesMode() {
        val fields = buildAdvancedMacFilterRestartFields()

        assertEquals(" Restart ", fields["action_mode"])
        assertEquals("MFList", fields["group_id"])
        // The current accept/reject mode must be preserved; validate_cgi
        // leaves absent NVRAM fields untouched.
        assertFalse(fields.containsKey("macfilter_enable_x"))
    }
}
