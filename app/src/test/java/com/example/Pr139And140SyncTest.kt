package com.example

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackendApiException
import com.example.data.BackendHttpClient
import com.example.data.CookieCipher
import com.example.data.CrmAccess
import com.example.data.CrmBranchOption
import com.example.data.CrmCareCycleDetail
import com.example.data.CrmCareCycleItem
import com.example.data.CrmCatalogs
import com.example.data.CrmChannelOption
import com.example.data.CrmContactDetail
import com.example.data.CrmContract
import com.example.data.CrmConvertByCccdInput
import com.example.data.CrmLeadSourceItem
import com.example.data.CrmLeadSourceRawContext
import com.example.data.CrmLeadsFilterState
import com.example.data.CrmProjectOption
import com.example.data.DirectEntryContract
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.WorkerEntryDetail
import com.example.data.WorkerProfileEntity
import com.example.data.WorkerProfileSummary
import com.example.data.WorkerTransferNotificationItem
import com.example.ui.MiniBiViewModel
import com.example.ui.screens.CrmLead360BottomSheet
import com.example.ui.screens.CrmTelesaleLeadCard
import com.example.ui.screens.StandaloneWorkerProfileDetailDialog
import com.example.ui.screens.WorkerPrivilegedEditDialog
import com.example.ui.screens.WorkerProposeChangeDialog
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1200dp-xxhdpi")
class Pr139And140SyncTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var database: MiniBiDatabase
    private lateinit var server: MockWebServer
    private val tempFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(app, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        database.close()
        runCatching { server.shutdown() }
        tempFiles.forEach { runCatching { it.delete() } }
        tempFiles.clear()
    }

    private fun newTempFile(prefix: String): File =
        File(app.cacheDir, "${prefix}_${System.nanoTime()}.enc").also { tempFiles.add(it) }

    private fun createTestCipher(): CookieCipher = object : CookieCipher {
        override fun encrypt(plaintext: ByteArray): ByteArray = plaintext
        override fun decrypt(ciphertext: ByteArray): ByteArray = ciphertext
    }

    private fun buildTestRepoAndVm(dispatcher: Dispatcher): Pair<MiniBiRepository, MiniBiViewModel> {
        server.dispatcher = dispatcher
        val baseUrl = server.url("/").toString().trimEnd('/')
        val repo = MiniBiRepository(
            context = app,
            database = database,
            defaultServerUrl = baseUrl,
            allowDebugUrlOverride = true,
            cookieStorageFile = newTempFile("cookies"),
            preferencesStorageFile = newTempFile("prefs.preferences_pb"),
            cookieCipher = createTestCipher()
        )
        repo.cookieJar.saveFromResponse(
            server.url("/api/auth/session"),
            listOf(
                Cookie.Builder()
                    .name("mini_bi_sid")
                    .value("test_sid_pr139_140")
                    .hostOnlyDomain(server.hostName)
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .build()
            )
        )
        val vm = MiniBiViewModel(app, repo)
        return repo to vm
    }

    // =========================================================================
    // ITEM 1: Smart Off-Date Suggestion, Parsing, Overlap Guard & Room v10->v11
    // =========================================================================

    @Test
    fun `item1 smartOffDate parsing priority clamping banner and overlap validation`() {
        val entryId = "11111111-2222-4333-8444-555555555501"
        val subId = "11111111-2222-4333-8444-555555555502"
        val notifId = "11111111-2222-4333-8444-555555555503"

        // 1. Directory page parses 3 optional fields & handles absent defaults
        val dirPage = DirectEntryContract.parseWorkerDirectoryPage(
            JSONObject(
                """
                {
                  "scope": "managed",
                  "page_size": 25,
                  "has_more": false,
                  "items": [
                    {
                      "entry_id": "$entryId",
                      "entry_version": 2,
                      "submission_state": "SUBMITTED",
                      "employee_code": "hrp-2026-000111",
                      "display_name": "Nguyễn Văn Sang",
                      "project_id": "PRJ_OLD",
                      "project_display": "Foxconn Quế Võ",
                      "first_work_date": "2026-10-01",
                      "labor_type": "THOI_VU",
                      "labor_type_display": "Thời vụ",
                      "employment_status": "ON",
                      "recruiter_id": "22222222-2222-4222-8222-222222222222",
                      "recruiter_display": "NVTD A",
                      "allowed_actions": { "view": true, "direct_edit": true, "propose_change": true },
                      "suggested_off_date": "2026-10-18",
                      "subsequent_episode_first_work_date": "2026-10-18",
                      "subsequent_episode_project_name": "Luxshare Vân Trung"
                    }
                  ]
                }
                """.trimIndent()
            ),
            requestedScope = "managed"
        )
        val row = dirPage.items.single()
        assertEquals("2026-10-18", row.suggestedOffDate)
        assertEquals("2026-10-18", row.subsequentEpisodeFirstWorkDate)
        assertEquals("Luxshare Vân Trung", row.subsequentEpisodeProjectName)

        // 2. Entry detail parses 3 optional fields
        val detail = DirectEntryContract.parseEntryDetailResponse(
            JSONObject(
                """
                {
                  "ok": true,
                  "entry": {
                    "entry_id": "$entryId",
                    "submission_id": "$subId",
                    "version": 2,
                    "project_id": "PRJ_OLD",
                    "first_work_date": "2026-10-01",
                    "employee_code": "hrp-2026-000111",
                    "recruiter_id": "22222222-2222-4222-8222-222222222222",
                    "team_id": "t1",
                    "provider_type": "hrp",
                    "labor_type": "THOI_VU",
                    "labor_type_display": "Thời vụ",
                    "worker_details": { "display_name": "Nguyễn Văn Sang" },
                    "employment_status": { "status": "ON", "effective_date": "2026-10-01", "version": 1 },
                    "suggested_off_date": "2026-10-18",
                    "subsequent_episode_first_work_date": "2026-10-18",
                    "subsequent_episode_project_name": "Luxshare Vân Trung"
                  }
                }
                """.trimIndent()
            )
        )
        assertEquals("2026-10-18", detail.suggestedOffDate)
        assertEquals("2026-10-18", detail.subsequentEpisodeFirstWorkDate)
        assertEquals("Luxshare Vân Trung", detail.subsequentEpisodeProjectName)

        // 3. Transfer notifications parse target_first_work_date
        val notifPage = DirectEntryContract.parseTransferNotificationsResponse(
            JSONObject(
                """
                {
                  "unread_count": 1,
                  "items": [
                    {
                      "notification_id": "$notifId",
                      "event_key": "ev1",
                      "worker_id": "33333333-3333-4333-8333-333333333333",
                      "worker_display_name": "Nguyễn Văn Sang",
                      "source_entry_id": "$entryId",
                      "source_project_name": "Foxconn Quế Võ",
                      "target_project_name": "Luxshare Vân Trung",
                      "target_first_work_date": "2026-10-18",
                      "notification_kind": "PERMANENT_TRANSFER",
                      "action_summary": "Cần chốt nghỉ",
                      "created_at": "2026-10-20T03:00:00Z"
                    }
                  ]
                }
                """.trimIndent()
            )
        )
        assertEquals("2026-10-18", notifPage.items.single().targetFirstWorkDate)

        // 4. Priority 1: suggested_off_date + named project banner
        val spec1 = DirectEntryContract.resolveSmartOffDateSuggestion(
            firstWorkDate = "2026-10-01",
            suggestedOffDate = "2026-10-18",
            subsequentEpisodeFirstWorkDate = "2026-10-18",
            subsequentEpisodeProjectName = "Luxshare Vân Trung",
            todayIso = "2026-10-25"
        )
        assertEquals("2026-10-18", spec1.defaultOffDateIso)
        assertEquals("2026-10-01", spec1.minDateIso)
        assertEquals("2026-10-18", spec1.maxDateIso)
        assertEquals(
            "NLĐ đã sang dự án Luxshare Vân Trung từ 18/10/2026. Hệ thống gợi ý ngày nghỉ 18/10/2026 để không trùng đợt làm việc (có thể chọn ngày sớm hơn nếu NLĐ nghỉ trước đó).",
            spec1.helperBannerVi
        )

        // 5. Priority 2: transfer notification target_first_work_date without project name
        val spec2 = DirectEntryContract.resolveSmartOffDateSuggestion(
            firstWorkDate = "2026-10-10",
            suggestedOffDate = null,
            subsequentEpisodeFirstWorkDate = null,
            transferTargetFirstWorkDate = "2026-10-19",
            transferTargetProjectName = "   ",
            todayIso = "2026-10-25"
        )
        assertEquals("2026-10-19", spec2.defaultOffDateIso)
        assertEquals("2026-10-19", spec2.maxDateIso)
        assertEquals(
            "NLĐ đã có đợt làm việc mới từ 19/10/2026. Hệ thống gợi ý ngày nghỉ 19/10/2026 để không trùng đợt làm việc (có thể chọn ngày sớm hơn nếu NLĐ nghỉ trước đó).",
            spec2.helperBannerVi
        )

        // Priority 2 when first_work_date is blank -> min(today_vn, target_first_work_date)
        val spec2NoFirst = DirectEntryContract.resolveSmartOffDateSuggestion(
            firstWorkDate = "",
            transferTargetFirstWorkDate = "2026-10-29",
            todayIso = "2026-10-25"
        )
        assertEquals("2026-10-25", spec2NoFirst.defaultOffDateIso)
        assertNull(spec2NoFirst.minDateIso)
        assertEquals("2026-10-25", spec2NoFirst.maxDateIso)

        // 6. Priority 3: fallback today_vn & null banner when no subsequent episode
        val spec3 = DirectEntryContract.resolveSmartOffDateSuggestion(
            firstWorkDate = "2026-10-01",
            todayIso = "2026-10-25"
        )
        assertEquals("2026-10-25", spec3.defaultOffDateIso)
        assertNull(spec3.helperBannerVi)

        // 7. Overlap guard allows earlier off-date (15/10/2026) and rejects overlapping off-date (20/10/2026)
        val baseForm = DirectEntryContract.createInitialDirectEditFormInput(detail)
        val validEarlier = DirectEntryContract.validateDirectEditFormFields(
            baseline = detail,
            form = baseForm.copy(
                employmentStatus = "OFF",
                employmentEffectiveDate = "15/10/2026",
                employmentLeaveReason = "Chuyển dự án"
            ),
            maxOffDateIso = "2026-10-18"
        )
        assertFalse(validEarlier.containsKey("employment_effective_date"))

        val overlapping = DirectEntryContract.validateDirectEditFormFields(
            baseline = detail,
            form = baseForm.copy(
                employmentStatus = "OFF",
                employmentEffectiveDate = "20/10/2026",
                employmentLeaveReason = "Chuyển dự án"
            ),
            maxOffDateIso = "2026-10-18"
        )
        assertTrue(overlapping.containsKey("employment_effective_date"))
    }

    @Test
    fun `item1 offboardingDialogs prefillSuggestedOffDate andShowHelperBanner`() {
        val entryId = "11111111-2222-4333-8444-555555555511"
        val worker = WorkerProfileEntity(
            cacheKey = "managed:$entryId",
            scopeKey = "managed",
            entryId = entryId,
            entryVersion = 1,
            submissionState = "SUBMITTED",
            employeeCode = "hrp-2026-000112",
            displayName = "Phạm Văn Bình",
            projectId = "PRJ_A",
            projectDisplay = "Samsung BN",
            firstWorkDate = "2026-10-01",
            laborType = "THOI_VU",
            laborTypeDisplay = "Thời vụ",
            employmentStatus = "ON",
            recruiterId = "22222222-2222-4222-8222-222222222222",
            recruiterDisplay = "NVTD",
            paymentSummary = "",
            pendingRequestSummary = "",
            lastDecisionSummary = "",
            isProjectManager = true,
            canView = true,
            canDirectEdit = true,
            canProposeChange = true,
            suggestedOffDate = "2026-10-18",
            subsequentEpisodeFirstWorkDate = "2026-10-18",
            subsequentEpisodeProjectName = "Goertek Quế Võ"
        )
        val detail = WorkerEntryDetail(
            entryId = entryId,
            submissionId = "11111111-2222-4333-8444-555555555512",
            version = 1,
            projectId = "PRJ_A",
            firstWorkDate = "2026-10-01",
            employeeCode = "hrp-2026-000112",
            recruiterId = "22222222-2222-4222-8222-222222222222",
            teamId = "t1",
            providerType = "hrp",
            laborType = "THOI_VU",
            laborTypeDisplay = "Thời vụ",
            displayName = "Phạm Văn Bình",
            gender = "MALE",
            dateOfBirth = "1998-04-10",
            nationalId = "001098112233",
            address = "Bắc Ninh",
            phone = "0988112233",
            generalNote = null,
            paymentState = "omitted",
            bankId = null,
            bankName = null,
            accountNumber = null,
            accountHolderName = null,
            employmentStatus = "ON",
            employmentEffectiveDate = "2026-10-01",
            employmentStatusVersion = 1,
            portraitPreviewPath = null,
            portraitDownloadPath = null,
            documents = emptyList(),
            suggestedOffDate = "2026-10-18",
            subsequentEpisodeFirstWorkDate = "2026-10-18",
            subsequentEpisodeProjectName = "Goertek Quế Võ"
        )
        val notif = WorkerTransferNotificationItem(
            notificationId = "11111111-2222-4333-8444-555555555513",
            eventKey = "ev",
            workerId = "11111111-2222-4333-8444-555555555514",
            workerDisplayName = "Phạm Văn Bình",
            sourceEntryId = entryId,
            targetProjectName = "Goertek Quế Võ",
            targetFirstWorkDate = "2026-10-18",
            actionSummary = "Chuyển dự án",
            createdAt = "2026-10-19T01:00:00Z"
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                WorkerPrivilegedEditDialog(
                    worker = worker,
                    baselineDetail = detail,
                    catalog = null,
                    busy = false,
                    error = null,
                    onDismiss = {},
                    onSubmit = { _, _, _ -> },
                    renderInDialog = false,
                    transferNotification = notif,
                    preselectOffboarding = true
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("off_date_suggestion_helper_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("18/10/2026").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `item1 roomMigration10To11 addsOffDateColumnsCleanly`() {
        val dbFile = File(app.cacheDir, "migration_10_11_${System.nanoTime()}.db").also { tempFiles.add(it) }
        val sqlDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `cached_worker_directory_rows` (
                `cacheKey` TEXT NOT NULL, `scopeKey` TEXT NOT NULL, `entryId` TEXT NOT NULL,
                `entryVersion` INTEGER NOT NULL, `submissionState` TEXT NOT NULL,
                `employeeCode` TEXT NOT NULL, `displayName` TEXT NOT NULL,
                `projectId` TEXT NOT NULL, `projectDisplay` TEXT NOT NULL,
                `firstWorkDate` TEXT NOT NULL, `laborType` TEXT NOT NULL,
                `laborTypeDisplay` TEXT NOT NULL, `employmentStatus` TEXT NOT NULL,
                `recruiterId` TEXT NOT NULL, `recruiterDisplay` TEXT NOT NULL,
                `paymentSummary` TEXT NOT NULL, `pendingRequestSummary` TEXT NOT NULL,
                `lastDecisionSummary` TEXT NOT NULL, `isProjectManager` INTEGER NOT NULL,
                `canView` INTEGER NOT NULL, `canViewPii` INTEGER NOT NULL,
                `canViewPayment` INTEGER NOT NULL, `canProposeChange` INTEGER NOT NULL,
                `proposeChangeCode` TEXT, `canDirectEdit` INTEGER NOT NULL,
                `providerType` TEXT NOT NULL, `collaboratorId` TEXT,
                `collaboratorDisplayName` TEXT, `workerId` TEXT, `workerCode` TEXT,
                `workerProfileVersion` INTEGER, `intakeConfirmationStatus` TEXT,
                `intakeConfirmedAt` TEXT, `transferSourceEntryId` TEXT,
                `canSelfWithdraw` INTEGER NOT NULL, `assignmentKind` TEXT NOT NULL,
                `loanHomeEntryId` TEXT, `loanHomeProjectName` TEXT,
                `countsForRecruitmentKpi` INTEGER NOT NULL, `activeLoanOutProjectName` TEXT,
                `pendingLoanTargetEntryId` TEXT, `pendingLoanTargetProjectName` TEXT,
                `isBorrowedId` INTEGER NOT NULL, `borrowedHolderFullName` TEXT,
                `borrowedHolderCccdMasked` TEXT,
                PRIMARY KEY(`cacheKey`)
            )
            """.trimIndent()
        )
        sqlDb.execSQL(
            """
            INSERT INTO cached_worker_directory_rows (
                cacheKey, scopeKey, entryId, entryVersion, submissionState, employeeCode, displayName,
                projectId, projectDisplay, firstWorkDate, laborType, laborTypeDisplay, employmentStatus,
                recruiterId, recruiterDisplay, paymentSummary, pendingRequestSummary, lastDecisionSummary,
                isProjectManager, canView, canViewPii, canViewPayment, canProposeChange, canDirectEdit,
                providerType, canSelfWithdraw, assignmentKind, countsForRecruitmentKpi, isBorrowedId
            ) VALUES (
                'managed:e1', 'managed', 'e1', 1, 'SUBMITTED', 'hrp-2026-000001', 'Worker V10',
                'p1', 'Proj 1', '2026-10-01', 'THOI_VU', 'Thời vụ', 'ON',
                'r1', 'Rec 1', '', '', '',
                1, 1, 0, 0, 0, 1,
                'hrp', 0, 'STANDARD', 1, 0
            )
            """.trimIndent()
        )
        sqlDb.version = 10
        sqlDb.close()

        val config = SupportSQLiteOpenHelper.Configuration.builder(app)
            .name(dbFile.absolutePath)
            .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                override fun onCreate(db: SupportSQLiteDatabase) {}
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    assertEquals(10, oldVersion)
                    assertEquals(11, newVersion)
                    MiniBiDatabase.MIGRATION_10_11.migrate(db)
                }
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val upgraded = helper.writableDatabase
        upgraded.query(
            "SELECT cacheKey, suggestedOffDate, subsequentEpisodeFirstWorkDate, subsequentEpisodeProjectName FROM cached_worker_directory_rows"
        ).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("managed:e1", c.getString(0))
            assertTrue(c.isNull(1))
            assertTrue(c.isNull(2))
            assertTrue(c.isNull(3))
        }
        helper.close()
    }

    // =========================================================================
    // ITEM 2: CRM Step 4 (`convert-tier1`) Required Root Profile Fields & Phone
    // =========================================================================

    @Test
    fun `item2 crmConvertTier1 validation genderNormalization andNullOrSecondaryPhonePayload`() {
        assertEquals("MALE", CrmContract.normalizeWorkerGenderOrNull("Nam"))
        assertEquals("MALE", CrmContract.normalizeWorkerGenderOrNull("male"))
        assertEquals("FEMALE", CrmContract.normalizeWorkerGenderOrNull("Nữ"))
        assertEquals("FEMALE", CrmContract.normalizeWorkerGenderOrNull("nu"))
        assertEquals("OTHER", CrmContract.normalizeWorkerGenderOrNull("Khác"))
        assertEquals("OTHER", CrmContract.normalizeWorkerGenderOrNull("khac"))
        assertNull(CrmContract.normalizeWorkerGenderOrNull("unknown"))

        assertEquals(
            "Mặc định dùng SĐT hiện có (0912345678)",
            CrmContract.formatConvertPrimaryPhoneNoticeVi("0912345678", phoneMasked = false)
        )
        assertEquals(
            "Mặc định dùng SĐT chính đang lưu trên hồ sơ CRM",
            CrmContract.formatConvertPrimaryPhoneNoticeVi("091***678", phoneMasked = true)
        )
        assertEquals(
            "Mặc định dùng SĐT chính đang lưu trên hồ sơ CRM",
            CrmContract.formatConvertPrimaryPhoneNoticeVi("", phoneMasked = false)
        )

        // Invalid CCCD (all zeros & non-digits)
        assertEquals(
            "WORKER_CCCD_12_INVALID",
            CrmContract.validateConvertTier1Input(
                CrmConvertByCccdInput(
                    cccd = "000000000000",
                    displayName = "Nguyễn Văn A",
                    dateOfBirthIso = "1998-05-10",
                    gender = "MALE",
                    targetProjectId = "PRJ_01"
                )
            )?.backendCode
        )
        assertEquals(
            "WORKER_CCCD_12_INVALID",
            CrmContract.validateConvertTier1Input(
                CrmConvertByCccdInput(
                    cccd = "00109812345a",
                    displayName = "Nguyễn Văn A",
                    dateOfBirthIso = "1998-05-10",
                    gender = "MALE",
                    targetProjectId = "PRJ_01"
                )
            )?.backendCode
        )

        // Missing DOB & missing Gender
        assertEquals(
            "WORKER_DOB_REQUIRED",
            CrmContract.validateConvertTier1Input(
                CrmConvertByCccdInput(
                    cccd = "001098123456",
                    displayName = "Nguyễn Văn A",
                    dateOfBirthIso = "2026-02-30", // invalid calendar date
                    gender = "MALE",
                    targetProjectId = "PRJ_01"
                )
            )?.backendCode
        )
        assertEquals(
            "WORKER_GENDER_REQUIRED",
            CrmContract.validateConvertTier1Input(
                CrmConvertByCccdInput(
                    cccd = "001098123456",
                    displayName = "Nguyễn Văn A",
                    dateOfBirthIso = "1998-05-10",
                    gender = "",
                    targetProjectId = "PRJ_01"
                )
            )?.backendCode
        )

        // Masked or malformed non-masked secondary phone rejected (never sent!)
        assertEquals(
            "WORKER_PHONE_INVALID",
            CrmContract.validateConvertTier1Input(
                CrmConvertByCccdInput(
                    cccd = "001098123456",
                    displayName = "Nguyễn Văn A",
                    dateOfBirthIso = "1998-05-10",
                    gender = "FEMALE",
                    phone = "091***678",
                    targetProjectId = "PRJ_01"
                )
            )?.backendCode
        )
        assertEquals(
            "WORKER_PHONE_INVALID",
            CrmContract.validateConvertTier1Input(
                CrmConvertByCccdInput(
                    cccd = "001098123456",
                    displayName = "Nguyễn Văn A",
                    dateOfBirthIso = "1998-05-10",
                    gender = "FEMALE",
                    phone = "091234567",
                    targetProjectId = "PRJ_01"
                )
            )?.backendCode
        )

        // Blank optional phone -> JSON null (`JSONObject.NULL`), never masked string
        val payloadWithNullPhone = CrmContract.buildConvertTier1Payload(
            CrmConvertByCccdInput(
                cccd = "001098123456",
                displayName = "  Nguyễn Thị Hoa  ",
                dateOfBirthIso = "15/06/1999",
                gender = "Nữ",
                phone = "   ",
                address = null,
                targetProjectId = "PRJ_01",
                note = ""
            )
        )
        assertEquals("001098123456", payloadWithNullPhone.getString("cccd"))
        assertEquals("Nguyễn Thị Hoa", payloadWithNullPhone.getString("display_name"))
        assertEquals("1999-06-15", payloadWithNullPhone.getString("date_of_birth"))
        assertEquals("FEMALE", payloadWithNullPhone.getString("gender"))
        assertTrue(payloadWithNullPhone.has("phone") && payloadWithNullPhone.isNull("phone"))
        assertTrue(payloadWithNullPhone.has("address") && payloadWithNullPhone.isNull("address"))
        assertTrue(payloadWithNullPhone.has("note") && payloadWithNullPhone.isNull("note"))
        assertEquals("PRJ_01", payloadWithNullPhone.getString("target_project_id"))

        // Secondary phone filled -> normalized Vietnam phone string
        val payloadWithSecondary = CrmContract.buildConvertTier1Payload(
            CrmConvertByCccdInput(
                cccd = "001098123456",
                displayName = "Nguyễn Thị Hoa",
                dateOfBirthIso = "1999-06-15",
                gender = "FEMALE",
                phone = "0987 654 321",
                address = "Bắc Giang",
                targetProjectId = "PRJ_01",
                note = "Đi làm ngay"
            )
        )
        assertEquals("0987654321", payloadWithSecondary.getString("phone"))
        assertEquals("Bắc Giang", payloadWithSecondary.getString("address"))
        assertEquals("Đi làm ngay", payloadWithSecondary.getString("note"))
    }

    @Test
    fun `item2 crmLead360Ui blocksIncompleteConvert andSendsNullPhoneOnMaskedLead`() {
        val cycleId = "11111111-2222-4333-8444-555555555521"
        val recordedConvertBodies = CopyOnWriteArrayList<String>()
        val dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/session") || path.startsWith("/api/direct-entry/session") ->
                        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                            """{"ok":true,"actor":{"app_user_id":"11111111-2222-4333-8444-555555555599","display_name":"Agent CRM","capabilities":["entry_read"],"scopes":[{"kind":"own","reference":"own","valid_from":"2026-01-01","valid_to":null}],"allowed_worker_tabs":["recruited"]}}"""
                        )
                    path == "/api/crm/access" ->
                        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                            """{"ok":true,"data":{"can_access":true,"can_operate_leads":true,"roles":["CRM_AGENT"]}}"""
                        )
                    path == "/api/crm/leads/$cycleId/convert-tier1" && request.method == "POST" -> {
                        recordedConvertBodies.add(request.body.readUtf8())
                        MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                            """{"ok":true,"data":{"conversion":{"conversion_id":"cv_ok","status":"WAITING_ENTRY"},"worker_id":"w_ok","worker_code":"NLD999","created_new_worker":true}}"""
                        )
                    }
                    else -> MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":{}}""")
                }
            }
        }
        val (repo, vm) = buildTestRepoAndVm(dispatcher)
        try {
            composeTestRule.waitUntil(timeoutMillis = 10_000) {
                ShadowLooper.idleMainLooper()
                !vm.sessionBootstrapping.value && vm.currentActor.value != null
            }
            vm.loadCrmAccess(force = true)
            composeTestRule.waitUntil(timeoutMillis = 10_000) {
                ShadowLooper.idleMainLooper()
                vm.crmAccess.value?.canOperateLeads == true
            }

            val maskedCycle = CrmCareCycleItem(
                careCycleId = cycleId,
                contactId = "ct_m",
                fullName = "Trần Thị Mai",
                primaryPhone = "091***888",
                phoneMasked = true,
                doNotContact = false,
                workerId = null,
                workerCode = null,
                queueState = "ASSIGNED",
                stage = "INTERVIEW_SCHEDULED",
                assignedAppUserId = null,
                assignedDisplayName = null,
                assignedAt = null,
                assignmentOrigin = null,
                priorityReclaimDueAt = null,
                lastReclaimReason = null,
                reclaimedToPoolCount = 0,
                firstAttemptAt = null,
                lastAttemptAt = null,
                lastMeaningfulTouchAt = null,
                lastOutcomeCode = null,
                nextActionDueAt = null,
                latestSourceChannel = "FACEBOOK",
                targetProjectId = "PRJ_01",
                targetProjectName = "Luxshare",
                targetIndustrialParkId = null,
                targetIndustrialParkName = null,
                hasNewInboundTouch = false,
                reappliedAfterDnc = false,
                offboardingOriginKind = null,
                offboardingPartnerName = null,
                offboardingLastProjectName = null,
                offboardingLastOffDate = null,
                daysSinceOff = null,
                offboardingLeaveReason = null,
                stopCareProposedAt = null,
                stopCareProposedByDisplayName = null,
                stopCareProposedReasonCode = null,
                stopCareProposedNote = null,
                archivedToStopCare = false,
                stopCareReasonCode = null,
                stopCareNote = null,
                tags = emptyList(),
                version = 1,
                createdAt = "2026-10-20T01:00:00Z",
                sourceChannelName = "Tuyển dụng Bắc Giang",
                latestEntryType = "CLICK_TO_MESSENGER",
                latestFbCampaignName = "Chiến dịch T10",
                latestAdName = "Ad Tuyển Nữ"
            )
            val detail = CrmCareCycleDetail(
                cycle = maskedCycle,
                protectionExpiresAt = null,
                contact = CrmContactDetail(
                    contactId = "ct_m",
                    fullName = "Trần Thị Mai",
                    birthYear = null,
                    gender = "Nữ",
                    desiredProvinceId = null,
                    desiredIndustrialParkId = null,
                    desiredProjectId = "PRJ_01",
                    areaText = "Việt Yên",
                    demandNote = null,
                    doNotContact = false,
                    dncReason = null,
                    workerId = null,
                    workerCode = null,
                    version = 1
                ),
                phones = emptyList(),
                leadSources = listOf(
                    CrmLeadSourceItem(
                        leadSourceId = "ls_1",
                        sourceChannel = "FACEBOOK",
                        briefId = null,
                        capturedAt = "2026-10-20T01:00:00Z",
                        rawContext = CrmLeadSourceRawContext(
                            facebookPageName = "Tuyển dụng Bắc Giang",
                            entryType = "ORGANIC_INBOX",
                            fbCampaignName = "Chiến dịch T10",
                            adName = "Nhóm Nữ 18-35"
                        )
                    )
                ),
                attempts = emptyList(),
                appointments = emptyList(),
                conversions = emptyList(),
                linkedWorkerProfile = null
            )

            composeTestRule.setContent {
                MyApplicationTheme {
                    CrmLead360BottomSheet(
                        detail = detail,
                        access = CrmAccess(canAccess = true, canOperateLeads = true),
                        catalogs = CrmCatalogs(projects = listOf(CrmProjectOption("PRJ_01", "Luxshare"))),
                        busy = false,
                        viewModel = vm,
                        onOpenDisputeForLead = {},
                        onDismiss = {}
                    )
                }
            }
            composeTestRule.waitForIdle()

            // Verify Item 4 Lead Detail Header & Timeline source item too!
            composeTestRule.onNodeWithTag("crm_360_fanpage_badge").assertIsDisplayed()
            composeTestRule.onNodeWithTag("crm_360_ads_badge").assertIsDisplayed()
            composeTestRule.onNodeWithText(
                "Trang: Tuyển dụng Bắc Giang · Nhắn tin tự nhiên · Quảng cáo: Chiến dịch T10 · Nhóm Nữ 18-35"
            ).performScrollTo().assertIsDisplayed()

            // Masked primary phone notice
            composeTestRule.onNodeWithText("Mặc định dùng SĐT chính đang lưu trên hồ sơ CRM")
                .performScrollTo()
                .assertIsDisplayed()

            // Attempt submit with CCCD only (missing DOB) -> blocked locally with clear Vietnamese error
            composeTestRule.onNodeWithTag("crm_convert_cccd_input").performScrollTo().performTextReplacement("001199001122")
            composeTestRule.onNodeWithTag("crm_convert_submit_button").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("crm_convert_validation_error").performScrollTo().assertIsDisplayed()
            assertEquals(0, recordedConvertBodies.size)

            // Fill valid DOB (Gender already prefilled from contact "Nữ" -> FEMALE), leave secondary phone blank -> sends "phone": null
            composeTestRule.onNodeWithTag("crm_convert_dob_input").performScrollTo().performTextReplacement("20/11/1999")
            composeTestRule.onNodeWithTag("crm_convert_submit_button").performScrollTo().performClick()
            composeTestRule.waitUntil(timeoutMillis = 10_000) {
                ShadowLooper.idleMainLooper()
                recordedConvertBodies.isNotEmpty()
            }
            val bodyJson = JSONObject(recordedConvertBodies.single())
            assertEquals("001199001122", bodyJson.getString("cccd"))
            assertEquals("Trần Thị Mai", bodyJson.getString("display_name"))
            assertEquals("1999-11-20", bodyJson.getString("date_of_birth"))
            assertEquals("FEMALE", bodyJson.getString("gender"))
            assertTrue("Blank secondary phone must send JSON null (never masked ***)", bodyJson.isNull("phone"))
            assertEquals("Việt Yên", bodyJson.getString("address"))
            assertEquals("PRJ_01", bodyJson.getString("target_project_id"))
        } finally {
            vm.cancelScopeForTest()
            repo.closeForTest()
        }
    }

    // =========================================================================
    // ITEM 3: Root Worker Profile Detail `Người tạo hồ sơ` & `Thời điểm tạo`
    // =========================================================================

    @Test
    fun `item3 rootWorkerProfileDetail parsesCreatorAndCreatedAt andRendersVnFormattedRows`() {
        val wid = "33333333-3333-4333-8333-333333334272"
        val parsed = DirectEntryContract.parseWorkerProfileDetailResponse(
            JSONObject(
                """
                {
                  "ok": true,
                  "profile": {
                    "worker_id": "$wid",
                    "worker_code": "NLD-0004272",
                    "display_name": "Lê Quốc Tuấn",
                    "version": 1,
                    "created_by_display_name": "Nguyễn Thu Hà",
                    "created_at": "2026-10-25T07:35:00Z"
                  }
                }
                """.trimIndent()
            )
        )
        assertEquals("Nguyễn Thu Hà", parsed.createdByDisplayName)
        assertEquals("2026-10-25T07:35:00Z", parsed.createdAt)
        assertEquals("25/10/2026 14:35", DirectEntryContract.formatWorkerProfileCreatedAtVn(parsed.createdAt))
        assertEquals("Chưa ghi nhận", DirectEntryContract.formatWorkerProfileCreatorDisplay(null))
        assertEquals("Chưa ghi nhận", DirectEntryContract.formatWorkerProfileCreatedAtVn("  "))

        composeTestRule.setContent {
            MyApplicationTheme {
                StandaloneWorkerProfileDetailDialog(
                    profile = parsed,
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Người tạo hồ sơ").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Nguyễn Thu Hà").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Thời điểm tạo").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("25/10/2026 14:35").performScrollTo().assertIsDisplayed()
    }

    // =========================================================================
    // ITEM 4: CRM Multi-Fanpage / Source Branch Filters & Ads Attribution Badges
    // =========================================================================

    @Test
    fun `item4 crmCatalogs leadsQuery formatCrmAdsSummary andLeadCardAttributionParity`() {
        // 1. Catalogs branches & channels
        val cats = CrmContract.parseCrmCatalogs(
            JSONObject(
                """
                {
                  "ok": true,
                  "data": {
                    "branches": [
                      { "branch_id": "br_bn", "branch_code": "BN", "display_name": "Chi nhánh Bắc Ninh" }
                    ],
                    "channels": [
                      { "channel_account_id": "ch_fb_1", "display_name": "Tuyển dụng HRP BN", "branch_code": "BN", "channel_kind": "FACEBOOK_PAGE", "active": true }
                    ]
                  }
                }
                """.trimIndent()
            )
        )
        assertEquals(listOf(CrmBranchOption("br_bn", "BN", "Chi nhánh Bắc Ninh")), cats.branches)
        assertEquals(
            listOf(CrmChannelOption("ch_fb_1", "Tuyển dụng HRP BN", "BN", "FACEBOOK_PAGE", true)),
            cats.channels
        )

        // 2. Leads query params source_branch_id & source_channel_account_id
        val queryPath = CrmContract.buildLeadsQueryPath(
            CrmLeadsFilterState(
                sourceBranchId = "br_bn",
                sourceChannelAccountId = "ch_fb_1"
            ),
            canManageCrm = true
        )
        assertTrue(queryPath.contains("source_branch_id=br_bn"))
        assertTrue(queryPath.contains("source_channel_account_id=ch_fb_1"))

        // 3. Shared formatCrmAdsSummary dedup & fallbacks
        // Dedup when adName contains campaignName (case-insensitive)
        val deduped = CrmContract.formatCrmAdsSummary(
            entryType = "LEAD_FORM",
            campaignName = "Luxshare T10",
            adName = "LUXSHARE T10"
        )
        assertEquals("Lead Form", deduped.entryTypeLabel)
        assertEquals("Luxshare T10", deduped.headline)

        // Non-overlapping campaign + adName joined by " · "
        val combined = CrmContract.formatCrmAdsSummary(
            entryType = "COMMENT",
            campaignName = "Chiến dịch Quế Võ",
            quangCao = "Video Nữ 18-35"
        )
        assertEquals("Bình luận Ads", combined.entryTypeLabel)
        assertEquals("Chiến dịch Quế Võ · Video Nữ 18-35", combined.headline)

        // Ad ID fallback
        val idOnly = CrmContract.formatCrmAdsSummary(
            entryType = "ORGANIC_INBOX",
            quangCaoId = "120210999888"
        )
        assertEquals("Nhắn tin tự nhiên", idOnly.entryTypeLabel)
        assertEquals("Quảng cáo #120210999888", idOnly.headline)

        // 4. Leads page parsing + Lead Card UI (ORGANIC_INBOX skips entry-type chip on Lead List; warning badge & Ads headline shown)
        val leadsPage = CrmContract.parseLeadsPage(
            JSONObject(
                """
                {
                  "ok": true,
                  "data": {
                    "items": [
                      {
                        "care_cycle_id": "cy_ads",
                        "contact_id": "ct_1",
                        "full_name": "Hoàng Văn Nam",
                        "primary_phone": "0977123456",
                        "stage": "NEW",
                        "target_project_name": "Foxconn Đình Trám",
                        "source_channel_account_id": "ch_fb_1",
                        "source_channel_name": "Tuyển dụng HRP BN",
                        "source_branch_id": "br_bn",
                        "source_branch_code": "BN",
                        "source_branch_name": "Chi nhánh Bắc Ninh",
                        "unconfigured_facebook_page": true,
                        "latest_entry_type": "LEAD_FORM",
                        "latest_fb_campaign_name": "Foxconn T10",
                        "latest_ad_name": "Tuyển Nam Thời Vụ",
                        "latest_ad_id": "998877"
                      },
                      {
                        "care_cycle_id": "cy_org",
                        "contact_id": "ct_2",
                        "full_name": "Đỗ Thị Lan",
                        "primary_phone": "0977654321",
                        "stage": "NEW",
                        "source_channel_name": "Tuyển dụng Hà Nam",
                        "latest_entry_type": "ORGANIC_INBOX"
                      }
                    ]
                  }
                }
                """.trimIndent()
            ),
            canManageCrm = true
        )
        assertEquals(2, leadsPage.items.size)
        val adsLead = leadsPage.items[0]
        val organicLead = leadsPage.items[1]
        assertTrue(adsLead.unconfiguredFacebookPage)
        assertEquals("LEAD_FORM", adsLead.latestEntryType)

        val (repo, vm) = buildTestRepoAndVm(
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse =
                    MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                        .setBody("""{"ok":true,"data":{}}""")
            }
        )
        try {
            composeTestRule.setContent {
                MyApplicationTheme {
                    androidx.compose.foundation.layout.Column {
                        CrmTelesaleLeadCard(lead = adsLead, canManageCrm = true, viewModel = vm)
                        CrmTelesaleLeadCard(lead = organicLead, canManageCrm = true, viewModel = vm)
                    }
                }
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithText("Tuyển dụng HRP BN · Chi nhánh Bắc Ninh").assertIsDisplayed()
            composeTestRule.onNodeWithText("Page chưa gắn CN").assertIsDisplayed()
            composeTestRule.onNodeWithText("Lead Form").assertIsDisplayed()
            composeTestRule.onNodeWithText("Quảng cáo: Foxconn T10 · Tuyển Nam Thời Vụ").assertIsDisplayed()
            // ORGANIC_INBOX chip must NOT render on Lead List card
            composeTestRule.onNodeWithTag("crm_lead_entry_type_chip_cy_org").assertDoesNotExist()
        } finally {
            vm.cancelScopeForTest()
            repo.closeForTest()
        }
    }
}
