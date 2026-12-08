package com.sujan.pipe.ui.ascii

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.sujan.pipe.R

/**
 * Subsetted `SymbolsNerdFontMono-Regular.ttf` (~12.6 KB) containing strictly the verified
 * all-outline Nerd Font v3 glyphs used across Pipe.
 */
val NerdIconFontFamily: FontFamily = FontFamily(
    Font(R.font.nerd_icons, FontWeight.Normal),
)

private fun nf(codePoint: Int): String = String(Character.toChars(codePoint))

/**
 * Verified all-outline Nerd Font v3 (`SymbolsNerdFontMono`) codepoints.
 * Every entry below is guaranteed present in `res/font/nerd_icons.ttf`.
 */
object NerdGlyph {
    // Search bar, navigation & core controls
    val ACTIONS_MENU = nf(0xF0633)   // md-apple_keyboard_command
    val CALCULATOR = nf(0xF15A6)     // md-calculator_variant_outline
    val CLEAR = nf(0xF0156)          // md-close
    val BACK = nf(0xF004D)           // md-arrow_left
    val QUICK_ADD = nf(0xF0415)      // md-plus
    val OPEN_APP = nf(0xF003B)       // md-apps
    val OVERLAY = nf(0xF05B2)        // md-window_restore
    val PIN = nf(0xF0931)            // md-pin_outline
    val SEARCH_PIPE = nf(0xF07B7)    // md-console_line
    val SEARCH = nf(0xF0349)         // md-magnify

    // Item & file actions
    val OPEN = nf(0xF03CC)           // md-open_in_new
    val PREVIEW = nf(0xF06D0)        // md-eye_outline
    val HIDE_ITEM = nf(0xF06D1)      // md-eye_off_outline
    val SHARE = nf(0xF1514)          // md-share_variant_outline
    val OPEN_FOLDER = nf(0xF0DCF)    // md-folder_open_outline
    val FOLDER = nf(0xF0256)         // md-folder_outline
    val PICK_FOLDER = nf(0xF0B9D)    // md-folder_plus_outline
    val EXCLUDE_FOLDER = nf(0xF0B9E) // md-folder_remove_outline
    val EXCLUDE_EXT = nf(0xF1037)    // md-file_remove_outline
    val COPY = nf(0xF018F)           // md-content_copy
    val PASTE = nf(0xF0192)          // md-content_paste
    val CLIPBOARD = nf(0xF0A38)      // md-clipboard_text_outline

    // Contacts & messaging
    val CALL = nf(0xF0DF0)           // md-phone_outline
    val SMS = nf(0xF036A)            // md-message_text_outline
    val WHATSAPP = nf(0xF05A3)       // md-whatsapp
    val WHATSAPP_BIZ = nf(0xF0814)   // md-briefcase_outline
    val CONTACT = nf(0xF0013)        // md-account_outline

    // Media, YouTube & dictionary
    val PLAY_RESUME = nf(0xF0F1B)    // md-play_outline
    val PLAY_START = nf(0xF0709)     // md-restart
    val YOUTUBE = nf(0xF05C3)        // md-youtube
    val DICTIONARY = nf(0xF15D6)     // md-book_open_page_variant_outline

    // Apps, bookmarks & CRUD
    val APP = nf(0xF0614)            // md-application_outline
    val APP_INFO = nf(0xF02FD)       // md-information_outline
    val UNINSTALL = nf(0xF09E7)      // md-delete_outline
    val DELETE = nf(0xF015A)         // md-close_circle_outline
    val BOOKMARK = nf(0xF00C3)       // md-bookmark_outline
    val BOOKMARK_ADD = nf(0xF00C4)   // md-bookmark_plus_outline
    val FLOCCUS = nf(0xF04E6)        // md-sync
    val EDIT = nf(0xF0CB6)           // md-pencil_outline
    val ALIAS = nf(0xF04FC)          // md-tag_outline
    val SAVE = nf(0xF0818)           // md-content_save_outline
    val DONE = nf(0xF012C)           // md-check
    val REMOVE = nf(0xF0374)         // md-minus
    val CLEAR_ALL = nf(0xF00E2)      // md-broom
    val UNLINK = nf(0xF0338)         // md-link_off
    val LINK = nf(0xF0339)           // md-link_variant

    // Settings, backup, routing & tabs
    val EXPORT = nf(0xF0207)         // md-export
    val IMPORT = nf(0xF02FA)         // md-import
    val REFRESH = nf(0xF0450)        // md-refresh
    val THEME = nf(0xF0E0C)          // md-palette_outline
    val ROUTING = nf(0xF04E1)        // md-swap_horizontal
    val SETTINGS = nf(0xF08BB)       // md-cog_outline
    val SHORTCUT = nf(0xF140C)       // md-lightning_bolt_outline
    val HISTORY = nf(0xF02DA)        // md-history
    val CLOCK = nf(0xF0150)          // md-clock_outline
    val CALENDAR = nf(0xF0B67)       // md-calendar_outline
    val UNDO = nf(0xF054D)           // md-undo_variant
    val ALERT = nf(0xF05D6)          // md-alert_circle_outline

    // Deep System Settings categories
    val SYS_ADB = nf(0xF07B7)        // md-console_line
    val SYS_WIFI = nf(0xF05A9)       // md-wifi
    val SYS_BLUETOOTH = nf(0xF00AF)  // md-bluetooth
    val SYS_BATTERY = nf(0xF008E)    // md-battery_outline
    val SYS_DISPLAY = nf(0xF050E)    // md-theme_light_dark
    val SYS_SOUND = nf(0xF057E)      // md-volume_high
    val SYS_STORAGE = nf(0xF02CA)    // md-harddisk
    val SYS_SECURITY = nf(0xF0341)   // md-lock_outline
    val SYS_NOTIF = nf(0xF009C)      // md-bell_outline

    // File-type outline icons
    val FILE_GENERIC = nf(0xF0224)   // md-file_outline
    val FILE_PDF = nf(0xF0226)       // md-file_pdf_box
    val FILE_DOC = nf(0xF09EE)       // md-file_document_outline
    val FILE_SHEET = nf(0xF0C7F)     // md-file_table_outline
    val FILE_SLIDES = nf(0xF0229)    // md-file_presentation_box
    val FILE_CODE = nf(0xF102B)      // md-file_code_outline
    val FILE_JSON = nf(0xF0626)      // md-code_json
    val FILE_ARCHIVE = nf(0xF120E)   // md-archive_outline
    val FILE_APK = nf(0xF0032)       // md-android
    val FILE_AUDIO = nf(0xF0E2A)     // md-file_music_outline
    val FILE_VIDEO = nf(0xF0E2C)     // md-file_video_outline
    val FILE_MARKDOWN = nf(0xF0F5B)  // md-language_markdown_outline
}

@Composable
fun NerdIcon(
    glyph: String,
    tint: Color,
    size: TextUnit = 15.sp,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = glyph,
        modifier = modifier,
        style = TextStyle(
            fontFamily = NerdIconFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = size,
            lineHeight = size,
            color = tint,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        maxLines = 1,
        softWrap = false,
    )
}

/**
 * Resolved Nerd Font icon + cleaned label for any `AsciiButton`, stripping redundant
 * ASCII prefix/suffix characters (`+ `, `< `, `! `, trailing ` x`) so icons never duplicate text.
 */
data class ButtonIconSpec(
    val leadingIcon: String? = null,
    val trailingIcon: String? = null,
    val displayText: String,
)

fun inferButtonIconSpec(rawLabel: String): ButtonIconSpec {
    val trimmed = rawLabel.trim()
    if (trimmed.isEmpty()) return ButtonIconSpec(displayText = "")
    val lower = trimmed.lowercase()

    // Pure icon-only shortcuts
    when (lower) {
        "x" -> return ButtonIconSpec(leadingIcon = NerdGlyph.CLEAR, displayText = "")
        "..." -> return ButtonIconSpec(leadingIcon = NerdGlyph.ACTIONS_MENU, displayText = "")
        "=" -> return ButtonIconSpec(leadingIcon = NerdGlyph.CALCULATOR, displayText = "")
        "+" -> return ButtonIconSpec(leadingIcon = NerdGlyph.QUICK_ADD, displayText = "")
        "-" -> return ButtonIconSpec(leadingIcon = NerdGlyph.REMOVE, displayText = "")
    }

    // Removable filter chips like `Audiobooks/!Smart x` or `*.dat x`
    if (lower.endsWith(" x") && trimmed.length > 2) {
        return ButtonIconSpec(
            trailingIcon = NerdGlyph.CLEAR,
            displayText = trimmed.dropLast(2).trimEnd(),
        )
    }

    // Strip redundant leading ASCII markers (`< `, `+ `, `! `) before matching semantic icon
    val stripped = trimmed
        .removePrefix("< ")
        .removePrefix("+ ")
        .removePrefix("! ")
        .trim()
    val sLower = stripped.lowercase()

    val icon: String? = when {
        sLower == "back" || sLower == "esc" -> NerdGlyph.BACK
        sLower.startsWith("pick specific folder") || sLower.startsWith("pick .xbel") || sLower.startsWith("pick ") -> NerdGlyph.PICK_FOLDER
        sLower.startsWith("add bookmark") -> NerdGlyph.BOOKMARK_ADD
        sLower.startsWith("add pipe") || sLower == "add" || sLower.startsWith(".") -> NerdGlyph.QUICK_ADD
        sLower.startsWith("launch overlay") -> NerdGlyph.OVERLAY
        sLower.startsWith("pin ") -> NerdGlyph.PIN
        sLower.startsWith("storage") || sLower.startsWith("grant storage") -> NerdGlyph.SYS_STORAGE
        sLower.startsWith("contacts") || sLower.startsWith("grant contacts") -> NerdGlyph.CONTACT
        sLower.startsWith("yt listener") || sLower.startsWith("grant yt") -> NerdGlyph.YOUTUBE
        sLower.startsWith("default apps") || sLower.startsWith("choose apps") -> NerdGlyph.OPEN_APP
        sLower.startsWith("unrestrict battery") -> NerdGlyph.SYS_BATTERY
        sLower.startsWith("re-index") || sLower.startsWith("indexing") -> NerdGlyph.REFRESH
        sLower.startsWith("sync") -> NerdGlyph.FLOCCUS
        sLower.startsWith("unlink") -> NerdGlyph.UNLINK
        sLower.startsWith("scan ") || sLower.startsWith("auto-detect") -> NerdGlyph.SEARCH
        sLower.startsWith("export") -> NerdGlyph.EXPORT
        sLower.startsWith("import") || sLower.startsWith("load ") -> NerdGlyph.IMPORT
        sLower.startsWith("copy") || sLower == "cp" -> NerdGlyph.COPY
        sLower.startsWith("paste") -> NerdGlyph.PASTE
        sLower == "clear" || sLower.startsWith("clear") -> NerdGlyph.CLEAR_ALL
        sLower == "undo" || sLower.startsWith("undo ") -> NerdGlyph.UNDO
        sLower == "cal" || sLower.startsWith("calendar") || sLower.startsWith("create in ") -> NerdGlyph.CALENDAR
        sLower.startsWith("reset") || sLower == "yt defaults" -> NerdGlyph.PLAY_START
        sLower.startsWith("unhide") || sLower == "show" || sLower == "view" -> NerdGlyph.PREVIEW
        sLower.startsWith("save") -> NerdGlyph.SAVE
        sLower == "done" || sLower == "grant" -> NerdGlyph.DONE
        sLower == "cancel" || sLower == "close" || sLower == "keep" -> NerdGlyph.CLEAR
        sLower == "edit" -> NerdGlyph.EDIT
        sLower == "open" -> NerdGlyph.OPEN
        sLower == "shr" || sLower == "share" -> NerdGlyph.SHARE
        sLower == "del" || sLower.startsWith("delete") || sLower == "rm" || sLower.startsWith("remove") ||
            sLower == "unin" || sLower.startsWith("uninstall") -> NerdGlyph.UNINSTALL
        sLower.startsWith("@") -> NerdGlyph.ALIAS
        sLower.startsWith("pipe to") -> NerdGlyph.SEARCH_PIPE
        sLower == "info" -> NerdGlyph.APP_INFO
        sLower == "res" || sLower == "start" || sLower == "run" -> NerdGlyph.PLAY_RESUME
        sLower == "call" -> NerdGlyph.CALL
        sLower == "sms" -> NerdGlyph.SMS
        sLower == "wa" -> NerdGlyph.WHATSAPP
        sLower == "wa.b" -> NerdGlyph.WHATSAPP_BIZ
        sLower == "t9" -> NerdGlyph.CALCULATOR
        sLower == "lib" -> NerdGlyph.BOOKMARK
        sLower == "set" || sLower == "setup" -> NerdGlyph.SETTINGS
        sLower == "ui" -> NerdGlyph.CLOCK
        sLower == "form" -> NerdGlyph.EDIT
        sLower == "abc" -> NerdGlyph.BACK
        else -> null
    }

    return ButtonIconSpec(
        leadingIcon = icon,
        displayText = if (icon != null) stripped else trimmed,
    )
}
