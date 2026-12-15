package com.quranapp.android.utils.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.quranapp.android.preferences.AppPreferences
import com.quranapp.android.preferences.DataStoreManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class FeatureNode(
    val parent: FeatureNode? = null,
    val introducedVersion: Int? = null,
) {
    INDEX_MENU(parent = null),
    SETTINGS(parent = INDEX_MENU),
    APPEARANCE(parent = SETTINGS),
    APP_LANGUAGE(parent = SETTINGS),
    TAFSIRS(parent = SETTINGS),

    HOME_START_TAB(parent = APPEARANCE, introducedVersion = 231111147),
    NEW_APP_LANGUAGES(parent = APP_LANGUAGE, introducedVersion = 231111147),
    NEW_TAFSIRS(parent = TAFSIRS, introducedVersion = 231111147),
}

data class FeatureBadgeState(
    val activeLeaves: Set<FeatureNode> = emptySet(),
    val activeDynamicKeys: Map<FeatureNode, Set<String>> = emptyMap(),
) {
    fun shouldShow(node: FeatureNode): Boolean {
        if (node in activeLeaves) return true
        if (activeDynamicKeys[node]?.isNotEmpty() == true) return true

        return activeLeaves.any { isAncestor(node, it) } ||
                activeDynamicKeys.any { [parent, keys] ->
                    keys.isNotEmpty() && isAncestor(
                        node,
                        parent
                    )
                }
    }

    fun shouldShowDynamic(parent: FeatureNode, id: String): Boolean {
        return activeDynamicKeys[parent]?.contains(id) == true
    }

    private fun isAncestor(ancestor: FeatureNode, node: FeatureNode): Boolean {
        var current = node.parent
        while (current != null) {
            if (current == ancestor) return true
            current = current.parent
        }
        return false
    }
}

object FeatureBadgeManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(FeatureBadgeState())
    val state: StateFlow<FeatureBadgeState> = _state.asStateFlow()

    private var initialized = false

    fun init(isUpgradeInstall: Boolean, currentVersion: Int = APP_VERSION_CODE) {
        if (initialized) return
        initialized = true

        var previousVersion = DataStoreManager.read(AppPreferences.KEY_LAST_SEEN_APP_VERSION)

        if (previousVersion == -1) {
            if (!isUpgradeInstall) {
                val initialDismissed = FeatureNode.entries
                    .filter { (it.introducedVersion ?: Int.MAX_VALUE) <= currentVersion }
                    .map { it.name }
                    .toSet()
                scope.launch {
                    DataStoreManager.write(AppPreferences.KEY_LAST_SEEN_APP_VERSION, currentVersion)
                    if (initialDismissed.isNotEmpty()) {
                        val existing = DataStoreManager.read(AppPreferences.KEY_DISMISSED_FEATURES)
                        DataStoreManager.write(
                            AppPreferences.KEY_DISMISSED_FEATURES,
                            existing + initialDismissed
                        )
                    }
                }
                return
            }
            previousVersion = 0
        }

        val dismissed = DataStoreManager.read(AppPreferences.KEY_DISMISSED_FEATURES)
        val active = buildSet {
            for (node in FeatureNode.entries) {
                val introduced = node.introducedVersion ?: continue
                if (introduced <= currentVersion && node.name !in dismissed) {
                    add(node)
                }
            }
        }

        if (active.isNotEmpty()) {
            _state.value = _state.value.copy(activeLeaves = active)
        }

        if (previousVersion < currentVersion) {
            scope.launch {
                DataStoreManager.write(AppPreferences.KEY_LAST_SEEN_APP_VERSION, currentVersion)
            }
        }
    }

    fun markSeen(node: FeatureNode) {
        val current = _state.value
        if (node !in current.activeLeaves) return

        _state.value = current.copy(activeLeaves = current.activeLeaves - node)
        scope.launch {
            val dismissed = DataStoreManager.read(AppPreferences.KEY_DISMISSED_FEATURES) + node.name
            DataStoreManager.write(AppPreferences.KEY_DISMISSED_FEATURES, dismissed)
        }
    }

    fun registerDynamicFeatures(parent: FeatureNode, newIds: Collection<String>) {
        if (newIds.isEmpty()) return

        val dismissed = DataStoreManager.read(AppPreferences.KEY_DISMISSED_DYNAMIC_FEATURES)
        val unseen = newIds.filterTo(mutableSetOf()) { id -> "${parent.name}:$id" !in dismissed }
        if (unseen.isEmpty()) return

        val current = _state.value
        val existing = current.activeDynamicKeys[parent].orEmpty()
        val updated = current.activeDynamicKeys + (parent to (existing + unseen))
        _state.value = current.copy(activeDynamicKeys = updated)
    }

    fun markDynamicSeen(parent: FeatureNode, id: String) {
        val current = _state.value
        val existing = current.activeDynamicKeys[parent] ?: return
        if (id !in existing) return

        val remaining = existing - id
        val updatedMap = if (remaining.isEmpty()) {
            current.activeDynamicKeys - parent
        } else {
            current.activeDynamicKeys + (parent to remaining)
        }
        _state.value = current.copy(activeDynamicKeys = updatedMap)

        scope.launch {
            val key = "${parent.name}:$id"
            val dismissed =
                DataStoreManager.read(AppPreferences.KEY_DISMISSED_DYNAMIC_FEATURES) + key
            DataStoreManager.write(AppPreferences.KEY_DISMISSED_DYNAMIC_FEATURES, dismissed)
        }
    }
}

@Composable
fun MarkFeatureSeen(node: FeatureNode) {
    LaunchedEffect(node) {
        FeatureBadgeManager.markSeen(node)
    }
}
