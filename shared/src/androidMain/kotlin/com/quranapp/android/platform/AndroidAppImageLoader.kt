package com.quranapp.android.platform

import android.app.ActivityManager
import android.content.Context
import coil3.ImageLoader
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.quranapp.android.api.ApiClient
import com.quranapp.platform.AppImageLoader
import com.quranapp.platform.AppImageRequest
import com.quranapp.platform.AppImageRequestBuilder
import com.quranapp.platform.CoilAppImageLoader
import okio.Path

fun createAppImageLoader(
    context: Context,
): AppImageLoader {
    return CoilAppImageLoader(
        loaderFactory = {
            val isLowRam = context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true

            ImageLoader.Builder(context)
                .apply {
                    if (isLowRam) {
                        memoryCache {
                            MemoryCache.Builder()
                                .maxSizePercent(context, 0.10)
                                .build()
                        }
                    }
                }
                .components {
                    add(
                        OkHttpNetworkFetcherFactory(
                            callFactory = { ApiClient.okHttpClient }
                        )
                    )
                }
                .build()
        },
        requestBuilder = AndroidAppImageRequestBuilder(context),
    )
}

class AndroidAppImageRequestBuilder(
    private val context: Context,
) : AppImageRequestBuilder {

    override fun build(
        request: AppImageRequest,
    ): ImageRequest {
        val policy = if (request.cache) {
            CachePolicy.ENABLED
        } else {
            CachePolicy.DISABLED
        }

        val data = when (val source = request.data) {
            is Path -> source.toFile()
            else -> source
        }

        return ImageRequest.Builder(context)
            .data(data)
            .apply {
                if (request.width != null && request.height != null) {
                    size(request.width, request.height)
                }

                allowHardware(request.allowHardware)

                memoryCachePolicy(policy)
                diskCachePolicy(policy)
            }
            .build()
    }
}
