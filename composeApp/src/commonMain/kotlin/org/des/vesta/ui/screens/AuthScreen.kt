package org.des.vesta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.des.vesta.resources.Res
import org.des.vesta.resources.app_tagline
import org.des.vesta.resources.assigned_password
import org.des.vesta.resources.authenticating
import org.des.vesta.resources.brand_name
import org.des.vesta.resources.create_account_and_login
import org.des.vesta.resources.display_name_optional
import org.des.vesta.resources.error_icon
import org.des.vesta.resources.hide_password
import org.des.vesta.resources.id_placeholder
import org.des.vesta.resources.logging_in
import org.des.vesta.resources.logo_content_description
import org.des.vesta.resources.auth_hint
import org.des.vesta.resources.show_password
import org.des.vesta.resources.six_digit_id_label
import org.des.vesta.resources.tab_log_in
import org.des.vesta.resources.tab_new_account
import org.des.vesta.ui.components.LanguageMenuButton
import org.des.vesta.ui.components.VestaButton
import org.des.vesta.ui.components.VestaTextField
import org.des.vesta.viewmodel.MessengerViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun AuthScreen(viewModel: MessengerViewModel) {
    var selectedTab by remember { mutableStateOf(0) } // 0: New Account, 1: Log In
    var displayName by remember { mutableStateOf("") }
    var loginId by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val isLoading by viewModel.isAuthLoading.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val appLanguageTag by viewModel.appLanguageTag.collectAsState()

    key(appLanguageTag) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            LanguageMenuButton(
                selectedTag = appLanguageTag,
                onSelect = { viewModel.setAppLanguage(it) },
                modifier = Modifier.align(Alignment.TopEnd)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = stringResource(Res.string.logo_content_description),
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Text(
                    text = stringResource(Res.string.brand_name),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(Res.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(4.dp))

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = {
                            selectedTab = 0
                            viewModel.clearAuthError()
                        },
                        text = {
                            Text(
                                stringResource(Res.string.tab_new_account),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = {
                            selectedTab = 1
                            viewModel.clearAuthError()
                        },
                        text = {
                            Text(
                                stringResource(Res.string.tab_log_in),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    )
                }

                if (authError != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Error,
                                contentDescription = stringResource(Res.string.error_icon),
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                authError!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                if (selectedTab == 0) {
                    Text(
                        text = stringResource(Res.string.auth_hint),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    VestaTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(stringResource(Res.string.display_name_optional)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(Modifier.height(8.dp))

                    if (isLoading) {
                        val authenticatingText = stringResource(Res.string.authenticating)
                        CircularProgressIndicator(
                            modifier = Modifier.semantics {
                                contentDescription = authenticatingText
                            }
                        )
                    } else {
                        VestaButton(
                            onClick = { viewModel.createAccount(displayName) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(Res.string.create_account_and_login),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                } else {
                    VestaTextField(
                        value = loginId,
                        onValueChange = { loginId = it.uppercase() },
                        label = { Text(stringResource(Res.string.six_digit_id_label)) },
                        placeholder = { Text(stringResource(Res.string.id_placeholder)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    VestaTextField(
                        value = loginPassword,
                        onValueChange = { loginPassword = it },
                        label = { Text(stringResource(Res.string.assigned_password)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = stringResource(
                                        if (passwordVisible) {
                                            Res.string.hide_password
                                        } else {
                                            Res.string.show_password
                                        }
                                    )
                                )
                            }
                        }
                    )

                    Spacer(Modifier.height(8.dp))

                    if (isLoading) {
                        val loggingInText = stringResource(Res.string.logging_in)
                        CircularProgressIndicator(
                            modifier = Modifier.semantics { contentDescription = loggingInText }
                        )
                    } else {
                        VestaButton(
                            onClick = { viewModel.login(loginId, loginPassword) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Login, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(Res.string.tab_log_in),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
