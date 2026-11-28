package org.fossify.gallery.helpers

import android.content.ClipData
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.MediaStore.Images
import android.provider.MediaStore.Video
import android.widget.Toast
import org.fossify.commons.extensions.appLaunched
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.checkWhatsNew
import org.fossify.commons.extensions.getDoesFilePathExist
import org.fossify.commons.extensions.getFileCount
import org.fossify.commons.extensions.getFilePublicUri
import org.fossify.commons.extensions.getMimeType
import org.fossify.commons.extensions.getProperSize
import org.fossify.commons.extensions.recycleBinPath
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toFileDirItem
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.DAY_SECONDS
import org.fossify.commons.helpers.FAVORITES
import org.fossify.commons.helpers.SORT_USE_NUMERIC_VALUE
import org.fossify.commons.models.Release
import org.fossify.gallery.BuildConfig
import org.fossify.gallery.activities.SimpleActivity
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.mediaDB
import org.fossify.gallery.extensions.tryDeleteFileDirItem
import org.fossify.gallery.extensions.updateWidgets
import org.fossify.gallery.interfaces.PickerMode
import org.fossify.gallery.jobs.NewPhotoFetcher
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream

/** Parses what another app asked for when it launched the main screen. */
object PickIntents {
    fun pickerModeOf(intent: Intent): PickerMode {
        val isPickImage = isPickImageIntent(intent)
        val isPickVideo = isPickVideoIntent(intent)
        val isGetImageContent = isGetImageContentIntent(intent)
        val isGetVideoContent = isGetVideoContentIntent(intent)
        val isGetAnyContent = isGetAnyContentIntent(intent)
        return PickerMode(
            isGetImage = isPickImage || isGetImageContent,
            isGetVideo = isPickVideo || isGetVideoContent,
            isGetAny = isGetAnyContent,
            isSetWallpaper = isSetWallpaperIntent(intent),
            allowMultiple = intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false),
            isPickOrGetAny = isPickIntent(intent) || isGetAnyContent,
        )
    }

    private fun isPickImageIntent(intent: Intent) =
        isPickIntent(intent) && (hasImageContentData(intent) || isImageType(intent))

    private fun isPickVideoIntent(intent: Intent) =
        isPickIntent(intent) && (hasVideoContentData(intent) || isVideoType(intent))

    private fun isPickIntent(intent: Intent) = intent.action == Intent.ACTION_PICK

    private fun isGetContentIntent(intent: Intent) =
        intent.action == Intent.ACTION_GET_CONTENT && intent.type != null

    private fun anyExtraMimeTypeStartingWith(intent: Intent, mimeTypePrefix: String) =
        intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)?.any { it.startsWith(mimeTypePrefix) } == true

    private fun isGetImageContentIntent(intent: Intent) = isGetContentIntent(intent)
        && (intent.type!!.startsWith("image/")
        || intent.type == Images.Media.CONTENT_TYPE
        || anyExtraMimeTypeStartingWith(intent, "image/"))

    private fun isGetVideoContentIntent(intent: Intent) = isGetContentIntent(intent)
        && (intent.type!!.startsWith("video/")
        || intent.type == Video.Media.CONTENT_TYPE
        || anyExtraMimeTypeStartingWith(intent, "video/"))

    private fun isGetAnyContentIntent(intent: Intent) = isGetContentIntent(intent) && intent.type == "*/*"

    private fun isSetWallpaperIntent(intent: Intent?) = intent?.action == Intent.ACTION_SET_WALLPAPER

    private fun hasImageContentData(intent: Intent) =
        intent.data == Images.Media.EXTERNAL_CONTENT_URI || intent.data == Images.Media.INTERNAL_CONTENT_URI

    private fun hasVideoContentData(intent: Intent) =
        intent.data == Video.Media.EXTERNAL_CONTENT_URI || intent.data == Video.Media.INTERNAL_CONTENT_URI

    private fun isImageType(intent: Intent) =
        intent.type?.startsWith("image/") == true || intent.type == Images.Media.CONTENT_TYPE

    private fun isVideoType(intent: Intent) =
        intent.type?.startsWith("video/") == true || intent.type == Video.Media.CONTENT_TYPE

    /**
     * Turn what a media screen picked (a file path in [resultData].data, or [PICKED_PATHS]) into the
     * result handed back to the calling app, honoring EXTRA_OUTPUT when the caller asked for it.
     */
    fun buildPickResult(activity: SimpleActivity, callerIntent: Intent, resultData: Intent): Intent {
        val resultIntent = Intent()
        var resultUri: Uri? = null
        when {
            callerIntent.extras?.containsKey(MediaStore.EXTRA_OUTPUT) == true
                && callerIntent.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION != 0 -> {
                resultUri = fillExtraOutput(activity, callerIntent, resultData)
            }

            resultData.extras?.containsKey(PICKED_PATHS) == true -> fillPickedPaths(activity, resultData, resultIntent)
            else -> fillIntentPath(activity, resultData, resultIntent)
        }

        if (resultUri != null) {
            resultIntent.data = resultUri
            resultIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return resultIntent
    }

    private fun fillExtraOutput(activity: SimpleActivity, callerIntent: Intent, resultData: Intent): Uri? {
        val file = File(resultData.data!!.path!!)
        var inputStream: InputStream? = null
        var outputStream: OutputStream? = null
        try {
            @Suppress("DEPRECATION")
            val output = callerIntent.extras!!.get(MediaStore.EXTRA_OUTPUT) as Uri
            inputStream = FileInputStream(file)
            outputStream = activity.contentResolver.openOutputStream(output)
            inputStream.copyTo(outputStream!!)
        } catch (e: SecurityException) {
            activity.showErrorToast(e)
        } catch (ignored: FileNotFoundException) {
            return activity.getFilePublicUri(file, BuildConfig.APPLICATION_ID)
        } finally {
            inputStream?.close()
            outputStream?.close()
        }

        return null
    }

    private fun fillPickedPaths(activity: SimpleActivity, resultData: Intent, resultIntent: Intent) {
        val paths = resultData.extras!!.getStringArrayList(PICKED_PATHS)
        @Suppress("UNCHECKED_CAST")
        val uris = paths!!.map { activity.getFilePublicUri(File(it), BuildConfig.APPLICATION_ID) } as ArrayList
        val clipData = ClipData("Attachment", arrayOf("image/*", "video/*"), ClipData.Item(uris.removeAt(0)))
        uris.forEach {
            clipData.addItem(ClipData.Item(it))
        }

        resultIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        resultIntent.clipData = clipData
    }

    private fun fillIntentPath(activity: SimpleActivity, resultData: Intent, resultIntent: Intent) {
        val data = resultData.data
        val path = if (data.toString().startsWith("/")) data.toString() else data!!.path
        val uri = activity.getFilePublicUri(File(path!!), BuildConfig.APPLICATION_ID)
        val type = path.getMimeType()
        resultIntent.setDataAndTypeAndNormalize(uri, type)
        resultIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

/** One-time work done when the app's main screen starts. */
object LauncherStartup {
    fun onCreate(activity: SimpleActivity, isFreshStart: Boolean) {
        val config = activity.config
        // must run before appLaunched(), which counts this launch
        if (config.appRunCount == 0) {
            applyFreshInstallColors(activity)
        }

        activity.appLaunched(BuildConfig.APPLICATION_ID)
        if (isFreshStart) {
            config.temporarilyShowHidden = false
            config.temporarilyShowExcluded = false
            config.tempSkipDeleteConfirmation = false
            config.tempSkipRecycleBin = false
            removeTempFolder(activity)
            checkRecycleBinItems(activity)
            startNewPhotoFetcher(activity)
        }

        if (!config.wereFavoritesPinned) {
            config.addPinnedFolders(hashSetOf(FAVORITES))
            config.wereFavoritesPinned = true
        }

        if (!config.wasRecycleBinPinned) {
            config.addPinnedFolders(hashSetOf(RECYCLE_BIN))
            config.wasRecycleBinPinned = true
            config.saveFolderGrouping(SHOW_ALL, GROUP_BY_DATE_TAKEN_DAILY or GROUP_DESCENDING)
        }

        if (!config.wasSVGShowingHandled) {
            config.wasSVGShowingHandled = true
            if (config.filterMedia and TYPE_SVGS == 0) {
                config.filterMedia += TYPE_SVGS
            }
        }

        if (!config.wasSortingByNumericValueAdded) {
            config.wasSortingByNumericValueAdded = true
            config.sorting = config.sorting or SORT_USE_NUMERIC_VALUE
        }

        arrayListOf<Release>().apply {
            activity.checkWhatsNew(this, BuildConfig.VERSION_CODE)
        }
        activity.updateWidgets()
    }

    /**
     * New installs start with a pure black background and light text. Existing installs never get
     * here (their run count is above 0), so whatever colors they use are kept.
     */
    private fun applyFreshInstallColors(activity: SimpleActivity) {
        val baseConfig = activity.baseConfig
        val textColor = activity.getColor(org.fossify.commons.R.color.theme_dark_text_color)
        baseConfig.isSystemThemeEnabled = false
        baseConfig.backgroundColor = Color.BLACK
        baseConfig.customBackgroundColor = Color.BLACK
        baseConfig.textColor = textColor
        baseConfig.customTextColor = textColor
    }

    fun removeTempFolder(activity: SimpleActivity) {
        val config = activity.config
        if (config.tempFolderPath.isNotEmpty()) {
            val newFolder = File(config.tempFolderPath)
            if (activity.getDoesFilePathExist(newFolder.absolutePath) && newFolder.isDirectory) {
                if (
                    newFolder.getProperSize(true) == 0L
                    && newFolder.getFileCount(true) == 0
                    && newFolder.list()?.isEmpty() == true
                ) {
                    activity.toast(
                        String.format(
                            activity.getString(org.fossify.commons.R.string.deleting_folder),
                            config.tempFolderPath
                        ), Toast.LENGTH_LONG
                    )
                    activity.tryDeleteFileDirItem(newFolder.toFileDirItem(activity.applicationContext), true, true)
                }
            }
            config.tempFolderPath = ""
        }
    }

    private fun startNewPhotoFetcher(activity: SimpleActivity) {
        val photoFetcher = NewPhotoFetcher()
        if (!photoFetcher.isScheduled(activity.applicationContext)) {
            photoFetcher.scheduleJob(activity.applicationContext)
        }
    }

    private fun checkRecycleBinItems(activity: SimpleActivity) {
        val config = activity.config
        if (config.useRecycleBin && config.lastBinCheck < System.currentTimeMillis() - DAY_SECONDS * 1000) {
            config.lastBinCheck = System.currentTimeMillis()
            val appContext = activity.applicationContext
            val binPath = activity.recycleBinPath
            Handler(Looper.getMainLooper()).postDelayed({
                org.fossify.commons.helpers.ensureBackgroundThread {
                    try {
                        val filesToDelete = appContext.mediaDB.getOldRecycleBinItems(
                            System.currentTimeMillis() - MONTH_MILLISECONDS
                        )
                        filesToDelete.forEach {
                            if (File(it.path.replaceFirst(RECYCLE_BIN, binPath)).delete()) {
                                appContext.mediaDB.deleteMediumPath(it.path)
                            }
                        }
                    } catch (e: Exception) {
                    }
                }
            }, 3000L)
        }
    }
}
