package com.example.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.theme.ClubAmberGold
import com.example.ui.theme.ClubBluePrimary
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.OutfitFontFamily
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class NoGoogleAccountAvailableException(
    message: String = "No Google account found on this device. Add a Google account in Settings and try again."
) : IllegalStateException(message)

private const val AUTH_TAG = "VoiceClubAuth"

fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private suspend fun completeFirebaseSignIn(credential: Credential): Result<FirebaseUser> {
    if (credential !is CustomCredential ||
        credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        return Result.failure(IllegalStateException("Unexpected credential type: ${credential.type}"))
    }
    val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
    val firebaseCred = GoogleAuthProvider.getCredential(googleToken.idToken, null)
    val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCred).await()
    val user = authResult.user
        ?: return Result.failure(IllegalStateException("Google Sign-In returned null user"))
    return Result.success(user)
}

suspend fun attemptAutoSignIn(context: Context): AuthResult? {
    val activity = context.findActivity() ?: return null
    val credentialManager = CredentialManager.create(context)
    val webClientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "Missing default_web_client_id for silent sign-in: ${e.message}")
        return null
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(webClientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    return try {
        val result = withTimeoutOrNull(4_500L) {
            credentialManager.getCredential(activity, request)
        } ?: return null
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()
        } else {
            null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: NoCredentialException) {
        Log.d(AUTH_TAG, "No previously authorized Google account for silent sign-in")
        null
    } catch (e: GetCredentialCancellationException) {
        Log.w(AUTH_TAG, "Silent auto sign-in cancelled: ${e.message}")
        null
    } catch (e: GetCredentialException) {
        Log.w(AUTH_TAG, "Silent auto sign-in skipped: ${e.message}")
        null
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "Silent auto sign-in error: ${e.message}")
        null
    }
}

suspend fun signInWithGoogleInteractive(context: Context): Result<FirebaseUser> {
    val activity = context.findActivity()
        ?: return Result.failure(IllegalStateException("Activity context unavailable for Google Sign-In"))
    val webClientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Google Sign-In config missing: default_web_client_id not found", e)
        return Result.failure(IllegalStateException("Google Sign-In configuration missing."))
    }
    val credentialManager = CredentialManager.create(context)

    // Primary interactive option: single-option GetSignInWithGoogleOption request (API 36 safe)
    val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return try {
        val result = try {
            credentialManager.getCredential(activity, primaryRequest)
        } catch (primaryNoCred: NoCredentialException) {
            Log.w(AUTH_TAG, "GetSignInWithGoogleOption returned no credentials; retrying with GetGoogleIdOption")
            // Fallback single-option request listing all Google accounts on the device
            val fallbackOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(fallbackOption)
                .build()
            credentialManager.getCredential(activity, fallbackRequest)
        }
        completeFirebaseSignIn(result.credential)
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialCancellationException) {
        Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}")
        Result.failure(IllegalStateException("Sign-in canceled"))
    } catch (e: NoCredentialException) {
        Log.w(AUTH_TAG, "No Google account credentials available on device: ${e.message}")
        Result.failure(NoGoogleAccountAvailableException())
    } catch (e: GetCredentialException) {
        Log.e(AUTH_TAG, "Credential Manager sign-in failed", e)
        Result.failure(IllegalStateException(e.errorMessage?.toString() ?: "Google Sign-In failed. Please try again."))
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Firebase auth sign-in failed", e)
        Result.failure(e)
    }
}

suspend fun performSafeSignOut(
    context: Context,
    beforeSignOut: suspend () -> Unit = {}
) {
    withContext(NonCancellable) {
        runCatching { beforeSignOut() }
        runCatching { FirebaseAuth.getInstance().signOut() }
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }
}

@Composable
fun VoiceClubAuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onGoogleSignInClick: () -> Unit,
    showAddAccountAction: Boolean = false,
    onAddGoogleAccountClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val backdropBitmap by produceState<ImageBitmap?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.img_room_sunset_1797094980339,
                    opts
                )?.asImageBitmap()
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1E))
            .testTag("auth_gate_screen")
    ) {
        backdropBitmap?.let { bmp ->
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.42f,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xAA070B18),
                            Color(0xD90B1022),
                            Color(0xF8090D1C)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .shadow(24.dp, CircleShape, ambientColor = ClubAmberGold)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(ClubBluePrimary, Color(0xFF7C3AED), ClubAmberGold))
                        )
                        .border(2.dp, ClubGoldBright, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Voice Club Logo",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "Voice Club 3D",
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Live 3D Spatial Voice Lounges • Real-Time Presence • Global 25s Food-Ring Sync",
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(26.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x88141C33))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    AuthFeatureRow(
                        icon = Icons.Filled.Public,
                        text = "100% real live members synced in real time — zero bots"
                    )
                    AuthFeatureRow(
                        icon = Icons.Filled.GraphicEq,
                        text = "10 physical 3D mic pedestals with spatial voice audio"
                    )
                    AuthFeatureRow(
                        icon = Icons.Filled.Lock,
                        text = "Synchronized 25-second global rounds with verified payouts"
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (showAddAccountAction) 8.dp else 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x667F1D1D))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                if (showAddAccountAction) {
                    OutlinedButton(
                        onClick = onAddGoogleAccountClick,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.2.dp, ClubGoldBright.copy(alpha = 0.85f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xCC17130B),
                            contentColor = ClubGoldBright
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(bottom = 10.dp)
                            .testTag("add_google_account_button")
                    ) {
                        Text(
                            text = "Add Google Account in Settings",
                            fontFamily = OutfitFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = onGoogleSignInClick,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF111827)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .shadow(16.dp, RoundedCornerShape(26.dp), ambientColor = ClubGoldBright)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = ClubBluePrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Signing in...",
                            fontFamily = OutfitFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = "G",
                            color = ClubBluePrimary,
                            fontFamily = OutfitFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Sign in with Google",
                            fontFamily = OutfitFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Your display nickname, bio, and diamond wallet sync securely across devices.",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ClubGoldBright,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = Color(0xFFE2E8F0),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
