package pl.rafski.dziennylicznik.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single operation (dodanie lub odjęcie kwoty).
 * amount is signed: positive = dodanie, negative = odjęcie.
 */
@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val note: String,
    val timestampMillis: Long
)
