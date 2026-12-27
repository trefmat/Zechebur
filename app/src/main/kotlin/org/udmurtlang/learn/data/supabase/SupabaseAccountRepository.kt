package org.udmurtlang.learn.data.supabase

import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import org.udmurtlang.learn.data.repository.LocalAccountRepository
import org.udmurtlang.learn.domain.model.Profile
import org.udmurtlang.learn.domain.model.limitDisplayName
import org.udmurtlang.learn.domain.repository.AccountRepository
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class ProfilePatch(val display_name: String)

@Serializable
private data class AvatarPatch(val avatar: String)

/**
 * Облачная реализация аккаунта: включается только при SUPABASE_ENABLED = true.
 * Профиль отражается в локальной таблице, поэтому UI не меняется.
 */
@Singleton
class SupabaseAccountRepository @Inject constructor(
    private val provider: SupabaseProvider,
    private val local: LocalAccountRepository,
) : AccountRepository {

    override val isCloudMode: Boolean get() = provider.isReady

    override fun observeProfile(): Flow<Profile?> = local.observeProfile()

    override suspend fun register(email: String, password: String, name: String): Result<Profile> =
        if (!provider.isReady) {
            local.register(email, password, name)
        } else {
            runCatching {
                provider.client.auth.signUpWith(Email) {
                    this.email = email.trim().lowercase()
                    this.password = password
                }
                val uid = provider.client.auth.currentUserOrNull()?.id
                    ?: return Result.failure(Exception("Письмо с подтверждением отправлено. Проверьте почту."))
                attachProfile(uid, email.trim().lowercase(), name)
            }
        }

    override suspend fun login(email: String, password: String): Result<Profile> =
        if (!provider.isReady) {
            local.login(email, password)
        } else {
            runCatching {
                provider.client.auth.signInWith(Email) {
                    this.email = email.trim().lowercase()
                    this.password = password
                }
                val uid = provider.client.auth.currentUserOrNull()?.id
                    ?: error("Не удалось войти. Попробуйте ещё разок!")
                attachProfile(uid, email.trim().lowercase(), email.substringBefore('@'))
            }
        }

    override suspend fun continueAsGuest(): Profile = local.continueAsGuest()

    override suspend fun logout() {
        if (provider.isReady) runCatching { provider.client.auth.signOut() }
        local.logout()
    }

    override suspend fun updateName(name: String) {
        local.updateName(name)
        if (!provider.isReady) return
        val uid = provider.client.auth.currentUserOrNull()?.id ?: return
        if (local.observeCloudUserId().first() != uid) return
        provider.client.from("profiles").update(
            ProfilePatch(display_name = name.trim().limitDisplayName()),
        ) { filter { eq("id", uid) } }
    }

    override suspend fun updateAvatar(avatar: String) {
        local.updateAvatar(avatar)
        if (!provider.isReady) return
        val uid = provider.client.auth.currentUserOrNull()?.id ?: return
        if (local.observeCloudUserId().first() != uid) return
        provider.client.from("profiles").update(
            AvatarPatch(avatar = avatar),
        ) { filter { eq("id", uid) } }
    }

    override suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit> =
        if (!provider.isReady) {
            local.changePassword(oldPassword, newPassword)
        } else {
            runCatching {
                val emailAddr = local.currentEmail()
                provider.client.auth.signInWith(Email) {
                    email = emailAddr
                    password = oldPassword
                }
                provider.client.auth.updateUser { password = newPassword }
            }
        }

    override suspend fun deleteAccount() {
        if (provider.isReady) runCatching { provider.client.auth.signOut() }
        local.deleteAccount()
    }

    private suspend fun attachProfile(userId: String, email: String, name: String): Profile {
        val profiles = provider.client.from("profiles")
        val profile = profiles.select { filter { eq("id", userId) } }.decodeSingleOrNull<RemoteProfile>()
            ?: RemoteProfile(userId, name.trim().limitDisplayName().ifBlank { "Юный лингвист" }).also { created ->
                profiles.upsert(created) { onConflict = "id" }
            }
        return local.attachCloudAccount(userId, email, profile.display_name, profile.avatar)
    }
}
