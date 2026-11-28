package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.model.AuthorProfile
import com.example.model.Chapter
import com.example.model.ExportOptions
import com.example.model.Novel
import com.example.model.Volume
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class DriveBackupFile(
    val id: String,
    val name: String,
    val modifiedTime: String,
    val sizeBytes: Long,
    val webViewLink: String
)

data class DriveFolder(
    val id: String,
    val name: String
)

data class GoogleDocExportResult(
    val documentId: String,
    val title: String,
    val documentUrl: String
)

sealed interface DriveAuthState {
    data object Disconnected : DriveAuthState
    data class ResolutionRequired(val pendingIntentSender: android.content.IntentSender) : DriveAuthState
    data class Authorized(val accessToken: String) : DriveAuthState
    data class Error(val message: String) : DriveAuthState
}

class GoogleDriveDocsService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val driveScopes = listOf(
        Scope(SCOPE_DRIVE_FILE),
        Scope(SCOPE_DOCUMENTS)
    )

    suspend fun requestAuthorization(activity: Activity): DriveAuthState {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(driveScopes)
                .build()
            val result: AuthorizationResult = Identity.getAuthorizationClient(activity)
                .authorize(request)
                .await()
            when {
                result.hasResolution() && result.pendingIntent != null -> {
                    DriveAuthState.ResolutionRequired(result.pendingIntent!!.intentSender)
                }
                !result.accessToken.isNullOrBlank() -> {
                    DriveAuthState.Authorized(result.accessToken!!)
                }
                else -> {
                    DriveAuthState.Error("Google Drive authorization did not return an access token. Ensure Drive & Docs APIs and OAuth consent scopes are configured in Google Cloud Console.")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Drive authorization error", e)
            DriveAuthState.Error(
                e.localizedMessage ?: "Google Drive authorization unavailable. Verify OAuth client and Drive/Docs scopes in Google Cloud Console."
            )
        }
    }

    fun extractTokenFromIntent(context: Context, data: Intent?): DriveAuthState {
        return try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                DriveAuthState.Authorized(token)
            } else {
                DriveAuthState.Error("Drive authorization cancelled or no token granted.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse authorization intent", e)
            DriveAuthState.Error(e.localizedMessage ?: "Drive authorization failed.")
        }
    }

    suspend fun ensureBackupFolder(accessToken: String, folderName: String): Result<DriveFolder> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = folderName.ifBlank { "My Novel Backups" }.replace("'", "")
                val query = URLEncoder.encode(
                    "name = '$safeName' and mimeType = 'application/vnd.google-apps.folder' and trashed = false",
                    "UTF-8"
                )
                val listReq = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files?q=$query&fields=files(id,name)")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                client.newCall(listReq).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Drive folder lookup failed (${resp.code}): $bodyStr")
                    }
                    val files = JSONObject(bodyStr).optJSONArray("files")
                    if (files != null && files.length() > 0) {
                        val first = files.getJSONObject(0)
                        return@runCatching DriveFolder(first.getString("id"), first.getString("name"))
                    }
                }

                val meta = JSONObject().apply {
                    put("name", safeName)
                    put("mimeType", "application/vnd.google-apps.folder")
                }
                val createReq = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files?fields=id,name")
                    .header("Authorization", "Bearer $accessToken")
                    .post(meta.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                client.newCall(createReq).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Create Drive folder failed (${resp.code}): $bodyStr")
                    }
                    val obj = JSONObject(bodyStr)
                    DriveFolder(obj.getString("id"), obj.getString("name"))
                }
            }
        }

    suspend fun listBackupFiles(accessToken: String, folderId: String?): Result<List<DriveBackupFile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val qParts = mutableListOf("trashed = false", "mimeType = 'application/json'")
                if (!folderId.isNullOrBlank()) {
                    qParts.add("'$folderId' in parents")
                }
                val encodedQ = URLEncoder.encode(qParts.joinToString(" and "), "UTF-8")
                val req = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files?q=$encodedQ&orderBy=modifiedTime%20desc&fields=files(id,name,modifiedTime,size,webViewLink)")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Drive list failed (${resp.code}): $bodyStr")
                    }
                    val arr = JSONObject(bodyStr).optJSONArray("files") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            add(
                                DriveBackupFile(
                                    id = obj.getString("id"),
                                    name = obj.optString("name", "backup.json"),
                                    modifiedTime = obj.optString("modifiedTime", ""),
                                    sizeBytes = obj.optString("size", "0").toLongOrNull() ?: 0L,
                                    webViewLink = obj.optString("webViewLink", "")
                                )
                            )
                        }
                    }
                }
            }
        }

    suspend fun uploadOrUpdateJsonBackup(
        accessToken: String,
        folderId: String?,
        fileName: String,
        existingFileId: String?,
        jsonContent: String
    ): Result<DriveBackupFile> = withContext(Dispatchers.IO) {
        runCatching {
            val metadata = JSONObject().apply {
                put("name", fileName)
                put("mimeType", "application/json")
                if (existingFileId.isNullOrBlank() && !folderId.isNullOrBlank()) {
                    put("parents", JSONArray().put(folderId))
                }
            }
            val multipart = MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(
                    metadata.toString().toRequestBody("application/json; charset=UTF-8".toMediaType())
                )
                .addPart(
                    jsonContent.toRequestBody("application/json; charset=UTF-8".toMediaType())
                )
                .build()

            val url = if (!existingFileId.isNullOrBlank()) {
                "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=multipart&fields=id,name,modifiedTime,size,webViewLink"
            } else {
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,modifiedTime,size,webViewLink"
            }

            val reqBuilder = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
            val req = if (!existingFileId.isNullOrBlank()) {
                reqBuilder.patch(multipart).build()
            } else {
                reqBuilder.post(multipart).build()
            }

            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Drive backup upload failed (${resp.code}): $bodyStr")
                }
                val obj = JSONObject(bodyStr)
                DriveBackupFile(
                    id = obj.getString("id"),
                    name = obj.optString("name", fileName),
                    modifiedTime = obj.optString("modifiedTime", ""),
                    sizeBytes = obj.optString("size", jsonContent.toByteArray().size.toString()).toLongOrNull()
                        ?: jsonContent.toByteArray().size.toLong(),
                    webViewLink = obj.optString("webViewLink", "")
                )
            }
        }
    }

    suspend fun downloadFileContent(accessToken: String, fileId: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Drive download failed (${resp.code}): $bodyStr")
                    }
                    bodyStr
                }
            }
        }

    suspend fun listGoogleDocs(accessToken: String): Result<List<DriveBackupFile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encodedQ = URLEncoder.encode(
                    "mimeType = 'application/vnd.google-apps.document' and trashed = false",
                    "UTF-8"
                )
                val req = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files?q=$encodedQ&orderBy=modifiedTime%20desc&pageSize=25&fields=files(id,name,modifiedTime,webViewLink)")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("List Google Docs failed (${resp.code}): $bodyStr")
                    }
                    val arr = JSONObject(bodyStr).optJSONArray("files") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            add(
                                DriveBackupFile(
                                    id = obj.getString("id"),
                                    name = obj.optString("name", "Untitled Doc"),
                                    modifiedTime = obj.optString("modifiedTime", ""),
                                    sizeBytes = 0L,
                                    webViewLink = obj.optString(
                                        "webViewLink",
                                        "https://docs.google.com/document/d/${obj.getString("id")}/edit"
                                    )
                                )
                            )
                        }
                    }
                }
            }
        }

    suspend fun importGoogleDocAsText(accessToken: String, documentId: String): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val docReq = Request.Builder()
                    .url("https://docs.googleapis.com/v1/documents/$documentId")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                client.newCall(docReq).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Google Doc import failed (${resp.code}): $bodyStr")
                    }
                    val docJson = JSONObject(bodyStr)
                    val title = docJson.optString("title", "Imported Google Doc")
                    val contentArr = docJson.optJSONObject("body")?.optJSONArray("content") ?: JSONArray()
                    val textBuilder = StringBuilder()
                    for (i in 0 until contentArr.length()) {
                        val el = contentArr.getJSONObject(i)
                        val para = el.optJSONObject("paragraph") ?: continue
                        val elems = para.optJSONArray("elements") ?: continue
                        val line = StringBuilder()
                        for (j in 0 until elems.length()) {
                            val run = elems.getJSONObject(j).optJSONObject("textRun")
                            if (run != null) {
                                line.append(run.optString("content", ""))
                            }
                        }
                        textBuilder.append(line.toString())
                    }
                    title to textBuilder.toString().trim()
                }
            }
        }

    suspend fun exportOrUpdateGoogleDoc(
        accessToken: String,
        existingDocId: String?,
        title: String,
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        profile: AuthorProfile,
        options: ExportOptions
    ): Result<GoogleDocExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val docId: String = if (!existingDocId.isNullOrBlank()) {
                // Read existing document end index so we can replace its full manuscript cleanly
                val getReq = Request.Builder()
                    .url("https://docs.googleapis.com/v1/documents/$existingDocId")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                val endIndex = client.newCall(getReq).execute().use { resp ->
                    if (!resp.isSuccessful) "" else {
                        val obj = JSONObject(resp.body?.string().orEmpty())
                        val bodyContent = obj.optJSONObject("body")?.optJSONArray("content")
                        val lastEnd = if (bodyContent != null && bodyContent.length() > 0) {
                            bodyContent.getJSONObject(bodyContent.length() - 1).optInt("endIndex", 1)
                        } else 1
                        lastEnd.toString()
                    }
                }
                if (endIndex.isNotBlank()) {
                    val endInt = (endIndex.toIntOrNull() ?: 1) - 1
                    if (endInt > 1) {
                        val clearBody = JSONObject().put(
                            "requests",
                            JSONArray().put(
                                JSONObject().put(
                                    "deleteContentRange",
                                    JSONObject().put(
                                        "range",
                                        JSONObject().put("startIndex", 1).put("endIndex", endInt)
                                    )
                                )
                            )
                        )
                        val clearReq = Request.Builder()
                            .url("https://docs.googleapis.com/v1/documents/$existingDocId:batchUpdate")
                            .header("Authorization", "Bearer $accessToken")
                            .post(clearBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                            .build()
                        client.newCall(clearReq).execute().close()
                    }
                    existingDocId
                } else {
                    createEmptyGoogleDoc(accessToken, title)
                }
            } else {
                createEmptyGoogleDoc(accessToken, title)
            }

            val manuscriptText = buildStructuredManuscriptText(novel, volumes, chapters, profile, options)
            val batchRequests = JSONArray().apply {
                put(
                    JSONObject().put(
                        "insertText",
                        JSONObject()
                            .put("location", JSONObject().put("index", 1))
                            .put("text", manuscriptText)
                    )
                )
            }
            val updateBody = JSONObject().put("requests", batchRequests)
            val updateReq = Request.Builder()
                .url("https://docs.googleapis.com/v1/documents/$docId:batchUpdate")
                .header("Authorization", "Bearer $accessToken")
                .post(updateBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(updateReq).execute().use { resp ->
                val respStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Google Docs batchUpdate failed (${resp.code}): $respStr")
                }
            }

            GoogleDocExportResult(
                documentId = docId,
                title = title,
                documentUrl = "https://docs.google.com/document/d/$docId/edit"
            )
        }
    }

    private fun createEmptyGoogleDoc(accessToken: String, title: String): String {
        val body = JSONObject().put("title", title)
        val req = Request.Builder()
            .url("https://docs.googleapis.com/v1/documents")
            .header("Authorization", "Bearer $accessToken")
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val respStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Create Google Doc failed (${resp.code}): $respStr")
            }
            return JSONObject(respStr).getString("documentId")
        }
    }

    private fun buildStructuredManuscriptText(
        novel: Novel,
        volumes: List<Volume>,
        chapters: List<Chapter>,
        profile: AuthorProfile,
        options: ExportOptions
    ): String = buildString {
        if (options.includeTitlePage) {
            appendLine(novel.title.uppercase())
            if (novel.subtitle.isNotBlank()) appendLine(novel.subtitle)
            appendLine()
            if (options.includeAuthorInfo) {
                appendLine("By ${profile.penName}")
                if (profile.bio.isNotBlank()) appendLine(profile.bio)
            }
            appendLine("Genre: ${novel.genre} · Words: ${chapters.sumOf { it.wordCount }}")
            appendLine()
            appendLine("============================================================")
            appendLine()
        }
        if (options.includeTableOfContents && chapters.size > 1) {
            appendLine("TABLE OF CONTENTS")
            chapters.forEachIndexed { idx, ch ->
                appendLine("${idx + 1}. ${ch.title} (${ch.wordCount} words)")
            }
            appendLine()
            appendLine("============================================================")
            appendLine()
        }
        val volMap = volumes.associateBy { it.id }
        var lastVolId = ""
        chapters.forEachIndexed { index, ch ->
            if (ch.volumeId.isNotBlank() && ch.volumeId != lastVolId) {
                lastVolId = ch.volumeId
                volMap[ch.volumeId]?.let { vol ->
                    appendLine()
                    appendLine(vol.title.uppercase())
                    if (options.includeOutlines && vol.summary.isNotBlank()) {
                        appendLine(vol.summary)
                    }
                    appendLine()
                }
            }
            appendLine(ch.title)
            appendLine("----------------------------------------")
            if (options.includeOutlines && ch.summary.isNotBlank()) {
                appendLine("[Synopsis: ${ch.summary}]")
                appendLine()
            }
            if (options.includeChapterNotes && ch.notes.isNotBlank()) {
                appendLine("[Writer Notes: ${ch.notes}]")
                appendLine()
            }
            appendLine(ch.content)
            if (index < chapters.lastIndex) {
                appendLine()
                appendLine("* * *")
                appendLine()
            }
        }
    }

    companion object {
        private const val TAG = "GoogleDriveDocs"
        const val SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"
        const val SCOPE_DOCUMENTS = "https://www.googleapis.com/auth/documents"
    }
}
