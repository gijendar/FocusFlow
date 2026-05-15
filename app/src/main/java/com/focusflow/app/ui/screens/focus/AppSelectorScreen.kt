package com.focusflow.app.ui.screens.focus

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.data.local.dao.BlockedAppDao
import com.focusflow.app.data.local.entity.BlockedAppEntity
import com.focusflow.app.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class InstalledApp(val packageName: String, val label: String, val isSystem: Boolean)

data class AppSelectorState(
    val apps: List<InstalledApp> = emptyList(),
    val blocked: Set<String> = emptySet(),
    val loading: Boolean = true,
    val query: String = ""
)

@HiltViewModel
class AppSelectorViewModel @Inject constructor(
    private val blockedAppDao: BlockedAppDao
) : ViewModel() {

    private val _s = MutableStateFlow(AppSelectorState())
    val state: StateFlow<AppSelectorState> = _s.asStateFlow()

    fun load(pm: PackageManager) {
        viewModelScope.launch {
            // Load blocked set
            val blockedSet = blockedAppDao.activePackages().toSet()
            _s.update { it.copy(blocked = blockedSet) }
            // Load installed non-system apps
            val apps = withContext(Dispatchers.IO) {
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
                    .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
                    .map { ai -> InstalledApp(ai.packageName, pm.getApplicationLabel(ai).toString(), false) }
                    .sortedBy { it.label }
            }
            _s.update { it.copy(apps = apps, loading = false) }
        }
    }

    fun toggle(app: InstalledApp) {
        viewModelScope.launch {
            val cur = _s.value.blocked
            if (cur.contains(app.packageName)) {
                blockedAppDao.delete(BlockedAppEntity(app.packageName, app.label))
                _s.update { it.copy(blocked = cur - app.packageName) }
            } else {
                blockedAppDao.insert(BlockedAppEntity(app.packageName, app.label))
                _s.update { it.copy(blocked = cur + app.packageName) }
            }
        }
    }

    fun setQuery(q: String) { _s.update { it.copy(query = q) } }
}

@Composable
fun AppSelectorScreen(onBack: () -> Unit, vm: AppSelectorViewModel = hiltViewModel()) {
    val ctx = LocalContext.current
    val s by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.load(ctx.packageManager) }

    val filtered = if (s.query.isBlank()) s.apps
    else s.apps.filter { it.label.contains(s.query, ignoreCase = true) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Top bar
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
            Text("Select Apps to Block", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (s.blocked.isNotEmpty()) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(FocusPrimary), Alignment.Center) {
                    Text("${s.blocked.size}", style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
            }
        }

        // Search
        OutlinedTextField(
            value = s.query,
            onValueChange = vm::setQuery,
            placeholder = { Text("Search apps…") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FocusPrimary)
        )

        Spacer(Modifier.height(4.dp))

        if (s.loading) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = FocusPrimary) }
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { it.packageName }) { app ->
                    val checked = s.blocked.contains(app.packageName)
                    AppItem(app, checked) { vm.toggle(app) }
                }
            }
        }
    }
}

@Composable
private fun AppItem(app: InstalledApp, checked: Boolean, onToggle: () -> Unit) {
    val bg = if (checked) FocusAccent.copy(.1f) else MaterialTheme.colorScheme.surfaceVariant
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg).clickable(onClick = onToggle).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.background), Alignment.Center) {
            Text(app.label.firstOrNull()?.uppercaseChar()?.toString() ?: "?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FocusPrimary)
        }
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(.4f), maxLines = 1)
        }
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = FocusAccent, uncheckedColor = MaterialTheme.colorScheme.outline.copy(.5f))
        )
    }
}
