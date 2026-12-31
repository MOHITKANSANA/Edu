package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.*
import org.json.JSONObject

val APP_ICON_CHOICES: List<Pair<String, ImageVector>> = listOf(
    "home" to Icons.Filled.Home,
    "play" to Icons.Filled.PlayCircleFilled,
    "play_lesson" to Icons.Filled.PlayLesson,
    "quiz" to Icons.Filled.Quiz,
    "news" to Icons.Filled.Newspaper,
    "book" to Icons.Filled.MenuBook,
    "library" to Icons.Filled.LibraryBooks,
    "bookmarks" to Icons.Filled.Bookmarks,
    "edit_note" to Icons.Filled.EditNote,
    "brain" to Icons.Filled.Psychology,
    "tree" to Icons.Filled.AccountTree,
    "grid" to Icons.Filled.GridOn,
    "spark" to Icons.Filled.AutoAwesome,
    "bolt" to Icons.Filled.Bolt,
    "school" to Icons.Filled.School,
    "star" to Icons.Filled.Star,
    "rocket" to Icons.Filled.RocketLaunch,
    "trophy" to Icons.Filled.EmojiEvents,
    "fire" to Icons.Filled.LocalFireDepartment,
    "flag" to Icons.Filled.Flag,
    "shield" to Icons.Filled.Security,
    "campaign" to Icons.Filled.Campaign,
    "bell" to Icons.Filled.Notifications,
    "tune" to Icons.Filled.Tune,
    "theme" to Icons.Filled.Brightness6,
    "logout" to Icons.Filled.Logout,
    "video" to Icons.Filled.VideoLibrary,
    "layers" to Icons.Filled.Layers,
    "explore" to Icons.Filled.Explore,
    "diamond" to Icons.Filled.Diamond,
    "favorite" to Icons.Filled.Favorite,
    "lightbulb" to Icons.Filled.Lightbulb,
    "assignment" to Icons.Filled.Assignment,
    "groups" to Icons.Filled.Groups,
    "timer" to Icons.Filled.Timer,
    "verified" to Icons.Filled.Verified
)

val APP_COLOR_THEMES: List<Pair<Color, Color>> = listOf(
    RoyalBlue to DeepIndigo,
    Color(0xFF7C3AED) to Color(0xFFEC4899),
    Color(0xFF0284C7) to Color(0xFF0D9488),
    EmeraldNeon to TealGlow,
    Color(0xFFDC2626) to Color(0xFF9D174D),
    CyberViolet to MagentaPulse,
    SaffronGold to AmberFire,
    AmberFire to GradientOrangeRed,
    RoyalBlueLight to CyberViolet,
    TealGlow to EmeraldDark,
)

fun resolveAppIcon(key: String, fallback: ImageVector): ImageVector =
    APP_ICON_CHOICES.firstOrNull { it.first == key }?.second ?: fallback

data class NavItemOverride(
    val label: String,
    val iconKey: String,
    val imageUrl: String
)

data class CustomNavItemSpec(
    val key: String,
    val defaultLabel: String,
    val defaultIconKey: String,
    val defaultIcon: ImageVector
)

val FOOTER_NAV_SPECS: List<CustomNavItemSpec> = listOf(
    CustomNavItemSpec("home", "Home", "home", Icons.Filled.Home),
    CustomNavItemSpec("batches", "Courses", "play_lesson", Icons.Filled.PlayLesson),
    CustomNavItemSpec("tools", "Charts", "tree", Icons.Filled.AccountTree),
    CustomNavItemSpec("library", "Library", "library", Icons.Filled.LibraryBooks),
    CustomNavItemSpec("tests", "Test Series", "quiz", Icons.Filled.Quiz)
)

val SIDEBAR_ITEM_SPECS: List<CustomNavItemSpec> = listOf(
    CustomNavItemSpec("home", "Home Dashboard", "home", Icons.Filled.Home),
    CustomNavItemSpec("batches", "Free Batches & Classes", "play", Icons.Filled.PlayCircleFilled),
    CustomNavItemSpec("mains_eval", "RAS Red-Pen Copy Checker", "edit_note", Icons.Filled.EditNote),
    CustomNavItemSpec("trick_maker", "AI Trick Maker", "brain", Icons.Filled.Psychology),
    CustomNavItemSpec("omr", "Pink OMR Studio (Live)", "grid", Icons.Filled.GridOn),
    CustomNavItemSpec("flowcharts", "156 Flowcharts & Short Notes", "tree", Icons.Filled.AccountTree),
    CustomNavItemSpec("smart_tools", "Smart Tools & 1v1 Battle", "spark", Icons.Filled.AutoAwesome),
    CustomNavItemSpec("vault", "E-Library & Saved Vault", "bookmarks", Icons.Filled.Bookmarks),
    CustomNavItemSpec("notifications", "Notifications", "bell", Icons.Filled.Notifications),
    CustomNavItemSpec("exams", "Switch Streams", "tune", Icons.Filled.Tune),
    CustomNavItemSpec("theme", "Theme Mode", "theme", Icons.Filled.Brightness6),
    CustomNavItemSpec("affairs", "Daily Current Affairs", "news", Icons.Filled.Newspaper),
    CustomNavItemSpec("test_series", "Test Series", "quiz", Icons.Filled.Quiz),
    CustomNavItemSpec("logout", "Sign Out", "logout", Icons.Filled.Logout)
)

val HOME_TILE_DEFAULTS: List<Triple<String, String, String>> = listOf(
    Triple("My Courses", "Enroll Once • Study Forever", "play"),
    Triple("Test Series", "Live Mocks • Instant Rank", "quiz"),
    Triple("Daily Current Affairs", "Rajasthan • National • Saved", "news"),
    Triple("Digital E-Library", "PDFs • Audio • Mind Maps", "book"),
    Triple("AI Copy Checker", "Red-Pen Mains Marks", "edit_note"),
    Triple("AI Trick Maker", "Hindi Memory Tricks", "brain"),
    Triple("156 Flowcharts", "One-by-One Animated Notes", "tree"),
    Triple("Pink OMR Studio", "Ink-pen Bubble Sheet", "grid"),
    Triple("AI Test Generator", "Smart AI MCQs", "spark"),
    Triple("1v1 Battle & Drills", "25–50 AI Qs • 30s Real-Time", "bolt")
)

class AppUiOverrides(val raw: JSONObject) {
    fun homeTileTitle(idx: Int, default: String): String =
        raw.optString("t${idx}_title").takeIf { it.isNotBlank() } ?: default

    fun homeTileSub(idx: Int, default: String): String =
        raw.optString("t${idx}_sub").takeIf { it.isNotBlank() } ?: default

    fun homeTileIconKey(idx: Int, defaultKey: String): String =
        raw.optString("t${idx}_icon").takeIf { it.isNotBlank() } ?: defaultKey

    fun homeTileImage(idx: Int): String =
        raw.optString("t${idx}_img").trim()

    fun homeTileColors(idx: Int): Pair<Color, Color> {
        val cIdx = raw.optInt("t${idx}_color", idx)
        return APP_COLOR_THEMES[cIdx.mod(APP_COLOR_THEMES.size)]
    }

    fun navItem(key: String, defaultLabel: String, defaultIconKey: String): NavItemOverride =
        NavItemOverride(
            label = raw.optString("nav_${key}_label").takeIf { it.isNotBlank() } ?: defaultLabel,
            iconKey = raw.optString("nav_${key}_icon").takeIf { it.isNotBlank() } ?: defaultIconKey,
            imageUrl = raw.optString("nav_${key}_img").trim()
        )

    fun sidebarItem(key: String, defaultLabel: String, defaultIconKey: String): NavItemOverride =
        NavItemOverride(
            label = raw.optString("drw_${key}_label").takeIf { it.isNotBlank() } ?: defaultLabel,
            iconKey = raw.optString("drw_${key}_icon").takeIf { it.isNotBlank() } ?: defaultIconKey,
            imageUrl = raw.optString("drw_${key}_img").trim()
        )

    fun headerImage(): String = raw.optString("header_img").trim()
    fun hubImage(): String = raw.optString("hub_img").trim()
    fun annImage(): String = raw.optString("ann_img").trim()
    fun greetingPrefix(): String = raw.optString("greeting_prefix").takeIf { it.isNotBlank() } ?: "नमस्ते"

    companion object {
        val EMPTY = AppUiOverrides(JSONObject())

        fun fromJson(json: String?): AppUiOverrides {
            if (json.isNullOrBlank()) return EMPTY
            return runCatching { AppUiOverrides(JSONObject(json)) }.getOrDefault(EMPTY)
        }
    }
}
