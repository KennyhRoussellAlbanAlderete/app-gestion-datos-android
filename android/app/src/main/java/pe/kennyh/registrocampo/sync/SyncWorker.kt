package pe.kennyh.registrocampo.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import pe.kennyh.registrocampo.RegistroCampoApp
import pe.kennyh.registrocampo.data.SesionExpiradaException
import java.io.IOException

/** Sincroniza en segundo plano. WorkManager lo reintenta con backoff si falla la red. */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val contenedor = (applicationContext as RegistroCampoApp).contenedor
        if (contenedor.sesion.token() == null) return Result.success()
        return try {
            val r = contenedor.repositorio.sincronizar()
            Log.i(TAG, "Sincronización OK: $r")
            Result.success()
        } catch (e: SesionExpiradaException) {
            Result.failure()
        } catch (e: IOException) {
            Log.w(TAG, "Sin conexión, se reintentará", e)
            Result.retry()
        } catch (e: Exception) {
            Log.e(TAG, "Error de sincronización", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private companion object {
        const val TAG = "SyncWorker"
    }
}
