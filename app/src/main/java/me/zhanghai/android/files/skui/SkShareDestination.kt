/*
 * 白い熊 fork (skui): the destination inside another app that a share quick target can carry
 * (SkQuickTargets), and that a direct target of the share dialog is (SkShare.Link) — a contract between the 白い熊 apps, agreed with 白い熊 魔法絨毯 on 2026-12-30,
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
 *
 * Since 2026-12-31 the answer may also carry EXTRA_DESTINATION_ICON, a small PNG as a byte array, and
 * EXTRA_DESTINATION_PROTECTED: the name and picture are those of a protected contact, and the
 * editor of the pill opens before anything is kept. (An app that takes text without a file says so
 * by the meta-data "shiroikuma.share.TEXT"; this app shares files only and never asks.)
 */

package me.zhanghai.android.files.skui

import android.app.Activity
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.result.contract.ActivityResultContract
import java.io.ByteArrayOutputStream

object SkShareDestination {
    /** Also named in the manifest's queries, so that the picker is visible to us. */
    const val ACTION_PICK = "shiroikuma.action.PICK_SHARE_DESTINATION"
    const val ACTION_SEND_TO = "shiroikuma.action.SEND_TO_DESTINATION"
    const val EXTRA_DESTINATION = "shiroikuma.extra.SHARE_DESTINATION"
    const val EXTRA_DESTINATION_LABEL = "shiroikuma.extra.SHARE_DESTINATION_LABEL"
    const val EXTRA_DESTINATION_ICON = "shiroikuma.extra.SHARE_DESTINATION_ICON"
    const val EXTRA_DESTINATION_PROTECTED = "shiroikuma.extra.SHARE_DESTINATION_PROTECTED"

    class Request(val packageName: String, val current: String?)

    /** [picture] is a PNG in Base64, encoded by us. */
    class Picked(
        val value: String,
        val label: String?,
        val picture: String? = null,
        val isProtected: Boolean = false
    )

    // The picture comes from another app: its size is looked at before it is decoded, and what is
    // kept is encoded anew. One that is not as agreed is left out.
    private fun readPicture(bytes: ByteArray?): String? {
        if (bytes == null || bytes.isEmpty() || bytes.size > PICTURE_MOST_BYTES) {
            return null
        }
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            if (options.outMimeType != "image/png" || options.outWidth !in 1..PICTURE_MOST_PX ||
                options.outHeight !in 1..PICTURE_MOST_PX) {
                return null
            }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val output = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private const val PICTURE_MOST_PX = 96
    private const val PICTURE_MOST_BYTES = 128 * 1024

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

    /** The apps that let one of their destinations be chosen: package and name. */
    fun offeringApps(context: Context): List<Pair<String, String>> {
        val packageManager = context.packageManager
        return try {
            packageManager.queryIntentActivities(
                Intent(ACTION_PICK), PackageManager.MATCH_DEFAULT_ONLY
            ).filter { it.activityInfo.exported && it.activityInfo.packageName != context.packageName }
                .distinctBy { it.activityInfo.packageName }
                .map {
                    it.activityInfo.packageName to
                        it.activityInfo.applicationInfo.loadLabel(packageManager).toString()
                }
                .sortedBy { it.second.lowercase() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Makes a share of [uris] go to [destination] inside the app. Returns whether the app's own
     * transfer dialog takes it, over our screen; otherwise it stays the share it was.
     */
    fun address(
        context: Context,
        intent: Intent,
        packageName: String,
        destination: String,
        uris: List<Uri>
    ): Boolean {
        intent.putExtra(EXTRA_DESTINATION, destination)
        val sendActivity = sendActivity(context, packageName, intent.type) ?: return false
        intent.action = ACTION_SEND_TO
        intent.component = sendActivity
        // The system copies the streams into the clip data for the standard send actions only,
        // and the grant goes by the clip data.
        intent.clipData = ClipData(
            null, arrayOf(intent.type ?: "*/*"), ClipData.Item(uris.first())
        ).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        return true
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
                value, intent.getStringExtra(EXTRA_DESTINATION_LABEL)?.takeIf { it.isNotBlank() },
                readPicture(intent.getByteArrayExtra(EXTRA_DESTINATION_ICON)),
                intent.getBooleanExtra(EXTRA_DESTINATION_PROTECTED, false)
            )
        }
    }
}
