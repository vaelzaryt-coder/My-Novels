package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.DriveAuthState
import com.example.data.remote.DriveBackupFile
import com.example.data.remote.GoogleDocExportResult
import com.example.model.AuthorProfile
import com.example.model.BackupFrequency
import com.example.model.BackupRecord
import com.example.model.BackupScope
import com.example.model.Chapter
import com.example.model.EditorPreferences
import com.example.model.ExportOptions
import com.example.model.Novel
import com.example.model.Volume
import com.example.ui.components.ExportManuscriptDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.DisplaySerifFont
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoyalGlow
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SoftSilver
import com.example.ui.theme.WarmParchment

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return cursor.getString(idx)
        }
    }
    return uri.lastPathSegment
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupSyncScreen(
    profile: AuthorProfile,
    preferences: EditorPreferences,
    novels: List<Novel>,
    volumes: List<Volume>,
    chapters: List<Chapter>,
    backups: List<BackupRecord>,
    driveAuthState: DriveAuthState,
    driveBackupFiles: List<DriveBackupFile>,
    driveDocsList: List<DriveBackupFile>,
    lastGoogleDocExport: GoogleDocExportResult?,
    driveBusy: Boolean,
    onConnectDrive: (Activity) -> Unit,
    onDriveResolutionResult: (Context, Intent?) -> Unit,
    onDisconnectDrive: () -> Unit,
    onRefreshDrive: () -> Unit,
    onUpdateDriveFolder: (String) -> Unit,
    onUpdateAutoBackup: (Boolean, BackupFrequency) -> Unit,
    onCreateDriveBackup: (BackupScope, String?, String?, String?) -> Unit,
    onRestoreDriveFile: (DriveBackupFile) -> Unit,
    onCreateStudioSnapshot: () -> Unit,
    onExportToUri: (Uri, Novel, List<Volume>, List<Chapter>, ExportOptions) -> Unit,
    onExportJsonBackupUri: (Uri, BackupScope, String?) -> Unit,
    onShareExport: (Novel, List<Volume>, List<Chapter>, ExportOptions) -> Unit,
    onExportGoogleDocs: (Novel, List<Volume>, List<Chapter>, ExportOptions, Boolean) -> Unit,
    onImportGoogleDoc: (DriveBackupFile) -> Unit,
    onImportLocalDocument: (Uri, String?) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isAuthorized = driveAuthState is DriveAuthState.Authorized

    var folderNameInput by remember(preferences.driveFolderName) { mutableStateOf(preferences.driveFolderName) }
    var selectedScope by remember { mutableStateOf(BackupScope.FULL_LIBRARY) }
    var selectedNovelId by remember(novels) { mutableStateOf(novels.firstOrNull()?.id.orEmpty()) }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<Pair<ExportOptions, List<Chapter>>?>(null) }

    val driveResolutionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { res ->
        onDriveResolutionResult(context, res.data)
    }

    LaunchedEffect(driveAuthState) {
        if (driveAuthState is DriveAuthState.ResolutionRequired) {
            driveResolutionLauncher.launch(
                IntentSenderRequest.Builder(driveAuthState.pendingIntentSender).build()
            )
        }
    }

    val exportDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val task = pendingExport
        pendingExport = null
        val novel = novels.firstOrNull { it.id == selectedNovelId } ?: novels.firstOrNull()
        if (uri != null && task != null && novel != null) {
            onExportToUri(uri, novel, volumes.filter { it.novelId == novel.id }, task.second, task.first)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            onExportJsonBackupUri(uri, selectedScope, selectedNovelId.takeIf { it.isNotBlank() })
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportLocalDocument(uri, queryDisplayName(context, uri))
        }
    }

    val selectedNovel = novels.firstOrNull { it.id == selectedNovelId } ?: novels.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianVoid, MidnightNavy, ObsidianVoid))),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "Backup, Sync & Export",
                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DisplaySerifFont),
                color = WarmParchment
            )
            Text(
                "Google Drive cloud backups, Google Docs manuscripts, and local formats",
                style = MaterialTheme.typography.bodySmall,
                color = SoftSilver
            )
        }

        // 1. Google Drive & Google Docs Connection Card
        item {
            StudioCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = if (isAuthorized) EmeraldVerified else RoyalSapphire
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = if (isAuthorized) EmeraldVerified else RoyalGlow
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                if (isAuthorized) "Google Drive & Docs Connected" else "Connect Google Drive & Docs",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmParchment
                            )
                            Text(
                                if (isAuthorized) "Folder: ${preferences.driveFolderName}" else "Required for cloud backups & Google Docs sync",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftSilver
                            )
                        }
                    }
                    if (driveBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else if (isAuthorized) {
                        IconButton(onClick = onRefreshDrive) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Drive", tint = RoyalGlow)
                        }
                    }
                }

                if (driveAuthState is DriveAuthState.Error) {
                    Spacer(Modifier.height(8.dp))
                    Text(driveAuthState.message, color = CrimsonEmber, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isAuthorized) {
                        Button(
                            onClick = { context.findActivity()?.let(onConnectDrive) },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalSapphire),
                            modifier = Modifier.weight(1f).testTag("connect_drive_button")
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Connect Google Drive")
                        }
                    } else {
                        OutlinedButton(onClick = onDisconnectDrive, modifier = Modifier.weight(1f)) {
                            Text("Disconnect Drive")
                        }
                        Button(
                            onClick = {
                                onCreateDriveBackup(
                                    selectedScope,
                                    selectedNovel?.id,
                                    null,
                                    null
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalSapphire),
                            modifier = Modifier.weight(1f).testTag("drive_backup_now_button")
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Backup Now")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = folderNameInput,
                        onValueChange = { folderNameInput = it },
                        label = { Text("Drive Backup Folder") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = { onUpdateDriveFolder(folderNameInput) }) {
                        Text("Set")
                    }
                }
            }
        }

        // 2. Backup Scope & Automatic Schedule
        item {
            StudioCard(modifier = Modifier.fillMaxWidth()) {
                Text("Backup Scope & Automation", style = MaterialTheme.typography.titleMedium, color = WarmParchment)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(BackupScope.FULL_LIBRARY, BackupScope.NOVEL).forEach { sc ->
                        FilterChip(
                            selected = selectedScope == sc,
                            onClick = { selectedScope = sc },
                            label = { Text(sc.label) }
                        )
                    }
                }
                if (novels.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        novels.forEach { n ->
                            FilterChip(
                                selected = selectedNovelId == n.id,
                                onClick = { selectedNovelId = n.id },
                                label = { Text(n.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Automatic Backups", color = WarmParchment)
                    Switch(
                        checked = profile.autoBackupEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateAutoBackup(enabled, BackupFrequency.fromRaw(profile.backupFrequency))
                        }
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BackupFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = profile.backupFrequency == freq.name,
                            onClick = { onUpdateAutoBackup(profile.autoBackupEnabled, freq) },
                            label = { Text(freq.label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onCreateStudioSnapshot, modifier = Modifier.fillMaxWidth()) {
                    Text("Save Cloud Studio Snapshot Now")
                }
            }
        }

        // 3. Google Docs Manuscript Export & Import
        item {
            StudioCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = RoyalGlow)
                    Spacer(Modifier.width(8.dp))
                    Text("Google Docs Integration", style = MaterialTheme.typography.titleMedium, color = WarmParchment)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Export selected novel or chapters to Google Docs with title page & TOC, update linked Docs, or import an existing Google Doc.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftSilver
                )
                Spacer(Modifier.height(10.dp))

                if (selectedNovel != null) {
                    val novelChaps = chapters.filter { it.novelId == selectedNovel.id && !it.archived }.sortedBy { it.orderIndex }
                    val novelVols = volumes.filter { it.novelId == selectedNovel.id }.sortedBy { it.orderIndex }
                    Button(
                        onClick = {
                            onExportGoogleDocs(
                                selectedNovel,
                                novelVols,
                                novelChaps,
                                ExportOptions(scope = BackupScope.NOVEL),
                                selectedNovel.googleDocId.isNotBlank()
                            )
                        },
                        enabled = isAuthorized && novelChaps.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalSapphire),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (selectedNovel.googleDocId.isNotBlank()) "Update Linked Google Doc (${selectedNovel.title})"
                            else "Export '${selectedNovel.title}' to Google Docs"
                        )
                    }
                }

                lastGoogleDocExport?.let { doc ->
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(doc.title, style = MaterialTheme.typography.labelLarge, color = EmeraldVerified, modifier = Modifier.weight(1f))
                        IconButton(onClick = { clipboard.setText(AnnotatedString(doc.documentUrl)) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Google Doc link", tint = WarmParchment)
                        }
                        IconButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(doc.documentUrl)))
                        }) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Open in Google Docs", tint = RoyalGlow)
                        }
                    }
                }

                if (driveDocsList.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Recent Google Docs (Tap to Import)", style = MaterialTheme.typography.labelMedium, color = SoftSilver)
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        driveDocsList.take(5).forEach { doc ->
                            OutlinedButton(
                                onClick = { onImportGoogleDoc(doc) },
                                border = BorderStroke(1.dp, RoyalSapphire.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Import: ${doc.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // 4. Local Import & Export Formats
        item {
            StudioCard(modifier = Modifier.fillMaxWidth()) {
                Text("Device Export & Import", style = MaterialTheme.typography.titleMedium, color = WarmParchment)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Export TXT, DOCX, PDF, EPUB, Markdown, HTML, or JSON backups. Import manuscripts or restore JSON backups anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftSilver
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showExportDialog = true },
                        enabled = selectedNovel != null,
                        modifier = Modifier.weight(1f).testTag("backup_open_export_button")
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export Novel")
                    }
                    OutlinedButton(
                        onClick = {
                            importFileLauncher.launch(
                                arrayOf(
                                    "text/plain",
                                    "text/markdown",
                                    "text/html",
                                    "application/json",
                                    "application/epub+zip",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("backup_import_file_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import File")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { exportJsonLauncher.launch("MyNovel_Full_Backup.json") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Local JSON Backup File")
                }
            }
        }

        // 5. Drive Backup Files & Local Backup History
        if (driveBackupFiles.isNotEmpty()) {
            item {
                StudioCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Google Drive Backup Versions", style = MaterialTheme.typography.titleMedium, color = WarmParchment)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        driveBackupFiles.take(8).forEach { file ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(file.name, style = MaterialTheme.typography.bodyMedium, color = WarmParchment)
                                    Text("${file.sizeBytes / 1024} KB · ${file.modifiedTime.take(10)}", style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                                }
                                OutlinedButton(onClick = { onRestoreDriveFile(file) }) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            StudioCard(modifier = Modifier.fillMaxWidth()) {
                Text("Backup Activity Log", style = MaterialTheme.typography.titleMedium, color = WarmParchment)
                Spacer(Modifier.height(8.dp))
                if (backups.isEmpty()) {
                    Text("No backups recorded yet.", style = MaterialTheme.typography.bodySmall, color = SoftSilver)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        backups.take(8).forEach { rec ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.label, style = MaterialTheme.typography.bodyMedium, color = WarmParchment)
                                    Text(
                                        "${rec.provider} · ${rec.sizeBytes / 1024} KB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftSilver
                                    )
                                }
                                StatusPill(rec.status)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportDialog && selectedNovel != null) {
        val novelChaps = chapters.filter { it.novelId == selectedNovel.id && !it.archived }.sortedBy { it.orderIndex }
        val novelVols = volumes.filter { it.novelId == selectedNovel.id }.sortedBy { it.orderIndex }
        ExportManuscriptDialog(
            novel = selectedNovel,
            volumes = novelVols,
            chapters = novelChaps,
            driveConnected = isAuthorized,
            onDismiss = { showExportDialog = false },
            onExportDevice = { opts, selected ->
                showExportDialog = false
                pendingExport = opts to selected
                val safeName = selectedNovel.title.replace(Regex("[^a-zA-Z0-9]+"), "_").ifBlank { "manuscript" }
                exportDocLauncher.launch("$safeName.${opts.format.extension}")
            },
            onShareFile = { opts, selected ->
                showExportDialog = false
                onShareExport(selectedNovel, novelVols, selected, opts)
            },
            onExportGoogleDocs = { opts, selected, updateExisting ->
                showExportDialog = false
                onExportGoogleDocs(selectedNovel, novelVols, selected, opts, updateExisting)
            }
        )
    }
}
