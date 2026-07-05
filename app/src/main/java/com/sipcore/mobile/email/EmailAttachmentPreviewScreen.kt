package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import android.view.ViewGroup
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
fun EmailAttachmentPreviewScreen(
    attachment: MailAttachmentDto?,
    progress: Int,
    localUri: String?,
    errorMessage: String,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    onDownload: (MailAttachmentDto) -> Unit,
    onOpenWith: (MailAttachmentDto) -> Unit,
    onShare: (MailAttachmentDto) -> Unit
) {
    if (attachment == null) {
        onBack()
        return
    }

    val type = attachment.contentType.lowercase()
    val isImage = type.startsWith("image/")
    val isPdf = type == "application/pdf"
    val isVideo = type.startsWith("video/")
    val isAudio = type.startsWith("audio/")
    val isOffice =
        type.contains("word") ||
                type.contains("excel") ||
                type.contains("spreadsheet") ||
                type.contains("presentation") ||
                type.contains("powerpoint")

    val icon: ImageVector =
        when {
            isImage -> Icons.Default.Image
            isPdf -> Icons.Default.PictureAsPdf
            isVideo -> Icons.Default.Movie
            isAudio -> Icons.Default.Audiotrack
            isOffice -> Icons.Default.Description
            else -> Icons.Default.AttachFile
        }

    val previewTitle =
        when {
            isImage -> "Image Attachment"
            isPdf -> "PDF Document"
            isVideo -> "Video Attachment"
            isAudio -> "Audio Attachment"
            isOffice -> "Office Document"
            else -> "File Attachment"
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        EmailHeader(
            title = "Attachment",
            subtitle = attachment.fileName.ifBlank { "Mail attachment" },
            onBack = onBack,
            onOpenDrawer = onOpenDrawer,
            onRefresh = {},
            showRefresh = false
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary,
                    modifier = Modifier.size(72.dp)
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = previewTitle,
                    color = SIPCoreColors.DarkBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = attachment.fileName.ifBlank { "Attachment" },
                    color = SIPCoreColors.DarkBlue,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "${attachment.contentType.ifBlank { "Unknown type" }} • ${formatAttachmentSize(attachment.sizeBytes)}",
                    color = SIPCoreColors.TextSecondary,
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(18.dp))

                AttachmentPreviewHint(
                    isImage = isImage,
                    isPdf = isPdf,
                    isVideo = isVideo,
                    isAudio = isAudio,
                    isOffice = isOffice,
                    localUri = localUri
                )

                if (isImage && localUri != null) {
                    Spacer(Modifier.height(16.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F7FB))
                    ) {
                        AsyncImage(
                            model = localUri,
                            contentDescription = attachment.fileName,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                if ((isVideo || isAudio) && localUri != null) {
                    Spacer(Modifier.height(16.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F7FB))
                    ) {
                        MediaAttachmentPlayer(
                            localUri = localUri,
                            isVideo = isVideo
                        )
                    }
                }

                if (progress in 1..99) {
                    Spacer(Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("$progress%", color = SIPCoreColors.TextSecondary)
                }

                if (localUri != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Ready to open",
                        color = Color(0xFF2E7D32),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (errorMessage.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(errorMessage, color = SIPCoreColors.Danger)
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { onDownload(attachment) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Download / Save")
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { onOpenWith(attachment) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            isImage -> "Open Image"
                            isPdf -> "Open PDF"
                            isVideo -> "Play Video"
                            isAudio -> "Play Audio"
                            isOffice -> "Open Document"
                            else -> "Open with"
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { onShare(attachment) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Share")
                }
            }
        }
    }
}

@Composable
private fun AttachmentPreviewHint(
    isImage: Boolean,
    isPdf: Boolean,
    isVideo: Boolean,
    isAudio: Boolean,
    isOffice: Boolean,
    localUri: String?
) {
    val message =
        when {
            localUri == null -> "Downloading attachment preview..."
            isImage -> "Image file is ready. Tap Open Image to preview."
            isPdf -> "PDF file is ready. Tap Open PDF to preview."
            isVideo -> "Video file is ready. Tap Play Video."
            isAudio -> "Audio file is ready. Tap Play Audio."
            isOffice -> "Office document is ready. Tap Open Document."
            else -> "File is ready. Tap Open with."
        }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F7FB))
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(14.dp),
            color = SIPCoreColors.TextSecondary,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun MediaAttachmentPlayer(
    localUri: String,
    isVideo: Boolean
) {
    val context = LocalContext.current

    val player = remember(localUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(localUri))
            prepare()
        }
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isVideo) 320.dp else 96.dp),
        factory = {
            PlayerView(it).apply {
                this.player = player
                useController = true
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        }
    )
}

private fun formatAttachmentSize(bytes: Long): String {
    if (bytes <= 0) return "Unknown size"

    val kb = bytes / 1024.0
    val mb = kb / 1024.0

    return if (mb >= 1) {
        "%.2f MB".format(mb)
    } else {
        "%.1f KB".format(kb)
    }
}