package com.example.ui.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed

/**
 * Durum çubuğu yüksekliği kadar üst boşluk. statusBarsPadding(), üstteki Scaffold
 * insetleri "tüketmiş" sayıldığında 0 dönebiliyor; ham değeri doğrudan kullanıyoruz.
 */
fun Modifier.statusBarTop(): Modifier = composed {
    padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
}
