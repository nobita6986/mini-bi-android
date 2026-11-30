package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActorContractParser
import com.example.data.ActorScope
import com.example.data.AppActor
import com.example.data.BackendApiException
import com.example.data.BackendFailureKind
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.PartnerAccount
import com.example.data.PartnerFooterTab
import com.example.data.PartnerPortalContract
import com.example.data.PartnerPortalSection
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PartnerPortalContractTest {

    private lateinit var context: Context
    private lateinit var database: MiniBiDatabase
    private lateinit var server: MockWebServer
    private lateinit var cookieFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        server = MockWebServer()
        server.start()
        cookieFile = File(context.cacheDir, "partner_cookies_${System.nanoTime()}.enc")
    }

    @After
    fun tearDown() {
        database.close()
        runCatching { server.shutdown() }
        runCatching { cookieFile.delete() }
    }

    private fun createRepository(): MiniBiRepository {
        return MiniBiRepository(
            context = context,
            database = database,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
    }

    @Test
    fun loginPayload_hrp_noLoginMode() {
        val payload = PartnerPortalContract.buildLoginPayload(
            identifier = "user@hrpartner.vn",
            password = "Secret#123",
            loginMode = null
        )
        assertEquals("user@hrpartner.vn", payload.getString("email"))
        assertEquals("Secret#123", payload.getString("password"))
        assertFalse(payload.has("login_mode"))
    }

    @Test
    fun loginPayload_partner_hasLoginMode() {
        val payload = PartnerPortalContract.buildLoginPayload(
            identifier = "VND_001",
            password = "Secret#123",
            loginMode = "partner"
        )
        assertEquals("VND_001", payload.getString("email"))
        assertEquals("Secret#123", payload.getString("password"))
        assertEquals("partner", payload.getString("login_mode"))
    }

    @Test
    fun parsePartnerAccount_present() {
        val json = JSONObject(
            """
            {
              "ok": true,
              "actor": {
                "app_user_id": "11111111-2222-4333-8444-555555555555",
                "display_name": "Công ty TNHH Đối Tác",
                "capabilities": [],
                "scopes": [],
                "self_recruiter_suggestion": null,
                "partner_account": {
                  "partner_kind": "VENDOR",
                  "partner_code": "VND_ABC",
                  "account_state": "ACTIVE",
                  "must_change_password": true
                }
              }
            }
            """.trimIndent()
        )
        val actor = ActorContractParser.parseEnvelopeActor(json)
        assertTrue(actor.isPartner)
        assertTrue(actor.isVendor)
        assertFalse(actor.isCollaborator)
        assertNotNull(actor.partnerAccount)
        assertEquals("VENDOR", actor.partnerAccount?.partnerKind)
        assertEquals("VND_ABC", actor.partnerAccount?.partnerCode)
        assertEquals("ACTIVE", actor.partnerAccount?.accountState)
        assertTrue(actor.partnerAccount?.mustChangePassword == true)
    }

    @Test
    fun parsePartnerAccount_absent() {
        val json = JSONObject(
            """
            {
              "ok": true,
              "actor": {
                "app_user_id": "11111111-2222-4333-8444-555555555555",
                "display_name": "Nhân viên HRP",
                "capabilities": ["attendance_checkin"],
                "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
                "self_recruiter_suggestion": null
              }
            }
            """.trimIndent()
        )
        val actor = ActorContractParser.parseEnvelopeActor(json)
        assertFalse(actor.isPartner)
        assertFalse(actor.isVendor)
        assertFalse(actor.isCollaborator)
        assertNull(actor.partnerAccount)
    }

    @Test
    fun partnerRouting_vendor() {
        val vendorActor = AppActor(
            appUserId = "11111111-2222-4333-8444-555555555555",
            displayName = "Vendor ABC",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            partnerAccount = PartnerAccount(
                partnerKind = "VENDOR",
                partnerCode = "VND_ABC",
                accountState = "ACTIVE",
                mustChangePassword = false
            )
        )
        val sections = PartnerPortalContract.resolveAllowedSections(vendorActor)
        assertEquals(
            listOf(
                PartnerPortalSection.RECRUITMENT,
                PartnerPortalSection.WORKERS,
                PartnerPortalSection.PROFILE,
                PartnerPortalSection.CHANGE_PASSWORD
            ),
            sections
        )
    }

    @Test
    fun partnerRouting_collaborator() {
        val ctvActor = AppActor(
            appUserId = "11111111-2222-4333-8444-555555555555",
            displayName = "CTV Minh Anh",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            partnerAccount = PartnerAccount(
                partnerKind = "COLLABORATOR",
                partnerCode = "CTV_009",
                accountState = "ACTIVE",
                mustChangePassword = false
            )
        )
        val sections = PartnerPortalContract.resolveAllowedSections(ctvActor)
        assertEquals(
            listOf(
                PartnerPortalSection.PROFILE,
                PartnerPortalSection.CHANGE_PASSWORD
            ),
            sections
        )
        assertFalse(PartnerPortalSection.RECRUITMENT in sections)
        assertFalse(PartnerPortalSection.WORKERS in sections)
    }

    private fun testPartnerActor(partnerKind: String): AppActor = AppActor(
        appUserId = "11111111-2222-4333-8444-555555555555",
        displayName = "Partner $partnerKind",
        capabilities = emptyList(),
        scopes = emptyList(),
        selfRecruiterSuggestion = null,
        partnerAccount = PartnerAccount(
            partnerKind = partnerKind,
            partnerCode = "${partnerKind}_001",
            accountState = "ACTIVE",
            mustChangePassword = false
        )
    )

    @Test
    fun partnerFooterTabs_vendor_returnsAllFiveInExactOrderAndDefaultsToOverview() {
        val vendorActor = testPartnerActor("VENDOR")
        val tabs = PartnerPortalContract.resolvePartnerFooterTabs(vendorActor)
        assertEquals(
            listOf(
                PartnerFooterTab.OVERVIEW,
                PartnerFooterTab.WORKERS,
                PartnerFooterTab.FINANCE,
                PartnerFooterTab.PUBLIC_JOBS,
                PartnerFooterTab.ACCOUNT
            ),
            tabs
        )
        assertEquals(
            listOf("Tổng quan", "Nhân sự", "Tài chính", "Tin tuyển dụng", "Tài khoản"),
            tabs.map { it.label }
        )
        assertEquals(
            PartnerFooterTab.OVERVIEW,
            PartnerPortalContract.resolveDefaultPartnerLandingTab(vendorActor)
        )
        assertEquals(
            PartnerFooterTab.OVERVIEW,
            PartnerPortalContract.resolveDefaultPartnerLandingTab(vendorActor, publicJobsAvailable = true)
        )
    }

    @Test
    fun partnerFooterTabs_collaborator_returnsTwoTabsAndDefaultsCorrectly() {
        val ctvActor = testPartnerActor("COLLABORATOR")
        val tabs = PartnerPortalContract.resolvePartnerFooterTabs(ctvActor)
        assertEquals(
            listOf(
                PartnerFooterTab.PUBLIC_JOBS,
                PartnerFooterTab.ACCOUNT
            ),
            tabs
        )
        assertFalse(PartnerFooterTab.OVERVIEW in tabs)
        assertFalse(PartnerFooterTab.WORKERS in tabs)
        assertFalse(PartnerFooterTab.FINANCE in tabs)
        assertEquals(
            PartnerFooterTab.ACCOUNT,
            PartnerPortalContract.resolveDefaultPartnerLandingTab(ctvActor, publicJobsAvailable = false)
        )
        assertEquals(
            PartnerFooterTab.PUBLIC_JOBS,
            PartnerPortalContract.resolveDefaultPartnerLandingTab(ctvActor, publicJobsAvailable = true)
        )
    }

    @Test
    fun partnerFooterTabs_nonPartnerAndNull_returnEmptyList() {
        val nonPartnerActor = AppActor(
            appUserId = "11111111-2222-4333-8444-555555555555",
            displayName = "Nhân viên HRP",
            capabilities = listOf("attendance_checkin"),
            scopes = listOf(ActorScope("own", "self", "2026-01-01", null)),
            selfRecruiterSuggestion = null,
            partnerAccount = null
        )
        assertEquals(emptyList<PartnerFooterTab>(), PartnerPortalContract.resolvePartnerFooterTabs(nonPartnerActor))
        assertEquals(emptyList<PartnerFooterTab>(), PartnerPortalContract.resolvePartnerFooterTabs(null))
    }

    @Test
    fun profilePatch_versionConflict(): Unit = runBlocking {
        val recordedMethods = mutableListOf<String>()
        val recordedIdempotencyHeaders = mutableListOf<String?>()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                recordedMethods.add(request.method.orEmpty())
                recordedIdempotencyHeaders.add(request.getHeader("Idempotency-Key"))
                return MockResponse()
                    .setResponseCode(409)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"ok":false,"code":"VERSION_CONFLICT","message":"Profile version conflict"}""")
            }
        }
        val service = createRepository().partnerPortalService
        try {
            service.updatePartnerProfile(
                displayName = "Vendor Updated",
                address = "Hà Nội",
                phone = "0901234567",
                expectedVersion = 2,
                idempotencyKey = "idem-partner-1"
            )
            fail("Expected BackendApiException with CONFLICT")
        } catch (ex: BackendApiException) {
            assertEquals(BackendFailureKind.CONFLICT, ex.kind)
            assertEquals("VERSION_CONFLICT", ex.backendCode)
        }
        assertEquals(listOf("PATCH"), recordedMethods)
        assertEquals(listOf("idem-partner-1"), recordedIdempotencyHeaders)
    }

    @Test
    fun changePassword_bodyShape() {
        val body = PartnerPortalContract.buildChangePasswordPayload(
            currentPassword = "OldPass#123",
            newPassword = "NewPass#1234",
            confirmPassword = "NewPass#1234"
        )
        assertEquals(3, body.length())
        assertEquals("OldPass#123", body.getString("currentPassword"))
        assertEquals("NewPass#1234", body.getString("newPassword"))
        assertEquals("NewPass#1234", body.getString("confirmPassword"))
    }
}
