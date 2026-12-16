package com.example.droidscope.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.droidscope.ui.components.DsTopBar
import com.example.droidscope.ui.components.GlowIcon
import com.example.droidscope.ui.theme.*

@Composable
fun ComingSoonScreen(title: String, onBack: (() -> Unit)?) {
    Column(Modifier.fillMaxSize()) {
        DsTopBar(title, onBack)
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            GlowIcon(Icons.Filled.Construction, DsPurple, 80.dp)
            Spacer(Modifier.height(20.dp))
            Text("$title is on the way", style = MaterialTheme.typography.titleLarge, color = DsTextPrimary)
            Spacer(Modifier.height(8.dp))
            Text("This screen is part of the next DroidScope build phase.",
                style = MaterialTheme.typography.bodyMedium, color = DsTextSecondary, textAlign = TextAlign.Center)
        }
    }
}
