package com.example.padavancontrol.data

/**
 * Padavan only reports form/action failures inside the response body, usually
 * with HTTP 200. These helpers keep the interpretation in one testable place.
 */
internal object PadavanFormResponses {

    /**
     * `start_apply.htm` either prints an invocation such as
     * `<script>done_committing();</script>` or
     * `<script>no_changes_and_no_committing();</script>`. The page source also
     * *defines* those same functions, so only a generated `<script>` tag counts.
     *
     * `no_changes_and_no_committing` is a successful no-op for an Apply: the
     * submitted settings already matched NVRAM. Add/Del and Restart are checked
     * with the stricter helpers below.
     */
    fun isApplyResponseSuccessful(body: String): Boolean =
        generatedApplyCalls(body).any {
            it == "done_committing" ||
                it == "restart_needed_time" ||
                it == "no_changes_and_no_committing"
        }

    /** True when the apply request performed a group table Add/Del. */
    fun isGroupMutationResponse(body: String): Boolean =
        generatedApplyCalls(body).any { it == "done_validating" }

    /**
     * A ` Restart ` request that follows a group Add/Del only succeeds when the
     * pending group marker made the firmware commit and restart the service.
     * `no_changes_and_no_committing` means the marker was missing, i.e. the
     * earlier Add/Del did not actually register the change.
     */
    fun isGroupRestartCommitted(body: String): Boolean {
        val calls = generatedApplyCalls(body)
        return calls.any { it == "done_committing" } &&
            calls.none { it == "no_changes_and_no_committing" }
    }

    /**
     * `apply.cgi` answers `{"sys_result": 0}` on success. Any other value, a
     * missing body, or non-JSON output means the NVRAM/storage write failed.
     */
    fun isCommitFlashSuccessful(body: String): Boolean {
        val match = COMMIT_RESULT.find(body) ?: return false
        return match.groupValues[1].toIntOrNull() == 0
    }

    /**
     * `wol_action.asp` answers `{"wol_mac": "AA:BB:..."}` when the packet was
     * sent and `{"wol_mac": "null"}` when the firmware rejected the request.
     */
    fun isWolSuccessful(body: String): Boolean {
        val match = WOL_RESULT.find(body) ?: return false
        val mac = match.groupValues[1]
        return !mac.equals("null", ignoreCase = true) && mac.length == 17
    }

    /**
     * AiDisk handlers write `<script>create_account_success();</script>` or
     * `<script>create_account_error('...');</script>`. The response page also
     * defines both functions, so match an invocation at the start of a line
     * instead of a substring anywhere in the document.
     */
    fun isAidiskSuccess(body: String, operation: String): Boolean {
        if (body.isBlank()) return false
        val name = Regex.escape(operation)
        val success = Regex("(?m)^\\s*${name}_success\\(\\);\\s*$").containsMatchIn(body)
        val error = Regex("(?m)^\\s*${name}_error\\(").containsMatchIn(body)
        return success && !error
    }

    /** `aidisk/getsharearray.asp` always renders its result array on success. */
    fun isAidiskShareTreeResponse(body: String): Boolean =
        body.contains("var result = [") && body.contains("get_share_tree_success")

    /**
     * The upload handlers answer with an ASP page that calls a success
     * callback (`showResetBar`, `showLoadingOne`, `showUpgradeBar`) or with an
     * error page that only alerts. HTTP status is 200 in both cases.
     */
    fun isUploadAccepted(body: String, successMarker: String): Boolean =
        body.isNotBlank() &&
            body.contains(successMarker) &&
            !body.contains("alert(", ignoreCase = true)

    private val GENERATED_APPLY_CALL = Regex(
        "<script>\\s*(no_changes_and_no_committing|done_committing|done_validating|restart_needed_time)\\s*\\(",
        RegexOption.IGNORE_CASE
    )

    private fun generatedApplyCalls(body: String): List<String> {
        if (body.isBlank()) return emptyList()
        return GENERATED_APPLY_CALL.findAll(body).map { it.groupValues[1].lowercase() }.toList()
    }

    private val COMMIT_RESULT = Regex(
        "[\"']?sys_result[\"']?\\s*:\\s*(-?\\d+)",
        RegexOption.IGNORE_CASE
    )

    private val WOL_RESULT = Regex(
        "[\"']?wol_mac[\"']?\\s*:\\s*[\"']([^\"']*)[\"']",
        RegexOption.IGNORE_CASE
    )
}
