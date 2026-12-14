package com.example.courtconnect.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.courtconnect.data.SupabaseClient
import com.example.courtconnect.data.UserProfile
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    initialEmail: String,
    initialPassword: String,
    hasRegistered: Boolean,
    onAuthSuccess: (String, String, String, String, String) -> Unit
) {
    var isLoginMode by remember { mutableStateOf(true) }

    var fullName by remember { mutableStateOf("") }
    var emailAddress by remember { mutableStateOf(initialEmail) }
    var phoneNumber by remember { mutableStateOf("") }
    var password by remember { mutableStateOf(initialPassword) }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var agreeToTerms by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSuccessMode by remember { mutableStateOf(false) }

    val primaryBlue = MaterialTheme.colorScheme.primary
    val accentBlueText = MaterialTheme.colorScheme.secondary
    val iceBlueBg = MaterialTheme.colorScheme.primaryContainer
    val logoDarkBlue = MaterialTheme.colorScheme.secondaryContainer
    val logoLightBlue = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(140.dp)
                .background(iceBlueBg, shape = RoundedCornerShape(bottomStart = 40.dp))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(30.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(top = 24.dp, bottom = 24.dp)
                ) {
                    Text(text = "C", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = logoDarkBlue)
                    Text(text = "CourtConnect", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = logoLightBlue)
                }

                Text(
                    text = if (isLoginMode) "Welcome to CourtConnect" else "Create an Account",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = "Sign in to book UMS sport facilities",
                    fontSize = 14.sp,
                    color = Color.Black,
                    modifier = Modifier.padding(bottom = 20.dp)
                )

                errorMessage?.let { errorText ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (isSuccessMode) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = errorText,
                            color = if (isSuccessMode) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
                        )
                    }
                }

                if (!isLoginMode) {
                    CustomOutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; errorMessage = null },
                        label = "Full Name",
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = primaryBlue) }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                CustomOutlinedTextField(
                    value = emailAddress,
                    onValueChange = { emailAddress = it; errorMessage = null },
                    label = "Email Address",
                    placeholder = "e.g., student@siswa.ums.edu.my",
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = primaryBlue) }
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (!isLoginMode) {
                    CustomOutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it; errorMessage = null },
                        label = "Phone Number",
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = primaryBlue) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                CustomOutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    label = "Password",
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = primaryBlue) },
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        Text(
                            text = if (isPasswordVisible) "Hide" else "Show",
                            color = primaryBlue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 12.dp).clickable { isPasswordVisible = !isPasswordVisible }
                        )
                    }
                )

                if (isLoginMode) {
                    Text(
                        text = "Forgot Password?",
                        color = accentBlueText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.End).padding(top = 8.dp).clickable { }
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = agreeToTerms,
                            onCheckedChange = { agreeToTerms = it; errorMessage = null },
                            colors = CheckboxDefaults.colors(checkedColor = primaryBlue)
                        )
                        Text(text = "I agree to the ", fontSize = 13.sp, color = Color.Black)
                        Text(text = "Terms", fontSize = 13.sp, color = accentBlueText, textDecoration = TextDecoration.Underline, modifier = Modifier.clickable { })
                        Text(text = " and ", fontSize = 13.sp, color = Color.Black)
                        Text(text = "Privacy Policy", fontSize = 13.sp, color = accentBlueText, textDecoration = TextDecoration.Underline, modifier = Modifier.clickable { })
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (isLoading) return@Button
                        if (isLoginMode) {
                            if (emailAddress.isBlank() || password.isBlank()) {
                                isSuccessMode = false
                                errorMessage = "Please enter both your email address and password."
                            } else {
                                isLoading = true
                                scope.launch {
                                    try {
                                        // 1. Check if the user exists in our database first
                                        val existingUser = SupabaseClient.client.postgrest["users"]
                                            .select {
                                                filter {
                                                    eq("user_email", emailAddress)
                                                }
                                            }
                                            .decodeSingleOrNull<UserProfile>()

                                        if (existingUser == null) {
                                            isSuccessMode = false
                                            errorMessage = "Account not found, please register first."
                                            isLoading = false
                                            return@launch
                                        }

                                        // 2. Verify credentials with Supabase Auth
                                        try {
                                            SupabaseClient.client.auth.signInWith(Email) {
                                                this.email = emailAddress
                                                this.password = password
                                            }
                                        } catch (e: Exception) {
                                            isSuccessMode = false
                                            errorMessage = "Wrong password or email. Please try again."
                                            isLoading = false
                                            return@launch
                                        }

                                        val uid = SupabaseClient.client.auth.currentUserOrNull()?.id
                                            ?: throw Exception("Authentication failed. No user ID found.")

                                        // 3. Final profile fetch to ensure we have the correct data
                                        val user = SupabaseClient.client.postgrest["users"]
                                            .select {
                                                filter {
                                                    eq("user_id", uid)
                                                }
                                            }
                                            .decodeSingleOrNull<UserProfile>()

                                        if (user != null) {
                                            errorMessage = null
                                            onAuthSuccess(user.userId, user.fullName, user.email, user.phoneNum, user.pass)
                                        } else {
                                            isSuccessMode = false
                                            errorMessage = "Profile data missing. Please contact support."
                                        }
                                    } catch (e: Exception) {
                                        isSuccessMode = false
                                        errorMessage = "Login error: ${e.localizedMessage}"
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            }
                        } else {
                            if (fullName.isBlank() || emailAddress.isBlank() || phoneNumber.isBlank() || password.isBlank()) {
                                isSuccessMode = false
                                errorMessage = "All fields are mandatory during registration."
                            } else if (!emailAddress.contains("@")) {
                                isSuccessMode = false
                                errorMessage = "Please enter a valid institution email structure."
                            } else if (password.length < 6) {
                                isSuccessMode = false
                                errorMessage = "Password must be at least 6 characters long."
                            } else if (!agreeToTerms) {
                                isSuccessMode = false
                                errorMessage = "You must accept the Terms of Service to create an account."
                            } else {
                                isLoading = true
                                scope.launch {
                                    try {
                                        // 1. Register the user in Supabase Authentication
                                        val userInfo = SupabaseClient.client.auth.signUpWith(Email) {
                                            this.email = emailAddress
                                            this.password = password
                                        }

                                        // 2. Get the unique UID from Auth
                                        val uid = userInfo?.id ?: SupabaseClient.client.auth.currentUserOrNull()?.id
                                            ?: throw Exception("Registration succeeded in Auth but UID retrieval failed.")

                                        // 3. Create the profile in the public.users table using the Auth UID
                                        val newUser = UserProfile(
                                            userId = uid,
                                            fullName = fullName,
                                            email = emailAddress,
                                            phoneNum = phoneNumber,
                                            pass = password
                                        )
                                        SupabaseClient.client.postgrest["users"].insert(newUser)

                                        isSuccessMode = true
                                        isLoginMode = true
                                        errorMessage = "Registration successful! You may need to verify your email before logging in."
                                        emailAddress = ""
                                        password = ""
                                    } catch (e: Exception) {
                                        // Handle "stuck" users (Already in Auth but missing from Table)
                                        if (e.message?.contains("already registered", ignoreCase = true) == true) {
                                            errorMessage = "This email is already registered in Auth. Please delete it from Supabase Auth dashboard or try logging in."
                                        } else {
                                            errorMessage = "Registration failed: ${e.localizedMessage}"
                                        }
                                        isSuccessMode = false
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                    modifier = Modifier.fillMaxWidth(0.85f).height(50.dp),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(text = if (isLoginMode) "LOG IN" else "REGISTER", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(text = if (isLoginMode) "Don't have an account? " else "Already have an account? ", fontSize = 14.sp, color = Color.Black)
                    Text(
                        text = if (isLoginMode) "Sign Up" else "Log In",
                        fontSize = 14.sp,
                        color = accentBlueText,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            isLoginMode = !isLoginMode
                            errorMessage = null
                            isSuccessMode = false
                        }
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                HorizontalDivider(color = Color.LightGray, thickness = 0.5.dp, modifier = Modifier.padding(bottom = 8.dp))
                Text(text = "Powered by Universiti Malaysia Sabah", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.Black)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    val primaryBlue = MaterialTheme.colorScheme.primary

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(text = label, color = primaryBlue, fontWeight = FontWeight.Bold) },
        placeholder = placeholder?.let { { Text(text = it, color = Color.Gray) } },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Black,
            unfocusedBorderColor = Color.Black,
            focusedContainerColor = MaterialTheme.colorScheme.background,
            unfocusedContainerColor = MaterialTheme.colorScheme.background
        )
    )
}
