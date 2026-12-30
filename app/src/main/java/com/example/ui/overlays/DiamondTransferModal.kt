package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LEDGER_TYPE_CUSTOMER_RECHARGE
import com.example.data.LEDGER_TYPE_STOCK_DEDUCT
import com.example.data.LEDGER_TYPE_STOCK_LOAD
import com.example.data.MAX_SINGLE_TRANSFER_DIAMONDS
import com.example.data.RESELLER_QUICK_AMOUNTS
import com.example.data.ResellerLedgerRecord
import com.example.data.ResellerLookupPreview
import com.example.ui.components.NobilityCrestBadge
import com.example.ui.components.OfficialSellerBadge
import com.example.ui.components.SvipAvatarFrame
import com.example.ui.components.SvipBadgePill
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline
import com.example.ui.theme.OutfitFontFamily
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TransferObsidian = Color(0xFF0D0D12)
private val TransferCard = Color(0xFF15151E)
private val TransferGold = Color(0xFFF5C451)
private val TransferGoldBorder = Color(0xFF5C4514)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiamondTransferModal(
    currentUid: String,
    resellerStockBalance: Int,
    personalBalance: Int,
    totalRechargesCompleted: Int,
    isAdmin: Boolean,
    verifiedRecipient: ResellerLookupPreview?,
    isLookingUp: Boolean,
    isTransferring: Boolean,
    lookupError: String?,
    lastReceipt: ResellerLedgerRecord?,
    ledgerHistory: List<ResellerLedgerRecord>,
    onLookupUser: (String) -> Unit,
    onClearRecipient: () -> Unit,
    onExecuteRecharge: (recipient: ResellerLookupPreview, amount: Int, note: String, isAdminMint: Boolean) -> Unit,
    onClearReceipt: () -> Unit,
    onDismiss: () -> Unit
) {
    var inspectedReceipt by remember { mutableStateOf<ResellerLedgerRecord?>(null) }

    BackHandler {
        if (inspectedReceipt != null) {
            inspectedReceipt = null
        } else {
            onDismiss()
        }
    }

    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Recharge Terminal, 1 = Ledger & Receipts
    var numericIdInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("Customer Recharge") }
    var isAdminMint by remember { mutableStateOf(false) }

    val parsedAmount = amountInput.filter { it.isDigit() }.toIntOrNull() ?: 0
    val hasEnoughStock = isAdminMint || parsedAmount <= resellerStockBalance
    val canSend = verifiedRecipient != null &&
        parsedAmount in 1..MAX_SINGLE_TRANSFER_DIAMONDS &&
        hasEnoughStock &&
        !isTransferring &&
        (isAdminMint || verifiedRecipient.uid != currentUid)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD905050A))
            .imePadding()
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = TransferObsidian,
            border = BorderStroke(1.5.dp, TransferGold.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 520.dp)
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .clickable(enabled = false) {}
                .testTag("diamond_transfer_modal")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header with Dedicated 2-Tier Stock Wallet Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF2B1F08), TransferObsidian)
                            )
                        )
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                Icon(
                                    imageVector = Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    tint = TransferGold,
                                    modifier = Modifier.size(21.dp)
                                )
                                Text(
                                    text = "Reseller Recharge Terminal",
                                    color = Color.White,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("transfer_modal_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close Reseller Terminal",
                                    tint = Color.White
                                )
                            }
                        }

                        // 2-Tier Wallet Split Card (Business Stock vs Personal Gifting)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF241B0A),
                                border = BorderStroke(1.2.dp, TransferGold.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .testTag("reseller_stock_wallet_card")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = "RESELLER STOCK",
                                        color = TransferGold,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp
                                    )
                                    Text(
                                        text = "${numFmt.format(resellerStockBalance)} 💎",
                                        color = Color.White,
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$totalRechargesCompleted customer recharges",
                                        color = Color(0xFFD6C291),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TransferCard,
                                border = BorderStroke(1.dp, Color(0xFF2B3249)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(
                                        text = "PERSONAL WALLET",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.4.sp
                                    )
                                    Text(
                                        text = "${formatCompactDiamond(personalBalance)} 💎",
                                        color = Color(0xFFE2E8F0),
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Separate from stock",
                                        color = Color(0xFF64748B),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Tabs: Recharge Customer | History & Receipts
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TransferCard)
                        .border(1.dp, TransferGoldBorder, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TransferTabButton(
                        label = "Recharge",
                        icon = Icons.Rounded.Send,
                        selected = activeTab == 0,
                        tag = "transfer_tab_send",
                        onClick = { activeTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    TransferTabButton(
                        label = "History (${ledgerHistory.size})",
                        icon = Icons.Rounded.History,
                        selected = activeTab == 1,
                        tag = "transfer_tab_history",
                        onClick = { activeTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (activeTab == 0) {
                    val receipt = lastReceipt
                    if (receipt != null) {
                        ResellerReceiptCard(
                            receipt = receipt,
                            numFmt = numFmt,
                            onNewRecharge = {
                                onClearReceipt()
                                onClearRecipient()
                                numericIdInput = ""
                                amountInput = ""
                                noteInput = "Customer Recharge"
                            },
                            onViewHistory = {
                                onClearReceipt()
                                activeTab = 1
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "STEP 1 • VERIFY CUSTOMER 7-DIGIT ID",
                                color = TransferGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = numericIdInput,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(7)
                                        numericIdInput = digits
                                        if (verifiedRecipient != null && verifiedRecipient.numericId != digits) {
                                            onClearRecipient()
                                        }
                                    },
                                    label = { Text("Customer 7-Digit ID", color = Color(0xFF94A3B8), fontSize = 12.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = TransferGold,
                                        unfocusedBorderColor = TransferGoldBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("transfer_numeric_id_input")
                                )

                                Button(
                                    onClick = { onLookupUser(numericIdInput) },
                                    enabled = numericIdInput.length == 7 && !isLookingUp,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TransferGold,
                                        contentColor = TransferObsidian
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("transfer_verify_user_btn")
                                ) {
                                    if (isLookingUp) {
                                        CircularProgressIndicator(
                                            color = TransferObsidian,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = "Verify ID",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Verify ID", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                    }
                                }
                            }

                            if (!lookupError.isNullOrBlank()) {
                                Text(
                                    text = lookupError,
                                    color = Color(0xFFF87171),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (verifiedRecipient != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF0E1B16),
                                    border = BorderStroke(1.2.dp, ClubGreenOnline.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("transfer_verified_preview_card")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SvipAvatarFrame(
                                            avatar = verifiedRecipient.toAvatarVisual(),
                                            svipLevel = verifiedRecipient.svipLevel,
                                            size = 48.dp
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = verifiedRecipient.nickname,
                                                    color = Color.White,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.Verified,
                                                    contentDescription = "Verified Customer",
                                                    tint = ClubGreenOnline,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = "ID: ${verifiedRecipient.numericId}",
                                                color = TransferGold,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (verifiedRecipient.isOfficialReseller) {
                                                    OfficialSellerBadge(compact = true)
                                                }
                                                if (verifiedRecipient.svipLevel > 0) {
                                                    SvipBadgePill(level = verifiedRecipient.svipLevel, compact = true)
                                                }
                                                if (verifiedRecipient.nobilityRank > 0) {
                                                    NobilityCrestBadge(rankIndex = verifiedRecipient.nobilityRank, compact = true)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "STEP 2 • RECHARGE PACK & NOTE",
                                color = TransferGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )

                            if (isAdmin) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF1D170B),
                                    border = BorderStroke(1.dp, TransferGoldBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Super Admin Direct Mint",
                                                color = ClubGoldBright,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = if (isAdminMint) "Credits customer directly without deducting stock"
                                                else "Deducts from your Reseller Stock balance",
                                                color = Color(0xFFCBD5E1),
                                                fontSize = 10.5.sp
                                            )
                                        }
                                        Switch(
                                            checked = isAdminMint,
                                            onCheckedChange = { isAdminMint = it },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = TransferObsidian,
                                                checkedTrackColor = TransferGold
                                            ),
                                            modifier = Modifier.testTag("transfer_admin_mint_switch")
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = { raw ->
                                    amountInput = raw.filter { it.isDigit() }.take(8)
                                },
                                label = { Text("Recharge Amount (Max 10M)", color = Color(0xFF94A3B8), fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = TransferGold,
                                    unfocusedBorderColor = TransferGoldBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("transfer_amount_input")
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RESELLER_QUICK_AMOUNTS.forEach { preset ->
                                    val selected = parsedAmount == preset
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) TransferGold else TransferCard)
                                            .border(
                                                1.dp,
                                                if (selected) Color.White.copy(alpha = 0.7f) else TransferGoldBorder,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { amountInput = preset.toString() }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("transfer_preset_$preset"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = formatCompactDiamond(preset),
                                            color = if (selected) TransferObsidian else TransferGold,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }

                            if (parsedAmount > 0 && !hasEnoughStock) {
                                Text(
                                    text = "Insufficient Reseller Stock (${numFmt.format(resellerStockBalance)} available). Ask Super Admin to load stock.",
                                    color = Color(0xFFF87171),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (verifiedRecipient != null && !isAdminMint && verifiedRecipient.uid == currentUid) {
                                Text(
                                    text = "Enter a customer's 7-digit ID (cannot recharge yourself from business stock).",
                                    color = Color(0xFFFBBF24),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            OutlinedTextField(
                                value = noteInput,
                                onValueChange = { if (it.length <= 80) noteInput = it },
                                label = { Text("Note (optional, e.g. UPI Paid)", color = Color(0xFF94A3B8), fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = TransferGold,
                                    unfocusedBorderColor = TransferGoldBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("transfer_note_input")
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = {
                                    verifiedRecipient?.let { target ->
                                        onExecuteRecharge(target, parsedAmount, noteInput, isAdminMint)
                                    }
                                },
                                enabled = canSend,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TransferGold,
                                    contentColor = TransferObsidian,
                                    disabledContainerColor = Color(0xFF2B271D),
                                    disabledContentColor = Color(0xFF7D7461)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("transfer_confirm_send_btn")
                            ) {
                                if (isTransferring) {
                                    CircularProgressIndicator(
                                        color = TransferObsidian,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Diamond,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val actionText = if (isAdminMint) "Mint & Credit" else "Recharge"
                                    Text(
                                        text = if (parsedAmount > 0) "$actionText ${numFmt.format(parsedAmount)} Diamonds"
                                        else "$actionText Customer",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    ResellerLedgerHistoryView(
                        currentUid = currentUid,
                        ledger = ledgerHistory,
                        numFmt = numFmt,
                        onSelectReceipt = { inspectedReceipt = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Full Receipt Inspection Dialog
        val viewing = inspectedReceipt
        if (viewing != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD9030307))
                    .clickable { inspectedReceipt = null },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TransferObsidian,
                    border = BorderStroke(1.5.dp, TransferGold),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .widthIn(max = 440.dp)
                        .clickable(enabled = false) {}
                ) {
                    ResellerReceiptCard(
                        receipt = viewing,
                        numFmt = numFmt,
                        primaryButtonText = "Close Receipt",
                        onNewRecharge = { inspectedReceipt = null },
                        onViewHistory = null
                    )
                }
            }
        }
    }
}

@Composable
private fun TransferTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(Color(0xFFD97706), TransferGold))
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable { onClick() }
            .testTag(tag)
            .padding(horizontal = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) TransferObsidian else Color(0xFFCBD5E1),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) TransferObsidian else Color(0xFFCBD5E1),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ResellerReceiptCard(
    receipt: ResellerLedgerRecord,
    numFmt: NumberFormat,
    primaryButtonText: String = "New Customer Recharge",
    onNewRecharge: () -> Unit,
    onViewHistory: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.US) }
    val title = when (receipt.type) {
        LEDGER_TYPE_STOCK_LOAD -> "Reseller Stock Loaded"
        LEDGER_TYPE_STOCK_DEDUCT -> "Reseller Stock Deducted"
        else -> if (receipt.isAdminMint) "Direct Mint Successful!" else "Customer Recharged!"
    }
    val accent = if (receipt.type == LEDGER_TYPE_STOCK_DEDUCT) Color(0xFFF87171) else TransferGold

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (receipt.type == LEDGER_TYPE_STOCK_DEDUCT) Icons.Rounded.RemoveCircleOutline else Icons.Rounded.CheckCircle,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(34.dp)
            )
        }

        Text(
            text = title,
            color = accent,
            fontFamily = OutfitFontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.testTag("transfer_receipt_success_title")
        )

        Text(
            text = "${if (receipt.type == LEDGER_TYPE_STOCK_DEDUCT) "-" else "+"}${numFmt.format(receipt.amount)} Diamonds",
            color = Color.White,
            fontSize = 23.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = TransferCard,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReceiptRow("Type", receipt.type.replace("_", " "))
                ReceiptRow("From", receipt.fromName + if (receipt.isAdminMint && receipt.type == LEDGER_TYPE_CUSTOMER_RECHARGE) " (Direct Mint)" else "")
                ReceiptRow("To", receipt.toName)
                if (receipt.toNumericId.isNotBlank()) ReceiptRow("To ID", receipt.toNumericId)
                if (receipt.type == LEDGER_TYPE_CUSTOMER_RECHARGE && !receipt.isAdminMint) {
                    ReceiptRow("Remaining Stock", "${numFmt.format(receipt.senderNewStock)} 💎")
                }
                if (receipt.type != LEDGER_TYPE_CUSTOMER_RECHARGE) {
                    ReceiptRow("New Stock Balance", "${numFmt.format(receipt.targetNewStock)} 💎")
                }
                if (receipt.note.isNotBlank()) ReceiptRow("Note", receipt.note)
                ReceiptRow("Receipt ID", receipt.txId)
                ReceiptRow("Time", dateFmt.format(Date(receipt.timestampMs)))
            }
        }

        Button(
            onClick = onNewRecharge,
            colors = ButtonDefaults.buttonColors(containerColor = TransferGold, contentColor = TransferObsidian),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("transfer_new_btn")
        ) {
            Text(primaryButtonText, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }

        if (onViewHistory != null) {
            OutlinedButton(
                onClick = onViewHistory,
                border = BorderStroke(1.dp, TransferGold.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("transfer_view_history_btn")
            ) {
                Text("View Ledger History", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color(0xFF94A3B8), fontSize = 12.sp)
        Text(
            text = value,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun ResellerLedgerHistoryView(
    currentUid: String,
    ledger: List<ResellerLedgerRecord>,
    numFmt: NumberFormat,
    onSelectReceipt: (ResellerLedgerRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0 = All, 1 = Recharges, 2 = Stock

    val filtered = remember(ledger, searchQuery, filterMode) {
        val q = searchQuery.trim().lowercase()
        ledger.filter { rec ->
            val matchesFilter = when (filterMode) {
                1 -> rec.type == LEDGER_TYPE_CUSTOMER_RECHARGE
                2 -> rec.type == LEDGER_TYPE_STOCK_LOAD || rec.type == LEDGER_TYPE_STOCK_DEDUCT
                else -> true
            }
            val matchesSearch = q.isEmpty() ||
                rec.toNumericId.contains(q) ||
                rec.toName.lowercase().contains(q) ||
                rec.fromName.lowercase().contains(q) ||
                rec.txId.lowercase().contains(q) ||
                rec.note.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search 7-digit ID, name, or receipt ID...", color = Color(0xFF64748B), fontSize = 12.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = TransferGold,
                    modifier = Modifier.size(18.dp)
                )
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = TransferGold,
                unfocusedBorderColor = TransferGoldBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ledger_search_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0 to "All", 1 to "Recharges", 2 to "Stock").forEach { (idx, label) ->
                val selected = filterMode == idx
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) TransferGold else TransferCard)
                        .border(1.dp, if (selected) TransferGold else TransferGoldBorder, RoundedCornerShape(10.dp))
                        .clickable { filterMode = idx }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("ledger_filter_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) TransferObsidian else Color(0xFFE2E8F0),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (ledger.isEmpty()) "No ledger entries yet" else "No matching receipts",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any future receipt row to inspect full details.",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.txId }) { rec ->
                    val (accent, sign, badgeLabel, isOut) = when (rec.type) {
                        LEDGER_TYPE_STOCK_LOAD -> LedgerStyle(ClubGreenOnline, "+", "STOCK LOAD", false)
                        LEDGER_TYPE_STOCK_DEDUCT -> LedgerStyle(Color(0xFFF87171), "-", "DEDUCTED", true)
                        else -> {
                            val outgoing = rec.fromUid == currentUid && !rec.isAdminMint
                            when {
                                rec.isAdminMint -> LedgerStyle(TransferGold, "MINT ", "DIRECT MINT", true)
                                outgoing -> LedgerStyle(Color(0xFFFBBF24), "-", "RECHARGE", true)
                                else -> LedgerStyle(ClubGreenOnline, "+", "RECEIVED", false)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TransferCard,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectReceipt(rec) }
                            .testTag("ledger_row_${rec.txId}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isOut) Icons.Rounded.ArrowOutward else Icons.Rounded.SouthWest,
                                    contentDescription = badgeLabel,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isOut) {
                                        "${rec.toName}${if (rec.toNumericId.isNotBlank()) " (${rec.toNumericId})" else ""}"
                                    } else {
                                        "From ${rec.fromName}"
                                    },
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(badgeLabel)
                                        append(" • ")
                                        append(dateFmt.format(Date(rec.timestampMs)))
                                        if (rec.note.isNotBlank()) append(" • ${rec.note}")
                                    },
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "$sign${numFmt.format(rec.amount)}",
                                color = accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class LedgerStyle(
    val accent: Color,
    val sign: String,
    val label: String,
    val isOutgoing: Boolean
)

internal fun formatCompactDiamond(value: Int): String = when {
    value >= 1_000_000 -> {
        val m = value / 1_000_000
        val rem = (value % 1_000_000) / 100_000
        if (rem > 0) "${m}.${rem}M" else "${m}M"
    }
    value >= 1_000 -> {
        val k = value / 1_000
        val rem = (value % 1_000) / 100
        if (rem > 0) "${k}.${rem}K" else "${k}K"
    }
    else -> value.toString()
}
