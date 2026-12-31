package com.zulhanpedia.hardiskquu.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.core.content.FileProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.UUID

private fun strokeIcon(name: String, block: PathBuilder.() -> Unit): ImageVector {
    return ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block
    ).build()
}

internal object AppIcons {
    val Add: ImageVector by lazy {
        strokeIcon("Add") {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    val ArrowBack: ImageVector by lazy {
        strokeIcon("ArrowBack") {
            moveTo(19f, 12f); lineTo(5f, 12f)
            moveTo(12f, 19f); lineTo(5f, 12f); lineTo(12f, 5f)
        }
    }

    val CameraAlt: ImageVector by lazy {
        strokeIcon("CameraAlt") {
            moveTo(4f, 8f); lineTo(8f, 8f); lineTo(10f, 5f); lineTo(14f, 5f); lineTo(16f, 8f); lineTo(20f, 8f)
            lineTo(20f, 19f); lineTo(4f, 19f); close()
            moveTo(15f, 13.5f)
            curveTo(15f, 15.16f, 13.66f, 16.5f, 12f, 16.5f)
            curveTo(10.34f, 16.5f, 9f, 15.16f, 9f, 13.5f)
            curveTo(9f, 11.84f, 10.34f, 10.5f, 12f, 10.5f)
            curveTo(13.66f, 10.5f, 15f, 11.84f, 15f, 13.5f)
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f)
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            moveTo(18f, 6f); lineTo(6f, 18f)
            moveTo(6f, 6f); lineTo(18f, 18f)
        }
    }

    val CloudDone: ImageVector by lazy {
        strokeIcon("CloudDone") {
            moveTo(6.5f, 18f); lineTo(17.5f, 18f)
            curveTo(19.99f, 18f, 22f, 15.99f, 22f, 13.5f)
            curveTo(22f, 11.2f, 20.28f, 9.3f, 18.06f, 9.03f)
            curveTo(17.4f, 6.16f, 14.84f, 4f, 11.75f, 4f)
            curveTo(8.3f, 4f, 5.5f, 6.6f, 5.3f, 10f)
            curveTo(3.45f, 10.3f, 2f, 11.9f, 2f, 13.9f)
            curveTo(2f, 16.16f, 3.84f, 18f, 6.5f, 18f); close()
            moveTo(9f, 12.5f); lineTo(11f, 14.5f); lineTo(15.5f, 10f)
        }
    }

    val CloudDownload: ImageVector by lazy {
        strokeIcon("CloudDownload") {
            moveTo(6.5f, 18f); lineTo(8.5f, 18f)
            moveTo(15.5f, 18f); lineTo(17.5f, 18f)
            curveTo(19.99f, 18f, 22f, 15.99f, 22f, 13.5f)
            curveTo(22f, 11.2f, 20.28f, 9.3f, 18.06f, 9.03f)
            curveTo(17.4f, 6.16f, 14.84f, 4f, 11.75f, 4f)
            curveTo(8.3f, 4f, 5.5f, 6.6f, 5.3f, 10f)
            curveTo(3.45f, 10.3f, 2f, 11.9f, 2f, 13.9f)
            curveTo(2f, 16.16f, 3.84f, 18f, 6.5f, 18f)
            moveTo(12f, 11.5f); lineTo(12f, 20f)
            moveTo(8.5f, 16.5f); lineTo(12f, 20f); lineTo(15.5f, 16.5f)
        }
    }

    val CloudQueue: ImageVector by lazy {
        strokeIcon("CloudQueue") {
            moveTo(6.5f, 18f); lineTo(17.5f, 18f)
            curveTo(19.99f, 18f, 22f, 15.99f, 22f, 13.5f)
            curveTo(22f, 11.2f, 20.28f, 9.3f, 18.06f, 9.03f)
            curveTo(17.4f, 6.16f, 14.84f, 4f, 11.75f, 4f)
            curveTo(8.3f, 4f, 5.5f, 6.6f, 5.3f, 10f)
            curveTo(3.45f, 10.3f, 2f, 11.9f, 2f, 13.9f)
            curveTo(2f, 16.16f, 3.84f, 18f, 6.5f, 18f); close()
        }
    }

    val CloudUpload: ImageVector by lazy {
        strokeIcon("CloudUpload") {
            moveTo(6.5f, 18f); lineTo(8.5f, 18f)
            moveTo(15.5f, 18f); lineTo(17.5f, 18f)
            curveTo(19.99f, 18f, 22f, 15.99f, 22f, 13.5f)
            curveTo(22f, 11.2f, 20.28f, 9.3f, 18.06f, 9.03f)
            curveTo(17.4f, 6.16f, 14.84f, 4f, 11.75f, 4f)
            curveTo(8.3f, 4f, 5.5f, 6.6f, 5.3f, 10f)
            curveTo(3.45f, 10.3f, 2f, 11.9f, 2f, 13.9f)
            curveTo(2f, 16.16f, 3.84f, 18f, 6.5f, 18f)
            moveTo(12f, 12f); lineTo(12f, 20f)
            moveTo(8.5f, 15f); lineTo(12f, 11.5f); lineTo(15.5f, 15f)
        }
    }

    val ContentCopy: ImageVector by lazy {
        strokeIcon("ContentCopy") {
            moveTo(9f, 9f); lineTo(20f, 9f); lineTo(20f, 21f); lineTo(9f, 21f); close()
            moveTo(15f, 9f); lineTo(15f, 4f); lineTo(4f, 4f); lineTo(4f, 16f); lineTo(9f, 16f)
        }
    }

    val DeleteOutline: ImageVector by lazy {
        strokeIcon("DeleteOutline") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(9f, 7f); lineTo(9f, 4f); lineTo(15f, 4f); lineTo(15f, 7f)
            moveTo(6f, 7f); lineTo(7f, 20f); lineTo(17f, 20f); lineTo(18f, 7f)
            moveTo(10f, 11f); lineTo(10f, 16f)
            moveTo(14f, 11f); lineTo(14f, 16f)
        }
    }

    val DocumentScanner: ImageVector by lazy {
        strokeIcon("DocumentScanner") {
            moveTo(3f, 7f); lineTo(3f, 4f); lineTo(6f, 4f)
            moveTo(18f, 4f); lineTo(21f, 4f); lineTo(21f, 7f)
            moveTo(21f, 17f); lineTo(21f, 20f); lineTo(18f, 20f)
            moveTo(6f, 20f); lineTo(3f, 20f); lineTo(3f, 17f)
            moveTo(7f, 7f); lineTo(17f, 7f); lineTo(17f, 17f); lineTo(7f, 17f); close()
            moveTo(9.5f, 10.5f); lineTo(14.5f, 10.5f)
            moveTo(9.5f, 13.5f); lineTo(14.5f, 13.5f)
        }
    }

    val Edit: ImageVector by lazy {
        strokeIcon("Edit") {
            moveTo(12f, 20f); lineTo(20f, 20f)
            moveTo(16.5f, 3.5f); lineTo(20.5f, 7.5f); lineTo(8.5f, 19.5f); lineTo(4f, 20f); lineTo(4.5f, 15.5f); close()
        }
    }

    val Folder: ImageVector by lazy {
        strokeIcon("Folder") {
            moveTo(3f, 7f); lineTo(3f, 19f); lineTo(21f, 19f); lineTo(21f, 8f); lineTo(12f, 8f); lineTo(10f, 5f); lineTo(3f, 5f); close()
        }
    }

    val Image: ImageVector by lazy {
        strokeIcon("Image") {
            moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
            moveTo(4f, 16f); lineTo(9f, 11f); lineTo(13f, 15f); lineTo(16f, 12f); lineTo(20f, 16f)
            moveTo(15f, 9f); lineTo(15.01f, 9f)
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("Lock") {
            moveTo(5f, 11f); lineTo(19f, 11f); lineTo(19f, 20f); lineTo(5f, 20f); close()
            moveTo(8f, 11f); lineTo(8f, 7f)
            curveTo(8f, 4.79f, 9.79f, 3f, 12f, 3f)
            curveTo(14.21f, 3f, 16f, 4.79f, 16f, 7f); lineTo(16f, 11f)
            moveTo(12f, 15f); lineTo(12f, 17f)
        }
    }

    val Logout: ImageVector by lazy {
        strokeIcon("Logout") {
            moveTo(9f, 4f); lineTo(5f, 4f); lineTo(5f, 20f); lineTo(9f, 20f)
            moveTo(16f, 8f); lineTo(20f, 12f); lineTo(16f, 16f)
            moveTo(10f, 12f); lineTo(20f, 12f)
        }
    }

    val Person: ImageVector by lazy {
        strokeIcon("Person") {
            moveTo(15.5f, 8f)
            curveTo(15.5f, 9.93f, 13.93f, 11.5f, 12f, 11.5f)
            curveTo(10.07f, 11.5f, 8.5f, 9.93f, 8.5f, 8f)
            curveTo(8.5f, 6.07f, 10.07f, 4.5f, 12f, 4.5f)
            curveTo(13.93f, 4.5f, 15.5f, 6.07f, 15.5f, 8f)
            moveTo(5f, 20f)
            curveTo(5f, 16.4f, 8.1f, 14f, 12f, 14f)
            curveTo(15.9f, 14f, 19f, 16.4f, 19f, 20f)
        }
    }

    val PhotoLibrary: ImageVector by lazy {
        strokeIcon("PhotoLibrary") {
            moveTo(7f, 4f); lineTo(21f, 4f); lineTo(21f, 17f); lineTo(7f, 17f); close()
            moveTo(7f, 14f); lineTo(12f, 9f); lineTo(15.5f, 12.5f); lineTo(18f, 10f); lineTo(21f, 13f)
            moveTo(3f, 8f); lineTo(3f, 21f); lineTo(17f, 21f)
        }
    }

    val Save: ImageVector by lazy {
        strokeIcon("Save") {
            moveTo(5f, 4f); lineTo(17f, 4f); lineTo(20f, 7f); lineTo(20f, 20f); lineTo(4f, 20f); lineTo(4f, 4f); close()
            moveTo(8f, 4f); lineTo(8f, 9f); lineTo(15f, 9f); lineTo(15f, 4f)
            moveTo(7f, 20f); lineTo(7f, 13f); lineTo(17f, 13f); lineTo(17f, 20f)
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            moveTo(17.5f, 11f)
            curveTo(17.5f, 14.59f, 14.59f, 17.5f, 11f, 17.5f)
            curveTo(7.41f, 17.5f, 4.5f, 14.59f, 4.5f, 11f)
            curveTo(4.5f, 7.41f, 7.41f, 4.5f, 11f, 4.5f)
            curveTo(14.59f, 4.5f, 17.5f, 7.41f, 17.5f, 11f)
            moveTo(20f, 20f); lineTo(15.65f, 15.65f)
        }
    }

    val SearchOff: ImageVector by lazy {
        strokeIcon("SearchOff") {
            moveTo(17.5f, 11f)
            curveTo(17.5f, 14.59f, 14.59f, 17.5f, 11f, 17.5f)
            curveTo(7.41f, 17.5f, 4.5f, 14.59f, 4.5f, 11f)
            curveTo(4.5f, 7.41f, 7.41f, 4.5f, 11f, 4.5f)
            curveTo(14.59f, 4.5f, 17.5f, 7.41f, 17.5f, 11f)
            moveTo(20f, 20f); lineTo(15.65f, 15.65f)
            moveTo(9f, 9f); lineTo(13f, 13f)
            moveTo(13f, 9f); lineTo(9f, 13f)
        }
    }

    val Share: ImageVector by lazy {
        strokeIcon("Share") {
            moveTo(18f, 6f)
            curveTo(18f, 7.1f, 17.1f, 8f, 16f, 8f)
            curveTo(14.9f, 8f, 14f, 7.1f, 14f, 6f)
            curveTo(14f, 4.9f, 14.9f, 4f, 16f, 4f)
            curveTo(17.1f, 4f, 18f, 4.9f, 18f, 6f)
            moveTo(8f, 12f)
            curveTo(8f, 13.1f, 7.1f, 14f, 6f, 14f)
            curveTo(4.9f, 14f, 4f, 13.1f, 4f, 12f)
            curveTo(4f, 10.9f, 4.9f, 10f, 6f, 10f)
            curveTo(7.1f, 10f, 8f, 10.9f, 8f, 12f)
            moveTo(18f, 18f)
            curveTo(18f, 19.1f, 17.1f, 20f, 16f, 20f)
            curveTo(14.9f, 20f, 14f, 19.1f, 14f, 18f)
            curveTo(14f, 16.9f, 14.9f, 16f, 16f, 16f)
            curveTo(17.1f, 16f, 18f, 16.9f, 18f, 18f)
            moveTo(7.8f, 11.1f); lineTo(14.2f, 6.9f)
            moveTo(7.8f, 12.9f); lineTo(14.2f, 17.1f)
        }
    }

    val Storage: ImageVector by lazy {
        strokeIcon("Storage") {
            moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 9f); lineTo(4f, 9f); close()
            moveTo(4f, 10f); lineTo(20f, 10f); lineTo(20f, 14f); lineTo(4f, 14f); close()
            moveTo(4f, 15f); lineTo(20f, 15f); lineTo(20f, 19f); lineTo(4f, 19f); close()
            moveTo(7f, 7f); lineTo(7.01f, 7f)
            moveTo(7f, 12f); lineTo(7.01f, 12f)
            moveTo(7f, 17f); lineTo(7.01f, 17f)
        }
    }

    val TableChart: ImageVector by lazy {
        strokeIcon("TableChart") {
            moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
            moveTo(4f, 10f); lineTo(20f, 10f)
            moveTo(4f, 14.5f); lineTo(20f, 14.5f)
            moveTo(10f, 10f); lineTo(10f, 19f)
        }
    }

    val Bell: ImageVector by lazy {
        strokeIcon("Bell") {
            moveTo(18f, 8f)
            curveTo(18f, 4.69f, 15.31f, 2f, 12f, 2f)
            curveTo(8.69f, 2f, 6f, 4.69f, 6f, 8f)
            curveTo(6f, 15f, 3f, 17f, 3f, 17f); lineTo(21f, 17f)
            curveTo(21f, 17f, 18f, 15f, 18f, 8f)
            moveTo(13.73f, 21f)
            curveTo(13.37f, 21.62f, 12.71f, 22f, 12f, 22f)
            curveTo(11.29f, 22f, 10.63f, 21.62f, 10.27f, 21f)
        }
    }

    val Sun: ImageVector by lazy {
        strokeIcon("Sun") {
            moveTo(16f, 12f)
            curveTo(16f, 14.21f, 14.21f, 16f, 12f, 16f)
            curveTo(9.79f, 16f, 8f, 14.21f, 8f, 12f)
            curveTo(8f, 9.79f, 9.79f, 8f, 12f, 8f)
            curveTo(14.21f, 8f, 16f, 9.79f, 16f, 12f)
            moveTo(12f, 2f); lineTo(12f, 4f)
            moveTo(12f, 20f); lineTo(12f, 22f)
            moveTo(4.93f, 4.93f); lineTo(6.34f, 6.34f)
            moveTo(17.66f, 17.66f); lineTo(19.07f, 19.07f)
            moveTo(2f, 12f); lineTo(4f, 12f)
            moveTo(20f, 12f); lineTo(22f, 12f)
            moveTo(6.34f, 17.66f); lineTo(4.93f, 19.07f)
            moveTo(19.07f, 4.93f); lineTo(17.66f, 6.34f)
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("Moon") {
            moveTo(20.5f, 14.5f)
            curveTo(19.2f, 15.1f, 17.75f, 15.4f, 16.2f, 15.2f)
            curveTo(12.3f, 14.7f, 9.3f, 11.7f, 8.8f, 7.8f)
            curveTo(8.6f, 6.25f, 8.9f, 4.8f, 9.5f, 3.5f)
            curveTo(5.9f, 4.6f, 3.4f, 8f, 3.5f, 12f)
            curveTo(3.6f, 16.9f, 7.6f, 20.8f, 12.5f, 20.9f)
            curveTo(16.5f, 21f, 19.9f, 18.5f, 20.5f, 14.5f); close()
        }
    }

    val Code: ImageVector by lazy {
        strokeIcon("Code") {
            moveTo(16f, 18f); lineTo(22f, 12f); lineTo(16f, 6f)
            moveTo(8f, 6f); lineTo(2f, 12f); lineTo(8f, 18f)
            moveTo(14f, 4f); lineTo(10f, 20f)
        }
    }

    val Link: ImageVector by lazy {
        strokeIcon("Link") {
            moveTo(10f, 13f)
            curveTo(10.83f, 14.11f, 12.16f, 14.78f, 13.55f, 14.78f)
            curveTo(14.94f, 14.78f, 16.27f, 14.11f, 17.1f, 13f)
            lineTo(19.5f, 10.6f)
            curveTo(21.16f, 8.94f, 21.16f, 6.26f, 19.5f, 4.6f)
            curveTo(17.84f, 2.94f, 15.16f, 2.94f, 13.5f, 4.6f)
            lineTo(12.2f, 5.9f)
            moveTo(14f, 11f)
            curveTo(13.17f, 9.89f, 11.84f, 9.22f, 10.45f, 9.22f)
            curveTo(9.06f, 9.22f, 7.73f, 9.89f, 6.9f, 11f)
            lineTo(4.5f, 13.4f)
            curveTo(2.84f, 15.06f, 2.84f, 17.74f, 4.5f, 19.4f)
            curveTo(6.16f, 21.06f, 8.84f, 21.06f, 10.5f, 19.4f)
            lineTo(11.8f, 18.1f)
        }
    }

    val Sliders: ImageVector by lazy {
        strokeIcon("Sliders") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(7f, 12f); lineTo(17f, 12f)
            moveTo(10f, 17f); lineTo(14f, 17f)
        }
    }

    val Sparkles: ImageVector by lazy {
        strokeIcon("Sparkles") {
            moveTo(12f, 3f)
            lineTo(13.9f, 8.1f); lineTo(19f, 10f); lineTo(13.9f, 11.9f)
            lineTo(12f, 17f); lineTo(10.1f, 11.9f); lineTo(5f, 10f)
            lineTo(10.1f, 8.1f); close()
            moveTo(19f, 16f); lineTo(19.7f, 17.8f); lineTo(21.5f, 18.5f)
            lineTo(19.7f, 19.2f); lineTo(19f, 21f); lineTo(18.3f, 19.2f)
            lineTo(16.5f, 18.5f); lineTo(18.3f, 17.8f); close()
        }
    }

    val Upload: ImageVector by lazy {
        strokeIcon("Upload") {
            moveTo(12f, 15f); lineTo(12f, 4f)
            moveTo(7.5f, 8.5f); lineTo(12f, 4f); lineTo(16.5f, 8.5f)
            moveTo(4f, 16f); lineTo(4f, 19f); lineTo(20f, 19f); lineTo(20f, 16f)
        }
    }

    val Visibility: ImageVector by lazy {
        strokeIcon("Visibility") {
            moveTo(2f, 12f)
            curveTo(4.5f, 7.5f, 8f, 5.5f, 12f, 5.5f)
            curveTo(16f, 5.5f, 19.5f, 7.5f, 22f, 12f)
            curveTo(19.5f, 16.5f, 16f, 18.5f, 12f, 18.5f)
            curveTo(8f, 18.5f, 4.5f, 16.5f, 2f, 12f); close()
            moveTo(14.8f, 12f)
            curveTo(14.8f, 13.55f, 13.55f, 14.8f, 12f, 14.8f)
            curveTo(10.45f, 14.8f, 9.2f, 13.55f, 9.2f, 12f)
            curveTo(9.2f, 10.45f, 10.45f, 9.2f, 12f, 9.2f)
            curveTo(13.55f, 9.2f, 14.8f, 10.45f, 14.8f, 12f)
        }
    }

    val VisibilityOff: ImageVector by lazy {
        strokeIcon("VisibilityOff") {
            moveTo(3f, 3f); lineTo(21f, 21f)
            moveTo(10.6f, 5.7f)
            curveTo(11.06f, 5.57f, 11.53f, 5.5f, 12f, 5.5f)
            curveTo(16f, 5.5f, 19.5f, 7.5f, 22f, 12f)
            curveTo(21.1f, 13.6f, 20f, 14.9f, 18.7f, 16f)
            moveTo(6.2f, 8.2f)
            curveTo(4.6f, 9.2f, 3.2f, 10.5f, 2f, 12f)
            curveTo(4.5f, 16.5f, 8f, 18.5f, 12f, 18.5f)
            curveTo(13.6f, 18.5f, 15.1f, 18.1f, 16.4f, 17.3f)
        }
    }
}

private val DiskPalette = listOf(
    Color(0xFF94A3B8), // slate silver
    Color(0xFFDC2626), // coral red
    Color(0xFFCBD5E1), // light steel
    Color(0xFF3B82F6), // cobalt blue
    Color(0xFFF472B6), // soft pink
    Color(0xFF64748B), // cool slate
    Color(0xFFE2E8F0), // brushed metal
    Color(0xFF0D9488)  // teal
)

@Composable
internal fun HardDriveBadge(index: Int, modifier: Modifier = Modifier) {
    val bodyColor = DiskPalette[index.coerceAtLeast(0) % DiskPalette.size]
    val borderColor = Color(0xFF1E293B)
    androidx.compose.foundation.Canvas(modifier = modifier.size(34.dp, 40.dp)) {
        val w = size.width
        val h = size.height
        val r = androidx.compose.ui.geometry.CornerRadius(w * 0.14f, w * 0.14f)
        drawRoundRect(color = bodyColor, cornerRadius = r)
        drawRoundRect(
            color = borderColor,
            cornerRadius = r,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
        )
        // Platter circle
        val cx = w * 0.5f
        val cy = h * 0.44f
        val pr = w * 0.30f
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = pr,
            center = androidx.compose.ui.geometry.Offset(cx, cy)
        )
        drawCircle(
            color = borderColor,
            radius = pr,
            center = androidx.compose.ui.geometry.Offset(cx, cy),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.3.dp.toPx())
        )
        drawCircle(
            color = borderColor,
            radius = pr * 0.30f,
            center = androidx.compose.ui.geometry.Offset(cx, cy)
        )
        // Actuator arm
        val armPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.28f, h * 0.82f)
            lineTo(cx - pr * 0.12f, cy + pr * 0.25f)
            lineTo(w * 0.40f, h * 0.85f)
            close()
        }
        drawPath(path = armPath, color = borderColor)
        drawCircle(
            color = borderColor,
            radius = w * 0.06f,
            center = androidx.compose.ui.geometry.Offset(w * 0.30f, h * 0.83f)
        )
        // Corner screws
        val sx = w * 0.16f
        val sy = h * 0.14f
        val screwR = w * 0.04f
        drawCircle(color = borderColor, radius = screwR, center = androidx.compose.ui.geometry.Offset(sx, sy))
        drawCircle(color = borderColor, radius = screwR, center = androidx.compose.ui.geometry.Offset(w - sx, sy))
        drawCircle(color = borderColor, radius = screwR, center = androidx.compose.ui.geometry.Offset(sx, h - sy))
        drawCircle(color = borderColor, radius = screwR, center = androidx.compose.ui.geometry.Offset(w - sx, h - sy))
    }
}

private object BitmapCache {
    private val cache = object : LruCache<String, Bitmap>(24) {}

    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bmp: Bitmap) {
        cache.put(key, bmp)
    }
}

private fun remoteCacheFile(context: Context, urlString: String): File {
    val dir = File(context.cacheDir, "remote_media").apply { mkdirs() }
    val digest = MessageDigest.getInstance("SHA-256").digest(urlString.toByteArray(Charsets.UTF_8))
    val key = digest.take(16).joinToString("") { "%02x".format(it) }
    return File(dir, "$key.img")
}

private fun downloadRemoteImageToCache(context: Context, urlString: String): File? {
    val cacheFile = remoteCacheFile(context, urlString)
    if (cacheFile.exists() && cacheFile.length() > 0L) return cacheFile
    return runCatching {
        var currentUrl = urlString
        var redirects = 0
        while (redirects < 5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("User-Agent", "HardiskQuu-Android")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrBlank()) return null
                currentUrl = next
                redirects += 1
                continue
            }
            if (code !in 200..299) {
                conn.disconnect()
                return null
            }
            val tmp = File(cacheFile.parentFile, cacheFile.name + ".tmp")
            conn.inputStream.use { input ->
                FileOutputStream(tmp).use { output -> input.copyTo(output) }
            }
            conn.disconnect()
            if (tmp.length() <= 0L) {
                tmp.delete()
                return null
            }
            tmp.renameTo(cacheFile)
            return cacheFile
        }
        null
    }.getOrNull()
}

private fun openImageStream(context: Context, uriString: String): InputStream? {
    val trimmed = uriString.trim()
    if (trimmed.isBlank()) return null
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        val f = downloadRemoteImageToCache(context, trimmed) ?: return null
        return if (f.exists()) f.inputStream() else null
    }
    val uri = Uri.parse(trimmed)
    return when {
        uri.scheme == "file" -> {
            val path = uri.path ?: return null
            val f = File(path)
            if (f.exists()) f.inputStream() else null
        }
        trimmed.startsWith("/") -> {
            val f = File(trimmed)
            if (f.exists()) f.inputStream() else null
        }
        else -> context.contentResolver.openInputStream(uri)
    }
}

internal fun createCameraCaptureUri(context: Context): Uri? = runCatching {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val outFile = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
}.getOrNull()

internal fun saveImageLocally(context: Context, uri: Uri, prefix: String, maxDim: Int = 1440): String? {
    val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
    if (uri.scheme == "file") {
        val existingPath = uri.path
        if (!existingPath.isNullOrBlank() && existingPath.startsWith(mediaDir.absolutePath) && File(existingPath).exists()) {
            return uri.toString()
        }
    }
    return runCatching {
        val destFile = File(mediaDir, "${prefix}_${UUID.randomUUID()}.jpg")
        val uriStr = uri.toString()
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openImageStream(context, uriStr)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            var sample = 1
            val largest = maxOf(bounds.outWidth, bounds.outHeight)
            while (largest / sample > maxDim * 2) sample *= 2

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = openImageStream(context, uriStr)?.use { BitmapFactory.decodeStream(it, null, opts) }
            if (raw != null) {
                val rotation = runCatching {
                    openImageStream(context, uriStr)?.use { stream ->
                        when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    } ?: 0f
                }.getOrDefault(0f)

                val rotated = if (rotation != 0f) {
                    val m = Matrix().apply { postRotate(rotation) }
                    Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                        if (it !== raw) raw.recycle()
                    }
                } else raw

                val curMax = maxOf(rotated.width, rotated.height)
                val finalBmp = if (curMax > maxDim) {
                    val ratio = maxDim.toFloat() / curMax.toFloat()
                    val tw = (rotated.width * ratio).toInt().coerceAtLeast(1)
                    val th = (rotated.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(rotated, tw, th, true).also {
                        if (it !== rotated) rotated.recycle()
                    }
                } else rotated

                FileOutputStream(destFile).use { out ->
                    finalBmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                finalBmp.recycle()
                return Uri.fromFile(destFile).toString()
            }
        }

        // Fallback: salin stream mentah jika decode bitmap gagal
        openImageStream(context, uriStr)?.use { input ->
            FileOutputStream(destFile).use { output -> input.copyTo(output) }
        } ?: return null
        Uri.fromFile(destFile).toString()
    }.getOrNull()
}

internal fun deleteLocalImageIfOwned(context: Context, uriString: String) {
    if (uriString.isBlank()) return
    runCatching {
        val mediaDir = File(context.filesDir, "media").absolutePath
        val uri = Uri.parse(uriString)
        val path = if (uri.scheme == "file") uri.path else if (uriString.startsWith("/")) uriString else null
        if (!path.isNullOrBlank() && path.startsWith(mediaDir)) {
            File(path).delete()
        }
    }
}

private fun decodeSampledBitmap(context: Context, uriString: String, maxDim: Int): Bitmap? {
    val cacheKey = "$uriString|$maxDim"
    BitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return it }

    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openImageStream(context, uriString)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sample = 1
        val largest = maxOf(origW, origH)
        while (largest / sample > maxDim * 2) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val raw = openImageStream(context, uriString)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val rotation = runCatching {
            openImageStream(context, uriString)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        val finalBmp = if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it !== raw) raw.recycle()
            }
        } else raw

        BitmapCache.put(cacheKey, finalBmp)
        finalBmp
    }.getOrNull()
}

@Composable
internal fun LocalUriImage(
    uri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxDim: Int = 512
) {
    val context = LocalContext.current
    var bitmap by remember(uri, maxDim) { mutableStateOf(BitmapCache.get("$uri|$maxDim")) }
    var loadFailed by remember(uri, maxDim) { mutableStateOf(false) }

    LaunchedEffect(uri, maxDim) {
        if (uri.isNotBlank() && bitmap == null) {
            val decoded = withContext(Dispatchers.IO) {
                decodeSampledBitmap(context, uri, maxDim)
            }
            bitmap = decoded
            loadFailed = decoded == null
        }
    }

    val current = bitmap
    if (current != null && !current.isRecycled) {
        Image(
            bitmap = current.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else if (loadFailed) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = modifier.fillMaxSize().background(SurfaceMuted)
        ) {
            Icon(AppIcons.Image, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(2.dp))
            Text("Unggah ulang", fontSize = 9.sp, color = Color(0xFF64748B))
        }
    } else {
        Box(modifier = modifier.fillMaxSize().background(SurfaceMuted))
    }
}
