package com.eonis.travel

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SupabaseBridge {
    private const val BASE = "https://wgvuywdacsuwdboiqvys.supabase.co"
    private const val API_KEY = "sb_publishable_fyGoqHOrJmmbraSsVFNbjA_NROAC2De"
    private const val PREFS = "eonis_secure_auth"
    private const val SESSION_KEY = "session_v1"
    private const val KEY_ALIAS = "eonis_supabase_session_v1"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val bytes = Base64.decode(value, Base64.NO_WRAP)
        require(bytes.size > 12) { "Invalid saved session" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        return String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), StandardCharsets.UTF_8)
    }

    private fun session(context: Context): JSONObject? {
        val raw = prefs(context).getString(SESSION_KEY, null) ?: return null
        return runCatching { JSONObject(decrypt(raw)) }.getOrNull()
    }

    private fun saveSession(context: Context, value: JSONObject) {
        prefs(context).edit().putString(SESSION_KEY, encrypt(value.toString())).apply()
    }

    fun signedInEmail(context: Context): String? =
        session(context)?.optJSONObject("user")?.optString("email")?.takeIf { it.isNotBlank() }

    private fun request(method: String, path: String, body: String? = null, token: String = API_KEY, prefer: String? = null): String {
        val connection = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("apikey", API_KEY)
            setRequestProperty("Authorization", "Bearer " + token)
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
            }
            if (prefer != null) setRequestProperty("Prefer", prefer)
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IOException("Supabase " + code + ": " + response.take(300))
            return response
        } finally { connection.disconnect() }
    }

    suspend fun signIn(context: Context, email: String, password: String): String = withContext(Dispatchers.IO) {
        require(email.isNotBlank() && password.isNotBlank()) { "Enter your email and password." }
        val response = JSONObject(request("POST", "/auth/v1/token?grant_type=password",
            JSONObject().put("email", email.trim()).put("password", password).toString()))
        response.put("expires_at", System.currentTimeMillis() / 1000L + response.optLong("expires_in", 3600L))
        saveSession(context, response)
        "Signed in as " + (response.optJSONObject("user")?.optString("email") ?: email.trim())
    }

    suspend fun signOut(context: Context) = withContext(Dispatchers.IO) {
        val current = session(context)
        if (current != null) runCatching {
            request("POST", "/auth/v1/logout", "{}", current.optString("access_token", API_KEY))
        }
        prefs(context).edit().remove(SESSION_KEY).apply()
    }

    private fun freshAccessToken(context: Context): String {
        val current = session(context) ?: throw IOException("Sign in to EONIS to enable cloud sync.")
        if (current.optLong("expires_at", 0L) > System.currentTimeMillis() / 1000L + 60L)
            return current.getString("access_token")
        val refresh = current.optString("refresh_token")
        if (refresh.isBlank()) throw IOException("Your EONIS session expired. Sign in again.")
        val refreshed = JSONObject(request("POST", "/auth/v1/token?grant_type=refresh_token",
            JSONObject().put("refresh_token", refresh).toString()))
        refreshed.put("expires_at", System.currentTimeMillis() / 1000L + refreshed.optLong("expires_in", 3600L))
        saveSession(context, refreshed)
        return refreshed.getString("access_token")
    }

    private fun authorized(context: Context, method: String, path: String, body: String? = null, prefer: String? = null): String {
        var token = freshAccessToken(context)
        return try {
            request(method, path, body, token, prefer)
        } catch (error: IOException) {
            if (!error.message.orEmpty().startsWith("Supabase 401")) throw error
            val current = session(context) ?: throw error
            val refreshed = JSONObject(request("POST", "/auth/v1/token?grant_type=refresh_token",
                JSONObject().put("refresh_token", current.optString("refresh_token")).toString()))
            refreshed.put("expires_at", System.currentTimeMillis() / 1000L + refreshed.optLong("expires_in", 3600L))
            saveSession(context, refreshed)
            token = refreshed.getString("access_token")
            request(method, path, body, token, prefer)
        }
    }

    private fun iso(time: Long) = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }.format(java.util.Date(time))

    private fun millis(value: String?): Long = runCatching { java.time.Instant.parse(value).toEpochMilli() }
        .getOrDefault(System.currentTimeMillis())

    private fun rows(context: Context, table: String, userId: String) =
        JSONArray(authorized(context, "GET", "/rest/v1/" + table + "?select=*&user_id=eq." + userId))

    private fun upsert(context: Context, table: String, values: JSONArray, conflict: String = "id") {
        if (values.length() == 0) return
        authorized(context, "POST", "/rest/v1/" + table + "?on_conflict=" + conflict, values.toString(),
            "resolution=merge-duplicates,return=minimal")
    }

    suspend fun sync(context: Context): String = withContext(Dispatchers.IO) {
        freshAccessToken(context)
        val userId = session(context)?.optJSONObject("user")?.optString("id").orEmpty()
        if (userId.isBlank()) throw IOException("Sign in to EONIS to enable cloud sync.")
        syncTasks(context, userId)
        syncCalendar(context, userId)
        syncNotes(context, userId)
        syncAccounting(context, userId)
        syncWorkspace(context, userId)
        "Cloud sync complete: tasks, calendar, notes, accounting, travel logs, saved places and feature preferences."
    }

    private fun syncWorkspace(context: Context, userId: String) {
        val remoteRows = JSONArray(authorized(context, "GET",
            "/rest/v1/eonis_workspace?select=data&user_id=eq." + userId))
        val remote = if (remoteRows.length() > 0) remoteRows.getJSONObject(0).optJSONObject("data") ?: JSONObject() else JSONObject()

        val localFuel = JSONArray().apply {
            LocalData.fuels(context).forEach { item ->
                put(JSONObject().put("odometer", item.odometer).put("litres", item.litres)
                    .put("cost", item.cost).put("full", item.full).put("time", item.time))
            }
        }
        val localSpend = JSONArray().apply {
            LocalData.spends(context).forEach { item ->
                put(JSONObject().put("title", item.title).put("amount", item.amount)
                    .put("category", item.category).put("time", item.time))
            }
        }
        val localPlaces = JSONArray().apply {
            LocalData.places(context).forEach { item ->
                put(JSONObject().put("title", item.title).put("lat", item.lat)
                    .put("lon", item.lon).put("kind", item.kind))
            }
        }
        val localFeatures = JSONArray().apply {
            FeatureCatalogStore.selected(context).sorted().forEach { put(it) }
        }

        fun merge(local: JSONArray, cloud: JSONArray, identity: (JSONObject) -> String): JSONArray {
            val values = linkedMapOf<String, JSONObject>()
            for (source in listOf(cloud, local)) {
                for (index in 0 until source.length()) {
                    val item = source.optJSONObject(index) ?: continue
                    values[identity(item)] = item
                }
            }
            return JSONArray(values.values.toList())
        }

        val fuels = merge(localFuel, remote.optJSONArray("fuels") ?: JSONArray()) { it.optLong("time").toString() }
        val spends = merge(localSpend, remote.optJSONArray("spends") ?: JSONArray()) { it.optLong("time").toString() }
        val places = merge(localPlaces, remote.optJSONArray("places") ?: JSONArray()) {
            listOf(it.optString("title"), it.optDouble("lat"), it.optDouble("lon"), it.optString("kind")).joinToString("|")
        }
        val features = linkedSetOf<String>()
        listOf(remote.optJSONArray("selectedFeatureIds") ?: JSONArray(), localFeatures).forEach { source ->
            for (index in 0 until source.length()) source.optString(index).takeIf { it.isNotBlank() }?.let(features::add)
        }

        val localFuelTimes = LocalData.fuels(context).map { it.time }.toSet()
        for (index in 0 until fuels.length()) {
            val item = fuels.getJSONObject(index)
            val time = item.optLong("time")
            if (time !in localFuelTimes) LocalData.addFuel(context, FuelLog(
                item.optDouble("odometer"), item.optDouble("litres"), item.optDouble("cost"),
                item.optBoolean("full"), time
            ))
        }
        val localSpendTimes = LocalData.spends(context).map { it.time }.toSet()
        for (index in 0 until spends.length()) {
            val item = spends.getJSONObject(index)
            val time = item.optLong("time")
            if (time !in localSpendTimes) LocalData.addSpend(context, SpendLog(
                item.optString("title"), item.optDouble("amount"), item.optString("category"), time
            ))
        }
        fun placeKey(title: String, lat: Double, lon: Double, kind: String) =
            listOf(title, lat, lon, kind).joinToString("|")
        val localPlaceKeys = LocalData.places(context).map { placeKey(it.title, it.lat, it.lon, it.kind) }.toSet()
        for (index in 0 until places.length()) {
            val item = places.getJSONObject(index)
            val key = placeKey(item.optString("title"), item.optDouble("lat"), item.optDouble("lon"), item.optString("kind"))
            if (key !in localPlaceKeys) LocalData.addPlace(context, SavedPlace(
                item.optString("title"), item.optDouble("lat"), item.optDouble("lon"), item.optString("kind")
            ))
        }

        val cloudTripKm = remote.optDouble("tripKm", 0.0)
        LocalData.setTripKm(context, maxOf(LocalData.tripKm(context), cloudTripKm))
        if (LocalData.profile(context).isBlank() && remote.optString("profileName").isNotBlank()) {
            LocalData.setProfile(context, remote.optString("profileName"))
        }
        FeatureCatalogStore.setAll(context, features, true)

        val mergedData = JSONObject()
            .put("fuels", fuels)
            .put("spends", spends)
            .put("places", places)
            .put("tripKm", maxOf(LocalData.tripKm(context), cloudTripKm))
            .put("profileName", LocalData.profile(context))
            .put("selectedFeatureIds", JSONArray(features.toList()))
            .put("updatedAt", iso(System.currentTimeMillis()))
        val payload = JSONArray().put(JSONObject().put("user_id", userId)
            .put("data", mergedData).put("updated_at", iso(System.currentTimeMillis())))
        upsert(context, "eonis_workspace", payload, "user_id")
    }

    private fun syncTasks(context: Context, userId: String) {
        val remote = rows(context, "tasks", userId)
        val remoteById = (0 until remote.length()).associate { remote.getJSONObject(it).getString("id") to remote.getJSONObject(it) }
        val local = LocalData.tasks(context)
        val push = JSONArray()
        local.forEach { task ->
            val cloud = remoteById[task.id]
            val cloudUpdated = cloud?.optString("updated_at")?.let { millis(it) } ?: 0L
            if (cloud == null || task.updatedAt >= cloudUpdated) {
                push.put(JSONObject().put("id", task.id).put("user_id", userId).put("title", task.title)
                    .put("details", "").put("status", if (task.done) "completed" else "open")
                    .put("priority", task.priority.lowercase().let { if (it in listOf("low", "medium", "high", "urgent")) it else "medium" })
                    .put("due_at", JSONObject.NULL).put("duration_minutes", 30).put("category", task.category)
                    .put("tags", JSONArray()).put("completed_at", if (task.done) iso(task.updatedAt) else JSONObject.NULL)
                    .put("recurrence", JSONObject.NULL).put("revision", 1).put("created_at", iso(task.time))
                    .put("updated_at", iso(task.updatedAt)).put("deleted_at", JSONObject.NULL))
            }
        }
        upsert(context, "tasks", push)
        val latest = rows(context, "tasks", userId)
        val merged = linkedMapOf<String, TaskItem>()
        local.forEach { merged[it.id] = it }
        for (i in 0 until latest.length()) {
            val row = latest.getJSONObject(i)
            if (!row.isNull("deleted_at")) continue
            val id = row.getString("id")
            val cloudTime = millis(row.optString("updated_at"))
            val localItem = merged[id]
            if (localItem == null || cloudTime > localItem.updatedAt) {
                merged[id] = TaskItem(id, row.optString("title"), row.optString("status") == "completed",
                    row.optString("priority", "medium").replaceFirstChar { it.uppercase() }, "",
                    row.optString("category", "Personal"), millis(row.optString("created_at")), cloudTime)
            }
        }
        LocalData.saveTasks(context, merged.values.toList())
    }

    private fun syncCalendar(context: Context, userId: String) {
        val remote = rows(context, "calendar_events", userId)
        val remoteById = (0 until remote.length()).associate { remote.getJSONObject(it).getString("id") to remote.getJSONObject(it) }
        val local = LocalData.events(context)
        val push = JSONArray()
        local.forEach { event ->
            if (!remoteById.containsKey(event.id)) {
                push.put(JSONObject().put("id", event.id).put("user_id", userId).put("title", event.title)
                    .put("starts_at", iso(event.time)).put("ends_at", iso(event.time + 3600000L))
                    .put("source", "daymark").put("external_id", JSONObject.NULL).put("location", event.place)
                    .put("notes", "").put("revision", 1).put("created_at", iso(event.time))
                    .put("updated_at", iso(event.time)).put("deleted_at", JSONObject.NULL))
            }
        }
        upsert(context, "calendar_events", push)
        val latest = rows(context, "calendar_events", userId)
        val merged = linkedMapOf<String, CalendarItem>()
        local.forEach { merged[it.id] = it }
        for (i in 0 until latest.length()) {
            val row = latest.getJSONObject(i)
            if (!row.isNull("deleted_at")) continue
            val id = row.getString("id")
            if (!merged.containsKey(id)) merged[id] = CalendarItem(id, row.optString("title"),
                row.optString("location"), millis(row.optString("starts_at")))
        }
        LocalData.saveEvents(context, merged.values.toList())
    }

    private fun syncNotes(context: Context, userId: String) {
        val remote = rows(context, "notes", userId)
        val remoteById = (0 until remote.length()).associate { remote.getJSONObject(it).getString("id") to remote.getJSONObject(it) }
        val local = LocalData.notes(context)
        val push = JSONArray()
        local.forEach { note ->
            val cloud = remoteById[note.id]
            val cloudUpdated = cloud?.optString("updated_at")?.let { millis(it) } ?: 0L
            if (cloud == null || note.updatedAt >= cloudUpdated) {
                push.put(JSONObject().put("id", note.id).put("user_id", userId).put("title", note.title)
                    .put("body", note.body).put("day", iso(note.time).take(10)).put("revision", 1)
                    .put("created_at", iso(note.time)).put("updated_at", iso(note.updatedAt)).put("deleted_at", JSONObject.NULL))
            }
        }
        upsert(context, "notes", push)
        val latest = rows(context, "notes", userId)
        val merged = linkedMapOf<String, NoteItem>()
        local.forEach { merged[it.id] = it }
        for (i in 0 until latest.length()) {
            val row = latest.getJSONObject(i)
            if (!row.isNull("deleted_at")) continue
            val id = row.getString("id")
            val cloudTime = millis(row.optString("updated_at"))
            val localItem = merged[id]
            if (localItem == null || cloudTime > localItem.updatedAt) {
                merged[id] = NoteItem(id, row.optString("title", "Untitled note"), row.optString("body"),
                    millis(row.optString("created_at")), cloudTime)
            }
        }
        LocalData.saveNotes(context, merged.values.toList())
    }

    private fun syncAccounting(context: Context, userId: String) {
        val remoteRows = rows(context, "accounting_ledgers", userId)
        val remote = if (remoteRows.length() > 0) remoteRows.getJSONObject(0).optJSONObject("data") ?: JSONObject() else JSONObject()
        val eventMap = linkedMapOf<String, JSONObject>()
        val transactionMap = linkedMapOf<String, JSONObject>()
        val remoteEvents = remote.optJSONArray("events") ?: JSONArray()
        val remoteTransactions = remote.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until remoteEvents.length()) {
            val item = remoteEvents.getJSONObject(i)
            eventMap[item.optString("id")] = item
        }
        for (i in 0 until remoteTransactions.length()) {
            val item = remoteTransactions.getJSONObject(i)
            transactionMap[item.optString("id")] = item
        }
        LocalData.ledgerEvents(context).forEach { item ->
            eventMap[item.id] = JSONObject().put("id", item.id).put("name", item.name).put("kind", item.kind)
                .put("openingBalance", item.opening).put("startDate", iso(item.date).take(10))
                .put("description", "").put("createdAt", iso(item.date))
        }
        LocalData.ledgerEntries(context).forEach { item ->
            transactionMap[item.id] = JSONObject().put("id", item.id).put("eventId", item.eventId)
                .put("kind", item.kind).put("amount", item.amount).put("date", iso(item.time).take(10))
                .put("description", item.title).put("category", item.category)
                .put("paymentMethod", item.payment).put("notes", "")
        }
        val deletedTransactions = remote.optJSONArray("deletedTransactionIds") ?: JSONArray()
        val deletedEvents = remote.optJSONArray("deletedEventIds") ?: JSONArray()
        val data = JSONObject().put("events", JSONArray(eventMap.values.toList()))
            .put("transactions", JSONArray(transactionMap.values.toList()))
            .put("deletedTransactionIds", deletedTransactions).put("deletedEventIds", deletedEvents)
        if (eventMap.isNotEmpty() || transactionMap.isNotEmpty() || remoteRows.length() > 0) {
            val payload = JSONArray().put(JSONObject().put("user_id", userId).put("data", data)
                .put("updated_at", iso(System.currentTimeMillis())))
            upsert(context, "accounting_ledgers", payload, "user_id")
            val mergedEvents = eventMap.values.mapNotNull { item ->
                val id = item.optString("id")
                if (id.isBlank() || deletedEvents.toString().contains(id)) null else LedgerEvent(id,
                    item.optString("name"), item.optString("kind", "Daily"),
                    item.optDouble("openingBalance", item.optDouble("opening", 0.0)),
                    millis(item.optString("createdAt", item.optString("startDate"))))
            }
            val mergedEntries = transactionMap.values.mapNotNull { item ->
                val id = item.optString("id")
                val eventId = item.optString("eventId")
                if (id.isBlank() || eventId.isBlank() || deletedTransactions.toString().contains(id) ||
                    deletedEvents.toString().contains(eventId)) null else LedgerEntry(id, eventId,
                    item.optString("description", item.optString("title")), item.optDouble("amount"),
                    item.optString("kind", "expense"), item.optString("category", "Other"),
                    item.optString("paymentMethod", item.optString("payment", "Cash")),
                    millis(item.optString("date", item.optString("time"))))
            }
            LocalData.saveLedgerEvents(context, mergedEvents)
            LocalData.saveLedgerEntries(context, mergedEntries)
        }
    }
}
