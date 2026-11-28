package ir.roozaneh.app.data.repository

import ir.roozaneh.app.core.SecureStore
import ir.roozaneh.app.core.SettingsRepository
import ir.roozaneh.app.data.ai.AiClient
import ir.roozaneh.app.data.ai.AiException
import ir.roozaneh.app.data.ai.AiPlanner
import ir.roozaneh.app.data.ai.PlanEnvelope
import ir.roozaneh.app.data.local.AiDao
import ir.roozaneh.app.data.local.AiLogEntity
import ir.roozaneh.app.data.local.AiModelEntity
import ir.roozaneh.app.data.local.AiProviderEntity
import ir.roozaneh.app.data.local.AiUsageRow
import ir.roozaneh.app.data.local.AppDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class AiRepository(
    db: AppDatabase,
    private val secure: SecureStore,
    private val settings: SettingsRepository
) {
    private val dao: AiDao = db.aiDao()
    private val client = AiClient()

    fun providers(): Flow<List<AiProviderEntity>> = dao.observeProviders()
    fun modelsOf(providerId: Long): Flow<List<AiModelEntity>> = dao.observeModels(providerId)
    fun logs(): Flow<List<AiLogEntity>> = dao.observeLogs()
    fun usage(): Flow<List<AiUsageRow>> = dao.observeUsage()

    suspend fun provider(id: Long): AiProviderEntity? = dao.provider(id)

    suspend fun saveProvider(
        provider: AiProviderEntity,
        apiKey: String? = null,
        modelIds: List<String> = emptyList()
    ): Long {
        val insertedId = dao.upsertProvider(provider)
        val id = if (provider.id == 0L) insertedId else provider.id
        val alias = "provider_$id"
        if (provider.id == 0L) {
            dao.upsertProvider(provider.copy(id = id, keyAlias = alias))
        }
        if (!apiKey.isNullOrBlank()) secure.putApiKey(alias, apiKey.trim())

        val providerEntity = dao.provider(id) ?: return id
        val existing = dao.allModels().filter { it.providerId == id }
        val wanted = modelIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (wanted.isNotEmpty()) {
            dao.deleteModelsOf(id)
            wanted.forEach { modelId ->
                dao.upsertModel(
                    AiModelEntity(
                        providerId = id,
                        modelId = modelId,
                        label = modelId,
                        purpose = "GENERAL"
                    )
                )
            }
        } else if (existing.isEmpty()) {
            AiClient.modelsFor(providerEntity).forEach { modelId ->
                dao.upsertModel(AiModelEntity(providerId = id, modelId = modelId, label = modelId))
            }
        }
        return id
    }

    suspend fun deleteProvider(id: Long) {
        val p = dao.provider(id) ?: return
        secure.removeApiKey(p.keyAlias)
        dao.deleteProvider(id)
    }

    suspend fun hasKey(provider: AiProviderEntity): Boolean =
        !secure.getApiKey(provider.keyAlias).isNullOrBlank()

    suspend fun saveModel(model: AiModelEntity): Long = dao.upsertModel(model)

    suspend fun deleteModel(id: Long) = dao.deleteModel(id)

    suspend fun setDefaultModel(providerId: Long, modelId: Long) {
        settings.setDefaultProvider(providerId)
        settings.setDefaultModel(modelId)
    }

    suspend fun defaultModel(): AiModelEntity? {
        val current = settings.settings.first()
        val models = dao.allModels()
        return models.firstOrNull { it.id == current.defaultModelId }
            ?: models.firstOrNull()
    }

    /** Model selection per task, falling back to the single default model. */
    suspend fun selectionFor(purpose: String): Pair<AiProviderEntity, AiModelEntity>? {
        val enabled = dao.enabledProviders()
        if (enabled.isEmpty()) return null
        val models = dao.allModels().filter { m -> enabled.any { it.id == m.providerId } }
        val byPurpose = models.firstOrNull { it.purpose == purpose }
        val fallback = defaultModel()?.takeIf { m -> enabled.any { it.id == m.providerId } }
        val model = byPurpose ?: fallback ?: models.firstOrNull() ?: return null
        val provider = enabled.firstOrNull { it.id == model.providerId } ?: return null
        return provider to model
    }

    suspend fun testConnection(providerId: Long, modelId: String? = null): Result<String> {
        val provider = dao.provider(providerId)
            ?: return Result.failure(AiException("Provider not found"))
        val key = secure.getApiKey(provider.keyAlias).orEmpty()
        if (key.isBlank()) return Result.failure(AiException("Add an API key first"))
        val model = modelId ?: AiClient.modelsFor(provider).firstOrNull()
            ?: return Result.failure(AiException("Add at least one model id"))
        val started = System.currentTimeMillis()
        val result = client.testConnection(provider, key, model)
        dao.markTested(providerId, System.currentTimeMillis(), result.isSuccess)
        dao.insertLog(
            AiLogEntity(
                providerName = provider.name,
                modelId = model,
                purpose = "TEST",
                promptPreview = "connection test",
                responsePreview = result.getOrNull()?.take(200) ?: "",
                status = if (result.isSuccess) "OK" else "ERROR",
                error = result.exceptionOrNull()?.message,
                latencyMs = System.currentTimeMillis() - started
            )
        )
        return result
    }

    /** Free-text assistant answer (no database access). */
    suspend fun ask(question: String, purpose: String = "GENERAL"): String {
        val (provider, model) = selectionFor(purpose)
            ?: throw AiException("No AI provider configured. Open Settings → AI Hub.")
        val key = secure.getApiKey(provider.keyAlias)
            ?: throw AiException("API key missing for ${provider.name}")
        val started = System.currentTimeMillis()
        return try {
            val result = client.complete(
                provider = provider,
                apiKey = key,
                model = model.modelId,
                prompt = question,
                system = "You are a concise personal productivity assistant. Answer in the user's language.",
                maxTokens = 900
            )
            dao.insertLog(
                AiLogEntity(
                    providerName = provider.name,
                    modelId = model.modelId,
                    purpose = purpose,
                    promptPreview = question.take(300),
                    responsePreview = result.text.take(300),
                    status = "OK",
                    latencyMs = result.latencyMs
                )
            )
            result.text
        } catch (t: Throwable) {
            dao.insertLog(
                AiLogEntity(
                    providerName = provider.name,
                    modelId = model.modelId,
                    purpose = purpose,
                    promptPreview = question.take(300),
                    status = "ERROR",
                    error = t.message,
                    latencyMs = System.currentTimeMillis() - started
                )
            )
            throw t
        }
    }

    /** Turns a natural-language request into a confirmation-ready plan. */
    suspend fun plan(userMessage: String, projects: List<String>): PlanEnvelope {
        val (provider, model) = selectionFor("PLANNING")
            ?: throw AiException("No AI provider configured. Open Settings → AI Hub.")
        val key = secure.getApiKey(provider.keyAlias)
            ?: throw AiException("API key missing for ${provider.name}")
        val prompt = AiPlanner.buildPrompt(userMessage, projects, LocalDate.now().toString())
        val started = System.currentTimeMillis()
        return try {
            val result = client.complete(
                provider = provider,
                apiKey = key,
                model = model.modelId,
                prompt = prompt,
                system = AiPlanner.SYSTEM_PROMPT,
                maxTokens = 1400
            )
            val plan = AiPlanner.parse(result.text)
            dao.insertLog(
                AiLogEntity(
                    providerName = provider.name,
                    modelId = model.modelId,
                    purpose = "PLANNING",
                    promptPreview = userMessage.take(300),
                    responsePreview = result.text.take(300),
                    status = "OK",
                    latencyMs = result.latencyMs
                )
            )
            plan
        } catch (t: Throwable) {
            dao.insertLog(
                AiLogEntity(
                    providerName = provider.name,
                    modelId = model.modelId,
                    purpose = "PLANNING",
                    promptPreview = userMessage.take(300),
                    status = "ERROR",
                    error = t.message,
                    latencyMs = System.currentTimeMillis() - started
                )
            )
            throw t
        }
    }

    suspend fun clearLogs() = dao.clearLogs()

    suspend fun importLog(log: AiLogEntity) = dao.insertLog(log.copy(id = 0))
}
