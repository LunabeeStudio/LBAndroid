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

package studio.lunabee.compose.demo.feedback

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import studio.lunabee.feedback.ui.LBFeedback
import studio.lunabee.feedback.ui.open

/**
 * Shows a `Bitmap.Config.HARDWARE` bitmap, like Coil and Glide do by default. Software rendering cannot draw it, so the
 * feedback capture must copy the window instead.
 */
class HardwareBitmapActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val hardwareBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) hardwareBitmap() else null
        setContent {
            MaterialTheme {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (hardwareBitmap != null) {
                        Image(
                            bitmap = hardwareBitmap.asImageBitmap(),
                            contentDescription = "Hardware bitmap",
                            modifier = Modifier.fillMaxWidth(),
                            contentScale = ContentScale.FillWidth,
                        )
                        Text("Image drawn from a HARDWARE bitmap")
                    } else {
                        Text("No HARDWARE bitmap on this device")
                    }
                    Button(onClick = { LBFeedback.open(this@HardwareBitmapActivity) }) {
                        Text("Send feedback")
                    }
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun hardwareBitmap(): Bitmap? {
        val software = createBitmap(BitmapWidth, BitmapHeight)
        val paint = Paint().apply {
            shader = LinearGradient(
                0f,
                0f,
                BitmapWidth.toFloat(),
                BitmapHeight.toFloat(),
                GradientStart,
                GradientEnd,
                Shader.TileMode.CLAMP,
            )
        }
        Canvas(software).drawRect(0f, 0f, BitmapWidth.toFloat(), BitmapHeight.toFloat(), paint)
        return software.copy(Bitmap.Config.HARDWARE, false)
    }

    companion object {
        private const val BitmapWidth: Int = 600
        private const val BitmapHeight: Int = 400
        private const val GradientStart: Int = 0xFF3F51B5.toInt()
        private const val GradientEnd: Int = 0xFFFF9800.toInt()

        fun startActivity(context: Context) {
            context.startActivity(Intent(context, HardwareBitmapActivity::class.java))
        }
    }
}
