package com.example.padavancontrol.data

import com.example.padavancontrol.network.PadavanResponseParser
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PadavanFormResponsesTest {

    @Test
    fun applyResponseRequiresGeneratedCall() {
        // The page source defines these functions; only a generated call means
        // the firmware actually processed the request.
        val pageWithDefinitionsOnly = """
            function done_committing(){ page_modified = 1; }
            function no_changes_and_no_committing(){ }
        """.trimIndent()

        assertFalse(PadavanFormResponses.isApplyResponseSuccessful(pageWithDefinitionsOnly))
        assertFalse(PadavanFormResponses.isApplyResponseSuccessful(""))
        assertTrue(
            PadavanFormResponses.isApplyResponseSuccessful(
                "<script>done_committing();</script>\n"
            )
        )
        assertTrue(
            PadavanFormResponses.isApplyResponseSuccessful(
                "<script>no_changes_and_no_committing();</script>\n"
            )
        )
    }

    @Test
    fun groupMutationNeedsDoneValidating() {
        val addResponse = "<script>done_validating(\" Add \");</script>\n"
        val delResponse = "<script>done_validating(\" Del \");</script>\n"

        assertTrue(PadavanFormResponses.isGroupMutationResponse(addResponse))
        assertTrue(PadavanFormResponses.isGroupMutationResponse(delResponse))
        assertFalse(
            PadavanFormResponses.isGroupMutationResponse(
                "<script>no_changes_and_no_committing();</script>\n"
            )
        )
    }

    @Test
    fun groupRestartNeedsCommitAndNoNoChangeMarker() {
        assertTrue(
            PadavanFormResponses.isGroupRestartCommitted(
                "<script>done_committing();</script>\n" +
                    "<script>restart_needed_time(5);</script>\n"
            )
        )
        assertFalse(
            PadavanFormResponses.isGroupRestartCommitted(
                "<script>no_changes_and_no_committing();</script>\n"
            )
        )
        assertFalse(
            PadavanFormResponses.isGroupRestartCommitted(
                "<script>done_committing();</script>\n" +
                    "<script>no_changes_and_no_committing();</script>\n"
            )
        )
    }

    @Test
    fun commitFlashOnlySucceedsOnZeroResult() {
        assertTrue(PadavanFormResponses.isCommitFlashSuccessful("{\"sys_result\": 0}"))
        assertFalse(PadavanFormResponses.isCommitFlashSuccessful("{\"sys_result\": 1}"))
        assertFalse(PadavanFormResponses.isCommitFlashSuccessful("{\"sys_result\": -1}"))
        assertFalse(PadavanFormResponses.isCommitFlashSuccessful("OK"))
    }

    @Test
    fun wolRequiresAConcreteMac() {
        assertTrue(
            PadavanFormResponses.isWolSuccessful("{\"wol_mac\": \"AA:BB:CC:DD:EE:FF\"}")
        )
        assertFalse(PadavanFormResponses.isWolSuccessful("{\"wol_mac\": \"null\"}"))
        assertFalse(PadavanFormResponses.isWolSuccessful("{}"))
    }

    @Test
    fun aidiskRequiresSuccessInvocationAndNoError() {
        val success = "<html>\ncreate_account_success();\n</html>"
        val error = "<html>\ncreate_account_error('name exists');\n</html>"

        assertTrue(PadavanFormResponses.isAidiskSuccess(success, "create_account"))
        assertFalse(PadavanFormResponses.isAidiskSuccess(error, "create_account"))
        assertFalse(PadavanFormResponses.isAidiskSuccess("<html>OK</html>", "create_account"))
    }

    @Test
    fun uploadHandlersRequireTheirSuccessCallback() {
        assertTrue(
            PadavanFormResponses.isUploadAccepted(
                "<script>parent.showResetBar();</script>",
                "showResetBar()"
            )
        )
        assertTrue(
            PadavanFormResponses.isUploadAccepted(
                "<script>parent.showLoadingOne();</script>",
                "showLoadingOne()"
            )
        )
        assertTrue(
            PadavanFormResponses.isUploadAccepted(
                "<script>parent.showUpgradeBar();</script>",
                "showUpgradeBar()"
            )
        )
        assertFalse(
            PadavanFormResponses.isUploadAccepted(
                "<script>alert('restore failed');</script>",
                "showResetBar()"
            )
        )
        assertFalse(PadavanFormResponses.isUploadAccepted("", "showResetBar()"))
    }

    @Test
    fun adminPageDetectionRejectsGenericOkPages() {
        val indexPage = """
            <script src="/state.js"></script>
            <script>show_menu(1, -1, 0);</script>
            statusframe.src = "/device-map/clients.asp";
        """.trimIndent()

        assertTrue(PadavanResponseParser.isPadavanAdminPage(indexPage))
        assertFalse(PadavanResponseParser.isPadavanAdminPage("<html>OK</html>"))
        assertFalse(PadavanResponseParser.isPadavanAdminPage(""))
    }

    @Test
    fun anotherSessionPageIsDetected() {
        val nologinPage = """
            <span id="logined_ip_str"></span>
            <p>&lt;#login_hint1#&gt;</p>
        """.trimIndent()

        assertTrue(PadavanResponseParser.isAnotherSessionPage(nologinPage))
        assertFalse(PadavanResponseParser.isAnotherSessionPage("<html>OK</html>"))
    }
}
