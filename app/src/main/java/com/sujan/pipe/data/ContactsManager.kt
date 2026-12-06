package com.sujan.pipe.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.sujan.pipe.model.ContactItem

/**
 * Device contacts loading/caching, contact photos, direct contact insertion,
 * and Call / SMS / WhatsApp launching.
 */
object ContactsManager {

    private val thumbnailCache = object : android.util.LruCache<String, android.graphics.Bitmap>(32) {}
    @Volatile
    private var memoryContactsIndex: List<ContactItem>? = null


    fun peekMemoryContacts(): List<ContactItem> = memoryContactsIndex ?: emptyList()

    fun hasContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun loadDeviceContacts(context: Context): List<ContactItem> {
        if (!hasContactsPermission(context)) return emptyList()
        val list = mutableListOf<ContactItem>()
        val seen = HashSet<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone._ID)
                val nameCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                while (cursor.moveToNext()) {
                    val id = cursor.getString(idCol).orEmpty()
                    val name = cursor.getString(nameCol)?.trim().orEmpty()
                    val num = cursor.getString(numCol)?.trim().orEmpty()
                    val photoUri = if (photoCol >= 0) cursor.getString(photoCol) else null
                    if (name.isNotEmpty() && num.isNotEmpty()) {
                        val dedupKey = "${name.lowercase()}_${num.filter { it.isDigit() }}"
                        if (seen.add(dedupKey)) {
                            list.add(ContactItem(id = id, displayName = name, phoneNumber = num, photoUri = photoUri))
                        }
                    }
                }
            }
        }
        if (list.isNotEmpty()) {
            memoryContactsIndex = list
        }
        return list
    }

    fun getCachedOrLoadContacts(context: Context): List<ContactItem> {
        memoryContactsIndex?.let { if (it.isNotEmpty()) return it }
        return loadDeviceContacts(context)
    }

    /**
     * Scans device storage using a Two-Phase Breadth-First strategy:
     * - Phase 1 collects ALL folders up to depth 5 across internal storage first, guaranteeing
     *   that every folder on the phone is searchable via `f <query>` even when `Download` has thousands of files.
     * - Phase 2 collects files with a per-directory cap so no single folder monopolizes the index.
     */
    /**
     * Comprehensive Full-Storage Indexer:
     * 1. Queries Android's `MediaStore.Files.getContentUri("external")` for all indexed files/folders.
     * 2. Walks `/storage/emulated/0` recursively with unlimited depth (up to depth 14, max 25,000 items),
     *    skipping only `/storage/emulated/0/Android/data` and `/storage/emulated/0/Android/obb` cache blobs.
     * 3. Stores relative parent paths (e.g. `Documents/Legal/Nagarikata`) so searching a folder name
     *    surfaces both the folder and every file inside it, and searching `sasu ama.jpg` finds it anywhere on the phone.

    fun hasWriteContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Loads and caches a contact's `PHOTO_THUMBNAIL_URI` bitmap.
     */
    fun loadContactPhotoBitmap(context: Context, photoUriString: String?): android.graphics.Bitmap? {
        if (photoUriString.isNullOrBlank()) return null
        val cacheKey = "contact_photo:$photoUriString"
        thumbnailCache.get(cacheKey)?.let { return it }
        return runCatching {
            val uri = Uri.parse(photoUriString)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bmp = android.graphics.BitmapFactory.decodeStream(stream)
                if (bmp != null) {
                    thumbnailCache.put(cacheKey, bmp)
                }
                bmp
            }
        }.getOrNull()
    }

    /**
     * Inserts a new contact directly into Android Contacts via `ContentProviderOperation`
     * when `WRITE_CONTACTS` is granted (zero extra UI screens!), falling back to the system
     * `ContactsContract.Intents.Insert.ACTION` intent if permission was not granted.
     */
    fun insertContactDirect(context: Context, displayName: String, phoneNumber: String): Boolean {
        val cleanName = displayName.trim()
        val cleanPhone = phoneNumber.trim()
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) return false

        if (hasWriteContactsPermission(context)) {
            val inserted = runCatching {
                val ops = ArrayList<android.content.ContentProviderOperation>()
                ops.add(
                    android.content.ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                        .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                        .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                        .build()
                )
                ops.add(
                    android.content.ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(
                            ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
                        )
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, cleanName)
                        .build()
                )
                ops.add(
                    android.content.ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(
                            ContactsContract.Data.MIMETYPE,
                            ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                        )
                        .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, cleanPhone)
                        .withValue(
                            ContactsContract.CommonDataKinds.Phone.TYPE,
                            ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE,
                        )
                        .build()
                )
                context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
                // Refresh cached contacts
                memoryContactsIndex = null
                loadDeviceContacts(context)
                true
            }.getOrDefault(false)
            if (inserted) return true
        }

        // Fallback: open pre-filled system contact insert screen
        return runCatching {
            val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                putExtra(ContactsContract.Intents.Insert.NAME, cleanName)
                putExtra(ContactsContract.Intents.Insert.PHONE, cleanPhone)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun dialContact(context: Context, phoneNumber: String): Boolean = try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    fun smsContact(context: Context, phoneNumber: String): Boolean = try {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    /**
     * Opens a chat in WhatsApp (`com.whatsapp`) or WhatsApp Business (`com.whatsapp.w4b`).
     * - If [preferredPackage] is explicitly passed (e.g. `"com.whatsapp"` or `"com.whatsapp.w4b"`),
     *   it tries that package first, then falls back to the other WhatsApp package if not installed.
     * - Otherwise respects the user's saved `WhatsAppFlavor` preference in `PipeRepository`.
     */
    fun whatsAppContact(
        context: Context,
        normalizedDigits: String,
        preferredPackage: String? = null,
        prefillText: String = "",
    ): Boolean {
        val textParam = if (prefillText.isNotBlank()) "&text=${Uri.encode(prefillText)}" else ""
        val waUri = Uri.parse("https://api.whatsapp.com/send?phone=$normalizedDigits$textParam")
        val configuredPkg = preferredPackage ?: PipeRepository(context).loadWhatsAppFlavor().packageName
        val candidatePackages = when (configuredPkg) {
            "com.whatsapp.w4b" -> listOf("com.whatsapp.w4b", "com.whatsapp")
            "com.whatsapp" -> listOf("com.whatsapp", "com.whatsapp.w4b")
            else -> listOf("com.whatsapp", "com.whatsapp.w4b")
        }
        for (pkg in candidatePackages) {
            val ok = runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, waUri).apply {
                        setPackage(pkg)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                )
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        val waMeUrl = if (prefillText.isNotBlank()) {
            "https://wa.me/$normalizedDigits?text=${Uri.encode(prefillText)}"
        } else {
            "https://wa.me/$normalizedDigits"
        }
        return openUrlExcludingSelf(context, waMeUrl)
    }

    /**
     * Feature #1: Launches a deep Android system settings screen (`Settings.ACTION_*`) with safe fallbacks.
}
