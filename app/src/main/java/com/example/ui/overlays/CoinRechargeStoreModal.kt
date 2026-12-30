package com.example.ui.overlays

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.automirrored.filled.Send
import com.example.data.AvatarVisual
import com.example.data.CoinRechargeRepository
import com.example.data.GlobalPresenceRecord
import com.example.data.OFFICIAL_RECHARGE_PACKAGES
import com.example.data.OfficialResellerRecord
import com.example.data.PaymentConfigRecord
import com.example.data.RechargeOrderRecord
import com.example.data.RechargePackage
import com.example.data.RoomBackgroundThemeSpec
import com.example.data.UserFrameInventory
import com.example.data.UserProfile
import com.example.data.UserThemeInventory
import com.example.data.VipAvatarFrameSpec
import com.example.ui.components.OfficialSellerBadge
import com.example.ui.theme.ClubAmberGold
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline
import com.example.ui.theme.OutfitFontFamily
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CoinRechargeStoreModal(
    currentBalance: Int,
    paymentConfig: PaymentConfigRecord,
    myOrders: List<RechargeOrderRecord>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmitOrder: (RechargePackage, String, () -> Unit) -> Unit,
    onShowToast: (String) -> Unit,
    onExternalPaymentLaunching: () -> Unit = {},
    userNumericId: String = "",
    userAvatar: AvatarVisual = AvatarVisual("VM", Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFFF5C451)),
    userSvipLevel: Int = 0,
    equippedFrameId: String = "",
    activeRoomThemeId: String = "obsidian_gold_palace",
    frameInventory: UserFrameInventory = UserFrameInventory(),
    themeInventory: UserThemeInventory = UserThemeInventory(),
    canManageRoomTheme: Boolean = false,
    isBoutiqueBusy: Boolean = false,
    onPurchaseFrame: (VipAvatarFrameSpec, Boolean) -> Unit = { _, _ -> },
    onEquipFrame: (String) -> Unit = {},
    onPurchaseRoomTheme: (RoomBackgroundThemeSpec, Boolean) -> Unit = { _, _ -> },
    onApplyRoomTheme: (String) -> Unit = {},
    currentUid: String = "",
    isOfficialReseller: Boolean = false,
    resellerStock: Int = 0,
    canTransferDiamonds: Boolean = false,
    officialResellers: List<OfficialResellerRecord> = emptyList(),
    onlinePresence: Map<String, GlobalPresenceRecord> = emptyMap(),
    onOpenTransferModal: () -> Unit = {},
    onMessageSeller: (UserProfile, String) -> Unit = { _, _ -> }
) {
    val headerClipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Store, 1 = My Orders
    var selectedPackage by remember { mutableStateOf<RechargePackage?>(null) }
    var utrInput by remember { mutableStateOf("") }

    BackHandler {
        if (selectedPackage != null) {
            selectedPackage = null
            utrInput = ""
        } else {
            onDismiss()
        }
    }

    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val inrFmt = remember {
        NumberFormat.getIntegerInstance(
            Locale.Builder().setLanguage("en").setRegion("IN").build()
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8050712))
            .imePadding()
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF0E1222),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .fillMaxHeight(0.84f)
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(ClubGoldBright.copy(alpha = 0.85f), Color(0x66B45309), ClubAmberGold.copy(alpha = 0.65f))
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .testTag("coin_recharge_store_modal")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF3A2408), Color(0xFF1A161F), Color(0xFF0E1222))
                            )
                        )
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (selectedPackage != null) {
                                    IconButton(
                                        onClick = {
                                            selectedPackage = null
                                            utrInput = ""
                                        },
                                        modifier = Modifier.testTag("recharge_checkout_back_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back to packages",
                                            tint = ClubGoldBright
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(listOf(ClubGoldBright, Color(0xFFB45309)))
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = Color(0xFF1A1002),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = if (selectedPackage != null) "Complete Payment" else "Diamond Recharge Store",
                                        color = Color.White,
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Current Balance: ${numFmt.format(currentBalance)} Diamonds",
                                        color = ClubGoldBright,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("recharge_current_balance_label")
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("recharge_modal_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close Recharge Store",
                                    tint = Color(0xFFE2E8F0)
                                )
                            }
                        }

                        if (userNumericId.isNotBlank() || canTransferDiamonds || isOfficialReseller) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (userNumericId.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xAA161D33))
                                            .border(1.dp, ClubGoldBright.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            .clickable {
                                                headerClipboard.setText(AnnotatedString(userNumericId))
                                                onShowToast("Copied User ID: $userNumericId")
                                            }
                                            .testTag("recharge_copy_user_id_btn")
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "ID: $userNumericId",
                                            color = ClubGoldBright,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy User ID",
                                            tint = ClubGoldBright,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                if (isOfficialReseller) {
                                    OfficialSellerBadge(compact = true)
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                if (canTransferDiamonds) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                Brush.horizontalGradient(listOf(Color(0xFFD97706), ClubGoldBright))
                                            )
                                            .clickable { onOpenTransferModal() }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("coin_store_transfer_diamonds_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Open Reseller Recharge Terminal",
                                            tint = Color(0xFF0D0D12),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Stock: ${formatCompactDiamond(resellerStock)} • Recharge",
                                            color = Color(0xFF0D0D12),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Store / My Orders tabs (hidden during package checkout)
                if (selectedPackage == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF181D32))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val pendingCount = myOrders.count { it.status == "pending" }
                        RechargeTabPill(
                            label = "Store",
                            icon = Icons.Filled.ShoppingBag,
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            tag = "recharge_tab_store",
                            modifier = Modifier.weight(1f)
                        )
                        RechargeTabPill(
                            label = "Style",
                            icon = Icons.Filled.AutoAwesome,
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            tag = "recharge_tab_style_store",
                            modifier = Modifier.weight(1f)
                        )
                        RechargeTabPill(
                            label = if (pendingCount > 0) "Orders ($pendingCount)" else "Orders",
                            icon = Icons.Filled.ReceiptLong,
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            tag = "recharge_tab_orders",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Body
                val activePkg = selectedPackage
                if (activePkg != null) {
                    RechargeCheckoutView(
                        pkg = activePkg,
                        upiId = paymentConfig.upiId.ifBlank { CoinRechargeRepository.DEFAULT_UPI_ID },
                        merchantName = paymentConfig.merchantName.ifBlank { CoinRechargeRepository.DEFAULT_MERCHANT_NAME },
                        utrInput = utrInput,
                        isSubmitting = isSubmitting,
                        numFmt = numFmt,
                        inrFmt = inrFmt,
                        onUtrChange = { raw ->
                            utrInput = raw.filter { it.isDigit() }.take(12)
                        },
                        onSubmit = {
                            onSubmitOrder(activePkg, utrInput) {
                                utrInput = ""
                                selectedPackage = null
                                selectedTab = 1
                            }
                        },
                        onShowToast = onShowToast,
                        onExternalPaymentLaunching = onExternalPaymentLaunching,
                        modifier = Modifier.weight(1f)
                    )
                } else if (selectedTab == 0) {
                    RechargePackageGridView(
                        numFmt = numFmt,
                        inrFmt = inrFmt,
                        officialResellers = officialResellers,
                        onlinePresence = onlinePresence,
                        currentUid = currentUid,
                        userNumericId = userNumericId,
                        onMessageSeller = onMessageSeller,
                        onSelectPackage = { pkg ->
                            utrInput = ""
                            selectedPackage = pkg
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else if (selectedTab == 2) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        RoyalBoutiqueStorePanel(
                            userAvatar = userAvatar,
                            userSvipLevel = userSvipLevel,
                            currentDiamonds = currentBalance,
                            equippedFrameId = equippedFrameId,
                            activeRoomThemeId = activeRoomThemeId,
                            frameInventory = frameInventory,
                            themeInventory = themeInventory,
                            canManageRoomTheme = canManageRoomTheme,
                            isBusy = isBoutiqueBusy,
                            onPurchaseFrame = onPurchaseFrame,
                            onEquipFrame = onEquipFrame,
                            onPurchaseRoomTheme = onPurchaseRoomTheme,
                            onApplyRoomTheme = onApplyRoomTheme
                        )
                    }
                } else {
                    RechargeOrdersHistoryView(
                        orders = myOrders,
                        numFmt = numFmt,
                        inrFmt = inrFmt,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RechargeTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(Color(0xFFD97706), ClubGoldBright))
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .clickable { onClick() }
            .testTag(tag)
            .padding(horizontal = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color(0xFF1A1002) else Color(0xFFCBD5E1),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) Color(0xFF1A1002) else Color(0xFFCBD5E1),
            fontFamily = OutfitFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RechargePackageGridView(
    numFmt: NumberFormat,
    inrFmt: NumberFormat,
    officialResellers: List<OfficialResellerRecord>,
    onlinePresence: Map<String, GlobalPresenceRecord>,
    currentUid: String,
    userNumericId: String,
    onMessageSeller: (UserProfile, String) -> Unit,
    onSelectPackage: (RechargePackage) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (officialResellers.isNotEmpty()) {
            OfficialSellersDirectorySection(
                sellers = officialResellers,
                onlinePresence = onlinePresence,
                currentUid = currentUid,
                myNumericId = userNumericId,
                onMessageSeller = onMessageSeller
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        Text(
            text = "Choose an INR Diamond Package",
            color = Color(0xFFE2E8F0),
            fontFamily = OutfitFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold
        )

        OFFICIAL_RECHARGE_PACKAGES.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { pkg ->
                    RechargePackageCard(
                        pkg = pkg,
                        numFmt = numFmt,
                        inrFmt = inrFmt,
                        onClick = { onSelectPackage(pkg) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF161D33))
                .border(1.dp, ClubGoldBright.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = ClubGreenOnline,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Pay securely via Paytm Merchant UPI Dynamic QR or any UPI app (Paytm, PhonePe, GPay), then submit your 12-digit UTR for admin verification.",
                color = Color(0xFFCBD5E1),
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun RechargePackageCard(
    pkg: RechargePackage,
    numFmt: NumberFormat,
    inrFmt: NumberFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHighlighted = pkg.badge == "Popular" || pkg.badge == "Best Value" || pkg.bonusCoins > 0
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isHighlighted) {
                    Brush.verticalGradient(listOf(Color(0xFF2B2112), Color(0xFF171B2E)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF1A2038), Color(0xFF131729)))
                }
            )
            .border(
                width = if (isHighlighted) 1.5.dp else 1.dp,
                color = if (isHighlighted) ClubGoldBright.copy(alpha = 0.65f) else Color(0x33FFFFFF),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .testTag("recharge_pkg_${pkg.id}")
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (pkg.badge.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.horizontalGradient(listOf(ClubAmberGold, ClubGoldBright))
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = pkg.badge,
                    color = Color(0xFF1A1002),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        } else {
            Spacer(modifier = Modifier.height(17.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = numFmt.format(pkg.baseCoins),
            color = Color.White,
            fontFamily = OutfitFontFamily,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Text(
            text = if (pkg.shortLabel.isNotEmpty()) "💎 ${pkg.shortLabel} Diamonds" else "💎 Diamonds",
            color = if (isHighlighted) ClubGoldBright else Color(0xFFCBD5E1),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFFD97706), ClubGoldBright))
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "₹${CoinRechargeRepository.formatIndianNumber(pkg.amountInr)}",
                color = Color(0xFF1A1002),
                fontFamily = OutfitFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun RechargeCheckoutView(
    pkg: RechargePackage,
    upiId: String,
    merchantName: String,
    utrInput: String,
    isSubmitting: Boolean,
    numFmt: NumberFormat,
    inrFmt: NumberFormat,
    onUtrChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onShowToast: (String) -> Unit,
    onExternalPaymentLaunching: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val safeUpiId = upiId.trim().ifBlank { CoinRechargeRepository.DEFAULT_UPI_ID }
    val safeMerchantName = merchantName.trim().ifBlank { CoinRechargeRepository.DEFAULT_MERCHANT_NAME }
    val hasValidUpi = CoinRechargeRepository.isValidUpiId(safeUpiId)
    val upiUri = remember(safeUpiId, safeMerchantName, pkg.amountInr) {
        CoinRechargeRepository.buildUpiPaymentUri(
            upiId = safeUpiId,
            merchantName = safeMerchantName,
            amountInr = pkg.amountInr
        )
    }
    val isUtrValid = CoinRechargeRepository.isValidUtr(utrInput)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Order Summary Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF2B2010), Color(0xFF161C30)))
                )
                .border(1.dp, ClubGoldBright.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "PACKAGE SUMMARY",
                color = ClubGoldBright,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            val shortSuffix = if (pkg.shortLabel.isNotEmpty()) " (${pkg.shortLabel})" else ""
            SummaryLine("Diamonds", "${numFmt.format(pkg.baseCoins)} Diamonds$shortSuffix")
            if (pkg.bonusCoins > 0) {
                SummaryLine("Bonus Diamonds", "+${numFmt.format(pkg.bonusCoins)} Diamonds", valueColor = ClubGreenOnline)
            }
            SummaryLine("Total Credit", "${numFmt.format(pkg.totalCoins)} Diamonds", valueColor = ClubGoldBright, bold = true)
            SummaryLine("Payable Amount", "₹${inrFmt.format(pkg.amountInr)}", valueColor = Color.White, bold = true)
        }

        // Step 1: Dynamic Amount UPI QR + Direct UPI App Intent + Copyable UPI ID
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF161C30))
                .border(1.dp, Color(0x2AFFFFFF), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCode2,
                    contentDescription = null,
                    tint = ClubGoldBright,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Step 1 • Scan Dynamic QR or Pay via UPI App",
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!hasValidUpi) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF3A1D1D))
                        .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFFCA5A5),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Merchant UPI ID is not configured properly. Please contact the admin.",
                        color = Color(0xFFFECACA),
                        fontSize = 11.5.sp
                    )
                }
            } else {
                UpiQrCodeCard(
                    upiUri = upiUri,
                    merchantName = safeMerchantName,
                    upiId = safeUpiId,
                    amountInr = pkg.amountInr,
                    inrFmt = inrFmt
                )
            }

            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        onExternalPaymentLaunching()
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        onShowToast("No UPI app found. Scan the QR code or copy the UPI ID.")
                    } catch (_: Exception) {
                        onShowToast("Could not launch UPI app. Please scan the QR code or copy the UPI ID.")
                    }
                },
                enabled = hasValidUpi,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ClubGoldBright,
                    contentColor = Color(0xFF1A1002),
                    disabledContainerColor = Color(0xFF334155),
                    disabledContentColor = Color(0xFF94A3B8)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("recharge_pay_now_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pay ₹${inrFmt.format(pkg.amountInr)} via UPI App",
                    fontFamily = OutfitFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "Opens Paytm / PhonePe / GPay with exact amount pre-filled",
                color = Color(0xFF94A3B8),
                fontSize = 10.5.sp,
                textAlign = TextAlign.Center
            )

            // Copyable UPI ID Box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E1325))
                    .border(1.dp, ClubGoldBright.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MERCHANT UPI ID",
                        color = Color(0xFF94A3B8),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = safeUpiId,
                        color = ClubGoldBright,
                        fontFamily = OutfitFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("recharge_upi_id_text")
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(safeUpiId))
                        onShowToast("UPI ID copied: $safeUpiId")
                    },
                    enabled = hasValidUpi,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("recharge_copy_upi_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy UPI ID",
                        tint = if (hasValidUpi) ClubGoldBright else Color(0xFF64748B),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Copy UPI ID",
                        color = if (hasValidUpi) ClubGoldBright else Color(0xFF64748B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Step 2: 12-Digit UTR Proof Submission
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF161C30))
                .border(1.dp, Color(0x2AFFFFFF), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Step 2 • Enter 12-Digit UTR / Ref ID",
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = utrInput,
                onValueChange = onUtrChange,
                singleLine = true,
                label = { Text("12-digit UTR / Payment Reference ID", color = Color(0xFF94A3B8)) },
                placeholder = { Text("e.g. 412345678901", color = Color(0xFF64748B)) },
                supportingText = {
                    Text(
                        text = "${utrInput.length}/12 digits",
                        color = if (isUtrValid) ClubGreenOnline else Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = ClubGoldBright,
                    unfocusedBorderColor = Color(0x5594A3B8),
                    cursorColor = ClubGoldBright
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recharge_utr_input")
            )

            Button(
                onClick = onSubmit,
                enabled = isUtrValid && !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD97706),
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFF283048),
                    disabledContentColor = Color(0xFF64748B)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("recharge_submit_proof_btn")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (isSubmitting) "Submitting..." else "Submit Payment Proof",
                    fontFamily = OutfitFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    valueColor: Color = Color.White,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = Color(0xFFCBD5E1), fontSize = 12.5.sp)
        Text(
            text = value,
            color = valueColor,
            fontFamily = if (bold) OutfitFontFamily else null,
            fontSize = if (bold) 14.5.sp else 12.5.sp,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold
        )
    }
}

@Composable
internal fun UpiQrCodeCard(
    upiUri: String,
    merchantName: String,
    upiId: String,
    amountInr: Int,
    inrFmt: NumberFormat
) {
    val qrBitmap = remember(upiUri) {
        generateUpiQrBitmap(content = upiUri, sizePx = 560)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(2.dp, ClubGoldBright, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = merchantName,
            color = Color(0xFF0F172A),
            fontFamily = OutfitFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "Scan to pay exact amount • ₹${inrFmt.format(amountInr)}",
            color = Color(0xFF334155),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (qrBitmap != null) {
            Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = "UPI QR code for paying ₹$amountInr to $merchantName ($upiId)",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(204.dp)
                    .padding(4.dp)
                    .testTag("recharge_upi_qr_image")
            )
        } else {
            Box(
                modifier = Modifier
                    .size(204.dp)
                    .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "QR unavailable",
                    color = Color(0xFF64748B),
                    fontSize = 12.sp
                )
            }
        }

        Text(
            text = "Works offline with Paytm • PhonePe • GPay • BHIM",
            color = Color(0xFF475569),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

private fun generateUpiQrBitmap(content: String, sizePx: Int): Bitmap? {
    return runCatching {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
            }
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }.getOrNull()
}

@Composable
private fun RechargeOrdersHistoryView(
    orders: List<RechargeOrderRecord>,
    numFmt: NumberFormat,
    inrFmt: NumberFormat,
    modifier: Modifier = Modifier
) {
    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (orders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF151A2E))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No recharge orders yet",
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Orders you submit will appear here with live verification status.",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp
                    )
                }
            }
        } else {
            orders.forEach { order ->
                val (statusLabel, statusColor, statusIcon) = when (order.status) {
                    "approved" -> Triple("Approved", ClubGreenOnline, Icons.Filled.CheckCircle)
                    "rejected" -> Triple("Rejected", Color(0xFFF87171), Icons.Filled.WarningAmber)
                    else -> Triple("Pending", ClubGoldBright, Icons.Filled.HourglassTop)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF161C30))
                        .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val orderDiamonds = if (order.packageDiamonds > 0) order.packageDiamonds else order.packageCoins
                        Text(
                            text = "${numFmt.format(orderDiamonds)} Diamonds • ₹${inrFmt.format(order.amountINR)}",
                            color = Color.White,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(statusColor.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = statusLabel,
                                tint = statusColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = statusLabel,
                                color = statusColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Text(
                        text = "UTR: ${order.paymentRef}",
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (order.createdAtMs > 0L) {
                        Text(
                            text = timeFmt.format(Date(order.createdAtMs)),
                            color = Color(0xFF94A3B8),
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        }
    }
}
