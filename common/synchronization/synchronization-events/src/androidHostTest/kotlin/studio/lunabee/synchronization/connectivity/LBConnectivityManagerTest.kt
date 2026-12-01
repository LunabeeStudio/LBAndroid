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

import android.net.ConnectivityManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowConnectivityManager
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [LBConnectivityManagerTest.RefusingConnectivityManager::class])
class LBConnectivityManagerTest {

    @Test
    fun observeNetworkStates_keeps_the_initial_state_when_the_system_refuses_the_callback() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val states = mutableListOf<NetworkState>()

        val job = backgroundScope.launch { LBConnectivityManager.observeNetworkStates(context).toList(states) }
        runCurrent()

        assertTrue(job.isActive)
        assertEquals(listOf(LBConnectivityManager.getNetworkState(context)), states)
    }

    @Test
    fun observeNetworkStates_cancels_without_unregistering_a_refused_callback() = runTest {
        val job = launch { LBConnectivityManager.observeNetworkStates(RuntimeEnvironment.getApplication()).collect {} }
        runCurrent()

        job.cancel()
        job.join()

        assertTrue(job.isCancelled)
    }

    @Implements(ConnectivityManager::class)
    class RefusingConnectivityManager : ShadowConnectivityManager() {
        @Implementation
        override fun registerDefaultNetworkCallback(networkCallback: ConnectivityManager.NetworkCallback) {
            throw SecurityException("Package android does not belong to 10431")
        }

        @Implementation
        override fun unregisterNetworkCallback(networkCallback: ConnectivityManager.NetworkCallback) {
            throw IllegalArgumentException("NetworkCallback was not registered")
        }
    }
}
