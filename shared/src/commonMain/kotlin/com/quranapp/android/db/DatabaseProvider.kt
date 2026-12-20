package com.quranapp.android.db

import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.quranapp.android.db.migrations.ExternalQuranDatabaseMigrations
import com.quranapp.android.db.quran.ScriptLegacyCopy
import com.quranapp.android.db.quran.ScriptRegistry
import com.quranapp.android.utils.reader.atlas.AtlasManager
import com.quranapp.android.db.searchindex.SearchIndexDatabase
import com.quranapp.android.platform.Platform
import com.quranapp.android.repository.QuranRepository
import com.quranapp.android.repository.TopicsRepository
import com.quranapp.android.repository.TranslationRepository
import com.quranapp.android.repository.UserRepository
import com.quranapp.android.utils.reader.FontsManifestManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.buffer
import kotlin.concurrent.Volatile

object DatabaseProvider {
    private const val USER_DB = "user_db"
    private const val EXTERNAL_DB = "quranapp_external"
    private const val SEARCH_DB = "SearchIndex.db"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val coreInitLock = Mutex()
    private val searchInitLock = Mutex()
    private val topicsInitLock = Mutex()
    private val fs = FileSystem.SYSTEM

    private data class CoreInstances(
        val userDatabase: UserDatabase,
        val quranDatabase: QuranDatabase,
        val externalDatabase: ExternalQuranDatabase,

        val userRepository: UserRepository,
        val translationRepository: TranslationRepository,
        val quranRepository: QuranRepository,
        val scriptRegistry: ScriptRegistry,
    )

    @Volatile
    private var builders: DatabaseBuilders? = null

    @Volatile
    private var coreInstances: CoreInstances? = null

    @Volatile
    private var scriptRegistry: ScriptRegistry? = null

    @Volatile
    private var corePrewarmJob: CompletableDeferred<CoreInstances>? = null

    @Volatile
    private var searchDatabase: SearchIndexDatabase? = null

    @Volatile
    private var topicsDatabase: TopicsDatabase? = null

    @Volatile
    private var topicsRepository: TopicsRepository? = null

    /**
     * Stores database builders without performing any disk or SQLite work.
     */
    fun configure(builders: DatabaseBuilders) {
        if (this.builders == null) {
            this.builders = builders
        }
    }

    /**
     * Starts initializing core databases on [Dispatchers.IO] without blocking the caller.
     * Secondary databases ([SearchIndexDatabase], [TopicsDatabase]) are initialized lazily on demand.
     */
    fun prewarmCoreAsync(builders: DatabaseBuilders) {
        configure(builders)
        if (coreInstances != null) return

        val deferred = corePrewarmJob ?: CompletableDeferred<CoreInstances>().also { candidate ->
            if (corePrewarmJob == null) {
                corePrewarmJob = candidate
                scope.launch {
                    try {
                        candidate.complete(ensureCoreInitialized())
                    } catch (error: Throwable) {
                        candidate.completeExceptionally(error)
                    }
                }
            }
        }
        // Keep reference active; callers awaiting core will join `deferred`.
        @Suppress("UNUSED_EXPRESSION")
        deferred
    }

    /**
     * Suspends until core databases are initialized. Safe to call more than once.
     */
    suspend fun initialize(builders: DatabaseBuilders) {
        configure(builders)
        ensureCoreInitialized()
    }

    private suspend fun ensureCoreInitialized(): CoreInstances {
        coreInstances?.let { return it }

        return coreInitLock.withLock {
            coreInstances?.let { return@withLock it }

            val configured = checkNotNull(builders) {
                "DatabaseProvider.configure() or initialize() must be called before accessing repositories."
            }

            val newInstances = withContext(Dispatchers.IO) {
                val opened = mutableListOf<RoomDatabase>()

                try {
                    // Catalog metadata must be in memory before migrations, legacy copy, and parent lookup.
                    checkNotNull(FontsManifestManager.getAvailable()) {
                        "Fonts catalog is required before opening databases."
                    }

                    val externalDb = configured.externalQuran
                        .setDriver(BundledSQLiteDriver())
                        .setQueryCoroutineContext(Dispatchers.IO)
                        .addMigrations(
                            ExternalQuranDatabaseMigrations.MIGRATION_1_2,
                            ExternalQuranDatabaseMigrations.MIGRATION_2_3,
                            ExternalQuranDatabaseMigrations.MIGRATION_3_4,
                            ExternalQuranDatabaseMigrations.MIGRATION_4_5,
                            ExternalQuranDatabaseMigrations.MIGRATION_5_6,
                        )
                        .fallbackToDestructiveMigration(false)
                        .build()
                        .also { opened.add(it) }

                    val registry = ScriptRegistry(externalDb)
                    scriptRegistry = registry

                    // Copy legacy words/maps before the bundled quranapp DB can replace the old file.
                    // A failed copy must abort so the old file stays available for the next launch.
                    ScriptLegacyCopy(externalDb, registry).copyIfPresent()

                    installBundledDatabase(
                        QURAN_DATABASE_NAME,
                        "db/quranapp.db",
                        QURAN_DATABASE_VERSION,
                        replaceLegacyScriptTables = true,
                    )

                    val userDb = configured.user
                        .setDriver(BundledSQLiteDriver())
                        .setQueryCoroutineContext(Dispatchers.IO)
                        .addMigrations(
                            UserDatabase.MIGRATION_1_2,
                            UserDatabase.MIGRATION_2_3,
                            UserDatabase.MIGRATION_3_4,
                            UserDatabase.MIGRATION_4_5,
                        )
                        .fallbackToDestructiveMigration(false)
                        .build()
                        .also { opened.add(it) }

                    val quranDb = configured.quran
                        .setDriver(BundledSQLiteDriver())
                        .setQueryCoroutineContext(Dispatchers.IO)
                        .fallbackToDestructiveMigration(true)
                        .build()
                        .also { opened.add(it) }

                    AtlasManager.importPrebuiltScriptTables(externalDb, registry)
                    registry.preload()

                    val translationRepository = TranslationRepository(externalDb)

                    CoreInstances(
                        userDatabase = userDb,
                        quranDatabase = quranDb,
                        externalDatabase = externalDb,
                        userRepository = UserRepository(userDb),
                        translationRepository = translationRepository,
                        quranRepository = QuranRepository(
                            quranDb,
                            externalDb,
                            registry,
                        ),
                        scriptRegistry = registry,
                    )
                } catch (error: Throwable) {
                    opened.asReversed().forEach {
                        runCatching { it.close() }
                    }
                    scriptRegistry = null
                    throw error
                }
            }

            coreInstances = newInstances
            corePrewarmJob?.complete(newInstances)
            newInstances
        }
    }

    private fun requireCore(): CoreInstances {
        coreInstances?.let { return it }
        return runBlocking(Dispatchers.IO) {
            corePrewarmJob?.await() ?: ensureCoreInitialized()
        }
    }

    private suspend fun ensureSearchDatabase(): SearchIndexDatabase {
        searchDatabase?.let { return it }

        return searchInitLock.withLock {
            searchDatabase?.let { return@withLock it }

            val configured = checkNotNull(builders) {
                "DatabaseProvider.configure() or initialize() must be called before accessing SearchIndexDatabase."
            }

            withContext(Dispatchers.IO) {
                configured.searchIndex
                    .setDriver(BundledSQLiteDriver())
                    .setQueryCoroutineContext(Dispatchers.IO)
                    .fallbackToDestructiveMigration(true)
                    .build()
            }.also { searchDatabase = it }
        }
    }

    private suspend fun ensureTopicsDatabase(): TopicsDatabase {
        topicsDatabase?.let { return it }

        return topicsInitLock.withLock {
            topicsDatabase?.let { return@withLock it }

            val configured = checkNotNull(builders) {
                "DatabaseProvider.configure() or initialize() must be called before accessing TopicsDatabase."
            }

            withContext(Dispatchers.IO) {
                installBundledDatabase(
                    TOPICS_DATABASE_NAME,
                    "db/topics.db",
                    TOPICS_DATABASE_VERSION,
                )

                configured.topics
                    .setDriver(BundledSQLiteDriver())
                    .setQueryCoroutineContext(Dispatchers.IO)
                    .fallbackToDestructiveMigration(true)
                    .build()
            }.also { topicsDatabase = it }
        }
    }

    // Synchronous accessors

    fun getUserDatabase() = requireCore().userDatabase

    fun getUserRepository() = requireCore().userRepository

    fun getQuranDatabase() = requireCore().quranDatabase

    fun getExternalQuranDatabase() = requireCore().externalDatabase

    fun getScriptRegistry(): ScriptRegistry =
        scriptRegistry ?: requireCore().scriptRegistry

    fun getTranslationRepository() = requireCore().translationRepository

    fun getQuranRepository() = requireCore().quranRepository

    fun getSearchIndexDatabase(): SearchIndexDatabase {
        searchDatabase?.let { return it }
        return runBlocking(Dispatchers.IO) { ensureSearchDatabase() }
    }

    fun getTopicsDatabase(): TopicsDatabase {
        topicsDatabase?.let { return it }
        return runBlocking(Dispatchers.IO) { ensureTopicsDatabase() }
    }

    fun getTopicsRepository(): TopicsRepository {
        topicsRepository?.let { return it }
        val db = getTopicsDatabase()
        return topicsRepository ?: TopicsRepository(db) {
            getTranslationRepository()
        }.also { topicsRepository = it }
    }

    // Bundled database management
    private suspend fun installBundledDatabase(
        name: String,
        assetPath: String,
        expectedVersion: Int,
        replaceLegacyScriptTables: Boolean = false,
    ) {
        val directory = Platform.files.databaseDirectory
        fs.createDirectories(directory)

        val destination = directory / name

        if (fs.exists(destination)) {
            val currentVersion = readSqliteUserVersion(destination)
            val keepCurrent = currentVersion == expectedVersion &&
                !(replaceLegacyScriptTables && hasLegacyScriptTables(destination)) &&
                !(replaceLegacyScriptTables && !hasSurahAliasRoomIndex(destination))

            if (keepCurrent) return

            deleteDatabaseFiles(name)
        }

        val temp = directory / "$name.installing"

        try {
            Platform.assets.copyAssetToFile(assetPath, temp)

            fs.atomicMove(temp, destination)
        } finally {
            if (fs.exists(temp)) fs.delete(temp)
        }
    }

    private fun readSqliteUserVersion(path: Path): Int? =
        runCatching {
            fs.source(path).buffer().use {
                it.skip(60L)
                it.readInt()
            }
        }.getOrNull()

    private fun hasLegacyScriptTables(path: Path): Boolean =
        runCatching {
            val connection = BundledSQLiteDriver().open(path.toString())
            try {
                connection.prepare(
                    """
                    SELECT 1
                    FROM sqlite_master
                    WHERE type = 'table' AND name IN ('ayah_words', 'mushaf_map', 'scripts', 'mushafs')
                    LIMIT 1
                    """.trimIndent(),
                ).use { statement ->
                    statement.step()
                }
            } finally {
                connection.close()
            }
        }.getOrDefault(false)

    private fun hasSurahAliasRoomIndex(path: Path): Boolean =
        runCatching {
            val connection = BundledSQLiteDriver().open(path.toString())
            try {
                connection.prepare(
                    """
                    SELECT 1
                    FROM sqlite_master
                    WHERE type = 'index'
                      AND name = 'index_surah_search_aliases_surah_no_lang_code_alias'
                    LIMIT 1
                    """.trimIndent(),
                ).use { statement ->
                    statement.step()
                }
            } finally {
                connection.close()
            }
        }.getOrDefault(false)

    private fun deleteDatabaseFiles(name: String) {
        val directory = Platform.files.databaseDirectory

        listOf(
            name,
            "$name-wal",
            "$name-shm",
            "$name-journal",
        ).forEach { filename ->
            val path = directory / filename
            if (fs.exists(path)) fs.delete(path)
        }
    }
}
