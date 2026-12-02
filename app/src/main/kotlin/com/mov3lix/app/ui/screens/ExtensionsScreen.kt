package com.mov3lix.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mov3lix.app.AppContainer
import com.mov3lix.app.data.local.InstalledExtensionEntity
import com.mov3lix.app.ui.components.EmptyStateView
import com.mov3lix.sdk.PluginFormat
import com.mov3lix.sdk.RemotePluginEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionsScreen(
    container: AppContainer,
    onOpenSettings: () -> Unit = {}
) {
    val extManager = container.extensionManager
    val installed by extManager.installedExtensions.collectAsState()
    val repos by extManager.repositories.collectAsState()
    val remotePlugins by extManager.availableRemotePlugins.collectAsState()
    val isBusy by extManager.isBusy.collectAsState()
    val statusMessage by extManager.statusMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddRepoDialog by remember { mutableStateOf(false) }
    var repoUrlInput by remember { mutableStateOf("") }
    var repoSearchQuery by remember { mutableStateOf("") }
    var expandedRepoUrls by remember { mutableStateOf<Set<String>>(emptySet()) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            extManager.installFromLocalUri(uri)
        }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            extManager.clearStatusMessage()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Extensions", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                actions = {
                    if (selectedTab == 1) {
                        IconButton(onClick = { extManager.refreshAllRepositories() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh repos")
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Installed (${installed.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Repositories (${repos.size})") }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        FilledTonalButton(
                            onClick = {
                                filePicker.launch(
                                    arrayOf(
                                        "application/vnd.android.package-archive",
                                        "application/zip",
                                        "application/octet-stream",
                                        "*/*"
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Install Local Plugin (.cs3 / .apk / .m3x)")
                        }
                    }

                    if (installed.isEmpty()) {
                        item {
                            BoxEmptySpacer()
                            EmptyStateView(
                                icon = Icons.Rounded.Extension,
                                title = "No Extensions Installed",
                                subtitle = "Sideload a compiled plugin or add a repository URL."
                            )
                        }
                    } else {
                        items(installed, key = { it.id }) { ext ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ext.name,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = "${ext.version} • ${ext.author} • ${ext.language.uppercase()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = ext.enabled,
                                            onCheckedChange = { checked ->
                                                extManager.toggleExtension(ext.id, checked)
                                            }
                                        )
                                    }

                                    if (ext.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = ext.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        AssistChip(
                                            onClick = {},
                                            label = {
                                                Text(
                                                    when {
                                                        ext.isBuiltIn -> "Built-in Starter"
                                                        ext.pluginFormat == PluginFormat.CLOUDSTREAM_CS3.name -> "CloudStream (.cs3)"
                                                        else -> "Dynamic APK"
                                                    }
                                                )
                                            }
                                        )
                                        IconButton(
                                            onClick = { extManager.uninstallExtension(ext.id) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Uninstall"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Button(
                            onClick = { showAddRepoDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add Repository URL or Shortcode")
                        }
                    }

                    if (repos.isNotEmpty()) {
                        item {
                            OutlinedTextField(
                                value = repoSearchQuery,
                                onValueChange = { repoSearchQuery = it },
                                placeholder = { Text("Search plugins across ${repos.size} repo(s)...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (repoSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { repoSearchQuery = "" }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (repos.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.Extension,
                                title = "No Repositories Added",
                                subtitle = "Add a CloudStream repo.json URL (or shortcode like megarepo) to browse and install extensions."
                            )
                        }
                    } else if (repoSearchQuery.isNotBlank()) {
                        val q = repoSearchQuery.trim().lowercase()
                        val matches = repos.flatMap { repo ->
                            remotePlugins[repo.url].orEmpty()
                                .filter { entry ->
                                    entry.name.lowercase().contains(q) ||
                                        entry.description.lowercase().contains(q) ||
                                        entry.language.lowercase().contains(q)
                                }
                                .map { entry -> repo to entry }
                        }

                        if (matches.isEmpty()) {
                            item {
                                Text(
                                    text = "No plugins matched \"$repoSearchQuery\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        } else {
                            items(matches, key = { "${it.first.url}_${it.second.id}" }) { (repo, remote) ->
                                RemotePluginCard(
                                    remote = remote,
                                    repoName = repo.name,
                                    installed = installed,
                                    onInstall = { extManager.installRemotePlugin(repo.url, remote) }
                                )
                            }
                        }
                    } else {
                        val autoExpandSingle = repos.size <= 2
                        repos.forEach { repo ->
                            val plugins = remotePlugins[repo.url]
                            val isExpanded = autoExpandSingle || expandedRepoUrls.contains(repo.url)

                            item(key = "repo_${repo.url}") {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            val nowExpanded = !isExpanded
                                            expandedRepoUrls = if (nowExpanded) {
                                                expandedRepoUrls + repo.url
                                            } else {
                                                expandedRepoUrls - repo.url
                                            }
                                            if (nowExpanded && plugins == null) {
                                                extManager.syncRepository(repo.url)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = repo.name,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            val countText = when {
                                                plugins == null -> "Tap to load plugins"
                                                else -> "${plugins.size} plugin(s)"
                                            }
                                            Text(
                                                text = "$countText • ${repo.url}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) {
                                                Icons.Rounded.ExpandLess
                                            } else {
                                                Icons.Rounded.ExpandMore
                                            },
                                            contentDescription = null
                                        )
                                        IconButton(
                                            onClick = { extManager.removeRepository(repo.url) }
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Remove repo")
                                        }
                                    }
                                }
                            }

                            if (isExpanded && !plugins.isNullOrEmpty()) {
                                items(plugins, key = { "${repo.url}_${it.id}" }) { remote ->
                                    RemotePluginCard(
                                        remote = remote,
                                        repoName = null,
                                        installed = installed,
                                        onInstall = { extManager.installRemotePlugin(repo.url, remote) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddRepoDialog) {
        AlertDialog(
            onDismissRequest = { showAddRepoDialog = false },
            title = { Text("Add Extension Repository") },
            text = {
                Column {
                    Text(
                        text = "Enter a CloudStream 3 repo.json URL, shortcode (e.g. megarepo), or Mov3Lix repository URL.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = repoUrlInput,
                        onValueChange = { repoUrlInput = it },
                        label = { Text("Repository URL or Shortcode") },
                        placeholder = { Text("https://example.com/repo.json") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        extManager.addRepository(repoUrlInput)
                        repoUrlInput = ""
                        showAddRepoDialog = false
                    },
                    enabled = repoUrlInput.isNotBlank()
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddRepoDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RemotePluginCard(
    remote: RemotePluginEntry,
    repoName: String?,
    installed: List<InstalledExtensionEntity>,
    onInstall: () -> Unit
) {
    val existing = installed.firstOrNull { it.id == remote.id }
    val isUpToDate = existing != null && existing.versionCode >= remote.versionCode
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = remote.name,
                    style = MaterialTheme.typography.titleMedium
                )
                val statusTag = when (remote.status) {
                    0 -> " • Down"
                    2 -> " • Slow"
                    3 -> " • Beta"
                    else -> ""
                }
                val formatTag = if (remote.format == PluginFormat.CLOUDSTREAM_CS3) "CS3" else "APK"
                val repoTag = repoName?.let { " • $it" } ?: ""
                Text(
                    text = "${remote.version} • $formatTag • ${remote.language.uppercase()}$statusTag$repoTag",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (remote.description.isNotBlank()) {
                    Text(
                        text = remote.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isUpToDate) {
                OutlinedButton(
                    onClick = {},
                    enabled = false
                ) {
                    Text("Installed")
                }
            } else {
                FilledTonalButton(onClick = onInstall) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (existing != null) "Update" else "Install")
                }
            }
        }
    }
}

@Composable
private fun BoxEmptySpacer() {
    Spacer(modifier = Modifier.height(48.dp))
}
