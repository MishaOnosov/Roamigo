// AI assistance was used for implementation support.
// Sample data for the iOS app until it talks to Firebase. Nothing is stored or sent, and the
// Android app never uses it.
package com.swent.roamigo.demo

import com.swent.roamigo.model.authentication.AccountDeletionService
import com.swent.roamigo.model.authentication.AuthException
import com.swent.roamigo.model.authentication.AuthRepository
import com.swent.roamigo.model.authentication.AuthenticatedUser
import com.swent.roamigo.model.authentication.SignInCredential
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** The sample user of the demo data. */
val DemoUser =
    AuthenticatedUser(
        uid = "demo-user",
        displayName = "Demo Traveller",
        email = "demo@example.com",
        photoUrl = null,
    )

/** The only credential [DemoAuthRepository] accepts: it proves nothing. */
class DemoCredential : SignInCredential()

/** An in-memory sign-in that starts signed in as [DemoUser]. */
class DemoAuthRepository(initialUser: AuthenticatedUser? = DemoUser) : AuthRepository {
  private val user = MutableStateFlow(initialUser)

  override suspend fun signInWithGoogle(credential: SignInCredential): Result<AuthenticatedUser> {
    if (credential !is DemoCredential) return Result.failure(AuthException.InvalidCredential())
    user.value = DemoUser
    return Result.success(DemoUser)
  }

  override suspend fun reauthenticateWithGoogle(credential: SignInCredential): Result<Unit> =
      if (credential is DemoCredential && user.value != null) Result.success(Unit)
      else Result.failure(AuthException.InvalidCredential())

  override fun getCurrentUser(): AuthenticatedUser? = user.value

  override fun observeCurrentUser(): Flow<AuthenticatedUser?> = user

  override fun signOut(): Result<Unit> {
    user.value = null
    return Result.success(Unit)
  }
}

/** Pretends the account was deleted; like the real one, it leaves the device signed in. */
class DemoAccountDeletionService(private val deleteDeviceData: () -> Unit = {}) :
    AccountDeletionService {
  override suspend fun deleteAccount() = deleteDeviceData()
}
