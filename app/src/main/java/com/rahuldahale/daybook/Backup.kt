package com.rahuldahale.daybook

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * A backup is one .zip file: `daybook.json` (accounts, diary pages, tasks, events and ratings)
 * plus every photo. The person chooses where it is saved (Downloads, Google Drive, an SD card),
 * so the file is still there after Daybook is uninstalled.
 */
object Backup {
    private const val JSON = "daybook.json"
    private const val PHOTOS = "photos/"

    /** Writes a backup of every account on this phone. Returns false if it could not be saved. */
    suspend fun write(ctx: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val d = Store.data
            val photos = (d.entries.flatMap { it.photos } + d.users.mapNotNull { it.photo })
                .distinct()
                .filter { File(it).isFile }
            ctx.contentResolver.openOutputStream(uri, "wt")!!.use { os ->
                ZipOutputStream(os).use { zip ->
                    zip.putNextEntry(ZipEntry(JSON))
                    zip.write(Store.toJson(d).toString().toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                    photos.forEach { p ->
                        zip.putNextEntry(ZipEntry(PHOTOS + File(p).name))
                        File(p).inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
            Prefs.setLastBackup(ctx, System.currentTimeMillis())
            true
        }.getOrDefault(false)
    }

    /**
     * Restores a backup file. Accounts already on this phone are kept as they are, and anything
     * missing (accounts, pages, tasks, events) is added. Returns the number of diary pages added,
     * or null if the file is not a Daybook backup.
     */
    suspend fun restore(ctx: Context, uri: Uri): Int? {
        // Read the file and copy photos off the main thread.
        val incoming: Data = withContext(Dispatchers.IO) {
            runCatching {
                var json: String? = null
                ctx.contentResolver.openInputStream(uri)!!.use { raw ->
                    ZipInputStream(raw).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null) {
                            val name = entry.name
                            if (name == JSON) {
                                json = zip.readBytes().toString(Charsets.UTF_8)
                            } else if (name.startsWith(PHOTOS) && !entry.isDirectory) {
                                File(Store.photoDir, File(name).name).outputStream().use { zip.copyTo(it) }
                            }
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                }
                Store.parse(json ?: throw IllegalArgumentException("No diary data in this file"))
            }.getOrNull()
        } ?: return null

        // Photo paths in the file point at the old phone's storage; point them at this phone's folder.
        fun here(p: String) = File(Store.photoDir, File(p).name).absolutePath
        val users = incoming.users.map { it.copy(photo = it.photo?.let { p -> here(p) }) }
        val entries = incoming.entries.map { it.copy(photos = it.photos.map { p -> here(p) }) }

        var added = 0
        withContext(Dispatchers.Main) {
            Store.update { d ->
                val haveIds = d.users.map { it.id }.toSet()
                val haveMobiles = d.users.map { it.mobile }.toSet()
                val newUsers = users.filter { it.id !in haveIds && it.mobile !in haveMobiles }
                val allowed = haveIds + newUsers.map { it.id }
                val entryIds = d.entries.map { it.id }.toSet()
                val taskIds = d.tasks.map { it.id }.toSet()
                val eventIds = d.events.map { it.id }.toSet()
                val newEntries = entries.filter { it.uid in allowed && it.id !in entryIds }
                added = newEntries.size
                d.copy(
                    users = d.users + newUsers,
                    entries = d.entries + newEntries,
                    tasks = d.tasks + incoming.tasks.filter { it.uid in allowed && it.id !in taskIds },
                    events = d.events + incoming.events.filter { it.uid in allowed && it.id !in eventIds },
                    ratings = incoming.ratings.filterKeys { k -> k.substringBefore("|") in allowed } + d.ratings
                )
            }
            Notifier.rescheduleAll(ctx)
        }
        return added
    }

    /** Removes one account, with its diary pages, photos, tasks and events, from this phone. */
    fun deleteAccount(ctx: Context, uid: String) {
        val d = Store.data
        d.entries.filter { it.uid == uid }.forEach { e -> e.photos.forEach { File(it).delete() } }
        d.users.firstOrNull { it.id == uid }?.photo?.let { File(it).delete() }
        Store.update { s ->
            s.copy(
                users = s.users.filter { it.id != uid },
                entries = s.entries.filter { it.uid != uid },
                tasks = s.tasks.filter { it.uid != uid },
                events = s.events.filter { it.uid != uid },
                ratings = s.ratings.filterKeys { !it.startsWith("$uid|") },
                session = s.session.takeIf { it != uid },
                lastUser = s.lastUser.takeIf { it != uid }
            )
        }
        Notifier.rescheduleAll(ctx)
    }
}
