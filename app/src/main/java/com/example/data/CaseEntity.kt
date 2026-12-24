package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Only non-identifying index metadata is stored unencrypted.
 * All clinical notes, transcripts, formulations, chat logs, and pseudonyms reside inside
 * [encryptedPayload] protected by AES-256-GCM (Android Keystore).
 */
@Entity(tableName = "encrypted_cases")
data class CaseEntity(
    @PrimaryKey val id: String,
    val caseCode: String,
    val ageBandName: String,
    val createdAt: Long,
    val updatedAt: Long,
    val hasRedFlag: Boolean,
    val hasFormulation: Boolean,
    val followUpCount: Int,
    val inputModeName: String,
    val encryptionAlgo: String = "AES-256-GCM",
    val encryptedPayload: String
)
