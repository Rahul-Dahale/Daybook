package com.rahuldahale.daybook

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import java.time.LocalDate
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.math.max
import kotlin.math.min

/** Most photos one diary page can hold. */
const val MAX_PHOTOS = 20

data class User(
    val id: String,
    val name: String,
    val mobile: String,
    val dob: String,
    val photo: String?,
    val salt: String,
    val hash: String,
    val pinSalt: String? = null,
    val pinHash: String? = null,
    val pinAsked: Boolean = false,
    val mode: String = "system",
    val color: String = "blue",
    val toneEvent: String = "chime",
    val toneTask: String = "soft",
    val wished: String? = null,
    val bio: Boolean = false
)

data class Entry(val id: String, val uid: String, val ts: Long, val title: String, val text: String, val photos: List<String>)
data class Task(val id: String, val uid: String, val text: String, val done: Boolean, val due: Long?)
data class Event(val id: String, val uid: String, val title: String, val date: String, val time: String?, val note: String)

data class Data(
    val users: List<User> = emptyList(),
    val entries: List<Entry> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val events: List<Event> = emptyList(),
    val ratings: Map<String, Int> = emptyMap(),
    val session: String? = null,
    val lastUser: String? = null
)

fun newId(): String = UUID.randomUUID().toString()

fun isBirthday(u: User): Boolean {
    val d = runCatching { LocalDate.parse(u.dob) }.getOrNull() ?: return false
    val t = LocalDate.now()
    return d.monthValue == t.monthValue && d.dayOfMonth == t.dayOfMonth
}

fun updateUser(id: String, f: (User) -> User) {
    Store.update { d -> d.copy(users = d.users.map { if (it.id == id) f(it) else it }) }
}

object Store {
    private lateinit var file: File
    lateinit var photoDir: File

    var data by mutableStateOf(Data())
        private set

    fun init(ctx: Context) {
        file = File(ctx.filesDir, "daybook.json")
        photoDir = File(ctx.filesDir, "photos").apply { mkdirs() }
        data = runCatching { parse(file.readText()) }.getOrDefault(Data())
    }

    fun update(f: (Data) -> Data) {
        data = f(data)
        runCatching { file.writeText(toJson(data).toString()) }
    }

    private fun JSONObject.str(k: String): String? = if (!has(k) || isNull(k)) null else getString(k)

    /** Serialises a slice of the data (also used for backups). */
    fun toJson(d: Data): JSONObject {
        val o = JSONObject()
        o.put("session", d.session ?: JSONObject.NULL)
        o.put("lastUser", d.lastUser ?: JSONObject.NULL)
        o.put("users", JSONArray(d.users.map {
            JSONObject().put("id", it.id).put("name", it.name).put("mobile", it.mobile).put("dob", it.dob)
                .put("photo", it.photo ?: JSONObject.NULL).put("salt", it.salt).put("hash", it.hash)
                .put("pinSalt", it.pinSalt ?: JSONObject.NULL).put("pinHash", it.pinHash ?: JSONObject.NULL)
                .put("pinAsked", it.pinAsked).put("mode", it.mode).put("color", it.color)
                .put("toneEvent", it.toneEvent).put("toneTask", it.toneTask).put("wished", it.wished ?: JSONObject.NULL).put("bio", it.bio)
        }))
        o.put("entries", JSONArray(d.entries.map {
            JSONObject().put("id", it.id).put("uid", it.uid).put("ts", it.ts).put("title", it.title)
                .put("text", it.text).put("photos", JSONArray(it.photos))
        }))
        o.put("tasks", JSONArray(d.tasks.map {
            JSONObject().put("id", it.id).put("uid", it.uid).put("text", it.text).put("done", it.done)
                .put("due", it.due ?: JSONObject.NULL)
        }))
        o.put("events", JSONArray(d.events.map {
            JSONObject().put("id", it.id).put("uid", it.uid).put("title", it.title).put("date", it.date)
                .put("time", it.time ?: JSONObject.NULL).put("note", it.note)
        }))
        val r = JSONObject()
        d.ratings.forEach { (k, v) -> r.put(k, v) }
        o.put("ratings", r)
        return o
    }

    /** Reads a JSON snapshot produced by [toJson]. Throws if the text is not valid. */
    fun parse(s: String): Data {
        val o = JSONObject(s)
        fun arr(k: String): List<JSONObject> {
            val a = o.optJSONArray(k) ?: return emptyList()
            return (0 until a.length()).map { a.getJSONObject(it) }
        }
        val ratings = HashMap<String, Int>()
        o.optJSONObject("ratings")?.let { r -> r.keys().forEach { ratings[it] = r.getInt(it) } }
        return Data(
            users = arr("users").map {
                User(
                    it.getString("id"), it.getString("name"), it.getString("mobile"), it.getString("dob"),
                    it.str("photo"), it.getString("salt"), it.getString("hash"),
                    it.str("pinSalt"), it.str("pinHash"), it.optBoolean("pinAsked"),
                    it.optString("mode", "system"), it.optString("color", "blue"),
                    it.optString("toneEvent", "chime"), it.optString("toneTask", "soft"), it.str("wished"), it.optBoolean("bio")
                )
            },
            entries = arr("entries").map {
                val p = it.getJSONArray("photos")
                Entry(it.getString("id"), it.getString("uid"), it.getLong("ts"), it.optString("title"),
                    it.optString("text"), (0 until p.length()).map { i -> p.getString(i) })
            },
            tasks = arr("tasks").map {
                Task(it.getString("id"), it.getString("uid"), it.getString("text"), it.optBoolean("done"),
                    if (it.isNull("due")) null else it.getLong("due"))
            },
            events = arr("events").map {
                Event(it.getString("id"), it.getString("uid"), it.getString("title"), it.getString("date"),
                    it.str("time"), it.optString("note"))
            },
            ratings = ratings,
            session = o.str("session"),
            lastUser = o.str("lastUser")
        )
    }
}

object Security {
    fun newSalt(): String {
        val b = ByteArray(16)
        SecureRandom().nextBytes(b)
        return Base64.encodeToString(b, Base64.NO_WRAP)
    }

    suspend fun hash(secret: String, salt: String): String = withContext(Dispatchers.Default) {
        val spec = PBEKeySpec(secret.toCharArray(), Base64.decode(salt, Base64.NO_WRAP), 60000, 256)
        Base64.encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, Base64.NO_WRAP)
    }
}

object Photos {
    fun save(ctx: Context, uri: Uri, maxSide: Int = 1600): String? = runCatching {
        val cr = ctx.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide * 2) sample *= 2
        var bm = cr.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }!!
        val orient = runCatching {
            cr.openInputStream(uri)!!.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val deg = when (orient) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (deg != 0f) bm = Bitmap.createBitmap(bm, 0, 0, bm.width, bm.height, Matrix().apply { postRotate(deg) }, true)
        val sc = min(1f, maxSide.toFloat() / max(bm.width, bm.height))
        val out = if (sc < 1f) Bitmap.createScaledBitmap(bm, (bm.width * sc).toInt(), (bm.height * sc).toInt(), true) else bm
        val f = File(Store.photoDir, "${newId()}.jpg")
        f.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        f.absolutePath
    }.getOrNull()
}
