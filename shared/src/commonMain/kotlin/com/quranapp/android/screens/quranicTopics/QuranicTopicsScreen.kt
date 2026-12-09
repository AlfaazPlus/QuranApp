package com.quranapp.android.screens.quranicTopics

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.quranapp.android.extensions.appViewModel
import com.quranapp.android.extensions.predictivePopEnterTransition
import com.quranapp.android.extensions.predictivePopExitTransition
import com.quranapp.android.extensions.route
import com.quranapp.android.models.QuranicTopicsStart
import com.quranapp.android.viewmodel.QuranicTopicsViewModel
import com.quranapp.android.viewmodel.TopicDetailUiState
import com.quranapp.android.viewmodel.TopicsTree
import com.quranapp.android.viewmodel.buildTopicDetailKey

val LocalTopicsNavController = compositionLocalOf<NavHostController> {
    error("NavHostController is not provided")
}

@Composable
fun QuranicTopicsScreen(
    start: QuranicTopicsStart,
    initialTopicId: Int? = null,
    initialTrail: List<Int> = emptyList(),
    viewModel: QuranicTopicsViewModel = appViewModel(),
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalTopicsNavController provides navController) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            NavHost(
                navController = navController,
                predictivePopEnterTransition = predictivePopEnterTransition,
                predictivePopExitTransition = predictivePopExitTransition,
                startDestination = initialTopicId?.let { topicId ->
                    QuranicTopicRoutes.topic(
                        tree = when (start) {
                            QuranicTopicsStart.Thematic -> TopicsTree.Thematic
                            QuranicTopicsStart.Ontology -> TopicsTree.Ontology
                        },
                        topicId = topicId,
                        trail = initialTrail,
                    )
                } ?: when (start) {
                    QuranicTopicsStart.Thematic -> QuranicTopicRoutes.THEMATIC
                    else -> QuranicTopicRoutes.ONTOLOGY
                },
            ) {
                route(QuranicTopicRoutes.ONTOLOGY) {
                    QuranicTopicListRoute(
                        title = "Ontology Explorer",
                        tree = TopicsTree.Ontology,
                        isLoading = uiState.isLoadingRoots,
                        topics = uiState.ontologyRoots,
                        primaryTopicCount = uiState.ontologyPrimaryRootCount,
                        hasMoreSupplementalPages = uiState.hasMoreOntologySupplemental,
                        isLoadingMoreSupplemental = uiState.isLoadingMoreOntologySupplemental,
                        onLoadMoreSupplemental = { viewModel.loadMoreSupplementalRoots(TopicsTree.Ontology) },
                        onOpenSearch = {
                            navController.navigate(
                                QuranicTopicRoutes.topicSearch(TopicsTree.Ontology),
                                navOptions = topicsNavOptions()
                            )
                        },
                    )
                }
                route(QuranicTopicRoutes.THEMATIC) {
                    QuranicTopicListRoute(
                        title = "Thematic Topics",
                        tree = TopicsTree.Thematic,
                        isLoading = uiState.isLoadingRoots,
                        topics = uiState.thematicRoots,
                        primaryTopicCount = uiState.thematicPrimaryRootCount,
                        hasMoreSupplementalPages = uiState.hasMoreThematicSupplemental,
                        isLoadingMoreSupplemental = uiState.isLoadingMoreThematicSupplemental,
                        onLoadMoreSupplemental = { viewModel.loadMoreSupplementalRoots(TopicsTree.Thematic) },
                        onOpenSearch = {
                            navController.navigate(
                                QuranicTopicRoutes.topicSearch(TopicsTree.Thematic),
                                navOptions = topicsNavOptions()
                            )
                        },
                    )
                }
                route(
                    route = QuranicTopicRoutes.TOPIC_SEARCH,
                    arguments = listOf(
                        navArgument("tree") { type = NavType.StringType },
                    ),
                ) { entry ->
                    val tree = TopicsTree.fromRouteName(
                        entry.savedStateHandle.get<String>("tree")
                    )

                    QuranicTopicsSearchRoute(
                        tree = tree,
                        onSearchTopics = { query -> viewModel.searchTopicsForTree(query, tree) },
                    )
                }
                route(
                    route = QuranicTopicRoutes.TOPIC,
                    arguments = listOf(
                        navArgument("tree") { type = NavType.StringType },
                        navArgument("topicId") { type = NavType.IntType },
                        navArgument("trail") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
                ) { entry ->
                    val tree = TopicsTree.fromRouteName(
                        entry.savedStateHandle.get<String>("tree")
                    )
                    val topicId = entry.savedStateHandle.get<Int>("topicId") ?: 0

                    val breadcrumbIds = entry.savedStateHandle.get<String>("trail")
                        .orEmpty()
                        .split(',')
                        .mapNotNull { it.toIntOrNull() }

                    val detailKey = buildTopicDetailKey(tree, topicId, breadcrumbIds)
                    val detailState = uiState.topicDetails[detailKey]
                        ?: TopicDetailUiState(isLoading = topicId > 0)

                    LaunchedEffect(topicId, tree, breadcrumbIds) {
                        if (topicId > 0) {
                            viewModel.loadTopic(topicId, tree, breadcrumbIds)
                        }
                    }

                    QuranicTopicDetailRoute(
                        state = detailState,
                        roots = if (tree == TopicsTree.Ontology) uiState.ontologyRoots else uiState.thematicRoots,
                        tree = tree,
                        topicId = topicId,
                    )
                }
            }
        }
    }
}
