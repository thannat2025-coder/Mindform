package com.example.data

import com.example.security.CryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class CaseRepository(private val caseDao: CaseDao) {

    fun observeAllDecryptedCases(): Flow<List<ClinicalCaseRecord>> {
        return caseDao.observeAllCases()
            .map { entities -> entities.mapNotNull { decryptSafely(it) } }
            .flowOn(Dispatchers.Default)
    }

    suspend fun getCaseById(id: String): ClinicalCaseRecord? = withContext(Dispatchers.IO) {
        caseDao.getCaseById(id)?.let { decryptSafely(it) }
    }

    suspend fun saveCase(
        id: String = UUID.randomUUID().toString(),
        createdAt: Long = System.currentTimeMillis(),
        payload: ClinicalCasePayload
    ): ClinicalCaseRecord = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val finalCode = payload.input.caseCode.ifBlank { generateCaseCode() }
        val normalizedPayload = payload.copy(
            input = payload.input.copy(caseCode = finalCode)
        )
        val json = ClinicalJsonCodec.encodePayload(normalizedPayload)
        val encrypted = CryptoManager.encrypt(json)
        val hasRedFlag = (normalizedPayload.formulation?.redFlagsDetected?.isNotEmpty() == true) ||
            normalizedPayload.input.redFlagsNotes.isNotBlank()

        val entity = CaseEntity(
            id = id,
            caseCode = finalCode,
            ageBandName = normalizedPayload.input.ageBand.name,
            createdAt = createdAt,
            updatedAt = now,
            hasRedFlag = hasRedFlag,
            hasFormulation = normalizedPayload.formulation != null,
            followUpCount = normalizedPayload.followUps.size,
            inputModeName = normalizedPayload.input.inputMode.name,
            encryptionAlgo = "AES-256-GCM",
            encryptedPayload = encrypted
        )
        caseDao.upsertCase(entity)
        ClinicalCaseRecord(
            id = entity.id,
            caseCode = entity.caseCode,
            ageBand = normalizedPayload.input.ageBand,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            hasRedFlag = entity.hasRedFlag,
            hasFormulation = entity.hasFormulation,
            followUpCount = entity.followUpCount,
            inputMode = normalizedPayload.input.inputMode,
            encryptionAlgo = entity.encryptionAlgo,
            payload = normalizedPayload
        )
    }

    suspend fun deleteCase(id: String) = withContext(Dispatchers.IO) {
        caseDao.deleteCaseById(id)
    }

    suspend fun wipeAllCases() = withContext(Dispatchers.IO) {
        caseDao.deleteAllCases()
    }

    suspend fun exportEncryptedBackup(passphrase: String): String = withContext(Dispatchers.Default) {
        val entities = caseDao.getAllCasesSnapshot()
        val arr = JSONArray()
        entities.forEach { entity ->
            val record = decryptSafely(entity) ?: return@forEach
            arr.put(
                JSONObject()
                    .put("id", record.id)
                    .put("caseCode", record.caseCode)
                    .put("createdAt", record.createdAt)
                    .put("updatedAt", record.updatedAt)
                    .put("payload", JSONObject(ClinicalJsonCodec.encodePayload(record.payload)))
            )
        }
        val bundle = JSONObject()
            .put("format", "MindFormVaultBackup")
            .put("version", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("count", arr.length())
            .put("cases", arr)
        CryptoManager.encryptWithPassphrase(bundle.toString(), passphrase)
    }

    suspend fun importEncryptedBackup(backupContent: String, passphrase: String): Int =
        withContext(Dispatchers.IO) {
            val decryptedJson = CryptoManager.decryptWithPassphrase(backupContent, passphrase)
            val bundle = JSONObject(decryptedJson)
            val casesArr = bundle.getJSONArray("cases")
            var imported = 0
            for (i in 0 until casesArr.length()) {
                val item = casesArr.optJSONObject(i) ?: continue
                val payloadObj = item.optJSONObject("payload") ?: continue
                val payload = ClinicalJsonCodec.decodePayload(payloadObj.toString())
                saveCase(
                    id = item.optString("id", UUID.randomUUID().toString()),
                    createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                    payload = payload
                )
                imported++
            }
            imported
        }

    fun generateCaseCode(): String {
        val suffix = UUID.randomUUID().toString().take(4).uppercase()
        return "MF-$suffix"
    }

    private fun decryptSafely(entity: CaseEntity): ClinicalCaseRecord? {
        return try {
            val json = CryptoManager.decrypt(entity.encryptedPayload)
            val payload = ClinicalJsonCodec.decodePayload(json)
            ClinicalCaseRecord(
                id = entity.id,
                caseCode = entity.caseCode,
                ageBand = runCatching { AgeBand.valueOf(entity.ageBandName) }.getOrDefault(AgeBand.SCHOOL_6_12),
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt,
                hasRedFlag = entity.hasRedFlag,
                hasFormulation = entity.hasFormulation,
                followUpCount = entity.followUpCount,
                inputMode = runCatching { InputMode.valueOf(entity.inputModeName) }.getOrDefault(InputMode.TEXT),
                encryptionAlgo = entity.encryptionAlgo,
                payload = payload
            )
        } catch (_: Exception) {
            null
        }
    }
}
