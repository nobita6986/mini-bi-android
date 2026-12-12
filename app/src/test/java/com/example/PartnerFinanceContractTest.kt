package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppActor
import com.example.data.BackendApiException
import com.example.data.BackendFailureKind
import com.example.data.MiniBiDatabase
import com.example.data.MiniBiRepository
import com.example.data.PartnerAccount
import com.example.data.PartnerFinanceContract
import com.example.data.PartnerFinanceErrorKind
import com.example.ui.MiniBiViewModel
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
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
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.IOException
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PartnerFinanceContractTest {

    private lateinit var context: Context
    private lateinit var database: MiniBiDatabase
    private lateinit var server: MockWebServer
    private lateinit var cookieFile: File
    private lateinit var prefsFile: File
    private val createdViewModels = mutableListOf<MiniBiViewModel>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, MiniBiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        server = MockWebServer()
        server.start()
        val nonce = System.nanoTime()
        cookieFile = File(context.cacheDir, "partner_finance_cookies_$nonce.enc")
        prefsFile = File(context.cacheDir, "partner_finance_prefs_$nonce.preferences_pb")
    }

    @After
    fun tearDown() {
        createdViewModels.forEach { vm -> runCatching { vm.cancelScopeForTest() } }
        createdViewModels.clear()
        database.close()
        runCatching { server.shutdown() }
        runCatching { cookieFile.delete() }
        runCatching { prefsFile.delete() }
    }

    private fun createRepository(): MiniBiRepository {
        return MiniBiRepository(
            context = context,
            database = database,
            defaultServerUrl = server.url("/").toString().trimEnd('/'),
            allowDebugUrlOverride = true,
            cookieStorageFile = cookieFile,
            preferencesStorageFile = prefsFile,
            cookieCipher = JvmAes256GcmCookieCipher()
        )
    }

    private fun createViewModel(): MiniBiViewModel {
        val vm = MiniBiViewModel(context.applicationContext as Application, createRepository())
        createdViewModels.add(vm)
        return vm
    }

    private fun waitUntil(timeoutMillis: Long = 5_000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            if (condition()) return
            Thread.sleep(15)
        }
        ShadowLooper.idleMainLooper()
        assertTrue("Condition not met within ${timeoutMillis}ms", condition())
    }

    private fun jsonResponse(body: String, code: Int = 200): MockResponse = MockResponse()
        .setResponseCode(code)
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    private fun vendorLoginResponse(
        appUserId: String,
        displayName: String,
        partnerCode: String
    ): String = """
        {
          "ok": true,
          "actor": {
            "app_user_id": "$appUserId",
            "display_name": "$displayName",
            "capabilities": [],
            "scopes": [],
            "self_recruiter_suggestion": null,
            "partner_account": {
              "partner_kind": "VENDOR",
              "partner_code": "$partnerCode",
              "account_state": "ACTIVE",
              "must_change_password": false
            }
          }
        }
    """.trimIndent()

    private fun collaboratorLoginResponse(appUserId: String): String = """
        {
          "ok": true,
          "actor": {
            "app_user_id": "$appUserId",
            "display_name": "CTV Minh Anh",
            "capabilities": [],
            "scopes": [],
            "self_recruiter_suggestion": null,
            "partner_account": {
              "partner_kind": "COLLABORATOR",
              "partner_code": "CTV_009",
              "account_state": "ACTIVE",
              "must_change_password": false
            }
          }
        }
    """.trimIndent()

    private fun hrpEmployeeLoginResponse(appUserId: String): String = """
        {
          "ok": true,
          "actor": {
            "app_user_id": "$appUserId",
            "display_name": "Nhân viên HRP",
            "capabilities": ["attendance_checkin"],
            "scopes": [{"kind": "own", "reference": "self", "valid_from": "2026-01-01", "valid_to": null}],
            "self_recruiter_suggestion": null
          }
        }
    """.trimIndent()

    private fun sampleOverviewJson(
        vendorId: String = "11111111-aaaa-4bbb-8ccc-dddddddddddd",
        vendorName: String = "Vendor Alpha",
        projectFilter: String? = null,
        contractFilter: String = "all",
        payableMinor: String = "99999999999999999999",
        subAdvanceMinor: String = "2500000",
        sharedAdvanceMinor: String = "-12345678901234567890123"
    ): String {
        val projectJson = if (projectFilter == null) "null" else "\"$projectFilter\""
        return """
            {
              "ok": true,
              "overview": {
                "authorization_date": "2026-11-30",
                "vendor": {
                  "vendor_id": "$vendorId",
                  "display_name": "$vendorName"
                },
                "filters": {
                  "project_id": $projectJson,
                  "contract_type": "$contractFilter"
                },
                "summary": {
                  "payable_minor": "$payableMinor",
                  "sub_ledger_advance_minor": "$subAdvanceMinor",
                  "shared_advance_balance_minor": "$sharedAdvanceMinor",
                  "shared_advance_movement_count": 4,
                  "sub_ledger_count": 2,
                  "has_any_ledger": true
                },
                "sub_ledgers": [
                  {
                    "book_key": "proj:PRJ_OLD:SEASONAL",
                    "ledger_scope": "PROJECT_ACCOUNTANT",
                    "project_id": "PRJ_OLD",
                    "project_display_name": "Dự án Cũ",
                    "project_active": false,
                    "contract_type": "SEASONAL",
                    "current_balance_minor": "$payableMinor",
                    "balance_direction": "PAYABLE",
                    "payable_minor": "$payableMinor",
                    "advance_minor": "0",
                    "entry_count": 12,
                    "has_opening_entry": true,
                    "latest_effective_date": "2026-11-28"
                  },
                  {
                    "book_key": "legacy:UNALLOCATED",
                    "ledger_scope": "LEGACY_UNALLOCATED",
                    "project_id": null,
                    "project_display_name": null,
                    "project_active": false,
                    "contract_type": "UNCLASSIFIED",
                    "current_balance_minor": "-$subAdvanceMinor",
                    "balance_direction": "ADVANCE",
                    "payable_minor": "0",
                    "advance_minor": "$subAdvanceMinor",
                    "entry_count": 3,
                    "has_opening_entry": false,
                    "latest_effective_date": "2026-10-15"
                  }
                ],
                "available_projects": [
                  {
                    "project_id": "PRJ_ACTIVE",
                    "display_name": "Dự án Đang chạy",
                    "active": true
                  },
                  {
                    "project_id": "PRJ_OLD",
                    "display_name": "Dự án Cũ",
                    "active": false
                  }
                ]
              }
            }
        """.trimIndent()
    }

    private fun sampleTransactionsJson(
        page: Int = 1,
        pageSize: Int = 25,
        totalCount: Int = 2,
        totalPages: Int = 1
    ): String = """
        {
          "ok": true,
          "transactions": {
            "filters": {
              "project_id": null,
              "contract_type": "all",
              "month": "2026-11",
              "category": "all"
            },
            "pagination": {
              "page": $page,
              "page_size": $pageSize,
              "total_count": $totalCount,
              "total_pages": $totalPages
            },
            "items": [
              {
                "transaction_id": "tx-sub-001",
                "source_kind": "SUB_LEDGER",
                "ledger_scope": "PROJECT_ACCOUNTANT",
                "effective_date": "2026-11-20",
                "document_no": "PT-2026-0099",
                "project_id": "PRJ_ACTIVE",
                "project_display_name": "Dự án Đang chạy",
                "contract_type": "OFFICIAL",
                "transaction_type": "PAYMENT_RECORDED",
                "transaction_category": "PAYMENT",
                "amount_minor": "5000000",
                "balance_delta_minor": "-5000000",
                "balance_after_minor": "99999999999999999999",
                "is_reversed": true,
                "reversed_document_no": "PD-2026-0100",
                "created_at": "2026-11-20T09:30:00Z"
              },
              {
                "transaction_id": "tx-shared-002",
                "source_kind": "SHARED_ADVANCE",
                "ledger_scope": "SHARED_ADVANCE",
                "effective_date": "2026-11-21",
                "document_no": "TU-2026-0042",
                "project_id": null,
                "project_display_name": null,
                "contract_type": null,
                "transaction_type": "ADVANCE_FUNDED",
                "transaction_category": "ADVANCE",
                "amount_minor": "1200000",
                "balance_delta_minor": "1200000",
                "balance_after_minor": "1200000",
                "is_reversed": false,
                "reversed_document_no": null,
                "created_at": "2026-11-21T10:15:00Z"
              }
            ]
          }
        }
    """.trimIndent()

    private fun sampleMonthlyJson(
        vendorId: String = "11111111-aaaa-4bbb-8ccc-dddddddddddd",
        vendorName: String = "Vendor Alpha",
        month: String = "2026-11"
    ): String = """
        {
          "ok": true,
          "report": {
            "authorization_date": "2026-11-30",
            "vendor": {
              "vendor_id": "$vendorId",
              "display_name": "$vendorName"
            },
            "filters": {
              "month": "$month",
              "project_id": null,
              "contract_type": "all"
            },
            "totals": {
              "sub_ledger_count": 1,
              "balance_before_month_payable_minor": "10000000",
              "balance_before_month_advance_minor": "0",
              "opening_payable_in_month_minor": "500000",
              "opening_advance_in_month_minor": "0",
              "opening_payable_minor": "10500000",
              "opening_advance_minor": "0",
              "obligations_in_month_minor": "99999999999999999999",
              "paid_in_month_minor": "4000000",
              "advanced_in_month_minor": "1000000",
              "advance_offset_in_month_minor": "500000",
              "paid_and_advanced_in_month_minor": "5000000",
              "closing_payable_minor": "10000000000005500000",
              "closing_advance_minor": "0"
            },
            "rows": [
              {
                "book_key": "proj:PRJ_OLD:SEASONAL",
                "project_id": "PRJ_OLD",
                "project_display_name": "Dự án Cũ",
                "project_active": false,
                "contract_type": "SEASONAL",
                "balance_before_month_minor": "10000000",
                "opening_payable_in_month_minor": "500000",
                "opening_advance_in_month_minor": "0",
                "opening_payable_minor": "10500000",
                "opening_advance_minor": "0",
                "obligations_in_month_minor": "99999999999999999999",
                "paid_in_month_minor": "4000000",
                "advanced_in_month_minor": "1000000",
                "advance_offset_in_month_minor": "500000",
                "paid_and_advanced_in_month_minor": "5000000",
                "net_change_in_month_minor": "99999999999994999999",
                "closing_balance_minor": "10000000000005500000",
                "closing_direction": "PAYABLE",
                "closing_payable_minor": "10000000000005500000",
                "closing_advance_minor": "0",
                "current_balance_minor": "10000000000005500000",
                "in_month_entry_count": 7,
                "total_entry_count": 19
              }
            ],
            "legacy_rows": [
              {
                "balance_before_month_minor": "-3000000",
                "obligations_in_month_minor": "1000000",
                "paid_and_advanced_in_month_minor": "500000",
                "closing_balance_minor": "-2500000",
                "closing_direction": "ADVANCE",
                "in_month_entry_count": 2
              }
            ]
          }
        }
    """.trimIndent()

    // =========================================================================
    // 1. Pure-String VND Minor Formatting & Date/Month Helpers
    // =========================================================================

    @Test
    fun formatVndMinor_handlesPositiveNegativeZeroAndBeyondInt64WithoutOverflow() {
        assertEquals("1.500.000 ₫", PartnerFinanceContract.formatVndMinor("1500000"))
        assertEquals("-2.500.000 ₫", PartnerFinanceContract.formatVndMinor("-2500000"))
        assertEquals("0 ₫", PartnerFinanceContract.formatVndMinor("0"))
        assertEquals("0 ₫", PartnerFinanceContract.formatVndMinor("-0"))
        assertEquals("0 ₫", PartnerFinanceContract.formatVndMinor(""))
        assertEquals("500 ₫", PartnerFinanceContract.formatVndMinor("500"))
        assertEquals("1.000 ₫", PartnerFinanceContract.formatVndMinor("1000"))

        // Values strictly exceeding Long.MAX_VALUE (9,223,372,036,854,775,807 -> 19 digits)
        assertEquals(
            "99.999.999.999.999.999.999 ₫",
            PartnerFinanceContract.formatVndMinor("99999999999999999999")
        )
        assertEquals(
            "-12.345.678.901.234.567.890.123 ₫",
            PartnerFinanceContract.formatVndMinor("-12345678901234567890123")
        )

        // Signed deltas
        assertEquals("+1.500.000 ₫", PartnerFinanceContract.formatSignedVndDelta("1500000"))
        assertEquals(
            "+99.999.999.999.999.999.999 ₫",
            PartnerFinanceContract.formatSignedVndDelta("99999999999999999999")
        )
        assertEquals("-2.500.000 ₫", PartnerFinanceContract.formatSignedVndDelta("-2500000"))
        assertEquals(
            "-12.345.678.901.234.567.890.123 ₫",
            PartnerFinanceContract.formatSignedVndDelta("-12345678901234567890123")
        )
        assertEquals("0 ₫", PartnerFinanceContract.formatSignedVndDelta("0"))
        assertEquals("0 ₫", PartnerFinanceContract.formatSignedVndDelta("-0"))

        assertFalse(PartnerFinanceContract.isNonZeroMinor("0"))
        assertFalse(PartnerFinanceContract.isNonZeroMinor("-0"))
        assertTrue(PartnerFinanceContract.isNonZeroMinor("1"))
        assertTrue(PartnerFinanceContract.isNonZeroMinor("-12345678901234567890123"))
    }

    @Test
    fun vietnamMonthAndDateHelpers_handleTimezoneRolloverShiftAndFormatting() {
        val utc = TimeZone.getTimeZone("UTC")
        // 2026-10-31 16:59:59 UTC == 2026-10-31 23:59:59 Asia/Ho_Chi_Minh (+07:00)
        val beforeMidnightVn = Calendar.getInstance(utc).apply {
            set(2026, Calendar.OCTOBER, 31, 16, 59, 59)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        // 2026-10-31 17:00:00 UTC == 2026-11-01 00:00:00 Asia/Ho_Chi_Minh (+07:00)
        val afterMidnightVn = Calendar.getInstance(utc).apply {
            set(2026, Calendar.OCTOBER, 31, 17, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertEquals("2026-10", PartnerFinanceContract.currentVietnamYearMonth(beforeMidnightVn))
        assertEquals("2026-11", PartnerFinanceContract.currentVietnamYearMonth(afterMidnightVn))

        assertEquals("2025-12", PartnerFinanceContract.shiftYearMonth("2026-01", -1))
        assertEquals("2027-01", PartnerFinanceContract.shiftYearMonth("2026-12", 1))
        assertEquals("2026-06", PartnerFinanceContract.shiftYearMonth("2026-06", 0))

        assertEquals("11/2026", PartnerFinanceContract.formatMonthVi("2026-11"))
        assertEquals("01/2025", PartnerFinanceContract.formatMonthVi("2025-01"))
        assertEquals("—", PartnerFinanceContract.formatMonthVi(""))

        assertEquals("30/11/2026", PartnerFinanceContract.formatDateVi("2026-11-30"))
        assertEquals("05/03/2026", PartnerFinanceContract.formatDateVi("2026-03-05T14:22:00Z"))
        assertEquals("—", PartnerFinanceContract.formatDateVi(null))
        assertEquals("—", PartnerFinanceContract.formatDateVi("   "))
    }

    // =========================================================================
    // 2. Strict Query Builders & Forbidden Authority Exclusion
    // =========================================================================

    @Test
    fun queryBuilders_emitOnlyAllowlistedKeysAndSanitizeAndClamp() {
        val forbiddenKeys = setOf(
            "vendor_id",
            "app_user_id",
            "auth_subject",
            "partner_id",
            "collaborator_id",
            "accountant_user_id"
        )

        // Overview
        val overviewPath = PartnerFinanceContract.buildOverviewPath(
            projectId = "PRJ_01",
            contractType = "seasonal"
        )
        val overviewUrl = "https://placeholder.local$overviewPath".toHttpUrlOrNull()!!
        assertEquals("/api/partner/finance", overviewUrl.encodedPath)
        assertEquals(setOf("project_id", "contract_type"), overviewUrl.queryParameterNames)
        assertEquals("PRJ_01", overviewUrl.queryParameter("project_id"))
        assertEquals("SEASONAL", overviewUrl.queryParameter("contract_type"))
        assertTrue(overviewUrl.queryParameterNames.none { it in forbiddenKeys })

        val overviewInvalid = PartnerFinanceContract.buildOverviewPath(
            projectId = "   ",
            contractType = "DROP_TABLE"
        )
        val overviewInvalidUrl = "https://placeholder.local$overviewInvalid".toHttpUrlOrNull()!!
        assertEquals(setOf("contract_type"), overviewInvalidUrl.queryParameterNames)
        assertEquals("all", overviewInvalidUrl.queryParameter("contract_type"))

        // Transactions
        val txPath = PartnerFinanceContract.buildTransactionsPath(
            projectId = "PRJ_02",
            contractType = "INVALID_CONTRACT",
            month = "2026-13", // invalid month -> omitted
            category = "BOGUS_CAT",
            page = 0, // clamped to 1
            pageSize = 500 // clamped to 100
        )
        val txUrl = "https://placeholder.local$txPath".toHttpUrlOrNull()!!
        assertEquals("/api/partner/finance/transactions", txUrl.encodedPath)
        assertEquals(setOf("project_id", "contract_type", "category", "page", "page_size"), txUrl.queryParameterNames)
        assertEquals("PRJ_02", txUrl.queryParameter("project_id"))
        assertEquals("all", txUrl.queryParameter("contract_type"))
        assertNull(txUrl.queryParameter("month"))
        assertEquals("all", txUrl.queryParameter("category"))
        assertEquals("1", txUrl.queryParameter("page"))
        assertEquals("100", txUrl.queryParameter("page_size"))

        val txClampedHigh = PartnerFinanceContract.buildTransactionsPath(
            projectId = null,
            contractType = "official",
            month = "2026-11",
            category = "reversal",
            page = 9999, // clamped to 1000
            pageSize = -5 // clamped to 1
        )
        val txHighUrl = "https://placeholder.local$txClampedHigh".toHttpUrlOrNull()!!
        assertEquals(setOf("contract_type", "month", "category", "page", "page_size"), txHighUrl.queryParameterNames)
        assertEquals("OFFICIAL", txHighUrl.queryParameter("contract_type"))
        assertEquals("2026-11", txHighUrl.queryParameter("month"))
        assertEquals("REVERSAL", txHighUrl.queryParameter("category"))
        assertEquals("1000", txHighUrl.queryParameter("page"))
        assertEquals("1", txHighUrl.queryParameter("page_size"))

        // Monthly
        val monthlyPath = PartnerFinanceContract.buildMonthlyPath(
            month = "bad-month",
            projectId = "PRJ_03",
            contractType = "UNKNOWN"
        )
        val monthlyUrl = "https://placeholder.local$monthlyPath".toHttpUrlOrNull()!!
        assertEquals("/api/partner/finance/monthly", monthlyUrl.encodedPath)
        assertEquals(setOf("month", "project_id", "contract_type"), monthlyUrl.queryParameterNames)
        assertTrue(PartnerFinanceContract.isValidYearMonth(monthlyUrl.queryParameter("month").orEmpty()))
        assertEquals("PRJ_03", monthlyUrl.queryParameter("project_id"))
        assertEquals("all", monthlyUrl.queryParameter("contract_type"))
    }

    @Test
    fun partnerPortalService_sendsStrictAllowlistedQueriesAndZeroAuthorityHeaders(): Unit = runBlocking {
        val capturedRequests = CopyOnWriteArrayList<RecordedRequest>()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                capturedRequests.add(request)
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/partner/finance/transactions") -> jsonResponse(sampleTransactionsJson())
                    path.startsWith("/api/partner/finance/monthly") -> jsonResponse(sampleMonthlyJson())
                    path.startsWith("/api/partner/finance") -> jsonResponse(sampleOverviewJson())
                    else -> jsonResponse("""{"ok":false}""", 404)
                }
            }
        }

        val service = createRepository().partnerPortalService
        service.fetchFinanceOverview(projectId = "PRJ_ACTIVE", contractType = "SEASONAL")
        service.fetchFinanceTransactions(
            projectId = "PRJ_ACTIVE",
            contractType = "OFFICIAL",
            month = "2026-11",
            category = "PAYMENT",
            page = 2,
            pageSize = 25
        )
        service.fetchFinanceMonthlyReport(month = "2026-11", projectId = "PRJ_ACTIVE", contractType = "all")

        assertEquals(3, capturedRequests.size)
        val allowlistedParams = setOf("project_id", "contract_type", "month", "category", "page", "page_size")
        val forbiddenAuthorityParams = setOf(
            "vendor_id",
            "app_user_id",
            "auth_subject",
            "partner_id",
            "collaborator_id",
            "accountant_user_id"
        )
        val forbiddenAuthorityHeaders = setOf(
            "x-vendor-id",
            "x-partner-id",
            "x-app-user-id",
            "x-auth-subject",
            "x-collaborator-id",
            "x-accountant-user-id"
        )

        capturedRequests.forEach { req ->
            assertEquals("GET", req.method)
            val url = req.requestUrl!!
            assertTrue(
                "Unexpected query param in ${url.encodedPath}?${url.encodedQuery}",
                url.queryParameterNames.all { it in allowlistedParams }
            )
            assertTrue(
                "Forbidden authority param found in $url",
                url.queryParameterNames.none { it in forbiddenAuthorityParams }
            )
            val lowerHeaderNames = req.headers.names().map { it.lowercase() }
            assertTrue(
                "Forbidden custom authority header found: $lowerHeaderNames",
                lowerHeaderNames.none { it in forbiddenAuthorityHeaders }
            )
        }
    }

    // =========================================================================
    // 3. Full Response Parsing & Fail-Closed PII / Money Validation
    // =========================================================================

    @Test
    fun parseOverview_parsesThreeSeparateMetricsSubLedgersAndInactiveProjects() {
        val overview = PartnerFinanceContract.parseOverview(JSONObject(sampleOverviewJson()))

        assertEquals("2026-11-30", overview.authorizationDate)
        assertEquals("11111111-aaaa-4bbb-8ccc-dddddddddddd", overview.vendor.vendorId)
        assertEquals("Vendor Alpha", overview.vendor.displayName)
        assertNull(overview.filters.projectId)
        assertEquals("all", overview.filters.contractType)

        assertEquals("99999999999999999999", overview.summary.payableMinor)
        assertEquals("2500000", overview.summary.subLedgerAdvanceMinor)
        assertEquals("-12345678901234567890123", overview.summary.sharedAdvanceBalanceMinor)
        assertEquals(4, overview.summary.sharedAdvanceMovementCount)
        assertEquals(2, overview.summary.subLedgerCount)
        assertTrue(overview.summary.hasAnyLedger)

        assertEquals(2, overview.subLedgers.size)
        val projectLedger = overview.subLedgers[0]
        assertEquals("PROJECT_ACCOUNTANT", projectLedger.ledgerScope)
        assertEquals("PRJ_OLD", projectLedger.projectId)
        assertEquals("Dự án Cũ", projectLedger.projectDisplayName)
        assertFalse(projectLedger.projectActive)
        assertEquals("SEASONAL", projectLedger.contractType)
        assertEquals("99999999999999999999", projectLedger.currentBalanceMinor)
        assertEquals("PAYABLE", projectLedger.balanceDirection)
        assertEquals(12, projectLedger.entryCount)
        assertTrue(projectLedger.hasOpeningEntry)
        assertEquals("2026-11-28", projectLedger.latestEffectiveDate)

        val legacyLedger = overview.subLedgers[1]
        assertEquals("LEGACY_UNALLOCATED", legacyLedger.ledgerScope)
        assertNull(legacyLedger.projectId)
        assertNull(legacyLedger.projectDisplayName)
        assertEquals("-2500000", legacyLedger.currentBalanceMinor)
        assertEquals("ADVANCE", legacyLedger.balanceDirection)

        assertEquals(2, overview.availableProjects.size)
        assertTrue(overview.availableProjects[0].active)
        assertFalse(overview.availableProjects[1].active)
    }

    @Test
    fun parseTransactionsPage_parsesSubLedgerReversedAndSharedAdvanceItems() {
        val page = PartnerFinanceContract.parseTransactionsPage(
            JSONObject(sampleTransactionsJson(page = 2, pageSize = 25, totalCount = 30, totalPages = 2))
        )

        assertEquals("2026-11", page.filters.month)
        assertEquals("all", page.filters.category)
        assertEquals(2, page.pagination.page)
        assertEquals(25, page.pagination.pageSize)
        assertEquals(30, page.pagination.totalCount)
        assertEquals(2, page.pagination.totalPages)

        assertEquals(2, page.items.size)
        val subTx = page.items[0]
        assertEquals("tx-sub-001", subTx.transactionId)
        assertEquals("SUB_LEDGER", subTx.sourceKind)
        assertEquals("PROJECT_ACCOUNTANT", subTx.ledgerScope)
        assertEquals("PT-2026-0099", subTx.documentNo)
        assertEquals("5000000", subTx.amountMinor)
        assertEquals("-5000000", subTx.balanceDeltaMinor)
        assertEquals("99999999999999999999", subTx.balanceAfterMinor)
        assertTrue(subTx.isReversed)
        assertEquals("PD-2026-0100", subTx.reversedDocumentNo)

        val sharedTx = page.items[1]
        assertEquals("tx-shared-002", sharedTx.transactionId)
        assertEquals("SHARED_ADVANCE", sharedTx.sourceKind)
        assertEquals("SHARED_ADVANCE", sharedTx.ledgerScope)
        assertNull(sharedTx.projectId)
        assertNull(sharedTx.contractType)
        assertFalse(sharedTx.isReversed)
        assertNull(sharedTx.reversedDocumentNo)
    }

    @Test
    fun parseMonthlyReport_parsesTotalsInactiveProjectRowsAndLegacyRows() {
        val report = PartnerFinanceContract.parseMonthlyReport(JSONObject(sampleMonthlyJson()))

        assertEquals("2026-11-30", report.authorizationDate)
        assertEquals("2026-11", report.filters.month)
        assertEquals(1, report.totals.subLedgerCount)
        assertEquals("99999999999999999999", report.totals.obligationsInMonthMinor)
        assertEquals("4000000", report.totals.paidInMonthMinor)
        assertEquals("1000000", report.totals.advancedInMonthMinor)
        assertEquals("500000", report.totals.advanceOffsetInMonthMinor)
        assertEquals("5000000", report.totals.paidAndAdvancedInMonthMinor)
        assertEquals("10000000000005500000", report.totals.closingPayableMinor)

        assertEquals(1, report.rows.size)
        val row = report.rows[0]
        assertEquals("PRJ_OLD", row.projectId)
        assertFalse(row.projectActive)
        assertEquals("99999999999994999999", row.netChangeInMonthMinor)
        assertEquals("PAYABLE", row.closingDirection)
        assertEquals(7, row.inMonthEntryCount)
        assertEquals(19, row.totalEntryCount)

        assertEquals(1, report.legacyRows.size)
        val legacy = report.legacyRows[0]
        assertEquals("-3000000", legacy.balanceBeforeMonthMinor)
        assertEquals("1000000", legacy.obligationsInMonthMinor)
        assertEquals("500000", legacy.paidAndAdvancedInMonthMinor)
        assertEquals("-2500000", legacy.closingBalanceMinor)
        assertEquals("ADVANCE", legacy.closingDirection)
        assertEquals(2, legacy.inMonthEntryCount)
    }

    @Test
    fun parsers_failClosedWhenAnyForbiddenPiiKeyIsPresent() {
        for (piiKey in PartnerFinanceContract.FORBIDDEN_PII_KEYS) {
            // 1. Overview nested in sub_ledgers[0]
            val overviewObj = JSONObject(sampleOverviewJson())
            overviewObj.getJSONObject("overview")
                .getJSONArray("sub_ledgers")
                .getJSONObject(0)
                .put(piiKey, "leaked-value")
            try {
                PartnerFinanceContract.parseOverview(overviewObj)
                fail("Expected parseOverview to reject forbidden PII key '$piiKey'")
            } catch (ex: BackendApiException) {
                assertEquals(BackendFailureKind.CONTRACT_INVALID, ex.kind)
                assertEquals("PARTNER_FINANCE_FORBIDDEN_FIELD", ex.backendCode)
            }

            // 2. Transactions nested in items[0]
            val txObj = JSONObject(sampleTransactionsJson())
            txObj.getJSONObject("transactions")
                .getJSONArray("items")
                .getJSONObject(0)
                .put(piiKey, "leaked-value")
            try {
                PartnerFinanceContract.parseTransactionsPage(txObj)
                fail("Expected parseTransactionsPage to reject forbidden PII key '$piiKey'")
            } catch (ex: BackendApiException) {
                assertEquals(BackendFailureKind.CONTRACT_INVALID, ex.kind)
                assertEquals("PARTNER_FINANCE_FORBIDDEN_FIELD", ex.backendCode)
            }

            // 3. Monthly nested in rows[0]
            val monthlyObj = JSONObject(sampleMonthlyJson())
            monthlyObj.getJSONObject("report")
                .getJSONArray("rows")
                .getJSONObject(0)
                .put(piiKey, "leaked-value")
            try {
                PartnerFinanceContract.parseMonthlyReport(monthlyObj)
                fail("Expected parseMonthlyReport to reject forbidden PII key '$piiKey'")
            } catch (ex: BackendApiException) {
                assertEquals(BackendFailureKind.CONTRACT_INVALID, ex.kind)
                assertEquals("PARTNER_FINANCE_FORBIDDEN_FIELD", ex.backendCode)
            }
        }
    }

    @Test
    fun parsers_rejectMalformedNonCanonicalMoneyStrings() {
        val malformedValues = listOf("12.34", "01", "abc", "+100", "-0", "", "1,000", " 100")
        for (badMoney in malformedValues) {
            val overviewObj = JSONObject(sampleOverviewJson())
            overviewObj.getJSONObject("overview")
                .getJSONObject("summary")
                .put("shared_advance_balance_minor", badMoney)
            try {
                PartnerFinanceContract.parseOverview(overviewObj)
                fail("Expected malformed signed money '$badMoney' to be rejected")
            } catch (ex: BackendApiException) {
                assertEquals(BackendFailureKind.CONTRACT_INVALID, ex.kind)
                assertEquals("PARTNER_FINANCE_MONEY_INVALID", ex.backendCode)
            }
        }

        // Negative string for non-negative minor field must also fail closed
        val negativePayable = JSONObject(sampleOverviewJson())
        negativePayable.getJSONObject("overview")
            .getJSONObject("summary")
            .put("payable_minor", "-500")
        try {
            PartnerFinanceContract.parseOverview(negativePayable)
            fail("Expected negative payable_minor to be rejected")
        } catch (ex: BackendApiException) {
            assertEquals(BackendFailureKind.CONTRACT_INVALID, ex.kind)
            assertEquals("PARTNER_FINANCE_MONEY_INVALID", ex.backendCode)
        }

        // Raw JSON number instead of canonical string must also fail closed
        val numericMoney = JSONObject(sampleTransactionsJson())
        numericMoney.getJSONObject("transactions")
            .getJSONArray("items")
            .getJSONObject(0)
            .put("amount_minor", 5000000)
        try {
            PartnerFinanceContract.parseTransactionsPage(numericMoney)
            fail("Expected raw JSON integer for amount_minor to be rejected")
        } catch (ex: BackendApiException) {
            assertEquals(BackendFailureKind.CONTRACT_INVALID, ex.kind)
            assertEquals("PARTNER_FINANCE_MONEY_INVALID", ex.backendCode)
        }
    }

    // =========================================================================
    // 4. Error Mapping (PartnerFinanceContract.mapError)
    // =========================================================================

    @Test
    fun mapError_maps401_403_404_400_503AndNetworkErrorsAccurately() {
        val e401 = PartnerFinanceContract.mapError(
            BackendApiException(BackendFailureKind.UNAUTHENTICATED, 401, "UNAUTHENTICATED", "Expired")
        )
        assertEquals(PartnerFinanceErrorKind.UNAUTHENTICATED, e401.kind)
        assertEquals("UNAUTHENTICATED", e401.code)

        val e403Forbidden = PartnerFinanceContract.mapError(
            BackendApiException(BackendFailureKind.FORBIDDEN, 403, "PARTNER_FORBIDDEN", "Forbidden")
        )
        assertEquals(PartnerFinanceErrorKind.FORBIDDEN, e403Forbidden.kind)
        assertEquals("PARTNER_FORBIDDEN", e403Forbidden.code)

        val e403Pending = PartnerFinanceContract.mapError(
            BackendApiException(BackendFailureKind.FORBIDDEN, 403, "ACCOUNT_PENDING_ACTIVATION", "Pending")
        )
        assertEquals(PartnerFinanceErrorKind.FORBIDDEN, e403Pending.kind)
        assertEquals("ACCOUNT_PENDING_ACTIVATION", e403Pending.code)
        assertTrue(e403Pending.message.contains("chờ kích hoạt"))

        val e403ActorUnavailable = PartnerFinanceContract.mapError(
            BackendApiException(BackendFailureKind.FORBIDDEN, 403, "ACTOR_NOT_AVAILABLE", "Unavailable")
        )
        assertEquals(PartnerFinanceErrorKind.FORBIDDEN, e403ActorUnavailable.kind)
        assertEquals("ACTOR_NOT_AVAILABLE", e403ActorUnavailable.code)
        assertTrue(e403ActorUnavailable.message.contains("không khả dụng"))

        val e404 = PartnerFinanceContract.mapError(
            BackendApiException(BackendFailureKind.NOT_FOUND, 404, "NOT_FOUND", "Not found")
        )
        assertEquals(PartnerFinanceErrorKind.NOT_FOUND, e404.kind)
        assertEquals("NOT_FOUND", e404.code)

        val e400 = PartnerFinanceContract.mapError(
            BackendApiException(BackendFailureKind.INVALID_REQUEST, 400, "PARTNER_INVALID", "Bad filter")
        )
        assertEquals(PartnerFinanceErrorKind.INVALID, e400.kind)
        assertEquals("PARTNER_INVALID", e400.code)

        val e503 = PartnerFinanceContract.mapError(
            BackendApiException(BackendFailureKind.SERVER_UNAVAILABLE, 503, "SERVICE_UNAVAILABLE", "Down")
        )
        assertEquals(PartnerFinanceErrorKind.UNAVAILABLE, e503.kind)
        assertEquals("SERVICE_UNAVAILABLE", e503.code)

        val eNetwork = PartnerFinanceContract.mapError(IOException("Connection reset"))
        assertEquals(PartnerFinanceErrorKind.UNAVAILABLE, eNetwork.kind)
        assertEquals("PARTNER_UNAVAILABLE", eNetwork.code)
    }

    // =========================================================================
    // 5. ViewModel Safety: Stale Discard, 401 Wipe, Multi-Vendor Isolation & Guard
    // =========================================================================

    @Test
    fun viewModel_filterChangeDiscardsSlowStaleOverviewResponse() {
        val vendorId = "22222222-aaaa-4bbb-8ccc-dddddddddddd"
        val slowArrivedLatch = CountDownLatch(1)
        val releaseSlowLatch = CountDownLatch(1)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/me") -> jsonResponse("""{"ok":false,"code":"UNAUTHENTICATED"}""", 401)
                    path.startsWith("/api/auth/login") -> jsonResponse(
                        vendorLoginResponse(vendorId, "Vendor Stale Test", "VND_STALE")
                    )
                    path.startsWith("/api/partner/finance") && path.contains("project_id=PRJ_SLOW") -> {
                        slowArrivedLatch.countDown()
                        releaseSlowLatch.await(5, TimeUnit.SECONDS)
                        jsonResponse(
                            sampleOverviewJson(
                                vendorId = vendorId,
                                projectFilter = "PRJ_SLOW",
                                contractFilter = "SEASONAL",
                                payableMinor = "888888888888"
                            )
                        )
                    }
                    path.startsWith("/api/partner/finance") && path.contains("project_id=PRJ_FAST") -> {
                        jsonResponse(
                            sampleOverviewJson(
                                vendorId = vendorId,
                                projectFilter = "PRJ_FAST",
                                contractFilter = "OFFICIAL",
                                payableMinor = "123456"
                            )
                        )
                    }
                    else -> jsonResponse("""{"ok":true}""")
                }
            }
        }

        val vm = createViewModel()
        waitUntil { !vm.sessionBootstrapping.value }
        vm.seedLegacyPartnerActorForTest(
            AppActor(
                appUserId = vendorId,
                displayName = "Vendor Stale Test",
                capabilities = emptyList(),
                scopes = emptyList(),
                selfRecruiterSuggestion = null,
                partnerAccount = PartnerAccount("VENDOR", "VND_STALE", "ACTIVE", false)
            )
        )

        // Fire slow request #1
        vm.loadPartnerFinanceOverview(projectId = "PRJ_SLOW", contractType = "SEASONAL")
        assertTrue("Slow request should reach MockWebServer", slowArrivedLatch.await(5, TimeUnit.SECONDS))

        // Fire fast request #2 while #1 is in flight
        vm.loadPartnerFinanceOverview(projectId = "PRJ_FAST", contractType = "OFFICIAL")
        waitUntil {
            !vm.partnerFinanceOverviewLoading.value &&
                vm.partnerFinanceOverview.value?.filters?.projectId == "PRJ_FAST"
        }
        assertEquals("123456", vm.partnerFinanceOverview.value?.summary?.payableMinor)

        // Release slow request #1 and verify it NEVER overwrites fast result #2
        releaseSlowLatch.countDown()
        Thread.sleep(150)
        ShadowLooper.idleMainLooper()

        assertEquals("PRJ_FAST", vm.partnerFinanceOverview.value?.filters?.projectId)
        assertEquals("123456", vm.partnerFinanceOverview.value?.summary?.payableMinor)
        assertFalse(vm.partnerFinanceOverviewLoading.value)
    }

    @Test
    fun viewModel_401OnFinanceCallTriggersFullSessionWipe() {
        val vendorId = "33333333-aaaa-4bbb-8ccc-dddddddddddd"
        val expireTransactions = AtomicBoolean(false)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/auth/me") -> jsonResponse("""{"ok":false,"code":"UNAUTHENTICATED"}""", 401)
                    path.startsWith("/api/auth/login") -> jsonResponse(
                        vendorLoginResponse(vendorId, "Vendor 401 Test", "VND_401")
                    )
                    path.startsWith("/api/partner/finance/transactions") -> {
                        if (expireTransactions.get()) {
                            jsonResponse("""{"ok":false,"code":"UNAUTHENTICATED","message":"Session expired"}""", 401)
                        } else {
                            jsonResponse(sampleTransactionsJson())
                        }
                    }
                    path.startsWith("/api/partner/finance/monthly") -> jsonResponse(sampleMonthlyJson(vendorId))
                    path.startsWith("/api/partner/finance") -> jsonResponse(sampleOverviewJson(vendorId))
                    else -> jsonResponse("""{"ok":true}""")
                }
            }
        }

        val vm = createViewModel()
        waitUntil { !vm.sessionBootstrapping.value }
        vm.seedLegacyPartnerActorForTest(
            AppActor(
                appUserId = vendorId,
                displayName = "Vendor 401 Test",
                capabilities = emptyList(),
                scopes = emptyList(),
                selfRecruiterSuggestion = null,
                partnerAccount = PartnerAccount("VENDOR", "VND_401", "ACTIVE", false)
            )
        )

        vm.loadPartnerFinanceOverview()
        vm.loadPartnerFinanceTransactions()
        vm.loadPartnerFinanceMonthly("2026-11")
        waitUntil {
            vm.partnerFinanceOverview.value != null &&
                vm.partnerFinanceTransactions.value != null &&
                vm.partnerFinanceMonthly.value != null &&
                !vm.partnerFinanceOverviewLoading.value &&
                !vm.partnerFinanceTransactionsLoading.value &&
                !vm.partnerFinanceMonthlyLoading.value
        }
        assertTrue(vm.partnerFinanceAvailableProjects.value.isNotEmpty())

        // Trigger 401 on transactions
        expireTransactions.set(true)
        vm.loadPartnerFinanceTransactions(page = 2)

        waitUntil { vm.currentActor.value == null && !vm.partnerFinanceTransactionsLoading.value }
        assertNull(vm.currentActor.value)
        assertNull(vm.partnerFinanceOverview.value)
        assertTrue(vm.partnerFinanceAvailableProjects.value.isEmpty())
        assertNull(vm.partnerFinanceTransactions.value)
        assertNull(vm.partnerFinanceMonthly.value)
        assertNull(vm.partnerFinanceOverviewError.value)
        assertNull(vm.partnerFinanceTransactionsError.value)
        assertNull(vm.partnerFinanceMonthlyError.value)
        assertFalse(vm.partnerFinanceOverviewLoading.value)
        assertFalse(vm.partnerFinanceTransactionsLoading.value)
        assertFalse(vm.partnerFinanceMonthlyLoading.value)
    }

    @Test
    fun viewModel_logoutAndVendorSwitchCompletelyWipesPreviousVendorFinanceState() {
        val vendorAId = "44444444-aaaa-4bbb-8ccc-dddddddddddd"
        val vendorBId = "55555555-aaaa-4bbb-8ccc-dddddddddddd"
        val activeVendor = AtomicReference("A")

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                val current = activeVendor.get()
                return when {
                    path.startsWith("/api/auth/me") -> jsonResponse("""{"ok":false,"code":"UNAUTHENTICATED"}""", 401)
                    path.startsWith("/api/auth/logout") -> jsonResponse("""{"ok":true}""")
                    path.startsWith("/api/auth/login") -> {
                        if (current == "A") {
                            jsonResponse(vendorLoginResponse(vendorAId, "Vendor A", "VND_A"))
                        } else {
                            jsonResponse(vendorLoginResponse(vendorBId, "Vendor B", "VND_B"))
                        }
                    }
                    path.startsWith("/api/partner/finance/transactions") -> jsonResponse(sampleTransactionsJson())
                    path.startsWith("/api/partner/finance/monthly") -> jsonResponse(
                        if (current == "A") sampleMonthlyJson(vendorAId, "Vendor A")
                        else sampleMonthlyJson(vendorBId, "Vendor B")
                    )
                    path.startsWith("/api/partner/finance") -> jsonResponse(
                        if (current == "A") {
                            sampleOverviewJson(vendorAId, "Vendor A", payableMinor = "777000000")
                        } else {
                            sampleOverviewJson(vendorBId, "Vendor B", payableMinor = "111000")
                        }
                    )
                    else -> jsonResponse("""{"ok":true}""")
                }
            }
        }

        val vm = createViewModel()
        waitUntil { !vm.sessionBootstrapping.value }
        val vendorAActor = AppActor(
            appUserId = vendorAId,
            displayName = "Vendor A",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            partnerAccount = PartnerAccount("VENDOR", "VND_A", "ACTIVE", false)
        )
        val vendorBActor = AppActor(
            appUserId = vendorBId,
            displayName = "Vendor B",
            capabilities = emptyList(),
            scopes = emptyList(),
            selfRecruiterSuggestion = null,
            partnerAccount = PartnerAccount("VENDOR", "VND_B", "ACTIVE", false)
        )
        vm.seedLegacyPartnerActorForTest(vendorAActor)

        vm.loadPartnerFinanceOverview()
        vm.loadPartnerFinanceTransactions()
        vm.loadPartnerFinanceMonthly("2026-11")
        waitUntil {
            vm.partnerFinanceOverview.value?.vendor?.vendorId == vendorAId &&
                vm.partnerFinanceTransactions.value != null &&
                vm.partnerFinanceMonthly.value?.vendor?.vendorId == vendorAId
        }
        assertEquals("777000000", vm.partnerFinanceOverview.value?.summary?.payableMinor)
        assertTrue(vm.partnerFinanceAvailableProjects.value.isNotEmpty())

        // Logout must immediately wipe Vendor A finance state
        vm.logout()
        waitUntil { vm.currentActor.value == null && !vm.partnerFinanceTransactionsLoading.value }
        assertNull(vm.partnerFinanceOverview.value)
        assertTrue(vm.partnerFinanceAvailableProjects.value.isEmpty())
        assertNull(vm.partnerFinanceTransactions.value)
        assertNull(vm.partnerFinanceMonthly.value)

        // Switch to Vendor B -> must start completely clean, zero Vendor A leakage
        activeVendor.set("B")
        vm.seedLegacyPartnerActorForTest(vendorBActor)
        assertNull(vm.partnerFinanceOverview.value)
        assertTrue(vm.partnerFinanceAvailableProjects.value.isEmpty())
        assertNull(vm.partnerFinanceTransactions.value)
        assertNull(vm.partnerFinanceMonthly.value)

        // Load Vendor B finance -> sees only Vendor B figures
        vm.loadPartnerFinanceOverview()
        waitUntil { vm.partnerFinanceOverview.value?.vendor?.vendorId == vendorBId }
        assertEquals("111000", vm.partnerFinanceOverview.value?.summary?.payableMinor)

        // Direct switch back to Vendor A (without explicit logout) must also wipe Vendor B state
        activeVendor.set("A")
        vm.seedLegacyPartnerActorForTest(vendorAActor)
        assertNull(vm.partnerFinanceOverview.value)
        assertTrue(vm.partnerFinanceAvailableProjects.value.isEmpty())
        assertNull(vm.partnerFinanceTransactions.value)
        assertNull(vm.partnerFinanceMonthly.value)
    }

    @Test
    fun viewModel_nonVendorActorsIssueZeroFinanceHttpRequests() {
        val recordedPaths = CopyOnWriteArrayList<String>()
        val loginRole = AtomicReference("CTV")
        val ctvId = "66666666-aaaa-4bbb-8ccc-dddddddddddd"
        val hrpId = "77777777-aaaa-4bbb-8ccc-dddddddddddd"

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                recordedPaths.add(path)
                return when {
                    path.startsWith("/api/auth/me") -> jsonResponse("""{"ok":false,"code":"UNAUTHENTICATED"}""", 401)
                    path.startsWith("/api/auth/logout") -> jsonResponse("""{"ok":true}""")
                    path.startsWith("/api/auth/login") -> {
                        if (loginRole.get() == "CTV") {
                            jsonResponse(collaboratorLoginResponse(ctvId))
                        } else {
                            jsonResponse(hrpEmployeeLoginResponse(hrpId))
                        }
                    }
                    else -> jsonResponse("""{"ok":true}""")
                }
            }
        }

        val vm = createViewModel()
        waitUntil { !vm.sessionBootstrapping.value }

        // 1. Unauthenticated guest -> 0 calls to /api/partner/finance*
        assertNull(vm.currentActor.value)
        vm.loadPartnerFinanceOverview()
        vm.loadPartnerFinanceTransactions()
        vm.loadPartnerFinanceMonthly("2026-11")
        Thread.sleep(100)
        ShadowLooper.idleMainLooper()
        assertTrue(
            "Guest must make 0 calls to /api/partner/finance*, got=$recordedPaths",
            recordedPaths.none { it.startsWith("/api/partner/finance") }
        )

        // 2. Collaborator (CTV) -> 0 calls to /api/partner/finance*
        loginRole.set("CTV")
        vm.seedLegacyPartnerActorForTest(
            AppActor(
                appUserId = ctvId,
                displayName = "CTV Minh Anh",
                capabilities = emptyList(),
                scopes = emptyList(),
                selfRecruiterSuggestion = null,
                partnerAccount = PartnerAccount("COLLABORATOR", "CTV_009", "ACTIVE", false)
            )
        )
        assertTrue(vm.currentActor.value?.isCollaborator == true)
        assertFalse(vm.currentActor.value?.isVendor == true)

        vm.loadPartnerFinanceOverview()
        vm.loadPartnerFinanceTransactions()
        vm.loadPartnerFinanceMonthly("2026-11")
        Thread.sleep(100)
        ShadowLooper.idleMainLooper()
        assertTrue(
            "CTV must make 0 calls to /api/partner/finance*, got=$recordedPaths",
            recordedPaths.none { it.startsWith("/api/partner/finance") }
        )

        // 3. Internal HRP employee -> 0 calls to /api/partner/finance*
        loginRole.set("HRP")
        vm.login("nv@hrpartner.vn", "Secret#123", rememberAccount = false, loginMode = null)
        waitUntil { !vm.loginBusy.value && vm.currentActor.value?.appUserId == hrpId }
        assertFalse(vm.currentActor.value?.isPartner == true)

        vm.loadPartnerFinanceOverview()
        vm.loadPartnerFinanceTransactions()
        vm.loadPartnerFinanceMonthly("2026-11")
        Thread.sleep(100)
        ShadowLooper.idleMainLooper()
        assertTrue(
            "HRP employee must make 0 calls to /api/partner/finance*, got=$recordedPaths",
            recordedPaths.none { it.startsWith("/api/partner/finance") }
        )
    }
}
