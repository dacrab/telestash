package com.telestash.ui.settings

import android.Manifest.permission.POST_NOTIFICATIONS
import android.Manifest.permission.READ_MEDIA_IMAGES
import android.Manifest.permission.READ_MEDIA_VIDEO
import android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
import android.content.Context
import android.content.pm.PackageManager

object MediaPermissions {
    /**
     * Full or partial gallery access. Partial (Android 14+ "select photos")
     * counts: TeleStash backs up exactly the items the user selected.
     */
    fun hasGalleryAccess(context: Context): Boolean =
        hasImageAccess(context) || hasVideoAccess(context) || hasSelectedMediaAccess(context)

    fun hasPartialGalleryAccess(context: Context): Boolean =
        hasGalleryAccess(context) && !(hasImageAccess(context) && hasVideoAccess(context))

    fun hasNotificationAccess(context: Context): Boolean = granted(context, POST_NOTIFICATIONS)

    fun neededForBackup(): Array<String> = arrayOf(READ_MEDIA_IMAGES, READ_MEDIA_VIDEO, READ_MEDIA_VISUAL_USER_SELECTED)

    private fun hasImageAccess(context: Context): Boolean = granted(context, READ_MEDIA_IMAGES)

    private fun hasVideoAccess(context: Context): Boolean = granted(context, READ_MEDIA_VIDEO)

    private fun hasSelectedMediaAccess(context: Context): Boolean = granted(context, READ_MEDIA_VISUAL_USER_SELECTED)

    private fun granted(
        context: Context,
        permission: String,
    ): Boolean = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
}
