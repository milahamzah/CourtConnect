package com.example.courtconnect.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    initialName: String,
    initialEmail: String,
    initialPhone: String,
    onSaveClicked: (String, String, String, String) -> Unit,
    onLogoutTriggered: () -> Unit,
    onDeleteAccountTriggered: () -> Unit
) {
    var isEditMode by remember { mutableStateOf(false) }

    var nameState by remember { mutableStateOf(initialName) }
    var emailState by remember { mutableStateOf(initialEmail) }
    var phoneState by remember { mutableStateOf(initialPhone) }

    var tempName by remember { mutableStateOf(nameState) }
    var tempEmail by remember { mutableStateOf(emailState) }
    var tempPhone by remember { mutableStateOf(phoneState) }

    var showConfirmationDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialName, initialEmail, initialPhone) {
        nameState = initialName
        emailState = initialEmail
        phoneState = initialPhone
    }

    val primaryBlue = MaterialTheme.colorScheme.primary
    val accentBlueText = MaterialTheme.colorScheme.secondary
    val logoDarkBlue = MaterialTheme.colorScheme.secondaryContainer

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (isEditMode) {
                    IconButton(
                        onClick = {
                            tempName = nameState
                            tempEmail = emailState
                            tempPhone = phoneState
                            isEditMode = false
                        },
                        modifier = Modifier.align(Alignment.CenterStart)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = logoDarkBlue,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Text(
                    text = if (isEditMode) "Edit profile" else "Profile",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                if (!isEditMode) {
                    Button(
                        onClick = {
                            tempName = nameState
                            tempEmail = emailState
                            tempPhone = phoneState
                            isEditMode = true
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .height(36.dp)
                    ) {
                        Text(text = "EDIT PROFILE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .size(150.dp)
                    .background(MaterialTheme.colorScheme.background, shape = CircleShape)
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.background,
                    border = androidx.compose.foundation.BorderStroke(4.dp, primaryBlue)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = primaryBlue,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    )
                }
            }

            if (isEditMode) {
                Text(
                    text = "Change Photo?",
                    color = accentBlueText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clickable { }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (!isEditMode) {
                Text(
                    text = nameState,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
            } else {
                OutlinedTextField(
                    value = tempName,
                    onValueChange = { tempName = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = primaryBlue, modifier = Modifier.size(18.dp)) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Black, unfocusedBorderColor = Color.Black)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (!isEditMode) {
                ProfileViewField(label = "Email Address", value = emailState, icon = Icons.Default.Person)
                Spacer(modifier = Modifier.height(16.dp))
                ProfileViewField(label = "Phone Number", value = phoneState, icon = Icons.Default.Phone)

                Spacer(modifier = Modifier.height(40.dp))

                Button(
                    onClick = { showLogoutDialog = true },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                    modifier = Modifier.fillMaxWidth(0.85f).height(50.dp)
                ) {
                    Text(text = "LOG OUT", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { showDeleteDialog = true },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                    modifier = Modifier.fillMaxWidth(0.85f).height(50.dp)
                ) {
                    Text(text = "DELETE ACCOUNT", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            } else {
                CustomProfileEditField(
                    value = tempEmail,
                    onValueChange = { tempEmail = it },
                    label = "Email Address",
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = primaryBlue) }
                )
                Spacer(modifier = Modifier.height(16.dp))

                CustomProfileEditField(
                    value = tempPhone,
                    onValueChange = { tempPhone = it },
                    label = "Phone Number",
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = primaryBlue) }
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { showConfirmationDialog = true },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                    modifier = Modifier.fillMaxWidth(0.85f).height(50.dp)
                ) {
                    Text(text = "SAVE PROFILE", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }

    if (showConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmationDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(text = "Update Profile", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.Black) } },
            text = { Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(text = "Are you sure want to update your profile?", fontSize = 14.sp, color = Color.DarkGray, textAlign = TextAlign.Center) } },
            confirmButton = {
                TextButton(
                    onClick = {
                        nameState = tempName
                        emailState = tempEmail
                        phoneState = tempPhone

                        onSaveClicked(tempName, tempEmail, tempPhone, "")

                        showConfirmationDialog = false
                        isEditMode = false
                    }
                ) { Text(text = "Update", color = accentBlueText, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showConfirmationDialog = false }) { Text(text = "Cancel", color = MaterialTheme.colorScheme.error, fontSize = 16.sp, fontWeight = FontWeight.Bold) } }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(text = "Log out of your account?", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.Black) } },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f), thickness = 0.5.dp)
                    TextButton(
                        onClick = {
                            showLogoutDialog = false
                            onLogoutTriggered()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Log out", color = MaterialTheme.colorScheme.error, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f), thickness = 0.5.dp)
                    TextButton(onClick = { showLogoutDialog = false }, modifier = Modifier.fillMaxWidth()) {
                        Text(text = "Cancel", color = Color.Gray, fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                    }
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(text = "Delete Account", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.Black) } },
            text = { Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(text = "Are you sure you want to delete your account? This will permanently erase your account.", fontSize = 14.sp, color = Color.DarkGray, textAlign = TextAlign.Center) } },
            confirmButton = { TextButton(onClick = { showDeleteDialog = false; onDeleteAccountTriggered() }) { Text(text = "Delete", color = MaterialTheme.colorScheme.error, fontSize = 16.sp, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text(text = "Cancel", color = accentBlueText, fontSize = 16.sp, fontWeight = FontWeight.Bold) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileViewField(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val primaryBlue = MaterialTheme.colorScheme.primary

    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(text = label, color = primaryBlue, fontWeight = FontWeight.Bold) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = primaryBlue) },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Black,
            unfocusedBorderColor = Color.Black,
            focusedContainerColor = MaterialTheme.colorScheme.background,
            unfocusedContainerColor = MaterialTheme.colorScheme.background
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomProfileEditField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: @Composable () -> Unit
) {
    val primaryBlue = MaterialTheme.colorScheme.primary

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(text = label, color = primaryBlue, fontWeight = FontWeight.Bold) },
        leadingIcon = leadingIcon,
        trailingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = primaryBlue, modifier = Modifier.size(18.dp)) },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Black,
            unfocusedBorderColor = Color.Black,
            focusedContainerColor = MaterialTheme.colorScheme.background,
            unfocusedContainerColor = MaterialTheme.colorScheme.background
        )
    )
}