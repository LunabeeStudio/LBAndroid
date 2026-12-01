/*
 * Copyright (c) 2026 Lunabee Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package studio.lunabee.synchronization.connectivity

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import studio.lunabee.synchronization.connectivity.LBConnectivityManager.getNetworkState
import studio.lunabee.synchronization.connectivity.LBConnectivityManager.observeNetworkStates
import studio.lunabee.synchronization.networkLogger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Observe device connectivity through the [ConnectivityManager.NetworkCallback] +
 * [NetworkCapabilities] APIs. Exposes a cold [observeNetworkStates] [Flow] and a one-shot [getNetworkState]
 * snapshot.
 *
 * The `ACCESS_NETWORK_STATE` permission is declared in the library manifest and merges into the
 * consumer app.
 */
object LBConnectivityManager {

    private val SystemContextManagerPollInterval: Duration = 10.seconds

    /**
     * Snapshot of the current device network state.
     */
    fun getNetworkState(context: Context): NetworkState {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
            ?: return NetworkState(isConnected = false, connectionType = null)
        return try {
            val network = connectivityManager.activeNetwork
            val capabilities = network?.let(connectivityManager::getNetworkCapabilities)
            capabilities.toNetworkState()
        } catch (e: SecurityException) {
            if (!isSystemContextManagerBug(e)) throw e
            activeNetworkState(connectivityManager)
        }
    }

    /**
     * Cold [Flow] emitting the [NetworkState] on every connectivity change (and once on collection with
     * the current state). Backed by a [ConnectivityManager.NetworkCallback] registered for the
     * INTERNET-capable default network and unregistered on cancellation. Consecutive duplicates are
     * dropped.
     *
     * On Android 11 and older, a process can get a [ConnectivityManager] that refuses the callback (see
     * [isSystemContextManagerBug]). The flow then polls the active network every 10 seconds instead, without the
     * connection type.
     */
    fun observeNetworkStates(context: Context): Flow<NetworkState> {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
        return if (connectivityManager == null) {
            flowOf(NetworkState(isConnected = false, connectionType = null))
        } else {
            callbackFlow {
                val callback = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        trySend(getNetworkState(context))
                    }

                    override fun onLost(network: Network) {
                        trySend(getNetworkState(context))
                    }

                    override fun onUnavailable() {
                        trySend(getNetworkState(context))
                    }

                    override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                        trySend(getNetworkState(context))
                    }
                }

                trySend(getNetworkState(context))
                if (registerDefaultNetworkCallback(connectivityManager, callback)) {
                    awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
                } else {
                    launch {
                        while (true) {
                            delay(SystemContextManagerPollInterval)
                            trySend(activeNetworkState(connectivityManager))
                        }
                    }
                    awaitClose()
                }
            }.distinctUntilChanged()
        }
    }

    /**
     * Track the default network: registerDefaultNetworkCallback reliably fires onLost when the last network drops
     * (e.g. airplane mode), which a NetworkRequest-scoped callback may miss.
     *
     * @return false when the system refused the callback because of [isSystemContextManagerBug].
     */
    private fun registerDefaultNetworkCallback(
        connectivityManager: ConnectivityManager,
        callback: ConnectivityManager.NetworkCallback,
    ): Boolean = try {
        connectivityManager.registerDefaultNetworkCallback(callback)
        true
    } catch (e: SecurityException) {
        if (!isSystemContextManagerBug(e)) throw e
        networkLogger.w("System refused the default network callback, polling the active network instead", e)
        false
    }

    /**
     * Android 11 framework bug (b/155549446), fixed in Android 12 by
     * https://android-review.googlesource.com/c/platform/frameworks/base/+/1758029.
     *
     * The framework builds one [ConnectivityManager] per process, from the first context that asks. When a proxy
     * change broadcast reaches a process before its Application is bound, ActivityThread.updateHttpProxy asks with
     * the system context, whose package is "android". Until the process dies, every call that sends the package
     * name (getNetworkCapabilities, registerDefaultNetworkCallback, registerNetworkCallback…) then throws
     * "SecurityException: Package android does not belong to <uid>", whatever context the app passes.
     * getActiveNetwork sends no package name and still works.
     *
     * Matched on Android 11 and older and on that exact message only, so any other SecurityException still crashes.
     */
    private fun isSystemContextManagerBug(e: SecurityException): Boolean =
        Build.VERSION.SDK_INT <= Build.VERSION_CODES.R &&
            e.message?.startsWith("Package android does not belong to ") == true

    /**
     * Connectivity from getActiveNetwork alone, the only call left working under [isSystemContextManagerBug]. The
     * active network is not checked for the INTERNET capability, and the transport is unknown.
     */
    private fun activeNetworkState(connectivityManager: ConnectivityManager): NetworkState =
        NetworkState(isConnected = connectivityManager.activeNetwork != null, connectionType = null)

    private fun NetworkCapabilities?.toNetworkState(): NetworkState {
        if (this == null || !hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return NetworkState(isConnected = false, connectionType = null)
        }
        return NetworkState(isConnected = true, connectionType = LBNetworkTransport.from(this))
    }
}
