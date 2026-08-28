package pl.rafski.dziennylicznik.data

import kotlinx.coroutines.flow.Flow

class TransactionRepository(private val dao: TransactionDao) {

    fun getAll(): Flow<List<Transaction>> = dao.getAll()

    fun getBetween(startMillis: Long, endMillis: Long): Flow<List<Transaction>> =
        dao.getBetween(startMillis, endMillis)

    suspend fun add(transaction: Transaction) = dao.insert(transaction)

    suspend fun update(transaction: Transaction) = dao.update(transaction)

    suspend fun delete(transaction: Transaction) = dao.delete(transaction)

    suspend fun resetAll() = dao.deleteAll()
}
