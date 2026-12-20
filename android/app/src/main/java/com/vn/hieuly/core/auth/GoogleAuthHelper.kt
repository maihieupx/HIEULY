package com.vn.hieuly.core.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.vn.hieuly.BuildConfig

object GoogleAuthHelper {

    suspend fun requestGoogleIdToken(context: Context): Result<String> {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException("Chưa cấu hình GOOGLE_WEB_CLIENT_ID. Hãy dùng nút Đăng nhập nhanh để trải nghiệm trước khi gắn Google Cloud OAuth.")
            )
        }
        return try {
            val credentialManager = CredentialManager.create(context)
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()

            val result = credentialManager.getCredential(context = context, request = request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                Result.success(googleCred.idToken)
            } else {
                Result.failure(IllegalStateException("Loại xác thực Google không hợp lệ"))
            }
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Đã hủy đăng nhập Google"))
        } catch (e: GetCredentialException) {
            Result.failure(IllegalStateException(e.message ?: "Không thể đăng nhập bằng Google"))
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }
}
