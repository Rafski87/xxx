package pl.rafski.dziennylicznik.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.rafski.dziennylicznik.data.AppDatabase
import pl.rafski.dziennylicznik.data.Transaction
import pl.rafski.dziennylicznik.data.TransactionRepository

data class DateRange(val startMillis: Long?, val endMillis: Long?)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TransactionRepository =
        TransactionRepository(AppDatabase.getInstance(application).transactionDao())

    private val dateRange = MutableStateFlow(DateRange(null, null))

    val transactions: StateFlow<List<Transaction>> =
        dateRange.flatMapLatest { range ->
            if (range.startMillis == null || range.endMillis == null) {
                repository.getAll()
            } else {
                repository.getBetween(range.startMillis, range.endMillis)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Saldo narastające liczone po CAŁEJ historii (niezależnie od aktywnego filtru dat),
    // tak jak w zeszycie: kolumna z prawej rośnie/maleje z każdym wpisem od początku,
    // licząc chronologicznie (od najstarszego do najnowszego wpisu).
    val runningBalanceById: StateFlow<Map<Long, Double>> =
        repository.getAll().map { all ->
            var running = 0.0
            all.sortedBy { it.timestampMillis }
                .associate { t ->
                    running += t.amount
                    t.id to running
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val total: StateFlow<Double> =
        transactions.combine(MutableStateFlow(Unit)) { list, _ -> list.sumOf { it.amount } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    fun setDateRange(startMillis: Long?, endMillis: Long?) {
        dateRange.value = DateRange(startMillis, endMillis)
    }

    fun clearDateRange() {
        dateRange.value = DateRange(null, null)
    }

    fun addAmount(amount: Double, note: String, isAddition: Boolean) {
        val signed = if (isAddition) amount else -amount
        viewModelScope.launch {
            repository.add(
                Transaction(
                    amount = signed,
                    note = note,
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch { repository.update(transaction) }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch { repository.delete(transaction) }
    }

    fun resetAll() {
        viewModelScope.launch { repository.resetAll() }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(application) as T
        }
    }
}
