package com.quranapp.android.screens.quranicTopics

import androidx.navigation.NavOptionsBuilder
import androidx.navigation.navOptions
import com.quranapp.android.viewmodel.TopicsTree

internal object QuranicTopicRoutes {
    const val ONTOLOGY = "ontology"
    const val THEMATIC = "thematic"
    const val TOPIC = "topic/{tree}/{topicId}?trail={trail}"
    const val TOPIC_SEARCH = "topic_search/{tree}"

    fun topic(tree: TopicsTree, topicId: Int, trail: List<Int> = emptyList()): String =
        "topic/${tree.routeName}/$topicId?trail=${trail.joinToString(",")}"

    fun topicSearch(tree: TopicsTree): String = "topic_search/${tree.routeName}"
}

fun topicsNavOptions(optionsBuilder: (NavOptionsBuilder.() -> Unit)? = null) =
    navOptions {
        restoreState = true
        optionsBuilder?.invoke(this)
    }
