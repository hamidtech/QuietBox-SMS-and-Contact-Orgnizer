package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.UserPreferencesRepository
import com.example.data.sms.DeviceSms
import com.example.domain.CategoryNode
import com.example.domain.CategoryNotificationImportance
import com.example.domain.CategoryNotificationPolicies
import com.example.domain.CategoryNotificationPolicy
import com.example.domain.CategoryPolicyResolver
import com.example.domain.CategoryTaxonomy
import com.example.domain.normalizedSmsSender
import com.example.ui.components.QuietBoxFormInput
import com.example.ui.components.categoryFeatureIcon
import kotlinx.coroutines.launch
import java.io.IOException

private val inheritAll = CategoryNotificationPolicy()

@Composable
fun CategoryNotificationSettings(taxonomy: CategoryTaxonomy, initialCategoryId: String? = null) {
    val hierarchy = taxonomy.hierarchy
    val locale = LocalConfiguration.current.locales[0]
    val context = LocalContext.current
    val repository = remember(context) { UserPreferencesRepository(context.applicationContext) }
    val policies by repository.notificationPolicies.collectAsStateWithLifecycle(initialValue = null)
    val current = policies ?: return
    var choosingCategory by rememberSaveable { mutableStateOf(false) }
    var editingGlobal by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable(initialCategoryId) { mutableStateOf(initialCategoryId) }
    var choosingIntent by rememberSaveable { mutableStateOf(false) }
    var editingIntent by rememberSaveable { mutableStateOf<String?>(null) }

    fun CategoryNode.localizedName() = localizedNames[locale.toLanguageTag()]
        ?: localizedNames[locale.language] ?: displayName

    SettingsLink(stringResource(R.string.qb_sms_policy_global), vector = Icons.Outlined.SettingsSuggest) {
        editingGlobal = true
    }
    if (hierarchy.nodes().any { it.enabled }) {
        SettingsLink(
            stringResource(R.string.qb_sms_policy_categories),
            stringResource(R.string.qb_sms_policy_categories_detail),
            vector = Icons.Outlined.FolderOpen
        ) { choosingCategory = true }
    }
    if (taxonomy.supportedIntents.isNotEmpty()) {
        SettingsLink(stringResource(R.string.qb_sms_policy_intents), vector = Icons.Outlined.Label) {
            choosingIntent = true
        }
    }
    if (editingGlobal) {
        val title = stringResource(R.string.qb_sms_policy_global)
        NotificationPolicyEditor(title, current.global, onDismiss = { editingGlobal = false }) { updated ->
            repository.updateNotificationPolicies { it.copy(global = updated) }
        }
    }
    if (choosingCategory) {
        var query by rememberSaveable { mutableStateOf("") }
        val rows = remember(hierarchy, locale) {
            hierarchy.nodes().filter { it.enabled }.map { node ->
                val path = hierarchy.ancestors(node.id).asReversed()
                    .joinToString(" › ") { it.localizedName() }
                node to path
            }
        }
        val matches = remember(rows, query) {
            val needle = query.trim()
            rows.filter { (node, path) ->
                node.localizedName().contains(needle, ignoreCase = true) ||
                    node.displayName.contains(needle, ignoreCase = true) ||
                    node.localizedNames.values.any { it.contains(needle, ignoreCase = true) } ||
                    path.contains(needle, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { choosingCategory = false },
            title = { Text(stringResource(R.string.qb_sms_policy_categories)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuietBoxFormInput(query, { query = it }, stringResource(R.string.qb_sms_policy_search))
                    if (matches.isEmpty()) {
                        Text(stringResource(R.string.qb_sms_policy_no_results))
                    }
                    LazyColumn(Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.35f).dp)) {
                        items(matches, key = { (node, _) -> node.id }) { (node, path) ->
                            SettingsLink(node.localizedName(), path.ifEmpty { null }, categoryFeatureIcon(node.id)) {
                                editingId = node.id
                                choosingCategory = false
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choosingCategory = false }) { Text(stringResource(R.string.qb_sms_policy_cancel)) }
            }
        )
    }
    val node = editingId?.let(hierarchy::node)
    if (node != null) {
        val inherited = remember(hierarchy, current, node.id) {
            CategoryPolicyResolver(hierarchy, current.global, current.categories - node.id).resolve(setOf(node.id))
        }
        NotificationPolicyEditor(
            node.localizedName(), current.categories[node.id] ?: inheritAll, inherited,
            onDismiss = { editingId = null }
        ) { updated ->
            repository.updateNotificationPolicies {
                it.copy(categories = it.categories.withOverride(node.id, updated))
            }
        }
    }
    if (choosingIntent) {
        AlertDialog(
            onDismissRequest = { choosingIntent = false },
            title = { Text(stringResource(R.string.qb_sms_policy_intents)) },
            text = {
                LazyColumn(Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.35f).dp)) {
                    items(taxonomy.supportedIntents.sorted(), key = { it }) { intent ->
                        SettingsLink(intent, vector = Icons.Outlined.Label) {
                            choosingIntent = false
                            editingIntent = intent
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choosingIntent = false }) {
                    Text(stringResource(R.string.qb_sms_policy_cancel))
                }
            }
        )
    }
    val intent = editingIntent?.takeIf { it in taxonomy.supportedIntents }
    if (intent != null) {
        NotificationPolicyEditor(intent, current.intents[intent] ?: inheritAll, onDismiss = { editingIntent = null }) { updated ->
            repository.updateNotificationPolicies { it.copy(intents = it.intents.withOverride(intent, updated)) }
        }
    }
}

internal enum class ChatNotificationScope { CONVERSATION, SENDER }

@Composable
internal fun ChatNotificationSettings(
    address: String,
    scope: ChatNotificationScope,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context) { UserPreferencesRepository(context.applicationContext) }
    val policies by repository.notificationPolicies.collectAsStateWithLifecycle(initialValue = null)
    val current = policies ?: return
    val title = stringResource(
        if (scope == ChatNotificationScope.CONVERSATION) R.string.qb_sms_policy_conversation
        else R.string.qb_sms_policy_sender
    )
    val key = when (scope) {
        ChatNotificationScope.CONVERSATION -> DeviceSms.numberKey(address)
        ChatNotificationScope.SENDER -> normalizedSmsSender(address)
    }
    if (key.isBlank()) return
    NotificationPolicyEditor(title, current.chatOverride(scope, key), onDismiss = onDismiss) { updated ->
        repository.updateNotificationPolicies {
            when (scope) {
                ChatNotificationScope.CONVERSATION -> it.copy(conversations = it.conversations.withOverride(key, updated))
                ChatNotificationScope.SENDER -> it.copy(senders = it.senders.withOverride(key, updated))
            }
        }
    }
}

private fun CategoryNotificationPolicies.chatOverride(scope: ChatNotificationScope, key: String) =
    (when (scope) {
        ChatNotificationScope.CONVERSATION -> conversations[key]
        ChatNotificationScope.SENDER -> senders[key]
    }) ?: inheritAll

private fun Map<String, CategoryNotificationPolicy>.withOverride(key: String, value: CategoryNotificationPolicy) =
    if (value == inheritAll) this - key else this + (key to value)

private enum class PolicyChoice(val value: Boolean?) {
    INHERIT(null), ON(true), OFF(false)
}

@Composable
private fun NotificationPolicyEditor(
    title: String,
    original: CategoryNotificationPolicy,
    inherited: CategoryNotificationPolicy? = null,
    onDismiss: () -> Unit,
    persist: suspend (CategoryNotificationPolicy) -> Unit
) {
    var enabled by rememberSaveable(title) { mutableStateOf(original.enabled) }
    var preview by rememberSaveable(title) { mutableStateOf(original.preview) }
    var muted by rememberSaveable(title) { mutableStateOf(original.muted) }
    var sound by rememberSaveable(title) { mutableStateOf(original.sound) }
    var vibration by rememberSaveable(title) { mutableStateOf(original.vibration) }
    var importance by rememberSaveable(title) { mutableStateOf(original.importance) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val policy = CategoryNotificationPolicy(
        enabled = enabled, vibration = vibration, preview = preview, muted = muted,
        sound = sound, importance = importance
    )
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                NotificationPolicyChoice(
                    R.string.qb_sms_policy_enabled, enabled, inherited?.enabled, Icons.Outlined.Notifications
                ) { enabled = it }
                NotificationPolicyChoice(
                    R.string.qb_sms_policy_preview, preview, inherited?.preview, Icons.Outlined.Visibility
                ) { preview = it }
                NotificationPolicyChoice(
                    R.string.qb_sms_policy_mute, muted, inherited?.muted, Icons.Outlined.DoNotDisturbOn
                ) { muted = it }
                Text(stringResource(R.string.qb_sms_policy_mute_detail), style = MaterialTheme.typography.bodySmall)
                if (Build.VERSION.SDK_INT >= 26) {
                    Text(stringResource(R.string.qb_sms_policy_system_controls), style = MaterialTheme.typography.bodySmall)
                } else {
                    NotificationPolicyChoice(
                        R.string.qb_sms_policy_sound, sound, inherited?.sound, Icons.Outlined.VolumeUp
                    ) { sound = it }
                    NotificationPolicyChoice(
                        R.string.qb_sms_policy_vibration, vibration, inherited?.vibration, Icons.Outlined.Vibration
                    ) { vibration = it }
                    val labels = listOf(
                        stringResource(R.string.qb_sms_policy_inherit),
                        stringResource(R.string.qb_sms_policy_low),
                        stringResource(R.string.qb_sms_policy_default),
                        stringResource(R.string.qb_sms_policy_high)
                    )
                    SettingChoice(
                        stringResource(R.string.qb_sms_policy_importance),
                        importance, listOf(null) + CategoryNotificationImportance.entries,
                        { labels[(it?.ordinal ?: -1) + 1] }, Icons.Outlined.PriorityHigh
                    ) { importance = it }
                }
                if (saveFailed) {
                    Text(stringResource(R.string.qb_sms_policy_save_error), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving && policy != original, onClick = {
                scope.launch {
                    saving = true
                    saveFailed = false
                    try {
                        persist(policy)
                        onDismiss()
                    } catch (_: IOException) {
                        saveFailed = true
                    } finally {
                        saving = false
                    }
                }
            }) { Text(stringResource(R.string.qb_sms_policy_save)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(R.string.qb_sms_policy_cancel)) }
        }
    )
}

@Composable
private fun NotificationPolicyChoice(
    title: Int, value: Boolean?, inherited: Boolean?, icon: ImageVector, onSelect: (Boolean?) -> Unit
) {
    val on = stringResource(R.string.qb_sms_policy_on)
    val off = stringResource(R.string.qb_sms_policy_off)
    val inherit = if (inherited == null) stringResource(R.string.qb_sms_policy_inherit)
        else stringResource(R.string.qb_sms_policy_inherit_with_value, if (inherited) on else off)
    SettingChoice(
        stringResource(title), PolicyChoice.entries.single { it.value == value }, PolicyChoice.entries,
        { when (it) { PolicyChoice.ON -> on; PolicyChoice.OFF -> off; PolicyChoice.INHERIT -> inherit } }, icon
    ) { onSelect(it.value) }
}
