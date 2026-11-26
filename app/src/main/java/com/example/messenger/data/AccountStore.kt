package com.example.messenger.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Пост на главной (в стиле Twitter): свой текст, время и счётчики. */
@Immutable
data class HomePost(
    val id: Long,
    val text: String,
    val time: Long,
    val likes: Int = 0,
    val liked: Boolean = false,
    val reposts: Int = 0,
    val reposted: Boolean = false,
    val views: Int = 1,
    val bookmarked: Boolean = false,
)

/** Сохранённый аккаунт: то, что пользователь ввёл при регистрации. */
@Immutable
data class SavedAccount(
    val name: String,
    val username: String,
    val contact: String,        // номер телефона или почта
    val avatarPath: String?,    // путь к копии фото внутри приложения
    val createdAt: Long = 0L,   // когда зарегистрировался (мс)
    val bannerColor: Int = -1,  // фон баннера профиля (id цвета Telegram), -1 — без фона
    val bannerImage: String? = null, // свой фон баннера (PNG/JPG, копия внутри приложения)
)


/**
 * Временная локальная база Space (до появления сервера).
 *
 * Хранит аккаунт и выбранную тему в SharedPreferences — это маленький файл
 * внутри приложения, он читается мгновенно, поэтому при запуске сразу понятно,
 * открывать чаты или регистрацию. Фото профиля копируется к себе (уменьшенным),
 * потому что доступ к фото из галереи после перезапуска пропадает.
 *
 * Данные удаляются кнопкой «Выйти из аккаунта» или вместе с приложением.
 */
class AccountStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("space_account", Context.MODE_PRIVATE)

    /** Аккаунт, если регистрация уже пройдена, иначе null. */
    fun loadAccount(): SavedAccount? {
        val name = prefs.getString(KEY_NAME, null) ?: return null
        val username = prefs.getString(KEY_USERNAME, null) ?: return null
        return SavedAccount(
            name = name,
            username = username,
            contact = prefs.getString(KEY_CONTACT, "").orEmpty(),
            avatarPath = prefs.getString(KEY_AVATAR, null)?.takeIf { File(it).exists() },
            createdAt = createdAt(),
            bannerColor = prefs.getInt(KEY_BANNER, -1),
            bannerImage = prefs.getString(KEY_BANNER_IMAGE, null)?.takeIf { File(it).exists() },
        )
    }

    /** Дата регистрации; у старых аккаунтов без неё — запоминаем сегодняшнюю. */
    private fun createdAt(): Long {
        val saved = prefs.getLong(KEY_CREATED, 0L)
        if (saved > 0L) return saved
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_CREATED, now).apply()
        return now
    }

    fun saveAccount(account: SavedAccount) {
        prefs.edit()
            .putString(KEY_NAME, account.name)
            .putString(KEY_USERNAME, account.username)
            .putString(KEY_CONTACT, account.contact)
            .putString(KEY_AVATAR, account.avatarPath)
            .apply()
        createdAt()
    }

    /** Вид настроек: "list" (плашки), "cubes" или "circles" (старое «плитки» → "cubes"). */
    fun loadSettingsView(): String =
        prefs.getString(KEY_SETTINGS_VIEW, null) ?: if (prefs.getBoolean(KEY_SETTINGS_GRID, false)) "cubes" else "list"

    fun saveSettingsView(view: String) {
        prefs.edit().putString(KEY_SETTINGS_VIEW, view).apply()
    }

    /** Посты на главной (свои), новые — сверху. */
    fun loadHomePosts(): List<HomePost> = runCatching {
        val arr = JSONArray(prefs.getString(KEY_HOME_POSTS, null) ?: return emptyList())
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            HomePost(
                id = o.getLong("id"),
                text = o.getString("text"),
                time = o.getLong("time"),
                likes = o.optInt("likes"),
                liked = o.optBoolean("liked"),
                reposts = o.optInt("reposts"),
                reposted = o.optBoolean("reposted"),
                views = o.optInt("views", 1),
                bookmarked = o.optBoolean("bookmarked"),
            )
        }
    }.getOrDefault(emptyList())

    fun saveHomePosts(posts: List<HomePost>) {
        val arr = JSONArray()
        posts.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("text", p.text)
                    .put("time", p.time)
                    .put("likes", p.likes)
                    .put("liked", p.liked)
                    .put("reposts", p.reposts)
                    .put("reposted", p.reposted)
                    .put("views", p.views)
                    .put("bookmarked", p.bookmarked),
            )
        }
        prefs.edit().putString(KEY_HOME_POSTS, arr.toString()).apply()
    }

    /** Дизайн профиля: "space" (обычный) или "discord". */
    fun loadProfileStyle(): String = prefs.getString(KEY_PROFILE_STYLE, null) ?: "space"

    fun saveProfileStyle(style: String) {
        prefs.edit().putString(KEY_PROFILE_STYLE, style).apply()
    }

    /** Фон баннера профиля: id цвета или -1 (без фона). */
    fun saveBannerColor(id: Int) {
        prefs.edit().putInt(KEY_BANNER, id).apply()
    }

    /**
     * Фон баннера: цвет и/или своё изображение (путь к копии; null — без изображения).
     * Лишние копии изображений удаляются. Вызывать не в главном потоке.
     */
    fun saveBanner(colorId: Int, imagePath: String?) {
        prefs.edit()
            .putInt(KEY_BANNER, colorId)
            .putString(KEY_BANNER_IMAGE, imagePath)
            .apply()
        deleteBannerImages(keep = imagePath)
    }

    /** Текущий свой фон (путь), если есть. */
    fun bannerImagePath(): String? = prefs.getString(KEY_BANNER_IMAGE, null)?.takeIf { File(it).exists() }

    /**
     * Копирует выбранное изображение (PNG или JPG) к себе, уменьшив до 1600 px по длинной стороне.
     * PNG остаётся PNG (с прозрачностью), остальное сохраняется в JPG.
     * Вызывать не в главном потоке. Возвращает путь к файлу или null, если файл не открылся.
     */
    fun importBannerImage(uri: Uri): String? = runCatching {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1600) sample *= 2
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val png = resolver.getType(uri) == "image/png" || bounds.outMimeType == "image/png"
        val file = File(appContext.filesDir, "banner_${System.currentTimeMillis()}.${if (png) "png" else "jpg"}")
        file.outputStream().use {
            if (png) bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            else bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
        bitmap.recycle()
        file.absolutePath
    }.getOrNull()

    /** Удаляет копии фонов, кроме keep (черновики, от которых отказались). */
    fun deleteBannerImages(keep: String?) {
        appContext.filesDir.listFiles { f -> f.name.startsWith("banner_") && f.absolutePath != keep }
            ?.forEach { it.delete() }
    }

    /** Новое фото профиля: копирует его к себе и запоминает. Вызывать не в главном потоке. */
    fun updateAvatar(uri: Uri): String? {
        val path = copyAvatar(uri) ?: return null
        prefs.edit().putString(KEY_AVATAR, path).apply()
        return path
    }

    /** Выход из аккаунта: стираем данные и фото. Тема остаётся. */
    fun clearAccount() {
        prefs.edit()
            .remove(KEY_NAME)
            .remove(KEY_USERNAME)
            .remove(KEY_CONTACT)
            .remove(KEY_AVATAR)
            .remove(KEY_CREATED)
            .remove(KEY_POSTS)
            .remove(KEY_HOME_POSTS)
            .remove(KEY_BANNER)
            .remove(KEY_BANNER_IMAGE)
            .apply()
        deleteAvatars()
        deleteBannerImages(keep = null)
    }

    fun loadDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK, true)

    fun saveDarkTheme(dark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK, dark).apply()
    }

    /**
     * Копирует выбранное фото к себе, уменьшив до 512 px (JPEG).
     * Вызывать не в главном потоке. Возвращает путь к файлу или null.
     */
    fun copyAvatar(uri: Uri): String? = runCatching {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 512 && bounds.outHeight / (sample * 2) >= 512) sample *= 2
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        // Новое имя файла при каждой смене фото — чтобы картинка точно обновилась
        deleteAvatars()
        val file = File(appContext.filesDir, "avatar_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        bitmap.recycle()
        file.absolutePath
    }.getOrNull()

    private fun deleteAvatars() {
        appContext.filesDir.listFiles { f -> f.name.startsWith("avatar_") }?.forEach { it.delete() }
    }

    private companion object {
        const val KEY_NAME = "name"
        const val KEY_USERNAME = "username"
        const val KEY_CONTACT = "contact"
        const val KEY_AVATAR = "avatar"
        const val KEY_DARK = "dark_theme"
        const val KEY_CREATED = "created_at"
        const val KEY_BANNER = "banner_color"
        const val KEY_BANNER_IMAGE = "banner_image"
        const val KEY_SETTINGS_GRID = "settings_grid"
        const val KEY_SETTINGS_VIEW = "settings_view"
        const val KEY_PROFILE_STYLE = "profile_style"
        const val KEY_HOME_POSTS = "home_posts"   // свои посты на главной
        const val KEY_POSTS = "posts"   // посты из старой версии — стираются при выходе
    }
}
