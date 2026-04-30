package com.sloth.ping.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import java.util.regex.Pattern

object NetworkUtils {

    private val IPv4_PATTERN = Pattern.compile(
        "^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$"
    )

    private val DOMAIN_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9]([a-zA-Z0-9\\-]{0,61}[a-zA-Z0-9])?(\\.[a-zA-Z0-9]([a-zA-Z0-9\\-]{0,61}[a-zA-Z0-9])?)*$"
    )

    fun isValidIPv4(address: String): Boolean {
        val trimmed = address.trim()
        val matcher = IPv4_PATTERN.matcher(trimmed)
        if (!matcher.matches()) return false
        for (i in 1..4) {
            val octet = matcher.group(i).toIntOrNull() ?: return false
            if (octet < 0 || octet > 255) return false
        }
        return true
    }

    fun isValidDomain(domain: String): Boolean {
        val trimmed = domain.trim()
        return DOMAIN_PATTERN.matcher(trimmed).matches() && trimmed.contains(".")
    }

    fun isValidTarget(target: String): Boolean {
        val trimmed = target.trim()
        return isValidIPv4(trimmed) || isValidDomain(trimmed)
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } else {
            @Suppress("DEPRECATION")
            val networkInfo = connectivityManager.activeNetworkInfo
            networkInfo?.isConnected == true
        }
    }
}
