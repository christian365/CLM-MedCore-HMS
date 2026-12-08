package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HmsDatabase
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.HmsConnectionConfig
import com.example.data.preferences.HmsConnectionPreferences
import com.example.data.repository.HmsRepository
import com.example.data.repository.UserRole
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("CLM MedCore HMS", appName)
    }

    @Test
    fun `password hasher verifies matching password and rejects wrong password`() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("SuperSecret123".toCharArray(), salt)
        assertTrue(PasswordHasher.verifyPassword("SuperSecret123".toCharArray(), salt, hash))
        assertFalse(PasswordHasher.verifyPassword("WrongPass".toCharArray(), salt, hash))
    }

    @Test
    fun `only super user admin can unlock hms settings and change app settings`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = HmsDatabase.getInstance(context)
        val prefs = HmsConnectionPreferences(context)
        val repo = HmsRepository(db.hmsDao(), prefs)
        repo.ensureSeeded()

        // 1. Register first Super-User Admin
        val adminRes = repo.registerUser(
            fullName = "IT Super Admin",
            username = "superadmin",
            email = "admin@hospital.org",
            role = UserRole.ADMIN,
            departmentOrMrn = "IT",
            password = "AdminPass99",
            requestedByAdmin = false,
            autoSignIn = true
        )
        assertTrue(adminRes.isSuccess)

        // 2. HMS settings are locked by default -> saving config fails until unlocked with password
        val lockedSave = repo.saveConnectionConfig(HmsConnectionConfig(hmsHost = "10.0.0.5"))
        assertTrue(lockedSave.isFailure)

        val badUnlock = repo.setHmsSettingsLocked(false, "wrongpass")
        assertTrue(badUnlock.isFailure)

        val goodUnlock = repo.setHmsSettingsLocked(false, "AdminPass99")
        assertTrue(goodUnlock.isSuccess)

        val unlockedSave = repo.saveConnectionConfig(HmsConnectionConfig(hmsHost = "10.0.0.5", hmsApiPort = "9443"))
        assertTrue(unlockedSave.isSuccess)

        // 3. Admin can update language & theme
        assertTrue(repo.setAppLanguage(AppLanguage.FRENCH).isSuccess)
        assertTrue(repo.setDarkTheme(true).isSuccess)

        // 4. Register a Doctor (non-admin) -> public admin registration blocked once admin exists
        val illegalAdmin = repo.registerUser(
            fullName = "Sneaky User",
            username = "sneaky",
            email = "sneaky@hospital.org",
            role = UserRole.ADMIN,
            departmentOrMrn = "IT",
            password = "Password123",
            requestedByAdmin = false,
            autoSignIn = true
        )
        assertTrue(illegalAdmin.isFailure)

        val doctorRes = repo.registerUser(
            fullName = "Dr. Jane Doe",
            username = "jdoe",
            email = "jdoe@hospital.org",
            role = UserRole.DOCTOR,
            departmentOrMrn = "Radiology",
            password = "DoctorPass1",
            requestedByAdmin = false,
            autoSignIn = true
        )
        assertTrue(doctorRes.isSuccess)

        // 5. Doctor cannot unlock HMS settings or change language/theme
        assertTrue(repo.setHmsSettingsLocked(false, "DoctorPass1").isFailure)
        assertTrue(repo.setAppLanguage(AppLanguage.SPANISH).isFailure)
        assertTrue(repo.setDarkTheme(false).isFailure)
    }
}
