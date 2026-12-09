package pe.kennyh.registrocampo.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class SyncScheduler(context: Context) {

    private val workManager = WorkManager.getInstance(context)

    private val conRed = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Sincronización periódica (cada 15 minutos, el mínimo permitido por Android). */
    fun programarPeriodica() {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(conRed)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniquePeriodicWork(PERIODICA, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Se llama al guardar: se ejecuta apenas haya conexión. */
    fun sincronizarPronto() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(conRed)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(INMEDIATA, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelarTodo() {
        workManager.cancelUniqueWork(PERIODICA)
        workManager.cancelUniqueWork(INMEDIATA)
    }

    private companion object {
        const val PERIODICA = "sync_periodica"
        const val INMEDIATA = "sync_inmediata"
    }
}
