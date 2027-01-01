package com.example.util

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.SmartImage
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianTextSecondary
import com.example.ui.theme.SaffronGold

data class CourseCoverPreset(
    val id: String,
    val label: String,
    @DrawableRes val drawableRes: Int
)

/**
 * 10 pre-bundled generated course cover illustrations (stored in res/drawable/)
 * usable anywhere in the app with compact `preset://cover_XX` keys (no base64 bloat in Firestore).
 */
object CourseCoverPresets {
    val ALL: List<CourseCoverPreset> = listOf(
        CourseCoverPreset("preset://cover_01", "RAS Jaipur", R.drawable.img_course_cover_01),
        CourseCoverPreset("preset://cover_02", "Raj Heritage", R.drawable.img_course_cover_02),
        CourseCoverPreset("preset://cover_03", "Polity", R.drawable.img_course_cover_03),
        CourseCoverPreset("preset://cover_04", "Geography", R.drawable.img_course_cover_04),
        CourseCoverPreset("preset://cover_05", "Sci & Tech", R.drawable.img_course_cover_05),
        CourseCoverPreset("preset://cover_06", "Maths", R.drawable.img_course_cover_06),
        CourseCoverPreset("preset://cover_07", "Current Affairs", R.drawable.img_course_cover_07),
        CourseCoverPreset("preset://cover_08", "Sainik / RMS", R.drawable.img_course_cover_08),
        CourseCoverPreset("preset://cover_09", "Scholarship", R.drawable.img_course_cover_09),
        CourseCoverPreset("preset://cover_10", "Languages", R.drawable.img_course_cover_10)
    )

    private val MAP: Map<String, Int> = ALL.associate { it.id to it.drawableRes }

    @DrawableRes
    fun resolveDrawableRes(model: String): Int? = MAP[model.trim()]
}

/**
 * Reusable Banner Picker with:
 * - 10 bundled ready-made course cover images (1-tap select)
 * - Custom Gallery Upload button (Android Photo Picker, zero permissions)
 * - Optional Custom HTTPS Image URL input
 */
@Composable
fun PresetBannerPicker(
    selectedUrl: String,
    onSelectUrl: (String) -> Unit,
    onPickCustomGallery: () -> Unit,
    label: String = "Cover Image (10 Ready-made + Custom)",
    allowCustomUrl: Boolean = true
) {
    var showUrlBox by remember { mutableStateOf(false) }
    var customUrlDraft by remember { mutableStateOf("") }
    val isInspection = LocalInspectionMode.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = ElectricCyan
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(CourseCoverPresets.ALL, key = { it.id }) { preset ->
                val isSelected = selectedUrl.trim() == preset.id
                val previewPainter = if (isInspection) painterResource(preset.drawableRes) else null
                Box(
                    modifier = Modifier
                        .width(118.dp)
                        .height(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) SaffronGold else ObsidianBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectUrl(preset.id) }
                        .testTag("preset_banner_${preset.id.substringAfterLast('_')}")
                ) {
                    AsyncImage(
                        model = preset.drawableRes,
                        contentDescription = preset.label,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                )
                            )
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = preset.label,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(SaffronGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = Color(0xFF091022),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onPickCustomGallery,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("preset_custom_gallery_btn")
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Custom Photo", fontSize = 11.5.sp, maxLines = 1)
            }
            if (allowCustomUrl) {
                OutlinedButton(
                    onClick = {
                        customUrlDraft = if (selectedUrl.startsWith("http")) selectedUrl else ""
                        showUrlBox = !showUrlBox
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("preset_custom_url_toggle")
                ) {
                    Icon(Icons.Filled.Link, contentDescription = "Custom URL", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("URL", fontSize = 11.5.sp)
                }
            }
            if (selectedUrl.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        onSelectUrl("")
                        showUrlBox = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Clear", fontSize = 11.5.sp)
                }
            }
        }

        if (showUrlBox && allowCustomUrl) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customUrlDraft,
                    onValueChange = { customUrlDraft = it },
                    label = { Text("Custom Image HTTPS URL") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val trimmed = customUrlDraft.trim()
                        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                            onSelectUrl(trimmed)
                            showUrlBox = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Use")
                }
            }
        }

        if (selectedUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianSurface)
                    .border(BorderStroke(1.dp, SaffronGold.copy(alpha = 0.6f)), RoundedCornerShape(12.dp))
            ) {
                SmartImage(
                    model = selectedUrl,
                    contentDescription = "Selected cover preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                val badge = CourseCoverPresets.ALL.firstOrNull { it.id == selectedUrl.trim() }?.label ?: "Custom Image"
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "✓ $badge",
                        color = SaffronGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        } else {
            Text(
                text = "Koi image select na karein to default color banner dikhega.",
                fontSize = 10.5.sp,
                color = ObsidianTextSecondary
            )
        }
    }
}
