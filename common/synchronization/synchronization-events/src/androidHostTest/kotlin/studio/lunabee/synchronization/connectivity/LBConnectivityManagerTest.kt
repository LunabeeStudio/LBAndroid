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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowConnectivityManager
import org.robolectric.shadows.ShadowNetwork
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], shadows = [LBConnectivityManagerTest.SystemContextConnectivityManager::class])
class LBConnectivityManagerTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val disconnected = NetworkState(isConnected = false, connectionType = null)
    private val connectedWithoutType = NetworkState(isConnected = true, connectionType = null)

    @Before
    fun setUp() {
        SystemContextConnectivityManager.currentNetwork = null
        SystemContextConnectivityManager.refusalMessage = SystemContextRefusal
    }

    @Test
    fun getNetworkState_falls_back_to_the_active_network_when_the_system_refuses_capabilities() {
        assertEquals(disconnected, LBConnectivityManager.getNetworkState(context))

        SystemContextConnectivityManager.currentNetwork = ShadowNetwork.newInstance(1)

        assertEquals(connectedWithoutType, LBConnectivityManager.getNetworkState(context))
    }

    @Test
    fun observeNetworkStates_polls_the_active_network_when_the_system_refuses_the_callback() = runTest {
        val states = mutableListOf<NetworkState>()
        val job = backgroundScope.launch { LBConnectivityManager.observeNetworkStates(context).toList(states) }
        runCurrent()

        SystemContextConnectivityManager.currentNetwork = ShadowNetwork.newInstance(1)
        advanceTimeBy(10.seconds)
        runCurrent()

        assertTrue(job.isActive)
        assertEquals(listOf(disconnected, connectedWithoutType), states)
    }

    @Test
    fun observeNetworkStates_cancels_without_unregistering_a_refused_callback() = runTest {
        val job = launch { LBConnectivityManager.observeNetworkStates(context).collect {} }
        runCurrent()

        job.cancel()
        job.join()

        assertTrue(job.isCancelled)
    }

    @Test
    fun getNetworkState_still_throws_any_other_SecurityException() {
        SystemContextConnectivityManager.currentNetwork = ShadowNetwork.newInstance(1)
        SystemContextConnectivityManager.refusalMessage = "Package com.other.app does not belong to 10431"

        assertFailsWith<SecurityException> { LBConnectivityManager.getNetworkState(context) }
    }

    @Test
    @Config(sdk = [31])
    fun getNetworkState_still_throws_the_refusal_from_Android_12() {
        SystemContextConnectivityManager.currentNetwork = ShadowNetwork.newInstance(1)

        assertFailsWith<SecurityException> { LBConnectivityManager.getNetworkState(context) }
    }

    /**
     * A ConnectivityManager built from the system context, as on Android 11: every call that sends the package name
     * is refused, getActiveNetwork still works.
     */
    @Implements(ConnectivityManager::class)
    class SystemContextConnectivityManager : ShadowConnectivityManager() {
        @Implementation
        override fun getActiveNetwork(): Network? = currentNetwork

        @Implementation
        override fun getNetworkCapabilities(network: Network?): NetworkCapabilities = throw SecurityException(refusalMessage)

        @Implementation
        override fun registerDefaultNetworkCallback(networkCallback: ConnectivityManager.NetworkCallback): Unit =
            throw SecurityException(refusalMessage)

        @Implementation
        override fun unregisterNetworkCallback(networkCallback: ConnectivityManager.NetworkCallback): Unit =
            throw IllegalArgumentException("NetworkCallback was not registered")

        companion object {
            var currentNetwork: Network? = null
            var refusalMessage: String = SystemContextRefusal
        }
    }

    private companion object {
        const val SystemContextRefusal: String = "Package android does not belong to 10431"
    }
}
