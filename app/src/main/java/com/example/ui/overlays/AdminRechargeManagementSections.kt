package com.example.ui.overlays

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CoinRechargeRepository
import com.example.data.OFFICIAL_NOBILITY_RANKS
import com.example.data.OFFICIAL_RECHARGE_PACKAGES
import com.example.data.OFFICIAL_SVIP_TIERS
import com.example.data.OfficialResellerRecord
import com.example.data.PaymentConfigRecord
import com.example.data.RechargeOrderRecord
import com.example.data.ResellerLookupPreview
import com.example.data.ResellerStockStats
import com.example.data.SvipOrderRecord
import com.example.data.nobilityRankNameForIndex
import com.example.ui.components.NobilityCrestBadge
import com.example.ui.components.SvipBadgePill
import com.example.ui.theme.ClubBluePrimary
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.StageBorderGlass
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.runtime.mutableIntStateOf
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AdminRechargeManagementSections(
    paymentConfig: PaymentConfigRecord,
    pendingOrders: List<RechargeOrderRecord>,
    isBusy: Boolean,
    onSavePaymentConfig: (
        universalUrl: String,
        pack100Url: String,
        pack250Url: String,
        pack500Url: String,
        pack1000Url: String,
        pack5000Url: String,
        pack10000Url: String
    ) -> Unit,
    onApproveOrder: (String) -> Unit,
    onRejectOrder: (String) -> Unit,
    onDirectSellerTopUp: (String, Int, () -> Unit) -> Unit,
    onSaveUpiConfig: (upiId: String, merchantName: String) -> Unit = { _, _ -> },
    onShowToast: (String) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    var showUpiSettings by remember { mutableStateOf(true) }
    var showLinkSettings by remember { mutableStateOf(false) }
    var showPackageOverrides by remember { mutableStateOf(false) }
    var showOrdersQueue by remember { mutableStateOf(true) }
    var showSellerTopUp by remember { mutableStateOf(false) }

    var upiIdDraft by remember(paymentConfig.upiId) {
        mutableStateOf(paymentConfig.upiId.ifBlank { CoinRechargeRepository.DEFAULT_UPI_ID })
    }
    var merchantNameDraft by remember(paymentConfig.merchantName) {
        mutableStateOf(paymentConfig.merchantName.ifBlank { CoinRechargeRepository.DEFAULT_MERCHANT_NAME })
    }

    var universalUrl by remember(paymentConfig.defaultLink, paymentConfig.universalPaymentUrl) {
        mutableStateOf(
            paymentConfig.defaultLink.ifBlank {
                paymentConfig.universalPaymentUrl.ifBlank { CoinRechargeRepository.DEFAULT_PAYU_LINK }
            }
        )
    }
    var pack100Url by remember(paymentConfig.pack100Url) { mutableStateOf(paymentConfig.pack100Url) }
    var pack250Url by remember(paymentConfig.pack250Url) { mutableStateOf(paymentConfig.pack250Url) }
    var pack500Url by remember(paymentConfig.pack500Url) { mutableStateOf(paymentConfig.pack500Url) }
    var pack1000Url by remember(paymentConfig.pack1000Url) { mutableStateOf(paymentConfig.pack1000Url) }
    var pack5000Url by remember(paymentConfig.pack5000Url) { mutableStateOf(paymentConfig.pack5000Url) }
    var pack10000Url by remember(paymentConfig.pack10000Url) { mutableStateOf(paymentConfig.pack10000Url) }

    var sellerTargetUid by remember { mutableStateOf("") }
    var sellerCoinAmount by remember { mutableStateOf("") }

    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val inrFmt = remember {
        NumberFormat.getIntegerInstance(
            Locale.Builder().setLanguage("en").setRegion("IN").build()
        )
    }

    val isUpiValid = CoinRechargeRepository.isValidUpiId(upiIdDraft)
    val isMerchantNameValid = merchantNameDraft.trim().isNotEmpty()

    val allUrlsValid = listOf(
        universalUrl, pack100Url, pack250Url, pack500Url,
        pack1000Url, pack5000Url, pack10000Url
    ).all { CoinRechargeRepository.isOptionalHttpsPaymentUrl(it) }

    // 0. Admin: Paytm Merchant UPI Settings
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1E1A2E))
            .border(1.dp, ClubGoldBright.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showUpiSettings = !showUpiSettings }
                .testTag("admin_upi_settings_toggle")
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = ClubGoldBright, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Merchant UPI Settings (Admin)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Live Dynamic QR • ${paymentConfig.upiId}", color = Color(0xFFCBD5E1), fontSize = 11.sp)
            }
            Icon(
                imageVector = if (showUpiSettings) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = ClubGoldBright
            )
        }

        AnimatedVisibility(visible = showUpiSettings) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = upiIdDraft,
                    onValueChange = { upiIdDraft = it.trim() },
                    singleLine = true,
                    label = { Text("Merchant UPI ID", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                    placeholder = { Text(CoinRechargeRepository.DEFAULT_UPI_ID, color = Color(0xFF64748B), fontSize = 11.sp) },
                    isError = !isUpiValid,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = ClubGoldBright,
                        unfocusedBorderColor = StageBorderGlass,
                        errorBorderColor = Color(0xFFEF4444)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_upi_id_input")
                )

                OutlinedTextField(
                    value = merchantNameDraft,
                    onValueChange = { merchantNameDraft = it.take(60) },
                    singleLine = true,
                    label = { Text("Merchant Payee Name", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                    placeholder = { Text(CoinRechargeRepository.DEFAULT_MERCHANT_NAME, color = Color(0xFF64748B), fontSize = 11.sp) },
                    isError = !isMerchantNameValid,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = ClubGoldBright,
                        unfocusedBorderColor = StageBorderGlass,
                        errorBorderColor = Color(0xFFEF4444)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_merchant_name_input")
                )

                if (!isUpiValid) {
                    Text(
                        text = "Enter a valid UPI ID (e.g. paytm.s27wxi1@pty)",
                        color = Color(0xFFFCA5A5),
                        fontSize = 11.sp
                    )
                }

                Button(
                    onClick = { onSaveUpiConfig(upiIdDraft, merchantNameDraft) },
                    enabled = isUpiValid && isMerchantNameValid && !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClubGoldBright, contentColor = Color(0xFF1A1002)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_save_upi_btn")
                ) {
                    Text("Save Merchant UPI Settings", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    // 1. Admin: Legacy Payment Link Settings (Optional Fallback)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1E1A2E))
            .border(1.dp, ClubGoldBright.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showLinkSettings = !showLinkSettings }
                .testTag("admin_payment_links_toggle")
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Link, contentDescription = null, tint = ClubGoldBright, modifier = Modifier.size(21.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Payment Link Settings (Admin)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Configure live HTTPS checkout links", color = Color(0xFFCBD5E1), fontSize = 11.sp)
            }
            Icon(
                imageVector = if (showLinkSettings) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = ClubGoldBright
            )
        }

        AnimatedVisibility(visible = showLinkSettings) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminUrlField(
                    label = "Universal Payment Link (https://)",
                    value = universalUrl,
                    onValueChange = { universalUrl = it },
                    tag = "admin_universal_url_input"
                )

                Text(
                    text = if (showPackageOverrides) "Hide per-package link overrides ▲" else "Show per-package link overrides ▼",
                    color = ClubGoldBright,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { showPackageOverrides = !showPackageOverrides }
                        .padding(vertical = 4.dp)
                )

                AnimatedVisibility(visible = showPackageOverrides) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminUrlField("100 Coins (₹180) URL", pack100Url, { pack100Url = it }, "admin_pack100_url")
                        AdminUrlField("250 Coins (₹440) URL", pack250Url, { pack250Url = it }, "admin_pack250_url")
                        AdminUrlField("500 Coins (₹875) URL", pack500Url, { pack500Url = it }, "admin_pack500_url")
                        AdminUrlField("1,000 Coins (₹1,700) URL", pack1000Url, { pack1000Url = it }, "admin_pack1000_url")
                        AdminUrlField("5,000 Coins (₹8,200) URL", pack5000Url, { pack5000Url = it }, "admin_pack5000_url")
                        AdminUrlField("10,000 Coins (₹16,000) URL", pack10000Url, { pack10000Url = it }, "admin_pack10000_url")
                    }
                }

                if (!allUrlsValid) {
                    Text(
                        text = "Every non-empty URL must begin with https://",
                        color = Color(0xFFFCA5A5),
                        fontSize = 11.sp
                    )
                }

                Button(
                    onClick = {
                        onSavePaymentConfig(
                            universalUrl, pack100Url, pack250Url, pack500Url,
                            pack1000Url, pack5000Url, pack10000Url
                        )
                    },
                    enabled = allUrlsValid && !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClubGoldBright, contentColor = Color(0xFF1A1002)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_save_payment_links_btn")
                ) {
                    Text("Save Payment Links", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    // 2. Admin: Recharge Orders Queue
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1A2036))
            .border(1.dp, ClubGoldBright.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showOrdersQueue = !showOrdersQueue }
                .testTag("admin_orders_queue_toggle")
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = ClubGoldBright, modifier = Modifier.size(21.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Recharge Orders Queue (${pendingOrders.size})",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text("Verify UTR & approve or reject orders", color = Color(0xFFCBD5E1), fontSize = 11.sp)
            }
            Icon(
                imageVector = if (showOrdersQueue) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = ClubGoldBright
            )
        }

        AnimatedVisibility(visible = showOrdersQueue) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (pendingOrders.isEmpty()) {
                    Text(
                        text = "No pending recharge orders right now.",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    pendingOrders.forEach { order ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF12172A))
                                .border(1.dp, StageBorderGlass, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val orderDiamonds = if (order.packageDiamonds > 0) order.packageDiamonds else order.packageCoins
                            Text(
                                text = "${order.username} • ${numFmt.format(orderDiamonds)} Diamonds (₹${inrFmt.format(order.amountINR)})",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                            if (order.userNumericId.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF1D2540))
                                        .border(1.dp, ClubGoldBright.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        .padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                                ) {
                                    Text(
                                        text = "User ID: ${order.userNumericId}",
                                        color = ClubGoldBright,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(order.userNumericId))
                                            onShowToast("Copied User ID: ${order.userNumericId}")
                                        },
                                        modifier = Modifier.testTag("admin_copy_order_uid_${order.orderId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy User ID",
                                            tint = ClubGoldBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            if (order.userEmail.isNotBlank()) {
                                Text(
                                    text = "Email: ${order.userEmail}",
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = "Auth UID: ${order.authUid.ifBlank { order.uid }}",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "UTR: ${order.paymentRef}",
                                color = ClubGoldBright,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onApproveOrder(order.orderId) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ClubGreenOnline, contentColor = Color(0xFF052E16)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_approve_${order.orderId}")
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Approve", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                                }
                                Button(
                                    onClick = { onRejectOrder(order.orderId) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F1D1D), contentColor = Color.White),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_reject_${order.orderId}")
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reject", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 3. Admin: Direct Seller Top-Up
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1A2036))
            .border(1.dp, ClubGoldBright.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showSellerTopUp = !showSellerTopUp }
                .testTag("admin_seller_topup_toggle")
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Payments, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(21.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Direct Seller Top-Up (Admin)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Credit diamonds by 7-Digit User ID, Email, or UID", color = Color(0xFFCBD5E1), fontSize = 11.sp)
            }
            Icon(
                imageVector = if (showSellerTopUp) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = ClubGoldBright
            )
        }

        AnimatedVisibility(visible = showSellerTopUp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = sellerTargetUid,
                    onValueChange = { sellerTargetUid = it.trim() },
                    singleLine = true,
                    label = { Text("7-Digit User ID, Email, or Auth UID", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                    placeholder = { Text("e.g. 5048291 or user@gmail.com", color = Color(0xFF64748B), fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = ClubGoldBright,
                        unfocusedBorderColor = StageBorderGlass
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_seller_uid_input")
                )

                OutlinedTextField(
                    value = sellerCoinAmount,
                    onValueChange = { raw -> sellerCoinAmount = raw.filter { it.isDigit() }.take(9) },
                    singleLine = true,
                    label = { Text("Diamond Amount to Credit", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = ClubGoldBright,
                        unfocusedBorderColor = StageBorderGlass
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_seller_amount_input")
                )

                val parsedAmount = sellerCoinAmount.toIntOrNull() ?: 0
                Button(
                    onClick = {
                        onDirectSellerTopUp(sellerTargetUid, parsedAmount) {
                            sellerTargetUid = ""
                            sellerCoinAmount = ""
                        }
                    },
                    enabled = sellerTargetUid.isNotBlank() && parsedAmount > 0 && !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClubBluePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_seller_credit_btn")
                ) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Credit Diamonds Directly", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun AdminUrlField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label, color = Color(0xFF94A3B8), fontSize = 11.sp) },
        placeholder = { Text("https://...", color = Color(0xFF64748B), fontSize = 11.sp) },
        isError = !CoinRechargeRepository.isOptionalHttpsPaymentUrl(value),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = ClubGoldBright,
            unfocusedBorderColor = StageBorderGlass,
            errorBorderColor = Color(0xFFEF4444)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

@Composable
fun AdminPanelModal(
    paymentConfig: PaymentConfigRecord,
    pendingOrders: List<RechargeOrderRecord>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSavePaymentConfig: (
        universalUrl: String,
        pack100Url: String,
        pack250Url: String,
        pack500Url: String,
        pack1000Url: String,
        pack5000Url: String,
        pack10000Url: String
    ) -> Unit,
    onApproveOrder: (String) -> Unit,
    onRejectOrder: (String) -> Unit,
    onDirectSellerTopUp: (String, Int, () -> Unit) -> Unit,
    onSaveUpiConfig: (upiId: String, merchantName: String) -> Unit = { _, _ -> },
    onShowToast: (String) -> Unit = {},
    pendingSvipOrders: List<SvipOrderRecord> = emptyList(),
    isSvipBusy: Boolean = false,
    onApproveSvipOrder: (String) -> Unit = {},
    onRejectSvipOrder: (String) -> Unit = {},
    onDirectGrantSvip: (targetIdentifier: String, svipLevel: Int, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    isNobilityBusy: Boolean = false,
    onDirectAssignNobility: (targetIdentifier: String, rankIndex: Int, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    officialResellers: List<OfficialResellerRecord> = emptyList(),
    adminResellerStatsMap: Map<String, ResellerStockStats> = emptyMap(),
    resellerLookupResult: ResellerLookupPreview? = null,
    resellerLookupError: String? = null,
    isResellerBusy: Boolean = false,
    onLookupResellerCandidate: (String) -> Unit = {},
    onToggleOfficialReseller: (ResellerLookupPreview, Boolean, String) -> Unit = { _, _, _ -> },
    onAdjustResellerStock: (ResellerLookupPreview, Int, Boolean, String) -> Unit = { _, _, _, _ -> },
    onRevokeOfficialReseller: (OfficialResellerRecord) -> Unit = {}
) {
    androidx.activity.compose.BackHandler { onDismiss() }
    val scrollState = androidx.compose.foundation.rememberScrollState()
    var adminTab by remember { mutableIntStateOf(0) } // 0 = Diamonds & UPI, 1 = SVIP, 2 = Nobel, 3 = Sellers

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8050712))
            .imePadding()
            .clickable { onDismiss() }
            .padding(horizontal = 12.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0E1222),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .border(1.5.dp, ClubGoldBright.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .testTag("standalone_admin_panel_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "👑 Super Admin Panel",
                            color = ClubGoldBright,
                            fontFamily = OutfitFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = CoinRechargeRepository.ADMIN_EMAIL,
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp
                        )
                    }
                    androidx.compose.material3.IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("admin_panel_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Admin Panel",
                            tint = Color.White
                        )
                    }
                }

                // Admin section tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val diamondsLabel = if (pendingOrders.isNotEmpty()) "Coins(${pendingOrders.size})" else "Coins"
                    val svipLabel = if (pendingSvipOrders.isNotEmpty()) "SVIP(${pendingSvipOrders.size})" else "SVIP"
                    listOf(
                        0 to diamondsLabel,
                        1 to svipLabel,
                        2 to "Nobel",
                        3 to "Sellers"
                    ).forEach { (idx, label) ->
                        val selected = adminTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) ClubGoldBright.copy(alpha = 0.22f) else Color(0xFF1A2036))
                                .border(1.dp, if (selected) ClubGoldBright else StageBorderGlass, RoundedCornerShape(12.dp))
                                .clickable { adminTab = idx }
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                                .testTag("admin_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) ClubGoldBright else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (adminTab == 0) {
                        AdminRechargeManagementSections(
                            paymentConfig = paymentConfig,
                            pendingOrders = pendingOrders,
                            isBusy = isBusy,
                            onSavePaymentConfig = onSavePaymentConfig,
                            onApproveOrder = onApproveOrder,
                            onRejectOrder = onRejectOrder,
                            onDirectSellerTopUp = onDirectSellerTopUp,
                            onSaveUpiConfig = onSaveUpiConfig,
                            onShowToast = onShowToast
                        )
                    } else if (adminTab == 1) {
                        AdminSvipManagementSections(
                            pendingSvipOrders = pendingSvipOrders,
                            isBusy = isSvipBusy,
                            onApproveSvipOrder = onApproveSvipOrder,
                            onRejectSvipOrder = onRejectSvipOrder,
                            onDirectGrantSvip = onDirectGrantSvip,
                            onShowToast = onShowToast
                        )
                    } else if (adminTab == 2) {
                        AdminNobilityManagementSection(
                            isBusy = isNobilityBusy,
                            onDirectAssignNobility = onDirectAssignNobility
                        )
                    } else {
                        AdminResellerManagementSection(
                            officialResellers = officialResellers,
                            resellerStatsMap = adminResellerStatsMap,
                            lookupResult = resellerLookupResult,
                            lookupError = resellerLookupError,
                            isBusy = isResellerBusy || isBusy,
                            onLookupUser = onLookupResellerCandidate,
                            onToggleReseller = onToggleOfficialReseller,
                            onAdjustResellerStock = onAdjustResellerStock,
                            onRevokeReseller = onRevokeOfficialReseller
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminSvipManagementSections(
    pendingSvipOrders: List<SvipOrderRecord>,
    isBusy: Boolean,
    onApproveSvipOrder: (String) -> Unit,
    onRejectSvipOrder: (String) -> Unit,
    onDirectGrantSvip: (targetIdentifier: String, svipLevel: Int, onSuccess: () -> Unit) -> Unit,
    onShowToast: (String) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val inrFmt = remember {
        NumberFormat.getIntegerInstance(
            Locale.Builder().setLanguage("en").setRegion("IN").build()
        )
    }
    var targetIdentifier by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableIntStateOf(1) }

    // 1. Pending SVIP UTR Orders Queue
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1A2036))
            .border(1.dp, ClubGoldBright.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = null,
                tint = ClubGoldBright,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Pending SVIP Orders (${pendingSvipOrders.size})",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "Approving activates SVIP 1–10 instantly",
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.sp
                )
            }
        }

        if (pendingSvipOrders.isEmpty()) {
            Text(
                text = "No pending SVIP orders right now.",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            pendingSvipOrders.forEach { order ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF12172A))
                        .border(1.dp, StageBorderGlass, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SvipBadgePill(level = order.svipLevel, compact = true)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${order.username} • ₹${inrFmt.format(order.amountINR)}",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (order.userNumericId.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1D2540))
                                .padding(start = 8.dp, end = 2.dp)
                        ) {
                            Text(
                                text = "User ID: ${order.userNumericId}",
                                color = ClubGoldBright,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(order.userNumericId))
                                    onShowToast("Copied User ID: ${order.userNumericId}")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy User ID",
                                    tint = ClubGoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    if (order.userEmail.isNotBlank()) {
                        Text("Email: ${order.userEmail}", color = Color(0xFFE2E8F0), fontSize = 11.sp)
                    }
                    Text("UTR: ${order.paymentRef}", color = ClubGoldBright, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onApproveSvipOrder(order.orderId) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ClubGreenOnline, contentColor = Color(0xFF052E16)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_approve_svip_${order.orderId}")
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Approve", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        }
                        Button(
                            onClick = { onRejectSvipOrder(order.orderId) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F1D1D), contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_reject_svip_${order.orderId}")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reject", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }
    }

    // 2. Direct SVIP Grant Tool
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1E1A2E))
            .border(1.dp, ClubGoldBright.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Direct SVIP Grant (Admin)",
            color = ClubGoldBright,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )
        Text(
            text = "Enter a 7-digit User ID, Email, or Auth UID and assign SVIP 1–10 (or 0 to revoke).",
            color = Color(0xFFCBD5E1),
            fontSize = 11.sp
        )
        OutlinedTextField(
            value = targetIdentifier,
            onValueChange = { targetIdentifier = it.trim() },
            singleLine = true,
            label = { Text("7-Digit User ID, Email, or Auth UID", color = Color(0xFF94A3B8), fontSize = 11.sp) },
            placeholder = { Text("e.g. 5048291", color = Color(0xFF64748B), fontSize = 11.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = ClubGoldBright,
                unfocusedBorderColor = StageBorderGlass
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_svip_target_uid_input")
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (listOf(0) + OFFICIAL_SVIP_TIERS.map { it.level }).forEach { lvl ->
                val isSelected = selectedLevel == lvl
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) ClubGoldBright else Color(0xFF14182A))
                        .border(1.dp, if (isSelected) Color.White else StageBorderGlass, RoundedCornerShape(10.dp))
                        .clickable { selectedLevel = lvl }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("admin_svip_pick_level_$lvl"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (lvl == 0) "Revoke (0)" else "SVIP $lvl",
                        color = if (isSelected) Color(0xFF1A1002) else Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Button(
            onClick = {
                onDirectGrantSvip(targetIdentifier, selectedLevel) {
                    targetIdentifier = ""
                }
            },
            enabled = targetIdentifier.isNotBlank() && !isBusy,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ClubGoldBright, contentColor = Color(0xFF1A1002)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_svip_grant_submit_btn")
        ) {
            Icon(Icons.Filled.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (selectedLevel == 0) "Revoke SVIP Status" else "Grant SVIP $selectedLevel Now",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminNobilityManagementSection(
    isBusy: Boolean,
    onDirectAssignNobility: (targetIdentifier: String, rankIndex: Int, onSuccess: () -> Unit) -> Unit
) {
    var targetIdentifier by remember { mutableStateOf("") }
    var selectedRank by remember { mutableIntStateOf(1) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1E1A2E))
            .border(1.dp, ClubGoldBright.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "👑 Direct Nobility Rank Assignment",
            color = ClubGoldBright,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )
        Text(
            text = "Assign or revoke any player's 10-Tier Nobility (Knight → SS-King) by 7-digit User ID, Email, or Auth UID. Broadcasts a global Royal Ticker announcement on promotion.",
            color = Color(0xFFCBD5E1),
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
        OutlinedTextField(
            value = targetIdentifier,
            onValueChange = { targetIdentifier = it.trim() },
            singleLine = true,
            label = { Text("7-Digit User ID, Email, or Auth UID", color = Color(0xFF94A3B8), fontSize = 11.sp) },
            placeholder = { Text("e.g. 5048291", color = Color(0xFF64748B), fontSize = 11.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = ClubGoldBright,
                unfocusedBorderColor = StageBorderGlass
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_nobility_target_uid_input")
        )

        if (selectedRank > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Preview:", color = Color(0xFF94A3B8), fontSize = 11.sp)
                NobilityCrestBadge(rankIndex = selectedRank)
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val allOptions = listOf(0 to "None (0)") + OFFICIAL_NOBILITY_RANKS.map { it.index to "${it.crestEmoji} ${it.name}" }
            allOptions.forEach { (idx, label) ->
                val isSelected = selectedRank == idx
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) ClubGoldBright else Color(0xFF14182A))
                        .border(1.dp, if (isSelected) Color.White else StageBorderGlass, RoundedCornerShape(10.dp))
                        .clickable { selectedRank = idx }
                        .padding(horizontal = 11.dp, vertical = 10.dp)
                        .testTag("admin_nobility_pick_rank_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color(0xFF1A1002) else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Button(
            onClick = {
                onDirectAssignNobility(targetIdentifier, selectedRank) {
                    targetIdentifier = ""
                }
            },
            enabled = targetIdentifier.isNotBlank() && !isBusy,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ClubGoldBright, contentColor = Color(0xFF1A1002)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_nobility_assign_btn")
        ) {
            Icon(Icons.Filled.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (selectedRank == 0) {
                    "Revoke Nobility Rank"
                } else {
                    "Assign ${nobilityRankNameForIndex(selectedRank)} Now"
                },
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}


