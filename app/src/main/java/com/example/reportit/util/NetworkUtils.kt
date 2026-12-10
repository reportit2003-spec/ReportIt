package com.example.reportit.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

object NetworkUtils {

    /** Returns true when the device has an active internet-capable network. */
    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Converts a raw [Throwable] into a short, user-friendly sentence.
     * Call this instead of using [Throwable.message] directly in UI.
     */
    fun friendlyMessage(error: Throwable): String {
        val msg = error.message?.lowercase() ?: ""
        return when {
            isNetworkMessage(msg) ->
                "No internet connection. Please check your network and try again."
            "timeout" in msg || "timed out" in msg ->
                "The request timed out. Please try again."
            "401" in msg || "unauthorized" in msg ->
                "Your session has expired. Please sign in again."
            "403" in msg || "forbidden" in msg ->
                "You don't have permission to perform this action."
            "404" in msg || "not found" in msg ->
                "The item could not be found."
            "500" in msg || "502" in msg || "503" in msg ->
                "Server error. Please try again in a moment."
            else ->
                "Something went wrong. Please try again."
        }
    }

    private fun isNetworkMessage(msg: String): Boolean =
        listOf(
            "unable to resolve host",
            "failed to connect",
            "no route to host",
            "connection refused",
            "network is unreachable",
            "econnrefused",
            "socket",
            "unreachable",
            "eof",
            "connection reset",
            "no internet",
            "no network"
        ).any { it in msg }
}