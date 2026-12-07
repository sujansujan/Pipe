package com.sujan.pipe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sujan.pipe.domain.PaletteItem
import com.sujan.pipe.domain.PromptIntentMode
import com.sujan.pipe.model.BookmarkKind
import com.sujan.pipe.model.ContactItem
import com.sujan.pipe.model.LocalFileItem
import com.sujan.pipe.model.PipeBookmark
import com.sujan.pipe.model.PrefixConfig
import com.sujan.pipe.model.SearchEngine
import com.sujan.pipe.model.SearchHistoryEntry
import com.sujan.pipe.model.SystemSettingShortcut
import com.sujan.pipe.model.YouTubeWatchEntry
import com.sujan.pipe.ui.ascii.AsciiButton
import com.sujan.pipe.ui.ascii.AsciiText
import com.sujan.pipe.ui.ascii.AsciiType
import com.sujan.pipe.ui.ascii.CellBitmapImage
import com.sujan.pipe.ui.ascii.LocalAscii
import com.sujan.pipe.ui.ascii.LocalGridMetrics
import com.sujan.pipe.ui.ascii.UNIFIED_THUMB_COLS
import com.sujan.pipe.ui.ascii.UNIFIED_THUMB_ROWS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Unique, recognizable custom vector glyphs drawn with Compose Canvas
 * (zero missing-glyph boxes in JetBrains Mono and crisp at any DPI).
 */
enum class PipeActionGlyph {
    ACTIONS_MENU,
    OPEN,
    PREVIEW,
    SHARE,
    OPEN_FOLDER,
    COPY,
    CALL,
    SMS,
    WHATSAPP,
    WHATSAPP_BIZ,
    PLAY_RESUME,
    PLAY_START,
    APP_INFO,
    UNINSTALL,
    BOOKMARK,
    EDIT,
    ALIAS,
    HIDE_ITEM,
    EXCLUDE_FOLDER,
    EXCLUDE_EXT,
    DELETE,
    QUICK_ADD,
    OPEN_APP,
    CALCULATOR,
    CLOCK,
    SETTINGS,
    APP,
    SHORTCUT,
    DICTIONARY,
    CLIPBOARD,
    HISTORY,
    SEARCH_PIPE,
    LINK,
    FLOCCUS,
    REMOVE,
    CLEAR,
    SYS_ADB,
    SYS_WIFI,
    SYS_BLUETOOTH,
    SYS_BATTERY,
    SYS_DISPLAY,
    SYS_SOUND,
    SYS_STORAGE,
    SYS_SECURITY,
    SYS_NOTIF,
}

enum class OverlayActionTone {
    PRIMARY,
    NORMAL,
    ACCENT,
    GOOD,
    WARN,
    DANGER,
}

data class OverlayActionEntry(
    val id: String,
    val glyph: PipeActionGlyph,
    val title: String,
    val subtitle: String = "",
    val keywords: String = "",
    val tone: OverlayActionTone = OverlayActionTone.NORMAL,
    val isGlobalFooter: Boolean = false,
    val onInvoke: () -> Unit,
)

@Composable
fun PipeActionIcon(
    glyph: PipeActionGlyph,
    tint: Color,
    modifier: Modifier = Modifier.size(14.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (minOf(w, h) * 0.095f).coerceAtLeast(1.15f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (glyph) {
            PipeActionGlyph.ACTIONS_MENU -> {
                // Classic 4-loop Command / Actions knot (unique & unmistakable)
                val r = w * 0.165f
                val inset = w * 0.34f
                val far = w * 0.66f
                // Center square rails
                drawLine(tint, Offset(inset, r * 2f), Offset(inset, h - r * 2f), sw, StrokeCap.Round)
                drawLine(tint, Offset(far, r * 2f), Offset(far, h - r * 2f), sw, StrokeCap.Round)
                drawLine(tint, Offset(r * 2f, inset), Offset(w - r * 2f, inset), sw, StrokeCap.Round)
                drawLine(tint, Offset(r * 2f, far), Offset(w - r * 2f, far), sw, StrokeCap.Round)
                // 4 corner loops
                drawCircle(tint, radius = r, center = Offset(inset - r, inset - r), style = stroke)
                drawCircle(tint, radius = r, center = Offset(far + r, inset - r), style = stroke)
                drawCircle(tint, radius = r, center = Offset(inset - r, far + r), style = stroke)
                drawCircle(tint, radius = r, center = Offset(far + r, far + r), style = stroke)
            }

            PipeActionGlyph.OPEN -> {
                // Box with arrow pointing out top-right
                val boxPath = Path().apply {
                    moveTo(w * 0.48f, h * 0.22f)
                    lineTo(w * 0.18f, h * 0.22f)
                    lineTo(w * 0.18f, h * 0.84f)
                    lineTo(w * 0.78f, h * 0.84f)
                    lineTo(w * 0.78f, h * 0.54f)
                }
                drawPath(boxPath, tint, style = stroke)
                drawLine(tint, Offset(w * 0.44f, h * 0.56f), Offset(w * 0.84f, h * 0.16f), sw, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(w * 0.60f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.40f)
                }
                drawPath(head, tint, style = stroke)
            }

            PipeActionGlyph.PREVIEW -> {
                // Eye outline with iris
                val eye = Path().apply {
                    moveTo(w * 0.10f, h * 0.50f)
                    quadraticBezierTo(w * 0.50f, h * 0.12f, w * 0.90f, h * 0.50f)
                    quadraticBezierTo(w * 0.50f, h * 0.88f, w * 0.10f, h * 0.50f)
                }
                drawPath(eye, tint, style = stroke)
                drawCircle(tint, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
            }

            PipeActionGlyph.SHARE -> {
                // Three connected share nodes
                val r = w * 0.12f
                val left = Offset(w * 0.24f, h * 0.50f)
                val topR = Offset(w * 0.74f, h * 0.22f)
                val botR = Offset(w * 0.74f, h * 0.78f)
                drawLine(tint, Offset(left.x + r, left.y - r * 0.4f), Offset(topR.x - r, topR.y + r * 0.4f), sw, StrokeCap.Round)
                drawLine(tint, Offset(left.x + r, left.y + r * 0.4f), Offset(botR.x - r, botR.y - r * 0.4f), sw, StrokeCap.Round)
                drawCircle(tint, radius = r, center = left, style = stroke)
                drawCircle(tint, radius = r, center = topR, style = stroke)
                drawCircle(tint, radius = r, center = botR, style = stroke)
            }

            PipeActionGlyph.OPEN_FOLDER -> {
                // Folder silhouette with top tab
                val folder = Path().apply {
                    moveTo(w * 0.12f, h * 0.26f)
                    lineTo(w * 0.40f, h * 0.26f)
                    lineTo(w * 0.48f, h * 0.36f)
                    lineTo(w * 0.88f, h * 0.36f)
                    lineTo(w * 0.88f, h * 0.80f)
                    lineTo(w * 0.12f, h * 0.80f)
                    close()
                }
                drawPath(folder, tint, style = stroke)
            }

            PipeActionGlyph.COPY -> {
                // Two overlapping pages
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.34f, h * 0.32f),
                    size = Size(w * 0.50f, h * 0.54f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke,
                )
                val backPage = Path().apply {
                    moveTo(w * 0.66f, h * 0.32f)
                    lineTo(w * 0.66f, h * 0.18f)
                    lineTo(w * 0.18f, h * 0.18f)
                    lineTo(w * 0.18f, h * 0.70f)
                    lineTo(w * 0.34f, h * 0.70f)
                }
                drawPath(backPage, tint, style = stroke)
            }

            PipeActionGlyph.CALL -> {
                // Classic curved phone receiver
                val handset = Path().apply {
                    moveTo(w * 0.28f, h * 0.16f)
                    lineTo(w * 0.40f, h * 0.32f)
                    lineTo(w * 0.32f, h * 0.44f)
                    quadraticBezierTo(w * 0.40f, h * 0.60f, w * 0.56f, h * 0.68f)
                    lineTo(w * 0.68f, h * 0.60f)
                    lineTo(w * 0.84f, h * 0.72f)
                    lineTo(w * 0.76f, h * 0.84f)
                    quadraticBezierTo(w * 0.46f, h * 0.86f, w * 0.28f, h * 0.66f)
                    quadraticBezierTo(w * 0.12f, h * 0.46f, w * 0.16f, h * 0.22f)
                    close()
                }
                drawPath(handset, tint, style = stroke)
            }

            PipeActionGlyph.SMS -> {
                // Speech bubble with two message lines
                val bubble = Path().apply {
                    moveTo(w * 0.16f, h * 0.20f)
                    lineTo(w * 0.84f, h * 0.20f)
                    lineTo(w * 0.84f, h * 0.68f)
                    lineTo(w * 0.44f, h * 0.68f)
                    lineTo(w * 0.24f, h * 0.84f)
                    lineTo(w * 0.24f, h * 0.68f)
                    lineTo(w * 0.16f, h * 0.68f)
                    close()
                }
                drawPath(bubble, tint, style = stroke)
                drawLine(tint, Offset(w * 0.32f, h * 0.38f), Offset(w * 0.68f, h * 0.38f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.52f), Offset(w * 0.56f, h * 0.52f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.WHATSAPP -> {
                // Circular chat bubble with tail + inner checkmark
                drawCircle(tint, radius = w * 0.36f, center = Offset(w * 0.52f, h * 0.48f), style = stroke)
                val tail = Path().apply {
                    moveTo(w * 0.24f, h * 0.70f)
                    lineTo(w * 0.16f, h * 0.86f)
                    lineTo(w * 0.34f, h * 0.78f)
                }
                drawPath(tail, tint, style = stroke)
                val check = Path().apply {
                    moveTo(w * 0.36f, h * 0.48f)
                    lineTo(w * 0.48f, h * 0.60f)
                    lineTo(w * 0.68f, h * 0.38f)
                }
                drawPath(check, tint, style = stroke)
            }

            PipeActionGlyph.WHATSAPP_BIZ -> {
                // Briefcase-chat icon for WA Business
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.30f),
                    size = Size(w * 0.72f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    style = stroke,
                )
                val handle = Path().apply {
                    moveTo(w * 0.36f, h * 0.30f)
                    lineTo(w * 0.36f, h * 0.18f)
                    lineTo(w * 0.64f, h * 0.18f)
                    lineTo(w * 0.64f, h * 0.30f)
                }
                drawPath(handle, tint, style = stroke)
                drawLine(tint, Offset(w * 0.16f, h * 0.52f), Offset(w * 0.84f, h * 0.52f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.PLAY_RESUME -> {
                // Play triangle + resume bar on right
                val tri = Path().apply {
                    moveTo(w * 0.20f, h * 0.20f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.20f, h * 0.80f)
                    close()
                }
                drawPath(tri, tint, style = stroke)
                drawLine(tint, Offset(w * 0.80f, h * 0.22f), Offset(w * 0.80f, h * 0.78f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.PLAY_START -> {
                // Start bar on left + play triangle
                drawLine(tint, Offset(w * 0.20f, h * 0.22f), Offset(w * 0.20f, h * 0.78f), sw, StrokeCap.Round)
                val tri = Path().apply {
                    moveTo(w * 0.36f, h * 0.20f)
                    lineTo(w * 0.82f, h * 0.50f)
                    lineTo(w * 0.36f, h * 0.80f)
                    close()
                }
                drawPath(tri, tint, style = stroke)
            }

            PipeActionGlyph.APP_INFO -> {
                // Info circle with i
                drawCircle(tint, radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                drawCircle(tint, radius = sw * 0.65f, center = Offset(w * 0.50f, h * 0.33f))
                drawLine(tint, Offset(w * 0.50f, h * 0.46f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.UNINSTALL -> {
                // Trash can with lid
                drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.62f, h * 0.16f), sw, StrokeCap.Round)
                val bin = Path().apply {
                    moveTo(w * 0.26f, h * 0.26f)
                    lineTo(w * 0.30f, h * 0.84f)
                    lineTo(w * 0.70f, h * 0.84f)
                    lineTo(w * 0.74f, h * 0.26f)
                }
                drawPath(bin, tint, style = stroke)
                drawLine(tint, Offset(w * 0.44f, h * 0.42f), Offset(w * 0.44f, h * 0.70f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.56f, h * 0.42f), Offset(w * 0.56f, h * 0.70f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.BOOKMARK -> {
                // Ribbon bookmark
                val ribbon = Path().apply {
                    moveTo(w * 0.26f, h * 0.16f)
                    lineTo(w * 0.74f, h * 0.16f)
                    lineTo(w * 0.74f, h * 0.84f)
                    lineTo(w * 0.50f, h * 0.66f)
                    lineTo(w * 0.26f, h * 0.84f)
                    close()
                }
                drawPath(ribbon, tint, style = stroke)
            }

            PipeActionGlyph.EDIT -> {
                // Diagonal pencil
                val pencil = Path().apply {
                    moveTo(w * 0.64f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.36f)
                    lineTo(w * 0.36f, h * 0.84f)
                    lineTo(w * 0.16f, h * 0.84f)
                    lineTo(w * 0.16f, h * 0.64f)
                    close()
                }
                drawPath(pencil, tint, style = stroke)
                drawLine(tint, Offset(w * 0.54f, h * 0.26f), Offset(w * 0.74f, h * 0.46f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.ALIAS -> {
                // Tag outline with punch hole
                val tag = Path().apply {
                    moveTo(w * 0.16f, h * 0.16f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.52f)
                    lineTo(w * 0.52f, h * 0.86f)
                    lineTo(w * 0.16f, h * 0.50f)
                    close()
                }
                drawPath(tag, tint, style = stroke)
                drawCircle(tint, radius = sw * 0.7f, center = Offset(w * 0.34f, h * 0.34f))
            }

            PipeActionGlyph.HIDE_ITEM -> {
                // Eye with diagonal slash (hide from results)
                val eye = Path().apply {
                    moveTo(w * 0.12f, h * 0.50f)
                    quadraticBezierTo(w * 0.50f, h * 0.16f, w * 0.88f, h * 0.50f)
                    quadraticBezierTo(w * 0.50f, h * 0.84f, w * 0.12f, h * 0.50f)
                }
                drawPath(eye, tint, style = stroke)
                drawLine(tint, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.82f, h * 0.18f), sw * 1.15f, StrokeCap.Round)
            }

            PipeActionGlyph.EXCLUDE_FOLDER -> {
                // Folder with minus / block bar inside
                val folder = Path().apply {
                    moveTo(w * 0.12f, h * 0.24f)
                    lineTo(w * 0.38f, h * 0.24f)
                    lineTo(w * 0.46f, h * 0.34f)
                    lineTo(w * 0.88f, h * 0.34f)
                    lineTo(w * 0.88f, h * 0.80f)
                    lineTo(w * 0.12f, h * 0.80f)
                    close()
                }
                drawPath(folder, tint, style = stroke)
                drawLine(tint, Offset(w * 0.34f, h * 0.58f), Offset(w * 0.66f, h * 0.58f), sw * 1.15f, StrokeCap.Round)
            }

            PipeActionGlyph.EXCLUDE_EXT -> {
                // File page with X mark (ignore file type)
                val page = Path().apply {
                    moveTo(w * 0.22f, h * 0.14f)
                    lineTo(w * 0.58f, h * 0.14f)
                    lineTo(w * 0.78f, h * 0.34f)
                    lineTo(w * 0.78f, h * 0.86f)
                    lineTo(w * 0.22f, h * 0.86f)
                    close()
                }
                drawPath(page, tint, style = stroke)
                drawLine(tint, Offset(w * 0.38f, h * 0.48f), Offset(w * 0.62f, h * 0.72f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.62f, h * 0.48f), Offset(w * 0.38f, h * 0.72f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.DELETE -> {
                // Circle with X (remove entry)
                drawCircle(tint, radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                drawLine(tint, Offset(w * 0.35f, h * 0.35f), Offset(w * 0.65f, h * 0.65f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.65f, h * 0.35f), Offset(w * 0.35f, h * 0.65f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.QUICK_ADD -> {
                // Rounded square with + inside
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.50f, h * 0.32f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.OPEN_APP -> {
                // 2x2 grid of rounded squares (Main Pipe App / Library)
                val cell = w * 0.28f
                val cr = CornerRadius(w * 0.06f, w * 0.06f)
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.16f), Size(cell, cell), cr, style = stroke)
                drawRoundRect(tint, Offset(w * 0.56f, h * 0.16f), Size(cell, cell), cr, style = stroke)
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.56f), Size(cell, cell), cr, style = stroke)
                drawRoundRect(tint, Offset(w * 0.56f, h * 0.56f), Size(cell, cell), cr, style = stroke)
            }

            PipeActionGlyph.CALCULATOR -> {
                // Calculator outline with display bar & keypad dots
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.20f, h * 0.12f),
                    size = Size(w * 0.60f, h * 0.76f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.32f, h * 0.32f), Offset(w * 0.68f, h * 0.32f), sw, StrokeCap.Round)
                val dotR = sw * 0.65f
                drawCircle(tint, dotR, Offset(w * 0.38f, h * 0.52f))
                drawCircle(tint, dotR, Offset(w * 0.62f, h * 0.52f))
                drawCircle(tint, dotR, Offset(w * 0.38f, h * 0.70f))
                drawCircle(tint, dotR, Offset(w * 0.62f, h * 0.70f))
            }

            PipeActionGlyph.CLOCK -> {
                // Clock face with hands
                drawCircle(tint, radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.28f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.66f, h * 0.56f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.SETTINGS -> {
                // Crisp terminal 3-track slider bars (unmistakable settings icon)
                drawLine(tint, Offset(w * 0.14f, h * 0.26f), Offset(w * 0.86f, h * 0.26f), sw, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.095f, center = Offset(w * 0.36f, h * 0.26f), style = stroke)
                drawLine(tint, Offset(w * 0.14f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), sw, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.095f, center = Offset(w * 0.68f, h * 0.50f), style = stroke)
                drawLine(tint, Offset(w * 0.14f, h * 0.74f), Offset(w * 0.86f, h * 0.74f), sw, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.095f, center = Offset(w * 0.44f, h * 0.74f), style = stroke)
            }

            PipeActionGlyph.APP -> {
                // Terminal window / app frame with top titlebar + prompt dot
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.18f),
                    size = Size(w * 0.72f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.16f, h * 0.36f), Offset(w * 0.84f, h * 0.36f), sw, StrokeCap.Round)
                val chevron = Path().apply {
                    moveTo(w * 0.32f, h * 0.52f)
                    lineTo(w * 0.44f, h * 0.60f)
                    lineTo(w * 0.32f, h * 0.68f)
                }
                drawPath(chevron, tint, style = stroke)
                drawLine(tint, Offset(w * 0.52f, h * 0.68f), Offset(w * 0.68f, h * 0.68f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.SHORTCUT -> {
                // Crisp lightning bolt (instant app shortcut)
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.12f)
                    lineTo(w * 0.24f, h * 0.54f)
                    lineTo(w * 0.50f, h * 0.54f)
                    lineTo(w * 0.44f, h * 0.88f)
                    lineTo(w * 0.76f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.46f)
                    close()
                }
                drawPath(bolt, tint, style = stroke)
            }

            PipeActionGlyph.DICTIONARY -> {
                // Open book silhouette (offline dictionary)
                val book = Path().apply {
                    moveTo(w * 0.50f, h * 0.26f)
                    lineTo(w * 0.16f, h * 0.20f)
                    lineTo(w * 0.16f, h * 0.78f)
                    lineTo(w * 0.50f, h * 0.84f)
                    lineTo(w * 0.84f, h * 0.78f)
                    lineTo(w * 0.84f, h * 0.20f)
                    close()
                }
                drawPath(book, tint, style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.26f), Offset(w * 0.50f, h * 0.84f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.CLIPBOARD -> {
                // Clipboard board + top clip
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.20f, h * 0.22f),
                    size = Size(w * 0.60f, h * 0.66f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke,
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.36f, h * 0.12f),
                    size = Size(w * 0.28f, h * 0.16f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.34f, h * 0.48f), Offset(w * 0.66f, h * 0.48f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.64f), Offset(w * 0.56f, h * 0.64f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.HISTORY -> {
                // Counter-clockwise arc with arrowhead + clock hand
                drawArc(
                    color = tint,
                    startAngle = -140f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    style = stroke,
                )
                val arrow = Path().apply {
                    moveTo(w * 0.14f, h * 0.20f)
                    lineTo(w * 0.18f, h * 0.38f)
                    lineTo(w * 0.36f, h * 0.34f)
                }
                drawPath(arrow, tint, style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.32f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.64f, h * 0.56f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.SEARCH_PIPE -> {
                // Signature Pipe `>|` glyph (matching the app icon!)
                val chevron = Path().apply {
                    moveTo(w * 0.18f, h * 0.24f)
                    lineTo(w * 0.54f, h * 0.50f)
                    lineTo(w * 0.18f, h * 0.76f)
                }
                drawPath(chevron, tint, style = stroke)
                drawLine(tint, Offset(w * 0.76f, h * 0.20f), Offset(w * 0.76f, h * 0.80f), sw * 1.15f, StrokeCap.Round)
            }

            PipeActionGlyph.LINK -> {
                // Diagonal chain link
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.36f),
                    size = Size(w * 0.38f, h * 0.28f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke,
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.48f, h * 0.36f),
                    size = Size(w * 0.38f, h * 0.28f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.38f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.FLOCCUS -> {
                // Synced bookmark (ribbon + small corner star/dot)
                val ribbon = Path().apply {
                    moveTo(w * 0.22f, h * 0.16f)
                    lineTo(w * 0.68f, h * 0.16f)
                    lineTo(w * 0.68f, h * 0.82f)
                    lineTo(w * 0.45f, h * 0.66f)
                    lineTo(w * 0.22f, h * 0.82f)
                    close()
                }
                drawPath(ribbon, tint, style = stroke)
                drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.78f, h * 0.28f), style = stroke)
            }

            PipeActionGlyph.REMOVE -> {
                // Rounded square with minus `-`
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.CLEAR -> {
                // Crisp terminal cross `x`
                drawLine(tint, Offset(w * 0.26f, h * 0.26f), Offset(w * 0.74f, h * 0.74f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.74f, h * 0.26f), Offset(w * 0.26f, h * 0.74f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.SYS_ADB -> {
                // Terminal prompt `>_` (Developer Options / Wireless & USB ADB)
                val chevron = Path().apply {
                    moveTo(w * 0.16f, h * 0.28f)
                    lineTo(w * 0.46f, h * 0.50f)
                    lineTo(w * 0.16f, h * 0.72f)
                }
                drawPath(chevron, tint, style = stroke)
                drawLine(tint, Offset(w * 0.54f, h * 0.72f), Offset(w * 0.86f, h * 0.72f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.SYS_WIFI -> {
                // Concentric signal arcs + anchor dot (Wi-Fi / Hotspot / DNS / VPN / NFC)
                drawArc(tint, -140f, 100f, false, Offset(w * 0.12f, h * 0.20f), Size(w * 0.76f, h * 0.76f), style = stroke)
                drawArc(tint, -135f, 90f, false, Offset(w * 0.26f, h * 0.36f), Size(w * 0.48f, h * 0.48f), style = stroke)
                drawCircle(tint, radius = sw * 0.9f, center = Offset(w * 0.50f, h * 0.76f))
            }

            PipeActionGlyph.SYS_BLUETOOTH -> {
                // Crisp geometric Bluetooth rune
                val bt = Path().apply {
                    moveTo(w * 0.28f, h * 0.32f)
                    lineTo(w * 0.72f, h * 0.68f)
                    lineTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.72f, h * 0.32f)
                    lineTo(w * 0.28f, h * 0.68f)
                }
                drawPath(bt, tint, style = stroke)
            }

            PipeActionGlyph.SYS_BATTERY -> {
                // Horizontal battery cell with terminal nub & charge bar
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.28f),
                    size = Size(w * 0.68f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.86f, h * 0.40f), Offset(w * 0.86f, h * 0.60f), sw * 1.25f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.26f, h * 0.42f), Offset(w * 0.26f, h * 0.58f), sw * 1.1f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.42f, h * 0.42f), Offset(w * 0.42f, h * 0.58f), sw * 1.1f, StrokeCap.Round)
            }

            PipeActionGlyph.SYS_DISPLAY -> {
                // Half-shaded contrast circle (Display / Dark Mode / Brightness)
                drawCircle(tint, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.84f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.74f, h * 0.36f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.80f, h * 0.50f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.64f), Offset(w * 0.74f, h * 0.64f), sw, StrokeCap.Round)
            }

            PipeActionGlyph.SYS_SOUND -> {
                // Speaker cone + sound wave arc (Sound / Volume / DND)
                val cone = Path().apply {
                    moveTo(w * 0.16f, h * 0.40f)
                    lineTo(w * 0.32f, h * 0.40f)
                    lineTo(w * 0.54f, h * 0.22f)
                    lineTo(w * 0.54f, h * 0.78f)
                    lineTo(w * 0.32f, h * 0.60f)
                    lineTo(w * 0.16f, h * 0.60f)
                    close()
                }
                drawPath(cone, tint, style = stroke)
                drawArc(tint, -45f, 90f, false, Offset(w * 0.54f, h * 0.32f), Size(w * 0.22f, h * 0.36f), style = stroke)
                drawArc(tint, -50f, 100f, false, Offset(w * 0.58f, h * 0.22f), Size(w * 0.30f, h * 0.56f), style = stroke)
            }

            PipeActionGlyph.SYS_STORAGE -> {
                // Drive / disk enclosure with activity LED
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.22f),
                    size = Size(w * 0.72f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.16f, h * 0.56f), Offset(w * 0.84f, h * 0.56f), sw, StrokeCap.Round)
                drawCircle(tint, radius = sw * 0.75f, center = Offset(w * 0.68f, h * 0.67f))
            }

            PipeActionGlyph.SYS_SECURITY -> {
                // Padlock (Security / Privacy / Permissions)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.22f, h * 0.46f),
                    size = Size(w * 0.56f, h * 0.40f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke,
                )
                drawArc(tint, 180f, 180f, false, Offset(w * 0.32f, h * 0.16f), Size(w * 0.36f, h * 0.44f), style = stroke)
                drawCircle(tint, radius = sw * 0.75f, center = Offset(w * 0.50f, h * 0.66f))
            }

            PipeActionGlyph.SYS_NOTIF -> {
                // Notification bell
                val bell = Path().apply {
                    moveTo(w * 0.24f, h * 0.68f)
                    lineTo(w * 0.28f, h * 0.42f)
                    quadraticBezierTo(w * 0.30f, h * 0.18f, w * 0.50f, h * 0.18f)
                    quadraticBezierTo(w * 0.70f, h * 0.18f, w * 0.72f, h * 0.42f)
                    lineTo(w * 0.76f, h * 0.68f)
                    close()
                }
                drawPath(bell, tint, style = stroke)
                drawLine(tint, Offset(w * 0.18f, h * 0.68f), Offset(w * 0.82f, h * 0.68f), sw, StrokeCap.Round)
                drawArc(tint, 0f, 180f, false, Offset(w * 0.41f, h * 0.70f), Size(w * 0.18f, h * 0.14f), style = stroke)
            }
        }
    }
}

/**
 * Pure mapping from any [SystemSettingShortcut] (curated or dynamically discovered) to a crisp
 * category-specific terminal glyph so `set ` scans at a glance.
 */
fun glyphForSystemSetting(shortcut: SystemSettingShortcut): PipeActionGlyph {
    if (shortcut.internalPipeSection != null) return PipeActionGlyph.SEARCH_PIPE
    val text = "${shortcut.id} ${shortcut.aliasLower} ${shortcut.titleLower} ${shortcut.keywordsLower}"
    return when {
        text.contains("adb") || text.contains("debug") || text.contains("developer") -> PipeActionGlyph.SYS_ADB
        text.contains("bluetooth") || text.contains("headset") || shortcut.aliasLower == "bt" -> PipeActionGlyph.SYS_BLUETOOTH
        text.contains("wifi") || text.contains("hotspot") || text.contains("tether") ||
            text.contains("dns") || text.contains("vpn") || text.contains("nfc") ||
            text.contains("sim") || text.contains("apn") || text.contains("cast") ||
            text.contains("network") || text.contains("internet") -> PipeActionGlyph.SYS_WIFI
        text.contains("battery") || text.contains("power") || text.contains("charge") -> PipeActionGlyph.SYS_BATTERY
        text.contains("dark") || text.contains("display") || text.contains("brightness") ||
            text.contains("refresh") || text.contains("screen") -> PipeActionGlyph.SYS_DISPLAY
        text.contains("sound") || text.contains("volume") || text.contains("dnd") ||
            text.contains("zen") || text.contains("audio") -> PipeActionGlyph.SYS_SOUND
        text.contains("notif") || text.contains("bell") -> PipeActionGlyph.SYS_NOTIF
        text.contains("storage") || text.contains("allfiles") || text.contains("disk") -> PipeActionGlyph.SYS_STORAGE
        text.contains("security") || text.contains("privacy") || text.contains("biometric") ||
            text.contains("lock") || text.contains("permission") || text.contains("apk") -> PipeActionGlyph.SYS_SECURITY
        text.contains("time") || text.contains("date") || text.contains("alarm") -> PipeActionGlyph.CLOCK
        else -> PipeActionGlyph.SETTINGS
    }
}

/**
 * Maps active search bar [PromptIntentMode] to its crisp terminal glyph for the compact scope chip.
 */
fun glyphForScopeMode(mode: PromptIntentMode): PipeActionGlyph = when (mode) {
    PromptIntentMode.FILES_ONLY,
    PromptIntentMode.DIRS_ONLY,
    PromptIntentMode.SCOPED_FOLDER -> PipeActionGlyph.OPEN_FOLDER
    PromptIntentMode.APPS_ONLY -> PipeActionGlyph.APP
    PromptIntentMode.CONTACTS_ONLY -> PipeActionGlyph.CALL
    PromptIntentMode.DIRECT_NUMBER_ONLY -> PipeActionGlyph.WHATSAPP
    PromptIntentMode.BOOKMARKS_ONLY -> PipeActionGlyph.BOOKMARK
    PromptIntentMode.FLOCCUS_ONLY -> PipeActionGlyph.FLOCCUS
    PromptIntentMode.YOUTUBE_HISTORY_ONLY -> PipeActionGlyph.PLAY_RESUME
    PromptIntentMode.DICTIONARY_ONLY -> PipeActionGlyph.DICTIONARY
    PromptIntentMode.CLIPBOARD_ONLY -> PipeActionGlyph.CLIPBOARD
    PromptIntentMode.SYSTEM_SETTINGS_ONLY -> PipeActionGlyph.SETTINGS
    PromptIntentMode.TIMER_ALARM_ONLY -> PipeActionGlyph.CLOCK
    PromptIntentMode.CALCULATOR_ONLY -> PipeActionGlyph.CALCULATOR
    PromptIntentMode.HISTORY_ONLY -> PipeActionGlyph.HISTORY
    PromptIntentMode.ADD_COMMAND -> PipeActionGlyph.QUICK_ADD
    PromptIntentMode.RM_COMMAND -> PipeActionGlyph.REMOVE
    PromptIntentMode.PIPES_LIST,
    PromptIntentMode.ENGINE_ONLY,
    PromptIntentMode.ALL -> PipeActionGlyph.SEARCH_PIPE
}

/**
 * Compact scope label for the search bar (e.g. `f`, `set`, `yth`, `all`) so typing space stays generous.
 */
fun compactScopeLabel(
    mode: PromptIntentMode,
    prefixes: PrefixConfig,
    scopedAlias: String? = null,
    engineKeyword: String? = null,
): String = when (mode) {
    PromptIntentMode.ALL -> "all"
    PromptIntentMode.SCOPED_FOLDER -> scopedAlias ?: "dir"
    PromptIntentMode.ENGINE_ONLY -> engineKeyword ?: prefixes.pipesClean
    PromptIntentMode.CONTACTS_ONLY -> prefixes.contactsClean
    PromptIntentMode.FILES_ONLY -> prefixes.filesClean
    PromptIntentMode.DIRS_ONLY -> "d/"
    PromptIntentMode.BOOKMARKS_ONLY -> prefixes.bookmarksClean
    PromptIntentMode.FLOCCUS_ONLY -> prefixes.floccusClean
    PromptIntentMode.PIPES_LIST -> prefixes.pipesClean
    PromptIntentMode.APPS_ONLY -> prefixes.appsClean
    PromptIntentMode.HISTORY_ONLY -> prefixes.historyClean
    PromptIntentMode.YOUTUBE_HISTORY_ONLY -> prefixes.youtubeHistoryClean
    PromptIntentMode.DICTIONARY_ONLY -> prefixes.dictionaryClean
    PromptIntentMode.CLIPBOARD_ONLY -> prefixes.clipboardClean
    PromptIntentMode.SYSTEM_SETTINGS_ONLY -> prefixes.systemSettingsClean
    PromptIntentMode.DIRECT_NUMBER_ONLY -> "wa"
    PromptIntentMode.TIMER_ALARM_ONLY -> "clk"
    PromptIntentMode.CALCULATOR_ONLY -> "="
    PromptIntentMode.ADD_COMMAND -> "+"
    PromptIntentMode.RM_COMMAND -> "-"
}

/**
 * Compact terminal-styled `[ <icon> ]` button matching `AsciiButton` (`[ = ]`, `[ x ]`)
 * in exact height, bracket framing, and monospace aesthetic.
 */
@Composable
fun AsciiBracketIconButton(
    glyph: PipeActionGlyph,
    onClick: () -> Unit,
    spokenLabel: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    dimmed: Boolean = false,
    tintOverride: Color? = null,
) {
    val c = LocalAscii.current
    val haptics = LocalHapticFeedback.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val ink = tintOverride ?: when {
        primary -> c.pink
        dimmed -> c.dim
        else -> c.cyan
    }
    val effectiveInk = if (pressed) c.bg else ink
    val bgColor = if (pressed) ink else Color.Transparent

    Box(
        modifier = modifier
            .heightIn(min = 36.dp)
            .widthIn(min = 32.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(bgColor)
            .clickable(
                interactionSource = src,
                indication = null,
                role = Role.Button,
                onClick = {
                    runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    onClick()
                },
            )
            .semantics { contentDescription = spokenLabel }
            .padding(horizontal = 3.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            AsciiText(
                text = "[",
                style = AsciiType.body,
                color = effectiveInk,
                softWrap = false,
            )
            PipeActionIcon(
                glyph = glyph,
                tint = effectiveInk,
                modifier = Modifier.size(12.dp),
            )
            AsciiText(
                text = "]",
                style = AsciiType.body,
                color = effectiveInk,
                softWrap = false,
            )
        }
    }
}

/**
 * Unified `4x2` terminal-cell framed icon badge snapped to the EXACT same pixel grid as
 * `CellBitmapImage` (`AsciiFileTypeBadge`, `AsciiContactAvatar`, `AsciiFaviconBadge`, `AsciiYouTubeThumbBadge`),
 * so every title column across unified search lines up on one razor-straight vertical line.
 */
@Composable
fun AsciiCategoryIconBadge(
    glyph: PipeActionGlyph,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val c = LocalAscii.current
    val grid = LocalGridMetrics.current
    val density = LocalDensity.current
    val widthDp = with(density) { (UNIFIED_THUMB_COLS * grid.cellWidthPx).toDp() }
    val heightDp = with(density) { (UNIFIED_THUMB_ROWS * grid.lineHeightPx).toDp() }
    Box(
        modifier = modifier
            .padding(end = 6.dp)
            .size(width = widthDp, height = heightDp)
            .background(c.surface)
            .border(1.dp, tint.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center,
    ) {
        PipeActionIcon(
            glyph = glyph,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
    }
}

/**
 * Unified `4x2` terminal-cell badge displaying an installed app's real launcher icon
 * inside the crisp `1dp`-bordered terminal frame, with optional monochrome terminal desaturation.
 */
@Composable
fun AsciiAppIconBadge(
    packageName: String,
    fallbackText: String,
    fallbackTint: Color = LocalAscii.current.accent,
    monochromeTint: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember(packageName) {
        mutableStateOf(com.sujan.pipe.data.DeviceIntegrationManager.peekMemoryAppIcon(packageName))
    }
    LaunchedEffect(packageName) {
        if (bitmap == null && packageName.isNotBlank()) {
            bitmap = withContext(Dispatchers.IO) {
                com.sujan.pipe.data.DeviceIntegrationManager.loadAppIconBitmap(context, packageName, 96)
            }
        }
    }
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    val monoFilter = remember(monochromeTint) {
        if (monochromeTint) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else null
    }
    CellBitmapImage(
        bitmap = imageBitmap,
        contentDescription = "app icon for $fallbackText",
        cellCols = UNIFIED_THUMB_COLS,
        cellRows = UNIFIED_THUMB_ROWS,
        placeholderText = fallbackText.trim().uppercase().take(3),
        placeholderColor = fallbackTint,
        fitInside = true,
        colorFilter = monoFilter,
        modifier = modifier.padding(end = 6.dp),
    )
}

/**
 * Extracts a clean file extension for "Ignore all .ext files" actions (e.g. `position.sabp.dat` -> `dat`).
 * Returns null for directories or files without an extension.
 */
fun extractFileExtensionForExclude(fileName: String, isDirectory: Boolean): String? {
    if (isDirectory) return null
    val trimmed = fileName.trim()
    val dotIdx = trimmed.lastIndexOf('.')
    if (dotIdx <= 0 || dotIdx >= trimmed.length - 1) return null
    val ext = trimmed.substring(dotIdx + 1).lowercase()
    return if (ext.length in 1..12 && ext.all { it.isLetterOrDigit() }) ext else null
}

/**
 * Human-readable header label for the currently targeted PaletteItem in the Actions Menu.
 */
fun describeActionTarget(item: PaletteItem?): Pair<String, String> = when (item) {
    null -> "Pipe Actions" to "quick tools & app shortcuts"
    is PaletteItem.FileAction -> item.file.name to (if (item.file.isDirectory) "folder" else item.file.parentName)
    is PaletteItem.AppAction -> item.app.label to item.app.packageName
    is PaletteItem.AppShortcutAction -> "${item.shortcut.appLabel} - ${item.shortcut.effectiveShortLabel}" to "shortcut"
    is PaletteItem.ContactAction -> item.contact.displayName to item.contact.phoneNumber
    is PaletteItem.DirectNumberAction -> item.rawPhone to "direct number"
    is PaletteItem.BookmarkAction -> item.bookmark.title to item.bookmark.target
    is PaletteItem.FloccusBookmarkAction -> (item.bookmark?.title ?: item.setupTitle) to (item.bookmark?.hostLower?.ifBlank { "floccus" } ?: "floccus")
    is PaletteItem.EngineAction -> item.engine.name to "|${item.engine.keyword}"
    is PaletteItem.YouTubeWatchAction -> (item.entry?.title ?: item.setupTitle) to (item.entry?.channel?.ifBlank { "youtube" } ?: "youtube")
    is PaletteItem.HistoryAction -> item.entry.rawInput to item.entry.resolvedUrl
    is PaletteItem.DirectUrlAction -> item.displayHost to item.targetUrl
    is PaletteItem.DictionaryAction -> (item.entry?.word ?: item.setupTitle) to "dictionary"
    is PaletteItem.SystemSettingAction -> item.shortcut.title to "system setting"
    is PaletteItem.TimerAlarmAction -> item.title to item.subtitle
    is PaletteItem.ClipboardAction -> item.title to item.subtitle
    is PaletteItem.QuickAddAction -> item.title to item.subtitle
    is PaletteItem.QuickRemoveAction -> item.displayTitle to item.aliasOrKeyword
    is PaletteItem.CalculatorAction -> item.formattedValue.ifEmpty { item.expression } to "calculator"
}

/**
 * Builds the contextual Raycast-style Actions list for [item].
 * ALWAYS appends `Quick Add` and `Open Pipe App` so both are reachable from every Actions menu.
 */
fun buildOverlayActionsForItem(
    item: PaletteItem?,
    canOpenAliasEditor: Boolean,
    canDeleteEngine: Boolean,
    onExecutePrimary: (PaletteItem) -> Unit,
    onOpenAliasEditor: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onHideItem: (PaletteItem) -> Unit,
    onExcludeFolderPath: (String, String) -> Unit,
    onExcludeExtension: (String) -> Unit,
    onPreviewImage: (LocalFileItem) -> Unit,
    onShareFile: (LocalFileItem) -> Unit,
    onOpenContainingFolder: (LocalFileItem) -> Unit,
    onToggleFolderPeek: (String) -> Unit,
    onBookmarkFile: (LocalFileItem) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onCallContact: (ContactItem) -> Unit,
    onSmsContact: (ContactItem) -> Unit,
    onWhatsAppContact: (ContactItem) -> Unit,
    onWhatsAppBusinessContact: (ContactItem) -> Unit,
    onDirectWhatsAppPersonal: (String, String) -> Unit,
    onDirectWhatsAppBusiness: (String, String) -> Unit,
    onDirectDial: (String) -> Unit,
    onDirectSms: (String) -> Unit,
    onDirectSaveContact: (String) -> Unit,
    onEditBookmark: (PipeBookmark) -> Unit,
    onDeleteBookmark: (PipeBookmark) -> Unit,
    onEditEngine: (SearchEngine) -> Unit,
    onDeleteEngine: (SearchEngine) -> Unit,
    onDeleteHistory: (SearchHistoryEntry) -> Unit,
    onOpenYouTubeWatch: (YouTubeWatchEntry, Boolean) -> Unit,
    onDeleteYouTubeWatch: (YouTubeWatchEntry) -> Unit,
    onOpenTimerAlarmClockUi: (PaletteItem.TimerAlarmAction) -> Unit,
    onJumpQuery: (String) -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onOpenFullApp: () -> Unit,
): List<OverlayActionEntry> {
    val actions = mutableListOf<OverlayActionEntry>()

    when (item) {
        null -> {
            actions += OverlayActionEntry(
                id = "idle_recent",
                glyph = PipeActionGlyph.OPEN_FOLDER,
                title = "Browse Recent Files",
                subtitle = "f recent",
                keywords = "files recent downloads screenshots",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onJumpQuery("f recent") },
            )
            actions += OverlayActionEntry(
                id = "idle_calc",
                glyph = PipeActionGlyph.CALCULATOR,
                title = "Open T9 Calculator",
                subtitle = "math & history tape",
                keywords = "calc math = numbers",
                tone = OverlayActionTone.ACCENT,
                onInvoke = onOpenCalculator,
            )
            actions += OverlayActionEntry(
                id = "idle_clip",
                glyph = PipeActionGlyph.COPY,
                title = "Clipboard Tools",
                subtitle = "clean url, call, save, copy",
                keywords = "clip paste text url",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onJumpQuery("clip") },
            )
        }

        is PaletteItem.FileAction -> {
            val f = item.file
            actions += OverlayActionEntry(
                id = "file_open",
                glyph = PipeActionGlyph.OPEN,
                title = if (f.isDirectory) "Open Folder" else "Open File",
                subtitle = f.name,
                keywords = "open launch view",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
            if (f.isImageFile) {
                actions += OverlayActionEntry(
                    id = "file_preview",
                    glyph = PipeActionGlyph.PREVIEW,
                    title = "Quick Image Preview",
                    subtitle = "view full image inside Pipe",
                    keywords = "preview view photo image",
                    tone = OverlayActionTone.ACCENT,
                    onInvoke = { onPreviewImage(f) },
                )
            }
            if (f.isDirectory) {
                actions += OverlayActionEntry(
                    id = "file_peek",
                    glyph = PipeActionGlyph.OPEN_FOLDER,
                    title = "Peek Files Inside",
                    subtitle = "expand direct children inline",
                    keywords = "peek list children browse",
                    tone = OverlayActionTone.ACCENT,
                    onInvoke = { onToggleFolderPeek(f.absolutePath) },
                )
            } else {
                actions += OverlayActionEntry(
                    id = "file_share",
                    glyph = PipeActionGlyph.SHARE,
                    title = "Share File",
                    subtitle = "send to another app",
                    keywords = "share send export",
                    tone = OverlayActionTone.GOOD,
                    onInvoke = { onShareFile(f) },
                )
                val parentDir = File(f.absolutePath).parent
                if (!parentDir.isNullOrBlank()) {
                    actions += OverlayActionEntry(
                        id = "file_open_parent",
                        glyph = PipeActionGlyph.OPEN_FOLDER,
                        title = "Open Containing Folder",
                        subtitle = f.parentName,
                        keywords = "folder parent directory reveal",
                        tone = OverlayActionTone.NORMAL,
                        onInvoke = { onOpenContainingFolder(f) },
                    )
                }
            }
            actions += OverlayActionEntry(
                id = "file_copy_path",
                glyph = PipeActionGlyph.COPY,
                title = "Copy Full Path",
                subtitle = f.absolutePath.removePrefix("/storage/emulated/0/"),
                keywords = "copy path clipboard",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onCopyText(f.absolutePath, "copied path") },
            )
            actions += OverlayActionEntry(
                id = "file_bookmark",
                glyph = PipeActionGlyph.BOOKMARK,
                title = if (f.isDirectory) "Bookmark Folder" else "Bookmark File",
                subtitle = "pin with custom alias",
                keywords = "bookmark pin save",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onBookmarkFile(f) },
            )
            if (canOpenAliasEditor) {
                actions += OverlayActionEntry(
                    id = "file_alias",
                    glyph = PipeActionGlyph.ALIAS,
                    title = "Set Quick @Alias",
                    subtitle = "jump to #1 with a short keyword",
                    keywords = "alias shortcut keyword pin",
                    tone = OverlayActionTone.NORMAL,
                    onInvoke = onOpenAliasEditor,
                )
            }
            actions += OverlayActionEntry(
                id = "file_hide",
                glyph = PipeActionGlyph.HIDE_ITEM,
                title = if (f.isDirectory) "Hide Folder From Results" else "Hide File From Results",
                subtitle = "remove this item from search (reversible in Settings)",
                keywords = "hide remove ignore result",
                tone = OverlayActionTone.WARN,
                onInvoke = { onHideItem(item) },
            )
            val exactFolderToExclude = if (f.isDirectory) f.absolutePath else File(f.absolutePath).parent
            val folderLabel = if (f.isDirectory) f.name else f.parentName.trimEnd('/')
            if (!exactFolderToExclude.isNullOrBlank() && exactFolderToExclude != "/storage/emulated/0") {
                actions += OverlayActionEntry(
                    id = "file_exclude_folder",
                    glyph = PipeActionGlyph.EXCLUDE_FOLDER,
                    title = if (f.isDirectory) "Exclude This Folder From Index" else "Exclude Folder \"$folderLabel\"",
                    subtitle = exactFolderToExclude.removePrefix("/storage/emulated/0/"),
                    keywords = "exclude folder stop index path",
                    tone = OverlayActionTone.WARN,
                    onInvoke = { onExcludeFolderPath(exactFolderToExclude, folderLabel) },
                )
            }
            val ext = extractFileExtensionForExclude(f.name, f.isDirectory)
            if (ext != null) {
                actions += OverlayActionEntry(
                    id = "file_exclude_ext",
                    glyph = PipeActionGlyph.EXCLUDE_EXT,
                    title = "Ignore All .$ext Files",
                    subtitle = "exclude .$ext file type from index",
                    keywords = "exclude ignore extension filetype .$ext",
                    tone = OverlayActionTone.DANGER,
                    onInvoke = { onExcludeExtension(ext) },
                )
            }
        }

        is PaletteItem.AppAction -> {
            actions += OverlayActionEntry(
                id = "app_launch",
                glyph = PipeActionGlyph.OPEN,
                title = "Launch ${item.app.label}",
                subtitle = item.app.packageName,
                keywords = "open launch run",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
            actions += OverlayActionEntry(
                id = "app_info",
                glyph = PipeActionGlyph.APP_INFO,
                title = "App Info & Permissions",
                subtitle = "storage, cache, force stop",
                keywords = "info settings permissions storage",
                tone = OverlayActionTone.ACCENT,
                onInvoke = { onAppInfo(item.app.packageName) },
            )
            if (canOpenAliasEditor) {
                actions += OverlayActionEntry(
                    id = "app_alias",
                    glyph = PipeActionGlyph.ALIAS,
                    title = "Set Quick @Alias",
                    subtitle = "assign short trigger keyword",
                    keywords = "alias shortcut",
                    tone = OverlayActionTone.NORMAL,
                    onInvoke = onOpenAliasEditor,
                )
            }
            actions += OverlayActionEntry(
                id = "app_hide",
                glyph = PipeActionGlyph.HIDE_ITEM,
                title = "Hide App From Results",
                subtitle = "stop showing ${item.app.label} in search",
                keywords = "hide remove ignore app",
                tone = OverlayActionTone.WARN,
                onInvoke = { onHideItem(item) },
            )
            actions += OverlayActionEntry(
                id = "app_uninstall",
                glyph = PipeActionGlyph.UNINSTALL,
                title = "Uninstall App",
                subtitle = item.app.packageName,
                keywords = "uninstall delete remove",
                tone = OverlayActionTone.DANGER,
                onInvoke = { onUninstallApp(item.app.packageName) },
            )
        }

        is PaletteItem.AppShortcutAction -> {
            actions += OverlayActionEntry(
                id = "sc_launch",
                glyph = PipeActionGlyph.OPEN,
                title = "Open ${item.shortcut.effectiveShortLabel}",
                subtitle = item.shortcut.appLabel,
                keywords = "open launch",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
            actions += OverlayActionEntry(
                id = "sc_info",
                glyph = PipeActionGlyph.APP_INFO,
                title = "Open ${item.shortcut.appLabel} App Info",
                subtitle = item.shortcut.packageName,
                keywords = "info settings",
                tone = OverlayActionTone.ACCENT,
                onInvoke = { onAppInfo(item.shortcut.packageName) },
            )
            if (canOpenAliasEditor) {
                actions += OverlayActionEntry(
                    id = "sc_alias",
                    glyph = PipeActionGlyph.ALIAS,
                    title = "Set Quick @Alias",
                    subtitle = "assign short trigger keyword",
                    keywords = "alias shortcut",
                    tone = OverlayActionTone.NORMAL,
                    onInvoke = onOpenAliasEditor,
                )
            }
            actions += OverlayActionEntry(
                id = "sc_hide",
                glyph = PipeActionGlyph.HIDE_ITEM,
                title = "Hide Shortcut From Results",
                subtitle = "stop showing this shortcut in search",
                keywords = "hide remove ignore",
                tone = OverlayActionTone.WARN,
                onInvoke = { onHideItem(item) },
            )
        }

        is PaletteItem.ContactAction -> {
            actions += OverlayActionEntry(
                id = "c_call",
                glyph = PipeActionGlyph.CALL,
                title = "Call ${item.contact.displayName}",
                subtitle = item.contact.phoneNumber,
                keywords = "call dial phone",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onCallContact(item.contact) },
            )
            actions += OverlayActionEntry(
                id = "c_wa",
                glyph = PipeActionGlyph.WHATSAPP,
                title = "WhatsApp Chat",
                subtitle = item.contact.phoneNumber,
                keywords = "whatsapp wa message",
                tone = OverlayActionTone.GOOD,
                onInvoke = { onWhatsAppContact(item.contact) },
            )
            actions += OverlayActionEntry(
                id = "c_wab",
                glyph = PipeActionGlyph.WHATSAPP_BIZ,
                title = "WhatsApp Business Chat",
                subtitle = item.contact.phoneNumber,
                keywords = "whatsapp business wab",
                tone = OverlayActionTone.ACCENT,
                onInvoke = { onWhatsAppBusinessContact(item.contact) },
            )
            actions += OverlayActionEntry(
                id = "c_sms",
                glyph = PipeActionGlyph.SMS,
                title = "Send SMS",
                subtitle = item.contact.phoneNumber,
                keywords = "sms text message",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onSmsContact(item.contact) },
            )
            actions += OverlayActionEntry(
                id = "c_copy",
                glyph = PipeActionGlyph.COPY,
                title = "Copy Phone Number",
                subtitle = item.contact.phoneNumber,
                keywords = "copy number clipboard",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onCopyText(item.contact.phoneNumber, "copied ${item.contact.phoneNumber}") },
            )
            if (canOpenAliasEditor) {
                actions += OverlayActionEntry(
                    id = "c_alias",
                    glyph = PipeActionGlyph.ALIAS,
                    title = "Set Quick @Alias",
                    subtitle = "assign short trigger keyword",
                    keywords = "alias shortcut",
                    tone = OverlayActionTone.NORMAL,
                    onInvoke = onOpenAliasEditor,
                )
            }
            actions += OverlayActionEntry(
                id = "c_hide",
                glyph = PipeActionGlyph.HIDE_ITEM,
                title = "Hide Contact From Results",
                subtitle = "remove from Pipe search results",
                keywords = "hide remove ignore contact",
                tone = OverlayActionTone.WARN,
                onInvoke = { onHideItem(item) },
            )
        }

        is PaletteItem.DirectNumberAction -> {
            actions += OverlayActionEntry(
                id = "num_wa",
                glyph = PipeActionGlyph.WHATSAPP,
                title = "Open in WhatsApp",
                subtitle = item.rawPhone,
                keywords = "whatsapp wa",
                tone = OverlayActionTone.GOOD,
                onInvoke = { onDirectWhatsAppPersonal(item.normalizedWhatsAppDigits, item.messageText) },
            )
            actions += OverlayActionEntry(
                id = "num_wab",
                glyph = PipeActionGlyph.WHATSAPP_BIZ,
                title = "Open in WhatsApp Business",
                subtitle = item.rawPhone,
                keywords = "whatsapp business wab",
                tone = OverlayActionTone.ACCENT,
                onInvoke = { onDirectWhatsAppBusiness(item.normalizedWhatsAppDigits, item.messageText) },
            )
            actions += OverlayActionEntry(
                id = "num_call",
                glyph = PipeActionGlyph.CALL,
                title = "Dial Number",
                subtitle = item.rawPhone,
                keywords = "call dial",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onDirectDial(item.rawPhone) },
            )
            actions += OverlayActionEntry(
                id = "num_sms",
                glyph = PipeActionGlyph.SMS,
                title = "Send SMS",
                subtitle = item.rawPhone,
                keywords = "sms text",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onDirectSms(item.rawPhone) },
            )
            actions += OverlayActionEntry(
                id = "num_save",
                glyph = PipeActionGlyph.BOOKMARK,
                title = "Save as Contact",
                subtitle = item.rawPhone,
                keywords = "save add contact",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onDirectSaveContact(item.rawPhone) },
            )
            actions += OverlayActionEntry(
                id = "num_copy",
                glyph = PipeActionGlyph.COPY,
                title = "Copy Number",
                subtitle = item.rawPhone,
                keywords = "copy phone",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onCopyText(item.rawPhone, "copied ${item.rawPhone}") },
            )
        }

        is PaletteItem.YouTubeWatchAction -> {
            val entry = item.entry
            if (entry != null && !item.isSetupPrompt) {
                actions += OverlayActionEntry(
                    id = "yt_resume",
                    glyph = PipeActionGlyph.PLAY_RESUME,
                    title = if (entry.hasResumePosition) "Resume Video (${entry.formattedPosition})" else "Watch Video",
                    subtitle = entry.subtitleSummary(),
                    keywords = "resume play open",
                    tone = OverlayActionTone.PRIMARY,
                    onInvoke = { onOpenYouTubeWatch(entry, true) },
                )
                if (entry.hasResumePosition) {
                    actions += OverlayActionEntry(
                        id = "yt_start",
                        glyph = PipeActionGlyph.PLAY_START,
                        title = "Watch From Start (0:00)",
                        subtitle = entry.title,
                        keywords = "start restart beginning",
                        tone = OverlayActionTone.ACCENT,
                        onInvoke = { onOpenYouTubeWatch(entry, false) },
                    )
                }
                actions += OverlayActionEntry(
                    id = "yt_copy_url",
                    glyph = PipeActionGlyph.COPY,
                    title = "Copy Video Link",
                    subtitle = entry.watchUrl,
                    keywords = "copy url link",
                    tone = OverlayActionTone.NORMAL,
                    onInvoke = { onCopyText(entry.watchUrl, "copied video link") },
                )
                actions += OverlayActionEntry(
                    id = "yt_delete",
                    glyph = PipeActionGlyph.DELETE,
                    title = "Remove From Watch History",
                    subtitle = entry.title,
                    keywords = "delete remove hide",
                    tone = OverlayActionTone.DANGER,
                    onInvoke = { onDeleteYouTubeWatch(entry) },
                )
            } else {
                actions += OverlayActionEntry(
                    id = "yt_setup",
                    glyph = PipeActionGlyph.OPEN,
                    title = "Configure Watch History",
                    subtitle = item.setupSubtitle,
                    keywords = "setup enable",
                    tone = OverlayActionTone.PRIMARY,
                    onInvoke = { onExecutePrimary(item) },
                )
            }
        }

        is PaletteItem.BookmarkAction -> {
            val bm = item.bookmark
            actions += OverlayActionEntry(
                id = "bm_open",
                glyph = PipeActionGlyph.OPEN,
                title = "Open ${bm.title}",
                subtitle = bm.target,
                keywords = "open launch",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
            actions += OverlayActionEntry(
                id = "bm_copy",
                glyph = PipeActionGlyph.COPY,
                title = if (bm.kind == BookmarkKind.LINK) "Copy URL" else "Copy Path",
                subtitle = bm.target,
                keywords = "copy target clipboard",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onCopyText(bm.target, "copied ${bm.title}") },
            )
            actions += OverlayActionEntry(
                id = "bm_edit",
                glyph = PipeActionGlyph.EDIT,
                title = "Edit Bookmark",
                subtitle = bm.alias.ifBlank { bm.title },
                keywords = "edit modify",
                tone = OverlayActionTone.ACCENT,
                onInvoke = { onEditBookmark(bm) },
            )
            if (canOpenAliasEditor) {
                actions += OverlayActionEntry(
                    id = "bm_alias",
                    glyph = PipeActionGlyph.ALIAS,
                    title = "Set Quick @Alias",
                    subtitle = "assign short trigger keyword",
                    keywords = "alias shortcut",
                    tone = OverlayActionTone.NORMAL,
                    onInvoke = onOpenAliasEditor,
                )
            }
            actions += OverlayActionEntry(
                id = "bm_hide",
                glyph = PipeActionGlyph.HIDE_ITEM,
                title = "Hide From Results",
                subtitle = "temporarily hide without deleting",
                keywords = "hide ignore",
                tone = OverlayActionTone.WARN,
                onInvoke = { onHideItem(item) },
            )
            actions += OverlayActionEntry(
                id = "bm_delete",
                glyph = PipeActionGlyph.DELETE,
                title = "Delete Bookmark",
                subtitle = bm.title,
                keywords = "delete remove",
                tone = OverlayActionTone.DANGER,
                onInvoke = { onDeleteBookmark(bm) },
            )
        }

        is PaletteItem.FloccusBookmarkAction -> {
            val fb = item.bookmark
            if (fb != null && !item.isSetupPrompt) {
                actions += OverlayActionEntry(
                    id = "fl_open",
                    glyph = PipeActionGlyph.OPEN,
                    title = "Open ${fb.title}",
                    subtitle = fb.hostLower.ifBlank { fb.url },
                    keywords = "open url",
                    tone = OverlayActionTone.PRIMARY,
                    onInvoke = { onExecutePrimary(item) },
                )
                actions += OverlayActionEntry(
                    id = "fl_copy",
                    glyph = PipeActionGlyph.COPY,
                    title = "Copy URL",
                    subtitle = fb.url,
                    keywords = "copy url link",
                    tone = OverlayActionTone.NORMAL,
                    onInvoke = { onCopyText(fb.url, "copied ${fb.title}") },
                )
                if (canOpenAliasEditor) {
                    actions += OverlayActionEntry(
                        id = "fl_alias",
                        glyph = PipeActionGlyph.ALIAS,
                        title = "Set Quick @Alias",
                        subtitle = "assign short trigger keyword",
                        keywords = "alias shortcut",
                        tone = OverlayActionTone.NORMAL,
                        onInvoke = onOpenAliasEditor,
                    )
                }
                actions += OverlayActionEntry(
                    id = "fl_hide",
                    glyph = PipeActionGlyph.HIDE_ITEM,
                    title = "Hide Bookmark From Results",
                    subtitle = "stop showing in search results",
                    keywords = "hide remove ignore",
                    tone = OverlayActionTone.WARN,
                    onInvoke = { onHideItem(item) },
                )
            } else {
                actions += OverlayActionEntry(
                    id = "fl_setup",
                    glyph = PipeActionGlyph.OPEN,
                    title = "Configure Floccus Sync",
                    subtitle = item.setupSubtitle,
                    keywords = "setup sync",
                    tone = OverlayActionTone.PRIMARY,
                    onInvoke = { onExecutePrimary(item) },
                )
            }
        }

        is PaletteItem.EngineAction -> {
            actions += OverlayActionEntry(
                id = "eng_run",
                glyph = PipeActionGlyph.OPEN,
                title = if (item.query.isNotBlank()) "Search ${item.engine.name}" else "Open ${item.engine.name}",
                subtitle = item.targetUrl,
                keywords = "search open run",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
            actions += OverlayActionEntry(
                id = "eng_copy",
                glyph = PipeActionGlyph.COPY,
                title = "Copy Target URL",
                subtitle = item.targetUrl,
                keywords = "copy url",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onCopyText(item.targetUrl, "copied search URL") },
            )
            actions += OverlayActionEntry(
                id = "eng_edit",
                glyph = PipeActionGlyph.EDIT,
                title = "Edit Search Pipe",
                subtitle = "|${item.engine.keyword}",
                keywords = "edit modify pipe",
                tone = OverlayActionTone.ACCENT,
                onInvoke = { onEditEngine(item.engine) },
            )
            if (canDeleteEngine) {
                actions += OverlayActionEntry(
                    id = "eng_delete",
                    glyph = PipeActionGlyph.DELETE,
                    title = "Delete Search Pipe",
                    subtitle = item.engine.name,
                    keywords = "delete remove",
                    tone = OverlayActionTone.DANGER,
                    onInvoke = { onDeleteEngine(item.engine) },
                )
            }
        }

        is PaletteItem.HistoryAction -> {
            actions += OverlayActionEntry(
                id = "hist_open",
                glyph = PipeActionGlyph.OPEN,
                title = "Open Result",
                subtitle = item.entry.resolvedUrl,
                keywords = "open launch",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
            actions += OverlayActionEntry(
                id = "hist_copy",
                glyph = PipeActionGlyph.COPY,
                title = "Copy URL",
                subtitle = item.entry.resolvedUrl,
                keywords = "copy url",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onCopyText(item.entry.resolvedUrl, "copied URL") },
            )
            actions += OverlayActionEntry(
                id = "hist_hide",
                glyph = PipeActionGlyph.HIDE_ITEM,
                title = "Hide From Results",
                subtitle = "stop surfacing this history item",
                keywords = "hide ignore",
                tone = OverlayActionTone.WARN,
                onInvoke = { onHideItem(item) },
            )
            actions += OverlayActionEntry(
                id = "hist_del",
                glyph = PipeActionGlyph.DELETE,
                title = "Delete History Entry",
                subtitle = item.entry.rawInput,
                keywords = "delete remove",
                tone = OverlayActionTone.DANGER,
                onInvoke = { onDeleteHistory(item.entry) },
            )
        }

        is PaletteItem.DirectUrlAction -> {
            actions += OverlayActionEntry(
                id = "url_open",
                glyph = PipeActionGlyph.OPEN,
                title = "Open ${item.displayHost}",
                subtitle = item.targetUrl,
                keywords = "open browser",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
            actions += OverlayActionEntry(
                id = "url_copy",
                glyph = PipeActionGlyph.COPY,
                title = "Copy URL",
                subtitle = item.targetUrl,
                keywords = "copy url",
                tone = OverlayActionTone.NORMAL,
                onInvoke = { onCopyText(item.targetUrl, "copied URL") },
            )
        }

        is PaletteItem.DictionaryAction -> {
            val e = item.entry
            if (e != null && !item.isSetupPrompt) {
                actions += OverlayActionEntry(
                    id = "dict_open",
                    glyph = PipeActionGlyph.PREVIEW,
                    title = "Read Full Definition",
                    subtitle = "${e.word} (${e.partOfSpeech})",
                    keywords = "read open definition",
                    tone = OverlayActionTone.PRIMARY,
                    onInvoke = { onExecutePrimary(item) },
                )
                actions += OverlayActionEntry(
                    id = "dict_copy",
                    glyph = PipeActionGlyph.COPY,
                    title = "Copy Definition",
                    subtitle = e.definition,
                    keywords = "copy definition text",
                    tone = OverlayActionTone.NORMAL,
                    onInvoke = { onCopyText("${e.word} (${e.partOfSpeech}): ${e.definition}", "copied ${e.word}") },
                )
            } else {
                actions += OverlayActionEntry(
                    id = "dict_setup",
                    glyph = PipeActionGlyph.OPEN,
                    title = "Link Offline Dictionary",
                    subtitle = item.setupSubtitle,
                    keywords = "setup dictionary",
                    tone = OverlayActionTone.PRIMARY,
                    onInvoke = { onExecutePrimary(item) },
                )
            }
        }

        is PaletteItem.SystemSettingAction -> {
            actions += OverlayActionEntry(
                id = "sys_open",
                glyph = PipeActionGlyph.OPEN,
                title = "Open ${item.shortcut.title}",
                subtitle = item.shortcut.subtitle,
                keywords = "open setting",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
            if (canOpenAliasEditor) {
                actions += OverlayActionEntry(
                    id = "sys_alias",
                    glyph = PipeActionGlyph.ALIAS,
                    title = "Set Quick @Alias",
                    subtitle = "assign short trigger keyword",
                    keywords = "alias shortcut",
                    tone = OverlayActionTone.NORMAL,
                    onInvoke = onOpenAliasEditor,
                )
            }
            actions += OverlayActionEntry(
                id = "sys_hide",
                glyph = PipeActionGlyph.HIDE_ITEM,
                title = "Hide Setting From Results",
                subtitle = "stop showing in search results",
                keywords = "hide remove ignore",
                tone = OverlayActionTone.WARN,
                onInvoke = { onHideItem(item) },
            )
        }

        is PaletteItem.TimerAlarmAction -> {
            actions += OverlayActionEntry(
                id = "clk_run",
                glyph = PipeActionGlyph.CLOCK,
                title = item.title,
                subtitle = "start immediately",
                keywords = "start timer alarm",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
            actions += OverlayActionEntry(
                id = "clk_ui",
                glyph = PipeActionGlyph.OPEN,
                title = "Open in Clock App",
                subtitle = "confirm before starting",
                keywords = "clock ui confirm",
                tone = OverlayActionTone.ACCENT,
                onInvoke = { onOpenTimerAlarmClockUi(item) },
            )
        }

        is PaletteItem.ClipboardAction -> {
            actions += OverlayActionEntry(
                id = "clip_run",
                glyph = PipeActionGlyph.OPEN,
                title = item.title,
                subtitle = item.subtitle,
                keywords = "run execute",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
            if (item.payloadText.isNotBlank()) {
                actions += OverlayActionEntry(
                    id = "clip_copy",
                    glyph = PipeActionGlyph.COPY,
                    title = "Copy Payload",
                    subtitle = item.payloadText,
                    keywords = "copy text",
                    tone = OverlayActionTone.NORMAL,
                    onInvoke = { onCopyText(item.payloadText, "copied text") },
                )
            }
        }

        is PaletteItem.CalculatorAction -> {
            actions += OverlayActionEntry(
                id = "calc_t9",
                glyph = PipeActionGlyph.CALCULATOR,
                title = "Open T9 Calculator",
                subtitle = item.formattedValue.ifEmpty { item.expression },
                keywords = "calc t9 open",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
            if (item.isValid && item.plainValue.isNotBlank()) {
                actions += OverlayActionEntry(
                    id = "calc_copy",
                    glyph = PipeActionGlyph.COPY,
                    title = "Copy Result (${item.formattedValue})",
                    subtitle = item.plainValue,
                    keywords = "copy result value",
                    tone = OverlayActionTone.GOOD,
                    onInvoke = { onCopyText(item.plainValue, "copied ${item.formattedValue}") },
                )
            }
        }

        is PaletteItem.QuickAddAction,
        is PaletteItem.QuickRemoveAction -> {
            actions += OverlayActionEntry(
                id = "item_run",
                glyph = PipeActionGlyph.OPEN,
                title = "Run Action",
                subtitle = describeActionTarget(item).first,
                keywords = "run open execute",
                tone = OverlayActionTone.PRIMARY,
                onInvoke = { onExecutePrimary(item) },
            )
        }
    }

    // ALWAYS present in EVERY Actions menu (both item-specific and idle)
    actions += OverlayActionEntry(
        id = "global_quick_add",
        glyph = PipeActionGlyph.QUICK_ADD,
        title = "Quick Add",
        subtitle = "bookmark, search pipe, or contact",
        keywords = "add new bookmark pipe contact +",
        tone = OverlayActionTone.GOOD,
        isGlobalFooter = true,
        onInvoke = onOpenQuickAdd,
    )
    actions += OverlayActionEntry(
        id = "global_open_app",
        glyph = PipeActionGlyph.OPEN_APP,
        title = "Open Pipe App",
        subtitle = "settings, exclusions & library",
        keywords = "app main settings library home ::",
        tone = OverlayActionTone.ACCENT,
        isGlobalFooter = true,
        onInvoke = onOpenFullApp,
    )

    return actions
}

@Composable
fun OverlayActionsPanel(
    targetTitle: String,
    targetSubtitle: String,
    actions: List<OverlayActionEntry>,
    bottomAnchored: Boolean,
    glassSurface: Color,
    glassBorder: Color,
    onClose: () -> Unit,
) {
    val c = LocalAscii.current
    var filterQuery by remember { mutableStateOf("") }
    val filterFocusRequester = remember { FocusRequester() }

    BackHandler(enabled = true) {
        onClose()
    }

    LaunchedEffect(Unit) {
        runCatching { filterFocusRequester.requestFocus() }
    }

    val filtered = remember(actions, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) actions
        else actions.filter { act ->
            act.title.lowercase().contains(q) ||
                act.subtitle.lowercase().contains(q) ||
                act.keywords.lowercase().contains(q)
        }
    }

    val headerBlock: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PipeActionIcon(
                glyph = PipeActionGlyph.ACTIONS_MENU,
                tint = c.accent,
                modifier = Modifier.size(16.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                AsciiText(
                    text = targetTitle,
                    style = AsciiType.title,
                    color = c.fg,
                    maxLines = 1,
                )
                if (targetSubtitle.isNotBlank()) {
                    AsciiText(
                        text = targetSubtitle,
                        style = AsciiType.small,
                        color = c.dim,
                        maxLines = 1,
                    )
                }
            }
            AsciiButton(
                label = "< esc",
                onClick = onClose,
                spokenLabel = "close actions menu",
            )
        }
    }

    val filterBarBlock: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PipeActionIcon(
                glyph = PipeActionGlyph.ACTIONS_MENU,
                tint = c.accent,
                modifier = Modifier.size(15.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (filterQuery.isEmpty()) {
                    AsciiText(
                        text = "filter actions...",
                        style = AsciiType.body,
                        color = c.dim,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(filterFocusRequester),
                    textStyle = AsciiType.body.copy(color = c.fg),
                    cursorBrush = SolidColor(c.accent),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val top = filtered.firstOrNull()
                            if (top != null) {
                                onClose()
                                top.onInvoke()
                            } else {
                                onClose()
                            }
                        },
                    ),
                )
            }
            if (filterQuery.isNotEmpty()) {
                AsciiButton(
                    label = "x",
                    onClick = { filterQuery = "" },
                    spokenLabel = "clear filter",
                )
            } else {
                AsciiButton(
                    label = "< back",
                    onClick = onClose,
                    spokenLabel = "close actions menu",
                )
            }
        }
    }

    val listBlock: @Composable (Modifier) -> Unit = { listMod ->
        if (filtered.isEmpty()) {
            Box(
                modifier = listMod
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                AsciiText(
                    text = "no matching actions for \"$filterQuery\"",
                    style = AsciiType.small,
                    color = c.dim,
                )
            }
        } else {
            val firstGlobalIdx = filtered.indexOfFirst { it.isGlobalFooter }
            LazyColumn(
                modifier = listMod.fillMaxWidth(),
                reverseLayout = bottomAnchored,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(filtered, key = { _, act -> act.id }) { index, act ->
                    val isTop = index == 0
                    val showSectionDivider = firstGlobalIdx > 0 && index == firstGlobalIdx
                    if (showSectionDivider && !bottomAnchored) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp, horizontal = 6.dp)
                                .height(1.dp)
                                .background(glassBorder.copy(alpha = 0.55f)),
                        )
                    }

                    val iconColor = when (act.tone) {
                        OverlayActionTone.PRIMARY -> c.accent
                        OverlayActionTone.ACCENT -> c.cyan
                        OverlayActionTone.GOOD -> c.green
                        OverlayActionTone.WARN -> c.orange
                        OverlayActionTone.DANGER -> c.red
                        OverlayActionTone.NORMAL -> c.purple
                    }
                    val titleColor = when (act.tone) {
                        OverlayActionTone.DANGER -> c.red
                        OverlayActionTone.WARN -> c.orange
                        else -> c.fg
                    }
                    val src = remember { MutableInteractionSource() }
                    val pressed by src.collectIsPressedAsState()
                    val rowShape = RoundedCornerShape(8.dp)
                    val rowBg = if (pressed || isTop) glassSurface else Color.Transparent

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 42.dp)
                            .clip(rowShape)
                            .background(rowBg, rowShape)
                            .clickable(
                                interactionSource = src,
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    onClose()
                                    act.onInvoke()
                                },
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(iconColor.copy(alpha = 0.12f))
                                .border(0.75.dp, iconColor.copy(alpha = 0.45f), RoundedCornerShape(3.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            PipeActionIcon(
                                glyph = act.glyph,
                                tint = iconColor,
                                modifier = Modifier.size(12.5.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AsciiText(
                                text = act.title,
                                style = if (isTop) AsciiType.title else AsciiType.body,
                                color = titleColor,
                                maxLines = 1,
                            )
                            if (act.subtitle.isNotBlank()) {
                                AsciiText(
                                    text = act.subtitle,
                                    style = AsciiType.small,
                                    color = c.dim,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (isTop) {
                            AsciiText(
                                text = "[RET]",
                                style = AsciiType.small,
                                color = c.accent,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }

                    if (showSectionDivider && bottomAnchored) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp, horizontal = 6.dp)
                                .height(1.dp)
                                .background(glassBorder.copy(alpha = 0.55f)),
                        )
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (bottomAnchored) {
            headerBlock()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .height(1.dp)
                    .background(glassBorder),
            )
            listBlock(Modifier.weight(1f, fill = false))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .height(1.dp)
                    .background(glassBorder),
            )
            filterBarBlock()
        } else {
            filterBarBlock()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .height(1.dp)
                    .background(glassBorder),
            )
            headerBlock()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .height(1.dp)
                    .background(glassBorder.copy(alpha = 0.55f)),
            )
            listBlock(Modifier.weight(1f, fill = false))
        }
    }
}
