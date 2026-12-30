package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.launch

/**
 * Shared zero-permission Room Cover DP picker modal used by both the top-left Room Header
 * (host/admin quick tap) and RoomDetailsBottomSheet settings.
 */
@Composable
fun ChangeRoomDpSheet(
    currentRoomAvatar: String,
    @DrawableRes fallbackResId: Int,
    roomTitle: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onPhotoPickerLaunching: () -> Unit,
    onSaveRoomAvatar: (String) -> Unit
) {
    BackHandler { if (!isSaving) onDismiss() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingDataUrl by remember { mutableStateOf<String?>(null) }
    var isCompressing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressing = true
            errorMsg = null
            scope.launch {
                val res = AvatarImageHelper.compressUriToSquareDataUrl(
                    context = context,
                    uri = uri,
                    targetSizePx = AvatarImageHelper.ROOM_DP_SIZE_PX,
                    maxDataUrlChars = AvatarImageHelper.MAX_ROOM_DP_DATA_URL_LEN
                )
                isCompressing = false
                res.onSuccess { dataUrl ->
                    pendingDataUrl = dataUrl
                }.onFailure { err ->
                    errorMsg = err.message ?: "Could not process selected cover image"
                }
            }
        }
    }

    val previewDataUrl = pendingDataUrl ?: currentRoomAvatar

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC040611))
            .clickable { if (!isSaving && !isCompressing) onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF10162A))
                .border(1.5.dp, ClubGoldBright.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .padding(20.dp)
                .testTag("change_room_dp_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Change Room DP",
                        color = ClubGoldBright,
                        fontFamily = OutfitFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "$roomTitle • 400×400 cover",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !isSaving && !isCompressing,
                    modifier = Modifier.testTag("change_room_dp_close_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(132.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(2.5.dp, ClubGoldBright.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
            ) {
                RoomCoverImage(
                    roomAvatar = previewDataUrl,
                    fallbackResId = fallbackResId,
                    contentDescription = "Room Cover DP preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (isCompressing || isSaving) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x88000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = ClubGoldBright,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    color = Color(0xFFFCA5A5),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    onPhotoPickerLaunching()
                    pickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isCompressing && !isSaving,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1F2A4A),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(1.dp, ClubGoldBright.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .testTag("pick_room_dp_gallery_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.PhotoLibrary,
                    contentDescription = null,
                    tint = ClubGoldBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (pendingDataUrl != null) "Choose Another Photo" else "Pick from Phone Gallery",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (currentRoomAvatar.isNotBlank() || pendingDataUrl != null) {
                    OutlinedButton(
                        onClick = {
                            onSaveRoomAvatar("")
                            onDismiss()
                        },
                        enabled = !isCompressing && !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reset_room_dp_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset", color = Color(0xFFE2E8F0), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
                Button(
                    onClick = {
                        pendingDataUrl?.let { url ->
                            onSaveRoomAvatar(url)
                            onDismiss()
                        }
                    },
                    enabled = pendingDataUrl != null && !isCompressing && !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ClubGoldBright,
                        contentColor = Color(0xFF1A1002),
                        disabledContainerColor = Color(0xFF334155),
                        disabledContentColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("save_room_dp_btn")
                ) {
                    Text(
                        text = if (isSaving) "Saving..." else "Save Room DP",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}
