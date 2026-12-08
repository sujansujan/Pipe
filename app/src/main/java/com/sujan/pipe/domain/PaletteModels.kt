package com.sujan.pipe.domain

import com.sujan.pipe.model.AppShortcutItem
import com.sujan.pipe.model.BookmarkKind
import com.sujan.pipe.model.ContactItem
import com.sujan.pipe.model.ContactQuickAction
import com.sujan.pipe.model.DictionaryEntry
import com.sujan.pipe.model.FloccusBookmarkItem
import com.sujan.pipe.model.InstalledAppItem
import com.sujan.pipe.model.LocalFileItem
import com.sujan.pipe.model.PipeBookmark
import com.sujan.pipe.model.SearchEngine
import com.sujan.pipe.model.SearchHistoryEntry
import com.sujan.pipe.model.SystemSettingShortcut
import com.sujan.pipe.model.YouTubeWatchEntry
data class RouteResolution(
    val engine: SearchEngine,
    val matchedByKeyword: Boolean,
    val extractedKeyword: String?,
    val query: String,
    val targetUrl: String,
    val isHomeLaunch: Boolean,
) {
    val pipelinePreview: String
        get() = when {
            isHomeLaunch -> "echo '' | ${engine.keyword} -> ${engine.homeUrl}"
            matchedByKeyword -> "\"$query\" | ${engine.keyword} -> ${engine.name.lowercase()}"
            else -> "\"$query\" | ${engine.keyword} (default) -> ${engine.name.lowercase()}"
        }
}

enum class QuickAddKind(val tag: String, val label: String) {
    CONTACT("+c", "Contact"),
    BOOKMARK("+b", "Bookmark"),
    PIPE("+s", "Search Pipe"),
}

enum class ClipActionKind {
    OPEN_URL,
    COPY_CLEAN_URL,
    SAVE_BOOKMARK,
    CALL_NUMBER,
    WA_NUMBER,
    WAB_NUMBER,
    SAVE_CONTACT,
    COPY_TEXT,
}

enum class DirectNumberPrimaryMode(val badge: String, val label: String, val targetPackage: String?) {
    WHATSAPP_PERSONAL("wa", "WhatsApp", "com.whatsapp"),
    WHATSAPP_BUSINESS("wa.b", "WhatsApp Business", "com.whatsapp.w4b"),
    CALL("call", "Dial", null),
    SMS("sms", "SMS", null),
}

enum class PromptIntentMode(val scopeBadge: String) {
    ALL("all"),
    CONTACTS_ONLY("c:contacts"),
    FILES_ONLY("f:files"),
    DIRS_ONLY("d:folders"),
    BOOKMARKS_ONLY("b:bookmarks"),
    FLOCCUS_ONLY("fl:floccus"),
    PIPES_LIST("s:pipes"),
    APPS_ONLY("app:launcher"),
    HISTORY_ONLY("hist:history"),
    YOUTUBE_HISTORY_ONLY("yth:watch"),
    DICTIONARY_ONLY("def:dict"),
    CLIPBOARD_ONLY("clip:tools"),
    SYSTEM_SETTINGS_ONLY("set:sys"),
    DIRECT_NUMBER_ONLY("wa:num"),
    TIMER_ALARM_ONLY("clk:time"),
    CALENDAR_ONLY("cal:event"),
    CALCULATOR_ONLY("=:calc"),
    SCOPED_FOLDER("b:folder"),
    ENGINE_ONLY("s:pipe"),
    ADD_COMMAND("+add"),
    RM_COMMAND("-del"),
}

data class ParsedPromptCommand(
    val mode: PromptIntentMode,
    val filterQuery: String,
    val exactBookmark: PipeBookmark? = null,
    val scopedFolderBookmark: PipeBookmark? = null,
    val matchedEngine: SearchEngine? = null,
    val contactAction: ContactQuickAction = ContactQuickAction.CALL,
    val directNumberMode: DirectNumberPrimaryMode = DirectNumberPrimaryMode.WHATSAPP_PERSONAL,
    val isAlarmCommand: Boolean = false,
)

sealed interface PaletteItem {
    val usageKey: String
    val rankScore: Int
    val usageCount: Int

    data class EngineAction(
        val engine: SearchEngine,
        val query: String,
        val targetUrl: String,
        val isHome: Boolean,
        override val usageKey: String,
        override val rankScore: Int,
        override val usageCount: Int,
    ) : PaletteItem

    data class BookmarkAction(
        val bookmark: PipeBookmark,
        override val usageKey: String,
        override val rankScore: Int,
        override val usageCount: Int,
    ) : PaletteItem

    data class FloccusBookmarkAction(
        val bookmark: FloccusBookmarkItem?,
        val query: String = "",
        val isSetupPrompt: Boolean = false,
        val setupTitle: String = "Link Floccus Bookmarks (.xbel / .html)",
        val setupSubtitle: String = "tap to auto-detect bookmarks.xbel or pick file in Settings -> index",
        override val usageKey: String = bookmark?.usageKey ?: "floccus:setup",
        override val rankScore: Int = 9300,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class ContactAction(
        val contact: ContactItem,
        val preferredAction: ContactQuickAction = ContactQuickAction.CALL,
        override val usageKey: String,
        override val rankScore: Int,
        override val usageCount: Int,
    ) : PaletteItem

    data class AppAction(
        val app: InstalledAppItem,
        override val usageKey: String,
        override val rankScore: Int,
        override val usageCount: Int,
    ) : PaletteItem

    data class AppShortcutAction(
        val shortcut: AppShortcutItem,
        override val usageKey: String = shortcut.usageKey,
        override val rankScore: Int = 8800,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class DictionaryAction(
        val entry: DictionaryEntry?,
        val query: String,
        val isSetupPrompt: Boolean = false,
        val setupTitle: String = "Link Offline Dictionary (.tsv / .json / .gz)",
        val setupSubtitle: String = "tap to auto-detect from Download/ or pick dictionary file",
        override val usageKey: String = "dict:${entry?.wordLower ?: query.lowercase()}",
        override val rankScore: Int = 9500,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class DirectUrlAction(
        val targetUrl: String,
        val displayHost: String,
        override val usageKey: String = "url:$targetUrl",
        override val rankScore: Int = 95_000,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class ClipboardAction(
        val kind: ClipActionKind,
        val title: String,
        val subtitle: String,
        val payloadText: String,
        override val usageKey: String = "clip:${kind.name}",
        override val rankScore: Int = 9000,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class QuickAddAction(
        val kind: QuickAddKind,
        val title: String,
        val subtitle: String,
        val isReadyToCommit: Boolean,
        val arg1: String = "",
        val arg2: String = "",
        val arg3: String = "",
        val bookmarkKind: BookmarkKind = BookmarkKind.LINK,
        val editingId: String? = null,
        override val usageKey: String = "add:${kind.name}",
        override val rankScore: Int = 9000,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class QuickRemoveAction(
        val isBookmark: Boolean,
        val targetId: String,
        val aliasOrKeyword: String,
        val displayTitle: String,
        val isHistory: Boolean = false,
        override val usageKey: String = "rm:$targetId",
        override val rankScore: Int = 9000,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class FileAction(
        val file: LocalFileItem,
        override val usageKey: String,
        override val rankScore: Int,
        override val usageCount: Int,
    ) : PaletteItem

    data class HistoryAction(
        val entry: SearchHistoryEntry,
        override val usageKey: String,
        override val rankScore: Int,
        override val usageCount: Int,
    ) : PaletteItem

    data class YouTubeWatchAction(
        val entry: YouTubeWatchEntry?,
        val query: String,
        val isSetupPrompt: Boolean = false,
        val setupTitle: String = "Enable Offline YouTube Watch History",
        val setupSubtitle: String = "grant Notification Access for auto-capture, or import Takeout watch-history.json",
        override val usageKey: String = "ytw:${entry?.id ?: "setup"}",
        override val rankScore: Int = 9400,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class SystemSettingAction(
        val shortcut: SystemSettingShortcut,
        override val usageKey: String = "sys:${shortcut.id}",
        override val rankScore: Int = 9200,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class DirectNumberAction(
        val rawPhone: String,
        val normalizedWhatsAppDigits: String,
        val messageText: String = "",
        val primaryMode: DirectNumberPrimaryMode = DirectNumberPrimaryMode.WHATSAPP_PERSONAL,
        override val usageKey: String = "num:$normalizedWhatsAppDigits:${primaryMode.name}",
        override val rankScore: Int = 96_000,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class TimerAlarmAction(
        val isAlarm: Boolean,
        val totalSeconds: Int = 0,
        val hour24: Int = 0,
        val minute: Int = 0,
        val label: String = "",
        val title: String,
        val subtitle: String,
        override val usageKey: String = if (isAlarm) "alarm:$hour24:$minute" else "timer:$totalSeconds",
        override val rankScore: Int = 97_000,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class CalendarEventAction(
        val event: ParsedCalendarEvent,
        val isHintPlaceholder: Boolean = false,
        override val usageKey: String = "cal:${event.title.lowercase()}:${event.startMillis}",
        override val rankScore: Int = 97_200,
        override val usageCount: Int = 0,
    ) : PaletteItem

    data class CalculatorAction(
        val expression: String,
        val plainValue: String,
        val formattedValue: String,
        val isValid: Boolean,
        val errorMessage: String? = null,
        override val usageKey: String = "calc:t9",
        override val rankScore: Int = 98_000,
        override val usageCount: Int = 0,
    ) : PaletteItem
}

data class EngineValidationErrors(
    val nameError: String? = null,
    val keywordError: String? = null,
    val urlTemplateError: String? = null,
) {
    val isValid: Boolean
        get() = nameError == null && keywordError == null && urlTemplateError == null
}
