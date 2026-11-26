package com.samyukthayoga.studio.data.auth

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.UserRole
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AuthSessionManagerTest {

    @Test
    fun isValidEmail_requiresVerifiedEmailFormatAndRejectsBareUsernames() {
        assertThat(AuthSessionManager.isValidEmail("samyukthayoga@gmail.com")).isTrue()
        assertThat(AuthSessionManager.isValidEmail("member@samyukthayoga.com")).isTrue()
        assertThat(AuthSessionManager.isValidEmail("admin")).isFalse()
        assertThat(AuthSessionManager.isValidEmail("member")).isFalse()
        assertThat(AuthSessionManager.isValidEmail("")).isFalse()
        assertThat(AuthSessionManager.isValidEmail("invalid@domain")).isFalse()
    }

    @Test
    fun resolveStaffEmail_mapsStaffShortcutsAndPreservesExplicitEmails() {
        assertThat(AuthSessionManager.resolveStaffEmail("admin")).isEqualTo("admin@samyukthayoga.com")
        assertThat(AuthSessionManager.resolveStaffEmail("admin@samyukthayoga.com"))
            .isEqualTo("admin@samyukthayoga.com")
        assertThat(AuthSessionManager.resolveStaffEmail("manager")).isEqualTo("manager@samyukthayoga.com")
        assertThat(AuthSessionManager.resolveStaffEmail("manager@samyukthayoga.com"))
            .isEqualTo("manager@samyukthayoga.com")
        assertThat(AuthSessionManager.resolveStaffEmail("samyuktha")).isEqualTo("samyukthayoga@gmail.com")
    }

    @Test
    fun resolveAccountRole_routesAdminManagerAndMemberCredentialsAccurately() {
        assertThat(AuthSessionManager.resolveAccountRole("samyukthayoga@gmail.com"))
            .isEqualTo(UserRole.ADMIN)
        assertThat(AuthSessionManager.resolveAccountRole("admin@samyukthayoga.com"))
            .isEqualTo(UserRole.ADMIN)
        assertThat(AuthSessionManager.resolveAccountRole("studio.owner@custom.org", studioAdminEmail = "studio.owner@custom.org"))
            .isEqualTo(UserRole.ADMIN)
        assertThat(AuthSessionManager.resolveAccountRole("user@example.com", claims = mapOf("role" to "admin")))
            .isEqualTo(UserRole.ADMIN)

        assertThat(AuthSessionManager.resolveAccountRole("manager@samyukthayoga.com"))
            .isEqualTo(UserRole.MANAGER)
        assertThat(AuthSessionManager.resolveAccountRole("coach@samyukthayoga.com"))
            .isEqualTo(UserRole.MANAGER)

        assertThat(AuthSessionManager.resolveAccountRole("member@samyukthayoga.com"))
            .isEqualTo(UserRole.MEMBER)
        assertThat(AuthSessionManager.resolveAccountRole("admin.member@samyukthayoga.com"))
            .isEqualTo(UserRole.MEMBER)
        assertThat(AuthSessionManager.resolveAccountRole("ananya.rao@gmail.com"))
            .isEqualTo(UserRole.MEMBER)
    }

    @Test
    fun resolveEffectiveWorkspaceRole_preservesPersistedRoleForAdminAndPreventsMemberEscalation() {
        assertThat(
            AuthSessionManager.resolveEffectiveWorkspaceRole(
                accountRole = UserRole.ADMIN,
                persistedRoleName = "MANAGER"
            )
        ).isEqualTo(UserRole.MANAGER)

        assertThat(
            AuthSessionManager.resolveEffectiveWorkspaceRole(
                accountRole = UserRole.ADMIN,
                persistedRoleName = "MEMBER"
            )
        ).isEqualTo(UserRole.MEMBER)

        assertThat(
            AuthSessionManager.resolveEffectiveWorkspaceRole(
                accountRole = UserRole.MEMBER,
                persistedRoleName = "ADMIN"
            )
        ).isEqualTo(UserRole.MEMBER)

        assertThat(
            AuthSessionManager.resolveEffectiveWorkspaceRole(
                accountRole = UserRole.MANAGER,
                persistedRoleName = "ADMIN"
            )
        ).isEqualTo(UserRole.MANAGER)
    }

    @Test
    fun findMatchingMember_verifiesExactNormalizedNameAndMobileNumber() {
        val members = listOf(
            MemberEntity(id = "member_1", name = "Sarah Jenkins", mobile = "9876543211"),
            MemberEntity(id = "member_2", name = "Michael Chen", mobile = "+91 98765 43212"),
            MemberEntity(id = "member_3", name = "Priya Sharma", mobile = "98765-43213")
        )

        // Exact case-insensitive match with extra whitespace & formatted mobile
        val matchSarah = AuthSessionManager.findMatchingMember(members, "  sarah   jenkins ", "98765 43211")
        assertThat(matchSarah?.id).isEqualTo("member_1")

        // Country-code / 10-digit normalized match
        val matchMichael = AuthSessionManager.findMatchingMember(members, "Michael Chen", "9876543212")
        assertThat(matchMichael?.id).isEqualTo("member_2")

        // Partial name, wrong mobile, or short digits must be rejected
        assertThat(AuthSessionManager.findMatchingMember(members, "Sarah", "9876543211")).isNull()
        assertThat(AuthSessionManager.findMatchingMember(members, "Sarah Jenkins", "9876543299")).isNull()
        assertThat(AuthSessionManager.findMatchingMember(members, "Sarah Jenkins", "3211")).isNull()
        assertThat(AuthSessionManager.findMatchingMember(members, "admin", "12345678")).isNull()
    }

    @Test
    fun persistedMemberSession_survivesRelaunchUntilExplicitManualLogoutDisablesAutoSelect() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        AuthSessionManager.setAutoSelectDisabled(context, false)
        AuthSessionManager.clearMemberSession(context)

        val session = VerifiedMemberSession(
            memberId = "member_99",
            memberName = "Ananya Rao",
            memberMobile = "9876543210"
        )
        AuthSessionManager.persistMemberSession(context, session)

        // Simulate app relaunch restoring local persistent session
        AuthSessionManager.restorePersistedSession(context)
        assertThat(AuthSessionManager.isAutoSelectDisabled(context)).isFalse()
        assertThat(AuthSessionManager.memberSessionFlow(context).value).isEqualTo(session)

        // Explicit manual logout must clear local session and disable auto-select
        AuthSessionManager.setAutoSelectDisabled(context, true)
        AuthSessionManager.clearMemberSession(context)
        AuthSessionManager.restorePersistedSession(context)

        assertThat(AuthSessionManager.isAutoSelectDisabled(context)).isTrue()
        assertThat(AuthSessionManager.memberSessionFlow(context).value).isNull()
    }
}
