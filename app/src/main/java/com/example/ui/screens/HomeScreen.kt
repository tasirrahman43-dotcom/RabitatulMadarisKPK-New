
package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppTranslations

@Composable
fun HomeScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val strings = AppTranslations.get(language)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(strings.appTitle)
                },
                actions = {
                    var expanded by remember { mutableStateOf(false) }

                    Box {
                        TextButton(onClick = {
                            expanded = true
                        }) {
                            Text(strings.language)
                        }

                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = {
                                expanded = false
                            }
                        ) {
                            AppLanguage.entries.forEach { item ->
                                DropdownMenuItem(
                                    text = {
                                        Text(item.nativeLabel)
                                    },
                                    onClick = {
                                        onLanguageChange(item)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = strings.bismillah,
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = strings.heroTitle,
                style = MaterialTheme.typography.headlineLarge
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = strings.heroSubtitle,
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = strings.wifaqBadge,
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = "",
                onValueChange = {},
                label = {
                    Text(strings.searchHint)
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(strings.navDirectory)
            Text(strings.navCompetitions)
            Text(strings.navUpdates)
            Text(strings.navPortal)
        }
    }
}
