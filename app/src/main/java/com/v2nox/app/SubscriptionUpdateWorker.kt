// Ported from ChumpyXray/Chumpy (MIT)
package com.v2nox.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

class SubscriptionUpdateWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        // A pre-upgrade request can start before its cancellation is processed.
        if (inputData.getString("subscription_id") != null) return Result.success()
        return try {
            val repository = SubscriptionRepository(applicationContext)
            var needsRetry = false
            for (subscription in repository.subscriptions.first().filter { it.autoUpdate }) {
                val settings = repository.autoUpdateSettings.first()
                if (!settings.enabled) return Result.success()
                if (settings.wifiOnly && !isOnWifi()) return Result.retry()
                if (repository.update(subscription.id).isFailure) needsRetry = true
            }
            if (needsRetry) Result.retry() else Result.success()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.retry()
        }
    }

    private fun isOnWifi(): Boolean {
        val connectivity = applicationContext.getSystemService(ConnectivityManager::class.java)
        return connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }
}
