package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudSermon
import com.example.data.cloud.FirestoreSyncRepository
import com.example.data.cloud.SyncSummary
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudListState<out T> {
    data object Loading : CloudListState<Nothing>
    data class Success<T>(val data: T) : CloudListState<T>
    data class Error(val message: String) : CloudListState<Nothing>
}

data class CloudSyncUiState(
    val isSyncing: Boolean = false,
    val lastSyncedAtMs: Long? = null,
    val lastSummary: SyncSummary? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel للمزامنة السحابية يُنشأ فقط عند تسجيل الدخول بحساب Google عبر viewModel(key = currentUserId).
 */
class CloudSyncViewModel(
    private val syncRepository: FirestoreSyncRepository,
    val currentUserId: String
) : ViewModel() {

    val cloudSermonsState: StateFlow<CloudListState<List<CloudSermon>>> =
        syncRepository.observeCloudSermons(currentUserId)
            .map<List<CloudSermon>, CloudListState<List<CloudSermon>>> { CloudListState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing cloud sermons", rootError)
                emit(CloudListState.Error(rootError.localizedMessage ?: "تعذّر الاتصال بقاعدة البيانات السحابية"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudListState.Loading
            )

    private val _syncUiState = MutableStateFlow(CloudSyncUiState())
    val syncUiState: StateFlow<CloudSyncUiState> = _syncUiState.asStateFlow()

    fun syncNow(onDone: (String) -> Unit = {}) {
        if (_syncUiState.value.isSyncing) return
        viewModelScope.launch {
            _syncUiState.value = _syncUiState.value.copy(isSyncing = true, errorMessage = null)
            syncRepository.syncAll(currentUserId)
                .onSuccess { summary ->
                    _syncUiState.value = CloudSyncUiState(
                        isSyncing = false,
                        lastSyncedAtMs = System.currentTimeMillis(),
                        lastSummary = summary,
                        errorMessage = null
                    )
                    val msg = "اكتملت المزامنة: رُفع ${summary.uploadedSermons} خطبة • جُلب ${summary.downloadedSermons} خطبة"
                    onDone(msg)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "تعذّرت المزامنة السحابية حالياً."
                    _syncUiState.value = _syncUiState.value.copy(isSyncing = false, errorMessage = msg)
                    onDone(msg)
                }
        }
    }

    private companion object {
        const val TAG = "CloudSyncVM"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
