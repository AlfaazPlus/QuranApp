/*
 * Copyright (c) Faisal Khan (https://github.com/faisalcodes)
 * Created on 3/2/2023.
 * All rights reserved.
 */

package com.quranapp.android.api.models

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class AppUpdate(
    val version: Long,
    @SerialName("update_priority")
    @JsonNames("updatePriority")
    val priority: Int,
    @SerialName("version_name")
    @JsonNames("versionName")
    val versionName: String? = null,
    @SerialName("update_notes")
    val updateNotes: String? = null,
)
