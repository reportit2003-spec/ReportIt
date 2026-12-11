package com.example.reportit.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * One-shot network helpers used by submit / update / delete guards
 * and for mapping exceptions to user-friendly messages.
 */
object NetworkUtils {

    /** Point-in-time connectivity check. */
    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Converts a [Throwable] into a short, user-facing error string. */
    fun friendlyMessage(error: Throwable): String {
        // Walk the full cause chain so wrapped exceptions (Ktor, Supabase) are caught
        val chain = generateSequence(error) { it.cause }
        val isDnsError = chain.any { it is java.net.UnknownHostException }
        val isNetworkError = chain.any {
            it is java.net.ConnectException ||
            it is java.net.NoRouteToHostException
        }
        val isTimeout = chain.any { it is java.net.SocketTimeoutException }

        val fullMessage = error.message.orEmpty()

        return when {
            isDnsError ||
            fullMessage.contains("Unable to resolve host", ignoreCase = true) ||
            fullMessage.contains("No address associated", ignoreCase = true) ->
                "Cannot connect to server. Please check your Supabase URL configuration or network."

            isNetworkError ||
            fullMessage.contains("Network is unreachable", ignoreCase = true) ||
            fullMessage.contains("failed to connect", ignoreCase = true) ->
                "No internet connection. Please check your network and try again."

            isTimeout ||
            fullMessage.contains("timed out", ignoreCase = true) ||
            fullMessage.contains("timeout", ignoreCase = true) ->
                "The request timed out. Please try again."

            fullMessage.contains("401") ||
            fullMessage.contains("Unauthorized", ignoreCase = true) ->
                "Your session has expired. Please sign in again."

            fullMessage.contains("403") ||
            fullMessage.contains("Forbidden", ignoreCase = true) ->
                "You don't have permission to perform this action."

            fullMessage.contains("404") ->
                "The requested resource was not found."

            fullMessage.contains("500") ||
            fullMessage.contains("Internal Server Error", ignoreCase = true) ->
                "Something went wrong on our end. Please try again later."

            else ->
                "An unexpected error occurred. Please try again."
        }
    }

}

/**
 * Reactive connectivity monitor, for anything that needs to know the moment
 * the device goes on/offline (e.g. triggering a reconnect sync). The existing
 * one-shot NetworkUtils.isOnline() check stays as-is for the submit/update/
 * delete guards — those don't need a live stream, just a point-in-time check.
 */
class NetworkMonitor(private val context: Context) {

    val isOnline: Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(true) }
            override fun onLost(network: Network) { trySend(false) }
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                trySend(hasInternet)
            }
            override fun onUnavailable() { trySend(false) }
        }

        cm.registerDefaultNetworkCallback(callback)

        val active = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(active)
        val initiallyOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        trySend(initiallyOnline)

        awaitClose { cm.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()
}