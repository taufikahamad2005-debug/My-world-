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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarVisual
import com.example.data.FAMILY_CREATION_FEE_DIAMONDS
import com.example.data.FAMILY_CREATION_MIN_SVIP
import com.example.data.FAMILY_NAME_MAX_LEN
import com.example.data.FAMILY_TAG_MAX_LEN
import com.example.data.FamilyChatMessageRecord
import com.example.data.FamilyCrest
import com.example.data.FamilyJoinMode
import com.example.data.FamilyJoinRequestRecord
import com.example.data.FamilyMemberRecord
import com.example.data.FamilyRole
import com.example.data.RoyalFamilyRecord
import com.example.data.formatFamilyNumber
import com.example.ui.components.FamilyCrestEmblem
import com.example.ui.components.FamilyTagBadge
import com.example.ui.components.SvipBadgePill
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.OutfitFontFamily

private val FamObsidian = Color(0xFF0D0D12)
private val FamCard = Color(0xFF151520)
private val FamGold = Color(0xFFF5C451)
private val FamGoldBright = Color(0xFFFFE58F)

/**
 * Full-screen dark-obsidian & gold (`#0D0D12` & `#F5C451`) Royal Families / Clubs hub.
 * Tabs: Leaderboard (ranked by monthly gift diamonds), My Family (roster + approvals + chat), Create Family.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoyalFamiliesHubModal(
    currentUid: String,
    isAdmin: Boolean,
    mySvipLevel: Int,
    myDiamonds: Int,
    topFamilies: List<RoyalFamilyRecord>,
    myFamily: RoyalFamilyRecord?,
    myFamilyMembers: List<FamilyMemberRecord>,
    myFamilyRequests: List<FamilyJoinRequestRecord>,
    myFamilyMessages: List<FamilyChatMessageRecord>,
    isBusy: Boolean,
    onCreateFamily: (name: String, tag: String, crest: FamilyCrest, motto: String, joinMode: FamilyJoinMode) -> Unit,
    onJoinOrRequestFamily: (RoyalFamilyRecord) -> Unit,
    onApproveRequest: (FamilyJoinRequestRecord) -> Unit,
    onRejectRequest: (String) -> Unit,
    onUpdateMemberRole: (targetUid: String, newRole: FamilyRole) -> Unit,
    onKickMember: (targetUid: String) -> Unit,
    onLeaveFamily: () -> Unit,
    onSendFamilyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    var activeTab by remember(myFamily?.familyId) {
        mutableIntStateOf(if (myFamily != null) 1 else 0)
    }

    val myMemberRecord = remember(myFamilyMembers, currentUid) {
        myFamilyMembers.firstOrNull { it.uid == currentUid }
    }
    val myRole = myMemberRecord?.roleEnum ?: FamilyRole.MEMBER
    val canManage = isAdmin || myRole.canManageMembers

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FamObsidian)
            .imePadding()
            .testTag("royal_families_hub_modal")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF281D09), FamObsidian))
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("families_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = FamGold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "👑 Royal Families",
                        color = FamGoldBright,
                        fontFamily = OutfitFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Guilds • Monthly Glory • Family PK Battles",
                        color = Color(0xFFB4B4C7),
                        fontSize = 11.sp
                    )
                }
                if (myFamily != null) {
                    FamilyTagBadge(tag = myFamily.tag, crestId = myFamily.crest, compact = true)
                }
            }

            // Segmented tabs: Leaderboard / My Family / Create
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF14141E))
                    .border(1.dp, FamGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    Triple(0, "Rankings", Icons.Filled.EmojiEvents),
                    Triple(1, "My Family", Icons.Filled.Groups),
                    Triple(2, "Create", Icons.Filled.AddCircleOutline)
                )
                tabs.forEach { (idx, label, icon) ->
                    val selected = activeTab == idx
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(listOf(FamGoldBright, FamGold, Color(0xFFD99B1E)))
                                } else {
                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .clickable { activeTab = idx }
                            .testTag("families_tab_$idx")
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) Color(0xFF1A1204) else Color(0xFFCBD5E1),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = label,
                            color = if (selected) Color(0xFF1A1204) else Color(0xFFCBD5E1),
                            fontFamily = OutfitFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }

            when (activeTab) {
                0 -> FamiliesLeaderboardTab(
                    families = topFamilies,
                    myFamilyId = myFamily?.familyId.orEmpty(),
                    isBusy = isBusy,
                    onJoinOrRequest = onJoinOrRequestFamily,
                    onOpenCreate = { activeTab = 2 },
                    modifier = Modifier.weight(1f)
                )
                1 -> MyFamilyDetailTab(
                    family = myFamily,
                    currentUid = currentUid,
                    myRole = myRole,
                    canManage = canManage,
                    members = myFamilyMembers,
                    requests = myFamilyRequests,
                    messages = myFamilyMessages,
                    isBusy = isBusy,
                    onApproveRequest = onApproveRequest,
                    onRejectRequest = onRejectRequest,
                    onUpdateMemberRole = onUpdateMemberRole,
                    onKickMember = onKickMember,
                    onLeaveFamily = onLeaveFamily,
                    onSendMessage = onSendFamilyMessage,
                    onBrowseRankings = { activeTab = 0 },
                    onOpenCreate = { activeTab = 2 },
                    modifier = Modifier.weight(1f)
                )
                else -> CreateFamilyTab(
                    isAdmin = isAdmin,
                    mySvipLevel = mySvipLevel,
                    myDiamonds = myDiamonds,
                    alreadyInFamily = myFamily != null,
                    isBusy = isBusy,
                    onCreate = onCreateFamily,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FamiliesLeaderboardTab(
    families: List<RoyalFamilyRecord>,
    myFamilyId: String,
    isBusy: Boolean,
    onJoinOrRequest: (RoyalFamilyRecord) -> Unit,
    onOpenCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (families.isEmpty()) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(FamCard)
                        .border(1.dp, FamGold.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(24.dp)
                ) {
                    Text("👑", fontSize = 36.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No Royal Families yet",
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Found the first dynasty and rule the monthly leaderboard!",
                        color = Color(0xFF9CA3AF),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onOpenCreate,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FamGold,
                            contentColor = FamObsidian
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Create Royal Family", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        } else {
            itemsIndexed(families, key = { _, fam -> fam.familyId }) { idx, fam ->
                val rank = idx + 1
                val isMine = fam.familyId == myFamilyId
                val rankColor = when (rank) {
                    1 -> Color(0xFFF5C451)
                    2 -> Color(0xFFCBD5E1)
                    3 -> Color(0xFFCD7F32)
                    else -> Color(0xFF9CA3AF)
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isMine) Color(0xFF231C0B) else FamCard,
                    border = BorderStroke(
                        width = if (rank <= 3 || isMine) 1.2.dp else 0.8.dp,
                        color = if (isMine) FamGold else rankColor.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("family_rank_card_$rank")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (rank == 1) "👑" else "#$rank",
                            color = rankColor,
                            fontFamily = OutfitFontFamily,
                            fontSize = if (rank == 1) 18.sp else 13.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.width(30.dp),
                            textAlign = TextAlign.Center
                        )

                        FamilyCrestEmblem(crest = fam.crestEnum, size = 44.dp)

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = fam.name,
                                    color = Color.White,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                FamilyTagBadge(tag = fam.tag, crestId = fam.crest, tiny = true)
                            }
                            Text(
                                text = "💎 ${formatFamilyNumber(fam.monthlyDiamonds)} /mo  •  ⚔️ ${formatFamilyNumber(fam.gloryPoints)} Glory  •  ${fam.memberCount} members",
                                color = FamGoldBright,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = fam.motto.ifBlank { fam.joinModeEnum.label },
                                color = Color(0xFF9CA3AF),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isMine) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = FamGold.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, FamGold)
                            ) {
                                Text(
                                    text = "Joined",
                                    color = FamGoldBright,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        } else if (myFamilyId.isBlank()) {
                            Button(
                                onClick = { onJoinOrRequest(fam) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FamGold,
                                    contentColor = FamObsidian
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("family_join_btn_${fam.familyId}")
                            ) {
                                Text(
                                    text = if (fam.joinMode == "OPEN") "Join" else "Apply",
                                    fontSize = 11.5.sp,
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

@Composable
private fun MyFamilyDetailTab(
    family: RoyalFamilyRecord?,
    currentUid: String,
    myRole: FamilyRole,
    canManage: Boolean,
    members: List<FamilyMemberRecord>,
    requests: List<FamilyJoinRequestRecord>,
    messages: List<FamilyChatMessageRecord>,
    isBusy: Boolean,
    onApproveRequest: (FamilyJoinRequestRecord) -> Unit,
    onRejectRequest: (String) -> Unit,
    onUpdateMemberRole: (String, FamilyRole) -> Unit,
    onKickMember: (String) -> Unit,
    onLeaveFamily: () -> Unit,
    onSendMessage: (String) -> Unit,
    onBrowseRankings: () -> Unit,
    onOpenCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (family == null) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("🛡️", fontSize = 44.sp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "You haven't joined a Royal Family",
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Join a club to unlock your [TAG] badge, Family Group Chat, and compete in Family vs. Family PK Battles for +5,000 Glory!",
                color = Color(0xFF9CA3AF),
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBrowseRankings,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FamGold),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Browse Families", color = FamGoldBright, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onOpenCreate,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FamGold,
                        contentColor = FamObsidian
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Create Family", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        return
    }

    var subTab by remember { mutableIntStateOf(0) } // 0 = Roster, 1 = Chat, 2 = Requests
    var chatDraft by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth()) {
        // Family Hero Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF2B1F09), FamCard))
                )
                .border(1.2.dp, FamGold.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FamilyCrestEmblem(crest = family.crestEnum, size = 50.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = family.name,
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    FamilyTagBadge(tag = family.tag, crestId = family.crest, compact = true)
                }
                Text(
                    text = family.motto,
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "💎 ${formatFamilyNumber(family.monthlyDiamonds)} monthly  •  🏆 ${formatFamilyNumber(family.gloryPoints)} Glory  •  ${family.memberCount} members",
                    color = FamGoldBright,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = onLeaveFamily,
                enabled = !isBusy,
                modifier = Modifier.testTag("family_leave_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Logout,
                    contentDescription = "Leave Family",
                    tint = Color(0xFFF87171)
                )
            }
        }

        // Sub-tabs: Roster / Group Chat / Requests
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val subTabs = buildList {
                add(0 to "Roster (${members.size})")
                add(1 to "Group Chat")
                if (canManage) add(2 to "Requests (${requests.size})")
            }
            subTabs.forEach { (idx, label) ->
                val sel = subTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) Color(0xFF2B210B) else FamCard)
                        .border(1.dp, if (sel) FamGold else Color(0xFF2B2B3B), RoundedCornerShape(10.dp))
                        .clickable { subTab = idx }
                        .testTag("family_subtab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (sel) FamGoldBright else Color(0xFF9CA3AF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(members, key = { it.uid }) { member ->
                        val av = AvatarVisual(
                            initials = member.initials.ifBlank { member.name.take(2).uppercase() },
                            gradientStart = Color(member.avatarStartHex),
                            gradientEnd = Color(member.avatarEndHex),
                            ringColor = FamGold,
                            photoURL = member.photoURL
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(FamCard)
                                .border(0.8.dp, Color(0xFF2B2B3A), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UserAvatarCircle(avatar = av, size = 38.dp, borderWidth = 1.4.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = member.name,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = when (member.roleEnum) {
                                            FamilyRole.LEADER -> FamGold.copy(alpha = 0.25f)
                                            FamilyRole.CO_LEADER -> Color(0xFF38BDF8).copy(alpha = 0.22f)
                                            FamilyRole.ELITE -> Color(0xFFA855F7).copy(alpha = 0.22f)
                                            FamilyRole.MEMBER -> Color(0xFF334155)
                                        }
                                    ) {
                                        Text(
                                            text = member.roleEnum.label,
                                            color = when (member.roleEnum) {
                                                FamilyRole.LEADER -> FamGoldBright
                                                FamilyRole.CO_LEADER -> Color(0xFF7DD3FC)
                                                FamilyRole.ELITE -> Color(0xFFD8B4FE)
                                                FamilyRole.MEMBER -> Color(0xFFCBD5E1)
                                            },
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                        )
                                    }
                                    if (member.svipLevel > 0) {
                                        SvipBadgePill(level = member.svipLevel, compact = true)
                                    }
                                }
                                Text(
                                    text = "💎 ${formatFamilyNumber(member.monthlyDiamonds)} this month",
                                    color = FamGoldBright,
                                    fontSize = 10.sp
                                )
                            }

                            if (canManage && member.uid != currentUid && member.roleEnum != FamilyRole.LEADER) {
                                val nextRole = when (member.roleEnum) {
                                    FamilyRole.MEMBER -> FamilyRole.ELITE
                                    FamilyRole.ELITE -> FamilyRole.CO_LEADER
                                    else -> FamilyRole.MEMBER
                                }
                                IconButton(
                                    onClick = { onUpdateMemberRole(member.uid, nextRole) },
                                    modifier = Modifier.testTag("family_promote_${member.uid}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = "Change role to ${nextRole.label}",
                                        tint = FamGold
                                    )
                                }
                                IconButton(
                                    onClick = { onKickMember(member.uid) },
                                    modifier = Modifier.testTag("family_kick_${member.uid}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PersonRemove,
                                        contentDescription = "Remove member",
                                        tint = Color(0xFFF87171)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                // Dedicated Family Group Chat
                Column(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (messages.isEmpty()) {
                            item {
                                Text(
                                    text = "Say hello to your Royal Family! Coordinate PK Battles right here.",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp)
                                )
                            }
                        } else {
                            items(messages, key = { it.id }) { msg ->
                                val isMe = msg.authorUid == currentUid
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isMe) Color(0xFF231C0B) else FamCard)
                                        .border(
                                            width = 0.8.dp,
                                            color = if (isMe) FamGold.copy(alpha = 0.5f) else Color(0xFF272738),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    UserAvatarCircle(
                                        avatar = AvatarVisual(
                                            initials = msg.initials.ifBlank { msg.authorName.take(2).uppercase() },
                                            gradientStart = Color(msg.avatarStartHex),
                                            gradientEnd = Color(msg.avatarEndHex),
                                            ringColor = FamGold,
                                            photoURL = msg.photoURL
                                        ),
                                        size = 30.dp,
                                        borderWidth = 1.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = msg.authorName,
                                                color = FamGoldBright,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = FamilyRole.fromId(msg.role).label,
                                                color = Color(0xFF9CA3AF),
                                                fontSize = 9.5.sp
                                            )
                                        }
                                        Text(
                                            text = msg.text,
                                            color = Color.White,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF101018))
                            .border(0.8.dp, FamGold.copy(alpha = 0.25f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = chatDraft,
                            onValueChange = { if (it.length <= 280) chatDraft = it },
                            placeholder = { Text("Message ${family.name}...", color = Color(0xFF6B7280), fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = FamGold,
                                unfocusedBorderColor = Color(0xFF2D2D3D)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("family_chat_input")
                        )
                        Button(
                            onClick = {
                                val text = chatDraft.trim()
                                if (text.isNotEmpty()) {
                                    onSendMessage(text)
                                    chatDraft = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FamGold,
                                contentColor = FamObsidian
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("family_chat_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send family message",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (requests.isEmpty()) {
                        item {
                            Text(
                                text = "No pending join requests.",
                                color = Color(0xFF9CA3AF),
                                fontSize = 12.5.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        items(requests, key = { it.uid }) { req ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(FamCard)
                                    .border(0.8.dp, FamGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                UserAvatarCircle(
                                    avatar = AvatarVisual(
                                        initials = req.initials.ifBlank { req.name.take(2).uppercase() },
                                        gradientStart = Color(req.avatarStartHex),
                                        gradientEnd = Color(req.avatarEndHex),
                                        ringColor = FamGold,
                                        photoURL = req.photoURL
                                    ),
                                    size = 36.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    if (req.numericId.isNotBlank()) {
                                        Text("ID: ${req.numericId}", color = Color(0xFF9CA3AF), fontSize = 10.sp)
                                    }
                                }
                                IconButton(onClick = { onRejectRequest(req.uid) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Decline", tint = Color(0xFFF87171))
                                }
                                IconButton(onClick = { onApproveRequest(req) }) {
                                    Icon(Icons.Filled.Check, contentDescription = "Approve", tint = Color(0xFF4ADE80))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateFamilyTab(
    isAdmin: Boolean,
    mySvipLevel: Int,
    myDiamonds: Int,
    alreadyInFamily: Boolean,
    isBusy: Boolean,
    onCreate: (String, String, FamilyCrest, String, FamilyJoinMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("") }
    var motto by remember { mutableStateOf("") }
    var selectedCrest by remember { mutableStateOf(FamilyCrest.CROWN) }
    var joinMode by remember { mutableStateOf(FamilyJoinMode.OPEN) }

    val isFree = isAdmin || mySvipLevel >= FAMILY_CREATION_MIN_SVIP
    val canAfford = isFree || myDiamonds >= FAMILY_CREATION_FEE_DIAMONDS

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Eligibility banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isFree) Color(0xFF1A2914) else Color(0xFF281D09))
                .border(1.dp, if (isFree) Color(0xFF4ADE80) else FamGold, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (isFree) "👑" else "💎", fontSize = 22.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAdmin) "FREE for Super Admin"
                    else if (mySvipLevel >= FAMILY_CREATION_MIN_SVIP) "FREE with SVIP $mySvipLevel"
                    else "Creation Fee: 500,000 Diamonds",
                    color = if (isFree) Color(0xFF4ADE80) else FamGoldBright,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
                Text(
                    text = if (isFree) "You qualify to found a Royal Family immediately."
                    else "Reach SVIP 2+ to waive the fee, or pay 500K Diamonds.",
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.sp
                )
            }
        }

        // Live preview card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FamCard)
                .border(1.dp, FamGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FamilyCrestEmblem(crest = selectedCrest, size = 46.dp)
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = name.ifBlank { "Your Royal Family" },
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    FamilyTagBadge(
                        tag = tag.ifBlank { "KING" },
                        crestId = selectedCrest.id,
                        compact = true
                    )
                }
                Text(
                    text = motto.ifBlank { "Stand united in DREAM WORLD." },
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= FAMILY_NAME_MAX_LEN) name = it },
            label = { Text("Family Name (max $FAMILY_NAME_MAX_LEN chars)", color = Color(0xFF9CA3AF)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = FamGold,
                unfocusedBorderColor = Color(0xFF2E2E42)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_family_name_input")
        )

        OutlinedTextField(
            value = tag,
            onValueChange = { raw ->
                tag = raw.uppercase().filter { it.isLetterOrDigit() }.take(FAMILY_TAG_MAX_LEN)
            },
            label = { Text("4-Letter Family Tag (e.g. KING)", color = Color(0xFF9CA3AF)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = FamGoldBright,
                unfocusedTextColor = FamGoldBright,
                focusedBorderColor = FamGold,
                unfocusedBorderColor = Color(0xFF2E2E42)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_family_tag_input")
        )

        Text(
            text = "Choose Metallic Crest",
            color = FamGoldBright,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FamilyCrest.entries.forEach { crest ->
                val selected = crest == selectedCrest
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) Color(0xFF2B2009) else FamCard)
                        .border(1.2.dp, if (selected) FamGold else Color(0xFF2C2C3D), RoundedCornerShape(12.dp))
                        .clickable { selectedCrest = crest }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("family_crest_${crest.id.lowercase()}")
                ) {
                    Text(crest.emoji, fontSize = 20.sp)
                    Text(
                        text = crest.label,
                        color = if (selected) FamGoldBright else Color(0xFFCBD5E1),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        OutlinedTextField(
            value = motto,
            onValueChange = { if (it.length <= 120) motto = it },
            label = { Text("Family Motto / Announcement", color = Color(0xFF9CA3AF)) },
            maxLines = 2,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = FamGold,
                unfocusedBorderColor = Color(0xFF2E2E42)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_family_motto_input")
        )

        Text(
            text = "Join Mode",
            color = FamGoldBright,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FamilyJoinMode.entries.forEach { mode ->
                val sel = joinMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sel) Color(0xFF2B2009) else FamCard)
                        .border(1.2.dp, if (sel) FamGold else Color(0xFF2C2C3D), RoundedCornerShape(12.dp))
                        .clickable { joinMode = mode }
                        .testTag("family_join_mode_${mode.id.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = if (sel) FamGoldBright else Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Button(
            onClick = { onCreate(name, tag, selectedCrest, motto, joinMode) },
            enabled = !isBusy && !alreadyInFamily && canAfford && name.trim().length >= 2 && tag.trim().length >= 2,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FamGold,
                contentColor = FamObsidian
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("create_family_submit_btn")
        ) {
            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = FamObsidian)
            } else {
                Text(
                    text = when {
                        alreadyInFamily -> "Leave current family first"
                        isFree -> "👑 Create Royal Family (FREE)"
                        canAfford -> "💎 Create Royal Family (500K)"
                        else -> "Need SVIP 2+ or 500K Diamonds"
                    },
                    fontFamily = OutfitFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
