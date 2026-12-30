package com.example.ui.overlays

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ADMIN_STOCK_PRESETS
import com.example.data.DEFAULT_RESELLER_TITLE
import com.example.data.OfficialResellerRecord
import com.example.data.ResellerLookupPreview
import com.example.data.ResellerStockStats
import com.example.ui.components.OfficialSellerBadge
import com.example.ui.components.SvipAvatarFrame
import com.example.ui.components.VipEquippedAvatarFrame
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline
import java.text.NumberFormat
import java.util.Locale

/**
 * Super Admin "Reseller Management" tab inside AdminPanelModal.
 * Supports 2-tier `resellerStock` Load / Deduct (100K, 500K, 1M, 5M, 10M + custom),
 * Grant / Revoke Official Reseller, and live remaining stock + completed recharge counts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminResellerManagementSection(
    officialResellers: List<OfficialResellerRecord>,
    resellerStatsMap: Map<String, ResellerStockStats>,
    lookupResult: ResellerLookupPreview?,
    lookupError: String?,
    isBusy: Boolean,
    onLookupUser: (String) -> Unit,
    onToggleReseller: (target: ResellerLookupPreview, grant: Boolean, title: String) -> Unit,
    onAdjustResellerStock: (target: ResellerLookupPreview, amount: Int, isDeduct: Boolean, note: String) -> Unit,
    onRevokeReseller: (seller: OfficialResellerRecord) -> Unit
) {
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    var searchId by remember { mutableStateOf("") }
    var customTitle by remember { mutableStateOf(DEFAULT_RESELLER_TITLE) }
    var stockAmountInput by remember { mutableStateOf("100000") }
    var stockNote by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_reseller_management_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "2-Tier Reseller Stock & Management",
            color = ClubGoldBright,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Search any member by 7-digit ID to grant/revoke Official Seller status or load/deduct their business recharge stock (separate from personal gifting Diamonds).",
            color = Color(0xFF94A3B8),
            fontSize = 11.5.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchId,
                onValueChange = { searchId = it.filter { ch -> ch.isDigit() }.take(7) },
                label = { Text("7-Digit Numeric ID", color = Color(0xFF94A3B8), fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = ClubGoldBright,
                    unfocusedBorderColor = Color(0xFF334155)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_reseller_search_input")
            )
            Button(
                onClick = { onLookupUser(searchId) },
                enabled = searchId.length == 7 && !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ClubGoldBright,
                    contentColor = Color(0xFF0D0D12)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("admin_reseller_search_btn")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = Color(0xFF0D0D12),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search User",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Find", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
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

        if (lookupResult != null) {
            val stats = resellerStatsMap[lookupResult.uid] ?: ResellerStockStats()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF161822),
                border = BorderStroke(
                    1.2.dp,
                    if (lookupResult.isOfficialReseller) ClubGoldBright else Color(0xFF334155)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_reseller_preview_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SvipAvatarFrame(
                            avatar = lookupResult.toAvatarVisual(),
                            svipLevel = lookupResult.svipLevel,
                            size = 48.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lookupResult.nickname,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "ID: ${lookupResult.numericId} • SVIP ${lookupResult.svipLevel}",
                                color = ClubGoldBright,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            if (lookupResult.isOfficialReseller) {
                                OfficialSellerBadge(compact = true, label = lookupResult.resellerTitle)
                            } else {
                                Text(
                                    text = "Regular Member",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    // Current Stock & Recharges Readout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF211B0D),
                            border = BorderStroke(1.dp, ClubGoldBright.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                Text("CURRENT STOCK", color = ClubGoldBright, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${numFmt.format(stats.resellerStock)} 💎",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF101926),
                            border = BorderStroke(1.dp, Color(0xFF2B3249)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                Text("RECHARGES DONE", color = Color(0xFF94A3B8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${stats.totalCustomerRecharges}",
                                    color = ClubGreenOnline,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { if (it.length <= 40) customTitle = it },
                        label = { Text("Reseller Badge Title", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = ClubGoldBright,
                            unfocusedBorderColor = Color(0xFF334155)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onToggleReseller(
                                lookupResult,
                                !lookupResult.isOfficialReseller,
                                customTitle
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (lookupResult.isOfficialReseller) Color(0xFF7F1D1D) else ClubGoldBright,
                            contentColor = if (lookupResult.isOfficialReseller) Color.White else Color(0xFF0D0D12)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_toggle_reseller_btn")
                    ) {
                        Icon(
                            imageVector = if (lookupResult.isOfficialReseller) Icons.Rounded.PersonRemove else Icons.Rounded.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (lookupResult.isOfficialReseller) "Revoke Official Reseller" else "Grant Official Reseller",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    // Load / Deduct Reseller Stock Wallet (Separate from personal gifting diamonds)
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = ClubGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Load / Deduct Reseller Stock Wallet",
                            color = ClubGoldBright,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    OutlinedTextField(
                        value = stockAmountInput,
                        onValueChange = { stockAmountInput = it.filter { ch -> ch.isDigit() }.take(8) },
                        label = { Text("Stock Amount (1 – 10,000,000)", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = ClubGoldBright,
                            unfocusedBorderColor = Color(0xFF334155)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_reseller_topup_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ADMIN_STOCK_PRESETS.forEach { amt ->
                            val selected = stockAmountInput == amt.toString()
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) ClubGoldBright else Color(0xFF211B0D))
                                    .border(1.dp, ClubGoldBright.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                    .clickable { stockAmountInput = amt.toString() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("admin_stock_preset_$amt"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatCompactDiamond(amt),
                                    color = if (selected) Color(0xFF0D0D12) else ClubGoldBright,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = stockNote,
                        onValueChange = { if (it.length <= 80) stockNote = it },
                        label = { Text("Optional Note (e.g. Monthly allocation)", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = ClubGoldBright,
                            unfocusedBorderColor = Color(0xFF334155)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val parsedStockAmt = stockAmountInput.toIntOrNull() ?: 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (parsedStockAmt > 0) {
                                    onAdjustResellerStock(lookupResult, parsedStockAmt, false, stockNote)
                                    stockNote = ""
                                }
                            },
                            enabled = !isBusy && parsedStockAmt > 0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ClubGreenOnline,
                                contentColor = Color(0xFF052E16)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_reseller_topup_btn")
                        ) {
                            Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Load Stock", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (parsedStockAmt > 0) {
                                    onAdjustResellerStock(lookupResult, parsedStockAmt, true, stockNote)
                                    stockNote = ""
                                }
                            },
                            enabled = !isBusy && parsedStockAmt > 0 && stats.resellerStock >= parsedStockAmt,
                            border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.75f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_reseller_deduct_btn")
                        ) {
                            Icon(
                                Icons.Rounded.RemoveCircleOutline,
                                contentDescription = null,
                                tint = Color(0xFFF87171),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Deduct Stock",
                                color = Color(0xFFF87171),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Active Official Resellers Directory with Live Remaining Stock & Recharges Done
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Active Official Resellers (${officialResellers.size})",
            color = Color.White,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold
        )

        if (officialResellers.isEmpty()) {
            Text(
                text = "No official resellers registered yet.",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp
            )
        } else {
            officialResellers.forEach { seller ->
                val profile = seller.toUserProfile()
                val sellerStats = resellerStatsMap[seller.userId] ?: ResellerStockStats()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF141724),
                    border = BorderStroke(
                        1.dp,
                        if (seller.isSuperAdmin) ClubGoldBright else Color(0xFF2B3249)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (seller.numericId.length == 7) {
                                searchId = seller.numericId
                                onLookupUser(seller.numericId)
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VipEquippedAvatarFrame(
                                avatar = profile.avatar,
                                equippedFrameId = seller.equippedFrame,
                                svipLevel = seller.svipLevel,
                                size = 38.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = seller.nickname + if (seller.isSuperAdmin) " (Admin)" else "",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    OfficialSellerBadge(compact = true)
                                    if (seller.numericId.isNotBlank()) {
                                        Text(
                                            text = "ID: ${seller.numericId}",
                                            color = ClubGoldBright,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (!seller.isSuperAdmin) {
                                OutlinedButton(
                                    onClick = { onRevokeReseller(seller) },
                                    enabled = !isBusy,
                                    border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("admin_revoke_seller_${seller.userId}")
                                ) {
                                    Text(
                                        text = "Revoke",
                                        color = Color(0xFFF87171),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF211B0D))
                                    .border(1.dp, ClubGoldBright.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Stock: ${numFmt.format(sellerStats.resellerStock)} 💎",
                                    color = ClubGoldBright,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0E1B16))
                                    .border(1.dp, ClubGreenOnline.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Recharges: ${sellerStats.totalCustomerRecharges}",
                                    color = ClubGreenOnline,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
