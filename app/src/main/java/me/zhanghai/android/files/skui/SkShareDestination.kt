/*
 * 白い熊 fork (skui): the destination inside another app that a share quick target can carry
 * (SkQuickTargets) — a contract between the 白い熊 apps, agreed with 白い熊 魔法絨毯 on 2026-12-30,
 * which any of them can offer.
 *
 * The app has an exported activity for ACTION_PICK (category DEFAULT). It shows its own
 * destinations and answers RESULT_OK with EXTRA_DESTINATION — an opaque string, kept and handed
 * back as it is, never read — and EXTRA_DESTINATION_LABEL, its name for people. Asked with
 * EXTRA_DESTINATION, it marks that one as the present choice. A share intent that carries
 * EXTRA_DESTINATION goes there without a question; when the destination is gone, the app asks as
 * it would without it.
 *
 * Since 2026-12-30 (白い熊: the app must not come to the front full screen) the app may also have an
 * exported activity for ACTION_SEND_TO — a dialog on a transparent window that shows the transfer
 * over our screen and closes itself. When it is there, a target with a destination starts it
 * instead of the share; an app without it gets the ordinary share, as before.
 */

package me.zhanghai.android.files.skui

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContract

object SkShareDestination {
    /** Also named in the manifest's queries, so that the picker is visible to us. */
    const val ACTION_PICK = "shiroikuma.action.PICK_SHARE_DESTINATION"
    const val ACTION_SEND_TO = "shiroikuma.action.SEND_TO_DESTINATION"
    const val EXTRA_DESTINATION = "shiroikuma.extra.SHARE_DESTINATION"
    const val EXTRA_DESTINATION_LABEL = "shiroikuma.extra.SHARE_DESTINATION_LABEL"

    class Request(val packageName: String, val current: String?)

    class Picked(val value: String, val label: String?)

    private fun pickIntent(packageName: String): Intent =
        Intent(ACTION_PICK).setPackage(packageName)

    fun hasPicker(context: Context, packageName: String): Boolean =
        try {
            context.packageManager.queryIntentActivities(
                pickIntent(packageName), PackageManager.MATCH_DEFAULT_ONLY
            ).any { it.activityInfo.exported }
        } catch (e: Exception) {
            false
        }

    /** The app's transfer dialog for files of this type, null when it has none. */
    fun sendActivity(context: Context, packageName: String, type: String?): ComponentName? =
        try {
            context.packageManager.queryIntentActivities(
                Intent(ACTION_SEND_TO).setPackage(packageName).setType(type ?: "*/*"),
                PackageManager.MATCH_DEFAULT_ONLY
            ).firstOrNull { it.activityInfo.exported }?.activityInfo
                ?.let { ComponentName(it.packageName, it.name) }
        } catch (e: Exception) {
            null
        }

    /** Null = nothing was chosen, and what was there stays. */
    class PickContract : ActivityResultContract<Request, Picked?>() {
        override fun createIntent(context: Context, input: Request): Intent =
            pickIntent(input.packageName).apply {
                input.current?.let { putExtra(EXTRA_DESTINATION, it) }
            }

        override fun parseResult(resultCode: Int, intent: Intent?): Picked? {
            if (resultCode != Activity.RESULT_OK) {
                return null
            }
            val value = intent?.getStringExtra(EXTRA_DESTINATION)
            if (value.isNullOrEmpty()) {
                return null
            }
            return Picked(
                value, intent.getStringExtra(EXTRA_DESTINATION_LABEL)?.takeIf { it.isNotBlank() }
            )
        }
    }
}
