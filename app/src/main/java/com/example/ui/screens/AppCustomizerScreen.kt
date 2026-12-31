package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.CloudHomeConfig
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartIconView
import com.example.ui.theme.*
import com.example.util.*
import kotlinx.coroutines.launch
import org.json.JSONObject

private data class EditableTileDraft(
    var title: String,
    var subtitle: String,
    var iconKey: String,
    var colorIndex: Int,
    var imageUrl: String
)

private data class EditableNavDraft(
    val key: String,
    val defaultLabel: String,
    val defaultIcon: ImageVector,
    var label: String,
    var iconKey: String,
    var imageUrl: String
)

/**
 * Dedicated Full-Screen Admin App Customizer Page.
 * Lets Admin edit and sync across ALL student phones:
 * 1) Home Screen (Header, Hero, Banner, Super Hub & all 10 Bento tiles with preset OR Gallery icons)
 * 2) Bottom Footer Bar (all 5 icons: rename + preset OR Gallery icon)
 * 3) Sidebar Drawer Menu (all 14 items: rename + preset OR Gallery icon)
 */
@Composable
fun AppCustomizerScreen(
    currentConfig: CloudHomeConfig?,
    onSave: (String, String, String, String, String, String, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val existing = remember(currentConfig?.tileOverridesJson) {
        AppUiOverrides.fromJson(currentConfig?.tileOverridesJson)
    }

    var activeTab by remember { mutableIntStateOf(0) }
    var showResetConfirm by remember { mutableStateOf(false) }

    // Home header & global fields
    var greetingPrefix by remember { mutableStateOf(existing.greetingPrefix()) }
    var headerIconKey by remember { mutableStateOf(existing.raw.optString("header_icon").ifBlank { "school" }) }
    var headerImage by remember { mutableStateOf(existing.headerImage()) }
    var hubIconKey by remember { mutableStateOf(existing.raw.optString("hub_icon").ifBlank { "spark" }) }
    var hubImage by remember { mutableStateOf(existing.hubImage()) }
    var annIconKey by remember { mutableStateOf(existing.raw.optString("ann_icon").ifBlank { "campaign" }) }
    var annImage by remember { mutableStateOf(existing.annImage()) }

    var heroBadge by remember { mutableStateOf(currentConfig?.heroBadge?.ifBlank { "SUPER RAS • राजस्थान दर्शन" } ?: "SUPER RAS • राजस्थान दर्शन") }
    var heroTitle by remember { mutableStateOf(currentConfig?.heroTitle.orEmpty()) }
    var heroSubtitle by remember { mutableStateOf(currentConfig?.heroSubtitle?.ifBlank { "Keep going!" } ?: "Keep going!") }
    var announcement by remember { mutableStateOf(currentConfig?.announcement.orEmpty()) }
    var hubTitle by remember { mutableStateOf(currentConfig?.hubTitle?.ifBlank { "Super Hub" } ?: "Super Hub") }
    var hubSubtitle by remember { mutableStateOf(currentConfig?.hubSubtitle?.ifBlank { "10 Power Tools" } ?: "10 Power Tools") }

    // 10 Home Tiles
    val homeTiles = remember(currentConfig?.tileOverridesJson) {
        mutableStateListOf<EditableTileDraft>().apply {
            HOME_TILE_DEFAULTS.forEachIndexed { idx, (dTitle, dSub, dIcon) ->
                add(
                    EditableTileDraft(
                        title = existing.homeTileTitle(idx, dTitle),
                        subtitle = existing.homeTileSub(idx, dSub),
                        iconKey = existing.homeTileIconKey(idx, dIcon),
                        colorIndex = existing.raw.optInt("t${idx}_color", idx),
                        imageUrl = existing.homeTileImage(idx)
                    )
                )
            }
        }
    }

    // 5 Bottom Footer Bar Tabs
    val footerItems = remember(currentConfig?.tileOverridesJson) {
        mutableStateListOf<EditableNavDraft>().apply {
            FOOTER_NAV_SPECS.forEach { spec ->
                val ov = existing.navItem(spec.key, spec.defaultLabel, spec.defaultIconKey)
                add(EditableNavDraft(spec.key, spec.defaultLabel, spec.defaultIcon, ov.label, ov.iconKey, ov.imageUrl))
            }
        }
    }

    // 14 Sidebar Drawer Items
    val sidebarItems = remember(currentConfig?.tileOverridesJson) {
        mutableStateListOf<EditableNavDraft>().apply {
            SIDEBAR_ITEM_SPECS.forEach { spec ->
                val ov = existing.sidebarItem(spec.key, spec.defaultLabel, spec.defaultIconKey)
                add(EditableNavDraft(spec.key, spec.defaultLabel, spec.defaultIcon, ov.label, ov.iconKey, ov.imageUrl))
            }
        }
    }

    // Target slot for Gallery image picker ("header", "hub", "ann", "tile_0".."tile_9", "nav_home".., "drw_home"..)
    var pendingPickTarget by remember { mutableStateOf<String?>(null) }
    var isEncodingImage by remember { mutableStateOf(false) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = pendingPickTarget
        pendingPickTarget = null
        if (uri != null && target != null) {
            isEncodingImage = true
            scope.launch {
                val dataUri = ImageDataUtils.uriToCompactDataUri(
                    context = context,
                    uri = uri,
                    maxDimPx = 112,
                    quality = 72
                )
                if (!dataUri.isNullOrBlank()) {
                    when {
                        target == "header" -> headerImage = dataUri
                        target == "hub" -> hubImage = dataUri
                        target == "ann" -> annImage = dataUri
                        target.startsWith("tile_") -> {
                            val idx = target.removePrefix("tile_").toIntOrNull()
                            if (idx != null && idx in homeTiles.indices) {
                                homeTiles[idx] = homeTiles[idx].copy(imageUrl = dataUri)
                            }
                        }
                        target.startsWith("nav_") -> {
                            val key = target.removePrefix("nav_")
                            val idx = footerItems.indexOfFirst { it.key == key }
                            if (idx >= 0) footerItems[idx] = footerItems[idx].copy(imageUrl = dataUri)
                        }
                        target.startsWith("drw_") -> {
                            val key = target.removePrefix("drw_")
                            val idx = sidebarItems.indexOfFirst { it.key == key }
                            if (idx >= 0) sidebarItems[idx] = sidebarItems[idx].copy(imageUrl = dataUri)
                        }
                    }
                }
                isEncodingImage = false
            }
        }
    }

    fun launchGalleryPick(target: String) {
        pendingPickTarget = target
        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun buildOverridesJson(): String {
        val obj = JSONObject()
        if (greetingPrefix.isNotBlank()) obj.put("greeting_prefix", greetingPrefix.trim())
        obj.put("header_icon", headerIconKey)
        if (headerImage.isNotBlank()) obj.put("header_img", headerImage)
        obj.put("hub_icon", hubIconKey)
        if (hubImage.isNotBlank()) obj.put("hub_img", hubImage)
        obj.put("ann_icon", annIconKey)
        if (annImage.isNotBlank()) obj.put("ann_img", annImage)

        homeTiles.forEachIndexed { idx, t ->
            obj.put("t${idx}_title", t.title.trim())
            obj.put("t${idx}_sub", t.subtitle.trim())
            obj.put("t${idx}_icon", t.iconKey)
            obj.put("t${idx}_color", t.colorIndex)
            if (t.imageUrl.isNotBlank()) obj.put("t${idx}_img", t.imageUrl)
        }
        footerItems.forEach { n ->
            obj.put("nav_${n.key}_label", n.label.trim().ifBlank { n.defaultLabel })
            obj.put("nav_${n.key}_icon", n.iconKey)
            if (n.imageUrl.isNotBlank()) obj.put("nav_${n.key}_img", n.imageUrl)
        }
        sidebarItems.forEach { d ->
            obj.put("drw_${d.key}_label", d.label.trim().ifBlank { d.defaultLabel })
            obj.put("drw_${d.key}_icon", d.iconKey)
            if (d.imageUrl.isNotBlank()) obj.put("drw_${d.key}_img", d.imageUrl)
        }
        return obj.toString()
    }

    val payloadJson by remember {
        derivedStateOf { buildOverridesJson() }
    }
    val payloadKb = (payloadJson.toByteArray(Charsets.UTF_8).size / 1024).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Header Bar
        Surface(
            color = ObsidianSurface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("customizer_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "App Customizer",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = SaffronGold,
                        maxLines = 1
                    )
                    Text(
                        "Home • 5 Footer Icons • Sidebar • Gallery Icons",
                        fontSize = 11.sp,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("customizer_reset_btn")
                ) {
                    Text("Reset", color = RoseAlert, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // 3 Full-Width Tabs
        TabRow(
            selectedTabIndex = activeTab,
            containerColor = Color(0xFF0F172A),
            contentColor = SaffronGold
        ) {
            listOf("Home Screen", "Footer (5)", "Sidebar").forEachIndexed { idx, label ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("customizer_tab_$idx"),
                    text = { Text(label, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1) }
                )
            }
        }

        if (isEncodingImage) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ElectricCyan)
        }

        // Tab Body
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                0 -> LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        GlassCard(cornerRadius = 18.dp, borderColor = SaffronGold.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Home Header, Banner & Super Hub", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = SaffronGold)
                                OutlinedTextField(greetingPrefix, { greetingPrefix = it }, label = { Text("Greeting Prefix (e.g. नमस्ते)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                IconAndGalleryPickerBlock(
                                    title = "Header Icon",
                                    selectedKey = headerIconKey,
                                    imageUrl = headerImage,
                                    fallbackIcon = Icons.Filled.School,
                                    onSelectKey = { headerIconKey = it },
                                    onPickGallery = { launchGalleryPick("header") },
                                    onClearImage = { headerImage = "" },
                                    tagPrefix = "cust_header"
                                )
                                OutlinedTextField(heroBadge, { heroBadge = it }, label = { Text("Hero Badge") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(heroTitle, { heroTitle = it }, label = { Text("Hero Title (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(heroSubtitle, { heroSubtitle = it }, label = { Text("Hero Subtitle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(announcement, { announcement = it }, label = { Text("Announcement Banner") }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                IconAndGalleryPickerBlock(
                                    title = "Announcement Icon",
                                    selectedKey = annIconKey,
                                    imageUrl = annImage,
                                    fallbackIcon = Icons.Filled.Campaign,
                                    onSelectKey = { annIconKey = it },
                                    onPickGallery = { launchGalleryPick("ann") },
                                    onClearImage = { annImage = "" },
                                    tagPrefix = "cust_ann"
                                )
                                OutlinedTextField(hubTitle, { hubTitle = it }, label = { Text("Hub Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(hubSubtitle, { hubSubtitle = it }, label = { Text("Hub Subtitle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                IconAndGalleryPickerBlock(
                                    title = "Hub Icon",
                                    selectedKey = hubIconKey,
                                    imageUrl = hubImage,
                                    fallbackIcon = Icons.Filled.AutoAwesome,
                                    onSelectKey = { hubIconKey = it },
                                    onPickGallery = { launchGalleryPick("hub") },
                                    onClearImage = { hubImage = "" },
                                    tagPrefix = "cust_hub"
                                )
                            }
                        }
                    }

                    item {
                        Text("All 10 Home Screen Tiles", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = ElectricCyan, modifier = Modifier.padding(top = 4.dp))
                    }

                    itemsIndexed(homeTiles) { idx, draft ->
                        val (c1, c2) = APP_COLOR_THEMES[draft.colorIndex.mod(APP_COLOR_THEMES.size)]
                        GlassCard(cornerRadius = 16.dp, borderColor = c1.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // Live Mini Tile Preview
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.horizontalGradient(listOf(c1, c2)))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SmartIconView(
                                            imageUrl = draft.imageUrl,
                                            fallbackIcon = resolveAppIcon(draft.iconKey, Icons.Filled.AutoAwesome),
                                            contentDescription = draft.title,
                                            tint = Color.White,
                                            modifier = Modifier.size(if (draft.imageUrl.isNotBlank()) 34.dp else 22.dp),
                                            cornerRadiusDp = 8
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(draft.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(draft.subtitle, color = Color.White.copy(alpha = 0.88f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("#${idx + 1}", color = Color.White.copy(alpha = 0.7f), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }

                                OutlinedTextField(
                                    value = draft.title,
                                    onValueChange = { homeTiles[idx] = draft.copy(title = it) },
                                    label = { Text("Tile Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = draft.subtitle,
                                    onValueChange = { homeTiles[idx] = draft.copy(subtitle = it) },
                                    label = { Text("Tile Subtitle") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                IconAndGalleryPickerBlock(
                                    title = "Tile Icon (Preset OR Phone Gallery)",
                                    selectedKey = draft.iconKey,
                                    imageUrl = draft.imageUrl,
                                    fallbackIcon = resolveAppIcon(draft.iconKey, Icons.Filled.AutoAwesome),
                                    onSelectKey = { homeTiles[idx] = draft.copy(iconKey = it) },
                                    onPickGallery = { launchGalleryPick("tile_$idx") },
                                    onClearImage = { homeTiles[idx] = draft.copy(imageUrl = "") },
                                    tagPrefix = "cust_tile_$idx"
                                )
                                // Color Theme Row
                                Text("Card Color Theme", fontSize = 11.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    APP_COLOR_THEMES.forEachIndexed { cIdx, (a, b) ->
                                        val selected = draft.colorIndex.mod(APP_COLOR_THEMES.size) == cIdx
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(listOf(a, b)))
                                                .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else Color.Transparent, CircleShape)
                                                .clickable { homeTiles[idx] = draft.copy(colorIndex = cIdx) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        // Live Preview of the 5-icon Floating Bottom Footer Bar!
                        Text("Live Preview (Bottom Footer Bar)", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = SaffronGold)
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = Color(0xFF0F172A),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                footerItems.forEachIndexed { i, item ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (i == 0) Brush.horizontalGradient(listOf(RoyalBlue, CyberViolet)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            SmartIconView(
                                                imageUrl = item.imageUrl,
                                                fallbackIcon = resolveAppIcon(item.iconKey, item.defaultIcon),
                                                contentDescription = item.label,
                                                tint = if (i == 0) Color.White else Color(0xFF94A3B8),
                                                modifier = Modifier.size(if (item.imageUrl.isNotBlank()) 26.dp else 21.dp),
                                                cornerRadiusDp = 6
                                            )
                                        }
                                        Text(
                                            item.label,
                                            fontSize = 9.5.sp,
                                            color = if (i == 0) Color.White else Color(0xFF94A3B8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(footerItems) { idx, item ->
                        NavItemEditorCard(
                            badge = "Footer Icon ${idx + 1} / 5",
                            draft = item,
                            onLabelChange = { footerItems[idx] = item.copy(label = it) },
                            onIconKeyChange = { footerItems[idx] = item.copy(iconKey = it) },
                            onPickGallery = { launchGalleryPick("nav_${item.key}") },
                            onClearImage = { footerItems[idx] = item.copy(imageUrl = "") },
                            tagPrefix = "cust_nav_${item.key}"
                        )
                    }
                }

                else -> LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            "Customize ALL Sidebar Menu names & icons (Preset or Gallery image). Syncs live to every student phone!",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    itemsIndexed(sidebarItems) { idx, item ->
                        NavItemEditorCard(
                            badge = "Sidebar Item #${idx + 1}",
                            draft = item,
                            onLabelChange = { sidebarItems[idx] = item.copy(label = it) },
                            onIconKeyChange = { sidebarItems[idx] = item.copy(iconKey = it) },
                            onPickGallery = { launchGalleryPick("drw_${item.key}") },
                            onClearImage = { sidebarItems[idx] = item.copy(imageUrl = "") },
                            tagPrefix = "cust_drw_${item.key}"
                        )
                    }
                }
            }
        }

        // Sticky Bottom Save Bar
        Surface(
            color = ObsidianSurface,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Cloud Size: ${payloadKb} KB / 480 KB",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (payloadKb > 420) RoseAlert else EmeraldNeon
                    )
                    Text("Live syncs to ALL phones", fontSize = 10.sp, color = Color(0xFF94A3B8))
                }
                Button(
                    onClick = {
                        onSave(
                            heroBadge,
                            heroTitle,
                            heroSubtitle,
                            hubTitle,
                            hubSubtitle,
                            announcement,
                            payloadJson
                        )
                        onBack()
                    },
                    enabled = !isEncodingImage && payloadKb <= 485,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = Color(0xFF1A0918)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("customizer_save_all_btn")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save & Sync All", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Customizations?") },
            text = { Text("This will clear custom Home, Footer, and Sidebar names/icons back to defaults once you tap Save & Sync All.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        greetingPrefix = "नमस्ते"
                        headerIconKey = "school"; headerImage = ""
                        hubIconKey = "spark"; hubImage = ""
                        annIconKey = "campaign"; annImage = ""
                        heroBadge = "SUPER RAS • राजस्थान दर्शन"
                        heroTitle = ""; heroSubtitle = "Keep going!"
                        hubTitle = "Super Hub"; hubSubtitle = "10 Power Tools"
                        announcement = ""
                        HOME_TILE_DEFAULTS.forEachIndexed { idx, (t, s, i) ->
                            homeTiles[idx] = EditableTileDraft(t, s, i, idx, "")
                        }
                        FOOTER_NAV_SPECS.forEachIndexed { idx, spec ->
                            footerItems[idx] = EditableNavDraft(spec.key, spec.defaultLabel, spec.defaultIcon, spec.defaultLabel, spec.defaultIconKey, "")
                        }
                        SIDEBAR_ITEM_SPECS.forEachIndexed { idx, spec ->
                            sidebarItems[idx] = EditableNavDraft(spec.key, spec.defaultLabel, spec.defaultIcon, spec.defaultLabel, spec.defaultIconKey, "")
                        }
                        showResetConfirm = false
                    }
                ) { Text("Reset", color = RoseAlert, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun NavItemEditorCard(
    badge: String,
    draft: EditableNavDraft,
    onLabelChange: (String) -> Unit,
    onIconKeyChange: (String) -> Unit,
    onPickGallery: () -> Unit,
    onClearImage: () -> Unit,
    tagPrefix: String
) {
    GlassCard(cornerRadius = 16.dp, borderColor = ElectricCyan.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    SmartIconView(
                        imageUrl = draft.imageUrl,
                        fallbackIcon = resolveAppIcon(draft.iconKey, draft.defaultIcon),
                        contentDescription = draft.label,
                        tint = SaffronGold,
                        modifier = Modifier.size(if (draft.imageUrl.isNotBlank()) 36.dp else 22.dp),
                        cornerRadiusDp = 8
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(badge, fontSize = 10.5.sp, color = ElectricCyan, fontWeight = FontWeight.Bold)
                    Text(draft.label, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedTextField(
                value = draft.label,
                onValueChange = onLabelChange,
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_label_input")
            )
            IconAndGalleryPickerBlock(
                title = "Icon (Preset OR Phone Gallery)",
                selectedKey = draft.iconKey,
                imageUrl = draft.imageUrl,
                fallbackIcon = resolveAppIcon(draft.iconKey, draft.defaultIcon),
                onSelectKey = onIconKeyChange,
                onPickGallery = onPickGallery,
                onClearImage = onClearImage,
                tagPrefix = tagPrefix
            )
        }
    }
}

@Composable
private fun IconAndGalleryPickerBlock(
    title: String,
    selectedKey: String,
    imageUrl: String,
    fallbackIcon: ImageVector,
    onSelectKey: (String) -> Unit,
    onPickGallery: () -> Unit,
    onClearImage: () -> Unit,
    tagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, fontSize = 11.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
            if (imageUrl.isNotBlank()) {
                Text("Gallery Icon Active", fontSize = 10.sp, color = EmeraldNeon, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPickGallery,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("${tagPrefix}_gallery_btn")
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (imageUrl.isNotBlank()) "Change Gallery Icon" else "Pick Icon from Gallery", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
            if (imageUrl.isNotBlank()) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).border(1.5.dp, EmeraldNeon, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    SmartIconView(imageUrl, fallbackIcon, "Selected gallery icon", Color.White, Modifier.size(36.dp), cornerRadiusDp = 8)
                }
                IconButton(onClick = onClearImage, modifier = Modifier.testTag("${tagPrefix}_clear_img_btn")) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove gallery icon", tint = RoseAlert)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            APP_ICON_CHOICES.forEach { (key, icon) ->
                val selected = imageUrl.isBlank() && selectedKey == key
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) SaffronGold else Color.White.copy(alpha = 0.08f))
                        .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                        .clickable {
                            if (imageUrl.isNotBlank()) onClearImage()
                            onSelectKey(key)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = key, tint = if (selected) Color(0xFF1A0918) else Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
