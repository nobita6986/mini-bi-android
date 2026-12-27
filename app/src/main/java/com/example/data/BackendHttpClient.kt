package com.example.data

import android.content.Context
import coil.ImageLoader
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.util.Locale
import java.util.concurrent.TimeUnit

fun BackendApiException.isEndpointUnavailable404(): Boolean {
    if (statusCode != 404) return false
    val normalized = backendCode?.trim()?.uppercase(Locale.ROOT)
    return normalized.isNullOrEmpty() || normalized == "NOT_FOUND"
}

class BackendHttpClient(
    val cookieJar: CookieJar,
    private val baseUrlProvider: suspend () -> String,
    private val allowCleartextHttp: Boolean,
    private val onUnauthorizedResponse: (suspend () -> Unit)? = null
) {

    companion object {
        private val MUTATION_METHODS = setOf("POST", "PUT", "PATCH", "DELETE")
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        const val APP_ID_HEADER_VALUE = "vn.hrpartner.bi"

        private data class BiRequestOriginTag(val origin: String)

        private val DIRECT_ENTRY_CODE_MESSAGES = mapOf(
            "WORKER_ACTIVE_EPISODE_EXISTS" to "CCCD đã có hồ sơ làm việc đang hoạt động. Hãy kết thúc hồ sơ cũ trước khi tạo đợt làm việc mới.",
            "WORKER_EPISODE_REOPEN_FORBIDDEN" to "Không thể mở lại hồ sơ đã kết thúc. Hãy tạo một đợt làm việc mới.",
            "DUPLICATE_CCCD_CONFIRMATION_REQUIRED" to "Phát hiện CCCD đã tồn tại trên hệ thống. Vui lòng kiểm tra và xác nhận gửi chính thức.",
            "PORTRAIT_PROMOTION_PENDING" to "Tệp đính kèm đang được máy chủ đồng bộ hoàn tất. Hãy bấm Lưu lại một lần nữa (không tạo trùng hồ sơ).",
            "NATIONAL_ID_DUPLICATE" to "Số CCCD/CMND bị trùng trong cùng nhóm dòng nhập.",
            "NATIONAL_ID_INVALID" to "Số CCCD/CMND phải gồm đúng 9 hoặc 12 chữ số.",
            "RECRUITER_MEMBERSHIP_INVALID" to "Người tuyển chưa có nhóm/nguồn tuyển hợp lệ cho ngày bắt đầu làm việc.",
            "PROJECT_NOT_ACTIVE" to "Dự án đã chọn không còn hoạt động trong danh mục máy chủ.",
            "RECRUITER_NOT_ACTIVE" to "Người tuyển đã chọn không còn hoạt động trong danh mục máy chủ.",
            "BANK_NOT_ACTIVE" to "Ngân hàng đã chọn không còn hoạt động trong danh mục máy chủ.",
            "OFF_REQUIRES_DATE_AND_REASON" to "Trạng thái Đã nghỉ bắt buộc có ngày nghỉ và lý do nghỉ việc.",
            "GENDER_VOCABULARY_INVALID" to "Giới tính không thuộc danh mục cho phép.",
            "BATCH_INVALID" to "Máy chủ từ chối dữ liệu hồ sơ. Vui lòng kiểm tra lại các trường bắt buộc và danh mục.",
            // Attendance check-in & time-anchor business codes -> clear Vietnamese + retry prompt
            "PHOTO_INVALID" to "Ảnh chụp từ camera chưa đúng chuẩn hệ thống. Vui lòng bấm Chấm công để chụp lại ảnh và thử lại.",
            "PHOTO_HASH_MISMATCH" to "Ảnh chấm công bị lỗi dữ liệu khi gửi qua mạng. Vui lòng chụp lại ảnh và bấm chấm công thử lại.",
            "BODY_TOO_LARGE" to "Ảnh chấm công có dung lượng quá lớn. Vui lòng chụp lại ảnh và bấm chấm công thử lại.",
            "CAPTURED_AT_FUTURE" to "Giờ ghi nhận trên máy đang nhanh hơn giờ máy chủ. Vui lòng bấm làm mới giờ chuẩn rồi chấm công thử lại.",
            "CAPTURED_AT_INVALID" to "Thời điểm chụp ảnh chưa hợp lệ. Vui lòng chụp lại ảnh và bấm chấm công thử lại.",
            "ATTENDANCE_TIME_TOKEN_INVALID" to "Mốc giờ chuẩn cần được làm mới. Vui lòng bấm làm mới giờ chuẩn phía trên rồi chấm công thử lại.",
            "ATTENDANCE_TIME_TOKEN_EXPIRED" to "Mốc giờ chuẩn đã hết hạn. Vui lòng bấm làm mới giờ chuẩn phía trên rồi chấm công thử lại.",
            "ATTENDANCE_TIME_TOKEN_ACTOR_MISMATCH" to "Phiên giờ chuẩn không khớp tài khoản hiện tại. Vui lòng bấm làm mới giờ chuẩn rồi chấm công thử lại.",
            "ATTENDANCE_TIME_ELAPSED_INVALID" to "Ảnh chụp đã để chờ quá 24 giờ chưa gửi. Vui lòng chụp ảnh mới và bấm chấm công thử lại.",
            "ATTENDANCE_TIME_MISMATCH" to "Đồng hồ thiết bị lệch so với giờ chuẩn máy chủ. Vui lòng bấm làm mới giờ chuẩn rồi chấm công thử lại.",
            "ATTENDANCE_SYNC_WINDOW_EXPIRED" to "Lượt chấm công ngoại tuyến này đã quá hạn 7 ngày đồng bộ. Vui lòng chấm công lượt mới và thử lại.",
            "GPS_COORDINATES_INVALID" to "Tín hiệu vị trí GPS chưa ổn định. Vui lòng bấm làm mới GPS rồi chấm công thử lại.",
            "GPS_ACCURACY_INVALID" to "Độ chính xác GPS chưa đạt yêu cầu. Vui lòng bấm làm mới GPS ở nơi thoáng sóng rồi thử lại.",
            "IDEMPOTENCY_KEY_INVALID" to "Khóa chống gửi trùng (Idempotency-Key) không hợp lệ. Vui lòng thử lại thao tác.",
            "IDEMPOTENCY_CONFLICT" to "Yêu cầu trùng khóa gửi nhưng nội dung đã thay đổi. Vui lòng kiểm tra lại dữ liệu và thử lại.",
            "CONTENT_TYPE_INVALID" to "Định dạng dữ liệu gửi lên không hợp lệ. Vui lòng thử lại.",
            "ATTENDANCE_REQUEST_INVALID" to "Dữ liệu chấm công gửi lên chưa đầy đủ. Vui lòng chụp lại ảnh, kiểm tra GPS và thử lại.",
            "ATTENDANCE_CONFIG_REQUIRED" to "Hệ thống chấm công trên máy chủ đang bảo trì cấu hình. Vui lòng thử lại sau ít phút.",
            "ATTENDANCE_UNAVAILABLE" to "Hệ thống chấm công đang bận tạm thời. Vui lòng thử lại sau ít phút.",
            "ACTOR_NOT_AVAILABLE" to "Tài khoản hiện không khả dụng hoặc không có quyền thực hiện chức năng này. Vui lòng đăng nhập lại hoặc liên hệ quản trị viên.",
            // Worker Identity Phase 4 business codes
            "WORKER_IDENTITY_REVIEW_REQUIRED" to "Số CCCD này đang cần đối soát định danh trước khi tiếp tục. Vui lòng liên hệ Quản trị viên/Vận hành để xử lý.",
            "WORKER_DUPLICATE_EPISODE" to "Người lao động đã có đợt làm việc trùng dự án và ngày bắt đầu. Vui lòng kiểm tra lại hồ sơ hiện có.",
            "WORKER_CCCD_IMMUTABLE_IN_INTAKE" to "Không được sửa số CCCD trong luồng cấp mới. Vui lòng dùng Chỉnh sửa đặc quyền (có lý do) nếu cần đổi CCCD.",
            "WORKER_CCCD_LOCKED_BY_ACCOUNT" to "Số CCCD đã được khóa gắn với tài khoản người lao động nên không thể thay đổi.",
            "WORKER_IDENTITY_DUPLICATE_CCCD" to "Số CCCD mới đã thuộc về một hồ sơ người lao động khác trên hệ thống.",
            "WORKER_PROFILE_MULTI_EPISODE_EDIT_DENIED" to "Hồ sơ này có nhiều đợt làm việc — tài khoản của bạn không có quyền sửa thông tin định danh gốc.",
            "WORKER_EDIT_REASON_REQUIRED" to "Vui lòng nhập lý do khi khôi phục hoặc chỉnh sửa trạng thái nghỉ việc.",
            "WORKER_CLOSED_EPISODE_OVERLAP" to "Khoảng thời gian làm việc bị trùng với một đợt đã nghỉ việc trước đó của người lao động.",
            "LOAN_ZERO_KPI_RECRUITER_LOCKED" to "Đợt điều động tăng cường không tính KPI (0 công) phải giữ nguyên người tuyển, nhóm và nguồn tuyển của hồ sơ dự án chính.",
            "BORROWED_HOLDER_NAME_REQUIRED" to "Vui lòng nhập họ tên người cho mượn CCCD.",
            "BORROWED_HOLDER_CCCD_INVALID" to "Số CCCD người cho mượn phải gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu).",
            "INTAKE_PENDING_CANNOT_OFFBOARD" to "Hồ sơ đang chờ xác nhận tiếp nhận nên chưa thể chuyển sang trạng thái Đã nghỉ việc.",
            "WORKER_EXPORT_ROW_LIMIT_EXCEEDED" to "Số lượng hồ sơ vượt quá giới hạn xuất dữ liệu (tối đa 10.000 dòng). Vui lòng thu hẹp bộ lọc rồi thử lại.",
            "RECRUITMENT_POST_ACTOR_PHONE_REQUIRED" to "Bạn cần cập nhật Số điện thoại trong Hồ sơ cá nhân trước khi đăng tin tuyển dụng.",
            "WORKER_PHONE_INVALID" to "Số điện thoại không hợp lệ (không được chứa ký tự che *).",
            "ASSIGNMENT_KIND_INVALID" to "Hình thức điều động không hợp lệ hoặc tính năng điều động tăng cường đang tạm ẩn.",
            "LOAN_HOME_ENTRY_INVALID" to "Hồ sơ dự án chính cho đợt tăng cường không hợp lệ.",
            "LOAN_INTERNAL_HRP_ONLY" to "Tăng cường tạm thời chỉ áp dụng cho lao động nội bộ HRP.",
            "LOAN_REQUIRES_ACTIVE_STATUS" to "Tăng cường tạm thời yêu cầu trạng thái đang làm việc (ON).",
            "LOAN_HOME_ENTRY_REQUIRED" to "NLĐ chưa có đợt làm việc chính đang hoạt động để tăng cường.",
            "LOAN_HOME_ENTRY_NOT_ACTIVE" to "Đợt làm việc tại dự án chính không còn đang hoạt động.",
            "LOAN_HOME_ENTRY_AMBIGUOUS" to "NLĐ đang làm việc ở nhiều dự án chính — vui lòng chọn đúng dự án chính.",
            "LOAN_ALREADY_ACTIVE_AT_PROJECT" to "NLĐ đang có đợt làm việc hoạt động tại dự án này.",
            "LOAN_TARGET_ENTRY_INVALID" to "Mã hồ sơ tăng cường không hợp lệ.",
            "LOAN_DECISION_INVALID" to "Quyết định duyệt tăng cường không hợp lệ.",
            "LOAN_NOTE_INVALID" to "Ghi chú duyệt tăng cường không hợp lệ (tối đa 1000 ký tự).",
            "LOAN_APPROVAL_DENIED" to "Bạn không có quyền duyệt đề nghị tăng cường của dự án chính này.",
            "LOAN_TARGET_NOT_FOUND" to "Không tìm thấy đề nghị tăng cường tạm thời.",
            "LOAN_ALREADY_CONFIRMED" to "Đề nghị tăng cường này đã được xác nhận trước đó.",
            "LOAN_ALREADY_REJECTED" to "Đề nghị tăng cường này đã bị từ chối trước đó.",
            "AUTH_LOGIN_MODE_MISMATCH" to "Ứng dụng HRP BI chỉ hỗ trợ tài khoản nhân sự nội bộ HRP. Tài khoản Đối tác (Vendor/CTV) không còn đăng nhập được tại đây.",
            "WORKER_PRIVILEGED_EDIT_DENIED" to "Bạn không có quyền chỉnh sửa đặc quyền hồ sơ định danh người lao động này.",
            "WORKER_PROFILE_ACCESS_DENIED" to "Hồ sơ gốc này thuộc dự án khác nên bạn chưa thể xem chi tiết hoặc chỉnh sửa thông tin cá nhân tại bước này. Hãy gắn người lao động vào dự án trước rồi cập nhật sau nếu cần.",
            "WORKER_IDENTITY_ACCESS_DENIED" to "Bạn không có quyền tìm kiếm định danh người lao động.",
            "WORKER_IDENTITY_INTAKE_DENIED" to "Bạn không có quyền tạo mới hoặc cập nhật hồ sơ định danh trong luồng nhập liệu.",
            "WORKER_NATIONAL_ID_INVALID" to "Số CCCD bắt buộc gồm đúng 12 chữ số hợp lệ (giữ nguyên số 0 ở đầu, không dùng 000000000000).",
            "WORKER_DISPLAY_NAME_INVALID" to "Họ và tên người lao động là bắt buộc và không được chứa ký tự không hợp lệ.",
            "WORKER_GENDER_INVALID" to "Giới tính không hợp lệ (chỉ chấp nhận Nam, Nữ hoặc Khác).",
            "WORKER_DATE_OF_BIRTH_INVALID" to "Ngày sinh không hợp lệ (vui lòng nhập đúng DD/MM/YYYY).",
            "WORKER_NATIONAL_ID_ISSUED_AT_INVALID" to "Ngày cấp CCCD không hợp lệ (vui lòng nhập đúng DD/MM/YYYY).",
            "WORKER_PROFILE_PAYLOAD_INVALID" to "Dữ liệu hồ sơ định danh gửi lên không hợp lệ. Vui lòng kiểm tra lại.",
            "WORKER_PROFILE_NOT_FOUND" to "Không tìm thấy hồ sơ định danh người lao động trên máy chủ.",
            "WORKER_PROFILE_ID_REQUIRED" to "Thiếu mã định danh hồ sơ người lao động.",
            "WORKER_DIRECTORY_DENIED" to "Bạn không có quyền truy cập hồ sơ hoặc dự án này.",
            "WORKER_SEARCH_QUERY_INVALID" to "Từ khóa tìm kiếm người lao động không hợp lệ.",
            "WORKER_SEARCH_PAGE_INVALID" to "Tham số phân trang tìm kiếm không hợp lệ.",
            "ATTACH_PAYLOAD_INVALID" to "Dữ liệu gắn dự án không hợp lệ. Vui lòng kiểm tra Dự án, Ngày bắt đầu, Người tuyển và Ngân hàng.",
            "COLLABORATOR_REQUIRED" to "Khi chọn nguồn CTV, bắt buộc phải chọn Cộng tác viên hợp lệ.",
            "PROJECT_SCOPE_DENIED" to "Bạn không có quyền nhập liệu cho dự án đã chọn.",
            "VERSION_REQUIRED" to "Thiếu phiên bản đối chiếu (expected_version) khi cập nhật hồ sơ.",
            "WORKER_NOTIFICATION_QUERY_INVALID" to "Tham số tải thông báo chuyển dự án không hợp lệ.",
            "WORKER_NOTIFICATION_PAYLOAD_INVALID" to "Dữ liệu đánh dấu đã đọc thông báo không hợp lệ.",
            "WORKER_REVIEW_HOLD_ACCESS_DENIED" to "Bạn không có quyền xử lý hàng đợi đối soát định danh.",
            "CLIENT_AUTHORITY_FIELD_FORBIDDEN" to "Yêu cầu chứa trường phân quyền không được phép gửi từ thiết bị.",
            // Work report business codes
            "WORK_REPORT_DEADLINE_PASSED" to "Đã quá hạn nộp báo cáo.",
            "WORK_REPORT_VERSION_CONFLICT" to "Dữ liệu báo cáo đã thay đổi trên máy chủ (xung đột phiên bản). Vui lòng tải lại và thử lại.",
            // Privileged edit & document upload business codes
            "PRIVILEGED_EDIT_CONFLICT" to "Dữ liệu bị trùng (ví dụ mã đợt làm việc đã tồn tại). Vui lòng kiểm tra lại.",
            "PRIVILEGED_EDIT_STATE_LOCKED" to "Trạng thái hồ sơ hiện tại không cho phép chỉnh sửa trực tiếp.",
            "PRIVILEGED_EDIT_DENIED" to "Bạn không còn quyền sửa trực tiếp hồ sơ này.",
            "PRIVILEGED_EDIT_INVALID" to "Dữ liệu chỉnh sửa không hợp lệ (kiểm tra định dạng mã đợt, ngày làm việc, CCCD, danh mục đang hoạt động hoặc trạng thái làm việc).",
            "VERSION_CONFLICT" to "Dữ liệu đã thay đổi ở nơi khác. Vui lòng tải lại trước khi tiếp tục.",
            "DOCUMENT_VERSION_CONFLICT" to "Hồ sơ vừa được cập nhật ở nơi khác (lệch phiên bản). Vui lòng bấm Thử lại tệp này.",
            "DOCUMENT_DENIED" to "Tài khoản không còn quyền tải tài liệu này.",
            // BoD/Admin episode deletion business codes (Migration #388)
            "EPISODE_HAS_SALARY_ADVANCES" to "Không thể xóa đợt làm việc đã phát sinh yêu cầu ứng lương.",
            "EPISODE_HAS_ACTIVE_LOAN" to "Không thể xóa đợt làm việc đang có điều động tăng cường hoạt động.",
            "EPISODE_HAS_PAYROLL_RECORDS" to "Không thể xóa đợt làm việc đã phát sinh dữ liệu chấm công hoặc bảng lương.",
            "EPISODE_DELETE_REASON_INVALID" to "Vui lòng nhập lý do xóa đợt làm việc từ 3 đến 500 ký tự.",
            "EPISODE_DELETE_FORBIDDEN" to "Bạn không có quyền xóa đợt làm việc này.",
            "EPISODE_ALREADY_DELETED" to "Đợt làm việc này đã được xóa trước đó.",
            "EPISODE_VERSION_CONFLICT" to "Dữ liệu đợt làm việc vừa thay đổi. Hệ thống đã tải lại phiên bản mới nhất.",
            "EPISODE_NOT_FOUND" to "Không tìm thấy đợt làm việc cần xóa trên máy chủ.",
            "EPISODE_NOT_SUBMITTED" to "Chỉ có thể xóa đợt làm việc đã gửi chính thức (SUBMITTED).",
            "EPISODE_DELETE_INVALID_INPUT" to "Dữ liệu yêu cầu xóa đợt làm việc không hợp lệ.",
            "EPISODE_DELETE_UNAVAILABLE" to "Chức năng xóa đợt làm việc tạm thời gián đoạn. Vui lòng thử lại sau."
        )

        // Note: NEVER add "MAINTENANCE_MODE" here — 503 MAINTENANCE_MODE passes through server `message` verbatim.
        internal val HOME_PROFILE_CRM_CODE_MESSAGES = mapOf(
            // HomeErrorCode
            "DISALLOWED_AUTHORITY_HEADER" to "Yêu cầu chứa tiêu đề phân quyền không được phép gửi từ thiết bị.",
            "INVALID_QUERY" to "Tham số lọc không hợp lệ.",
            "EXTERNAL_ACCOUNT_FORBIDDEN" to "Tài khoản cổng ngoài không sử dụng không gian làm việc nội bộ.",
            "HOME_FORBIDDEN" to "Bạn chưa được cấp quyền truy cập không gian làm việc này.",
            "HOME_UNAVAILABLE" to "Dữ liệu tổng hợp tạm thời gián đoạn. Vui lòng thử lại sau ít giây.",
            // HrpProfileErrorCode
            "PERSON_NOT_FOUND" to "Không tìm thấy hồ sơ nhân sự cá nhân.",
            "HRP_PROFILE_VALIDATION_ERROR" to "Tham số truy vấn hồ sơ nhân sự không hợp lệ.",
            "ORG_VALIDATION_ERROR" to "Dữ liệu tổ chức nhân sự không hợp lệ.",
            "HRP_PROFILE_UNAVAILABLE" to "Dịch vụ hồ sơ nhân sự tạm thời gián đoạn. Vui lòng thử lại sau.",
            // CrmErrorCode
            "CSRF_ORIGIN_MISMATCH" to "Yêu cầu bị từ chối do khác nguồn gốc (CSRF).",
            "CRM_FORBIDDEN" to "Bạn không có quyền thao tác trên hồ sơ này.",
            "CRM_SELF_CLAIM_DISABLED" to "Chính sách hiện tại đang tắt tự nhận việc từ Kho Lead chung.",
            "CRM_SELF_RECLAIM_FORBIDDEN" to "Bạn vừa trả hoặc bị thu hồi hồ sơ này về Kho chung nên không thể tự nhận lại. Vui lòng để nhân viên khác chăm sóc hoặc nhờ Quản lý phân công.",
            "CRM_CONVERSATION_MESSAGE_IMMUTABLE" to "Tin nhắn đã ghi nhận không thể chỉnh sửa hoặc xóa.",
            "INVALID_JSON" to "Dữ liệu gửi lên không đúng định dạng JSON.",
            "CRM_VALIDATION_ERROR" to "Dữ liệu nhập chưa đúng định dạng.",
            "SYSTEM_TAG_CODE_IMMUTABLE" to "Không thể thay đổi mã code của Tag mặc định hệ thống.",
            "WORKER_CCCD_12_INVALID" to "Số CCCD phải gồm đúng 12 chữ số.",
            "CRM_TARGET_USER_INVALID" to "Nhân viên phụ trách được chọn không hợp lệ hoặc đang bị vô hiệu hóa.",
            "CRM_WINDOW_EXPIRED" to "Đã hết cửa sổ chat tự do (7 ngày). Vui lòng gửi lời mời ZNS để mở lại hội thoại.",
            "ZNS_TEMPLATE_NOT_CONFIGURED" to "Kênh Zalo OA chưa cấu hình Mã mẫu ZNS mời tư vấn.",
            "ZNS_PHONE_NOT_AVAILABLE" to "Hồ sơ chưa có số điện thoại hợp lệ để gửi lời mời ZNS.",
            "CRM_NOT_FOUND" to "Không tìm thấy dữ liệu CRM yêu cầu.",
            "CARE_CYCLE_NOT_FOUND" to "Không tìm thấy chu kỳ chăm sóc.",
            "CONVERSION_NOT_FOUND" to "Không tìm thấy bản ghi chuyển đổi.",
            "APPOINTMENT_NOT_FOUND" to "Không tìm thấy lịch hẹn.",
            "PRESET_NOT_FOUND" to "Không tìm thấy bộ lọc đã lưu.",
            "CAMPAIGN_NOT_FOUND" to "Không tìm thấy dữ liệu nguồn.",
            "TAG_NOT_FOUND" to "Không tìm thấy tag.",
            "WORKER_NOT_FOUND" to "Không tìm thấy hồ sơ người lao động.",
            "ENTRY_NOT_FOUND" to "Không tìm thấy hồ sơ QLDA.",
            "DISPUTE_NOT_FOUND" to "Không tìm thấy yêu cầu khiếu nại ghi công.",
            "CHANNEL_ACCOUNT_NOT_FOUND" to "Không tìm thấy kênh kết nối Zalo OA / Fanpage.",
            "CONVERSATION_NOT_FOUND" to "Không tìm thấy hội thoại.",
            "CONTACT_NOT_FOUND" to "Không tìm thấy thông tin liên hệ khách hàng.",
            "CRM_CONFLICT" to "Xung đột dữ liệu CRM. Vui lòng tải lại và thử lại.",
            "CAMPAIGN_CODE_CONFLICT" to "Mã nguồn đã tồn tại.",
            "TAG_CODE_CONFLICT" to "Mã Tag đã tồn tại.",
            "CYCLE_ALREADY_CLOSED" to "Chu kỳ chăm sóc này đã đóng.",
            "CYCLE_MUST_BE_ASSIGNED" to "Vui lòng được giao phụ trách hồ sơ trước khi thực hiện thao tác này.",
            "CONVERSION_NOT_PENDING_RECONCILE" to "Ghi công này không còn ở trạng thái Chờ đối soát.",
            "ENTRY_ALREADY_CONFIRMED" to "Hồ sơ QLDA này đã được xác nhận ghi công trước đó.",
            "ENTRY_NOT_ELIGIBLE" to "Hồ sơ QLDA không đủ điều kiện (chưa gửi hoặc đã hủy).",
            "DISPUTE_ALREADY_OPEN" to "Bạn đã có một khiếu nại đang chờ duyệt cho hồ sơ này.",
            "DISPUTE_NOT_OPEN" to "Khiếu nại này đã được xử lý trước đó.",
            "CONTACT_ALREADY_LINKED_TO_OTHER_WORKER" to "Khách hàng này đã gắn với một hồ sơ NLĐ khác.",
            "WORKER_ALREADY_LINKED_TO_OTHER_CONTACT" to "Hồ sơ NLĐ này đã gắn với một khách hàng CRM khác.",
            "CHANNEL_ACCOUNT_CONFLICT" to "Kênh này đã tồn tại.",
            "CONVERSATION_ALREADY_CLAIMED" to "Hội thoại này vừa được nhân sự khác nhận xử lý.",
            "CONVERSATION_ALREADY_ASSIGNED" to "Hội thoại này đã được giao cho nhân sự khác.",
            "CHANNEL_INACTIVE" to "Kênh Zalo OA / Fanpage này đang bị tạm dừng.",
            "PAYLOAD_TOO_LARGE" to "Dữ liệu gửi lên vượt quá giới hạn 32 KB.",
            "CRM_UNAVAILABLE" to "Dịch vụ CRM tạm thời gián đoạn. Vui lòng thử lại.",
            "ZALO_CS_SEND_FAILED" to "Zalo OA từ chối tin nhắn. Vui lòng kiểm tra cửa sổ chat hoặc token.",
            "ZALO_ZNS_SEND_FAILED" to "Gửi thẻ ZNS qua Zalo OA thất bại. Vui lòng kiểm tra mẫu ZNS hoặc SĐT.",
            "FACEBOOK_SEND_FAILED" to "Facebook Messenger từ chối tin nhắn. Vui lòng kiểm tra cửa sổ chat hoặc Page Token.",
            "CHANNEL_TRANSPORT_ERROR" to "Không kết nối được tới máy chủ Zalo OA / Facebook.",
            "CHANNEL_SEND_FAILED" to "Gửi tin nhắn qua kênh thất bại. Vui lòng thử lại.",
            "CHANNEL_TOKEN_MISSING" to "Kênh chưa được cấu hình Access Token.",
            "CRM_TOKEN_CRYPTO_NOT_CONFIGURED" to "Máy chủ chưa cấu hình khóa mã hóa token kênh.",
            "CRM_TOKEN_DECRYPT_FAILED" to "Không giải mã được token kênh. Vui lòng liên hệ Quản trị viên.",
            // CRM PR #99 & PR #104 forward-compat codes
            "TARGET_PROJECT_REQUIRED" to "Vui lòng chọn dự án bàn giao vào làm trước khi gửi.",
            "HANDOFF_NOT_PENDING" to "Yêu cầu bàn giao này đã được xử lý trước đó.",
            "MISMATCH_NOT_PENDING" to "Kết quả tiếp nhận này đã được xác nhận hoặc đối soát trước đó.",
            "DISPUTE_OPEN_CANNOT_ACKNOWLEDGE" to "Hồ sơ đang có khiếu nại ghi công chờ duyệt nên chưa thể bấm Đồng ý kết quả.",
            "DISPUTE_QLDA_ALREADY_RESPONDED" to "QLDA đã phản hồi khiếu nại ghi công này trước đó.",
            "CRM_ADS_LOCKED" to "Trạng thái nguồn Ads của hồ sơ này đã bị khóa chỉnh sửa.",
            "SELF_REQUESTER_IS_APPROVER" to "Người đề xuất là cấp duyệt bước này"
        )

        internal fun extractErrorCodeAndMessage(bodyStr: String): Pair<String?, String?> {
            val errObj = runCatching { JSONObject(bodyStr) }.getOrNull() ?: return null to null
            val nested = errObj.optJSONObject("error")
            val code = errObj.optString("code").ifBlank { null }
                ?: nested?.optString("code")?.ifBlank { null }
                ?: if (nested == null) errObj.optString("error").ifBlank { null } else null
            val msg = errObj.optString("message").ifBlank { null }
                ?: nested?.optString("message")?.ifBlank { null }
            return code to msg
        }

        fun extractOrigin(httpUrl: HttpUrl): String {
            val defaultPort = HttpUrl.defaultPort(httpUrl.scheme)
            return if (httpUrl.port == defaultPort) {
                "${httpUrl.scheme}://${httpUrl.host}"
            } else {
                "${httpUrl.scheme}://${httpUrl.host}:${httpUrl.port}"
            }
        }

        fun extractOrigin(rawUrl: String): String {
            val parsed = rawUrl.trim().toHttpUrlOrNull() ?: throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = null,
                backendCode = "SERVER_URL_INVALID",
                message = "Địa chỉ máy chủ không hợp lệ."
            )
            return extractOrigin(parsed)
        }

        fun normalizeBaseUrl(rawUrl: String, allowCleartextHttp: Boolean): String {
            val cleaned = rawUrl.trim().trimEnd('/')
            val parsed = cleaned.toHttpUrlOrNull() ?: throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = null,
                backendCode = "SERVER_URL_INVALID",
                message = "Địa chỉ máy chủ không hợp lệ."
            )
            if (parsed.scheme != "https" && parsed.scheme != "http") {
                throw BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = null,
                    backendCode = "SERVER_URL_SCHEME_INVALID",
                    message = "Giao thức máy chủ không hợp lệ."
                )
            }
            if (!allowCleartextHttp && parsed.scheme != "https") {
                throw BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = null,
                    backendCode = "HTTPS_REQUIRED",
                    message = "Bản phát hành chính thức chỉ cho phép kết nối HTTPS bảo mật."
                )
            }
            val origin = extractOrigin(parsed)
            val encodedPath = parsed.encodedPath.trimEnd('/')
            return if (encodedPath.isEmpty() || encodedPath == "/") {
                origin
            } else {
                "$origin$encodedPath"
            }
        }

        fun mapHttpError(
            statusCode: Int,
            backendCode: String?,
            backendMessage: String? = null
        ): BackendApiException {
            val knownBusinessMsg = backendCode?.let {
                DIRECT_ENTRY_CODE_MESSAGES[it]
                    ?: LeaveContract.LEAVE_ERROR_MESSAGES[it]
                    ?: AttendanceExplanationContract.ERROR_MESSAGES[it]
                    ?: SalaryAdvanceContract.ERROR_MESSAGES[it]
                    ?: RecruitmentPostContract.ERROR_MESSAGES[it]
                    ?: HOME_PROFILE_CRM_CODE_MESSAGES[it]
            }
            return when {
                statusCode == 401 -> BackendApiException(
                    kind = BackendFailureKind.UNAUTHENTICATED,
                    statusCode = 401,
                    backendCode = backendCode ?: "AUTH_UNAUTHENTICATED",
                    message = when (backendCode) {
                        "AUTH_INVALID_CREDENTIALS" -> "Sai thông tin đăng nhập. Vui lòng kiểm tra lại tài khoản và mật khẩu."
                        "AUTH_INVALID_CURRENT_PASSWORD" -> "Mật khẩu hiện tại không chính xác. Vui lòng kiểm tra lại."
                        else -> "Phiên đăng nhập không hợp lệ hoặc đã hết hạn."
                    }
                )
                statusCode == 403 -> BackendApiException(
                    kind = BackendFailureKind.FORBIDDEN,
                    statusCode = 403,
                    backendCode = backendCode ?: "FORBIDDEN",
                    message = when (backendCode) {
                        "AUTH_LOGIN_MODE_MISMATCH" -> "Ứng dụng HRP BI chỉ hỗ trợ tài khoản nhân sự nội bộ HRP. Tài khoản Đối tác (Vendor/CTV) không còn đăng nhập được tại đây."
                        "ACCOUNT_NOT_AVAILABLE" -> "Tài khoản không khả dụng hoặc không thuộc phạm vi ứng dụng HRP BI."
                        "CSRF_REJECTED" -> "Yêu cầu bị từ chối do nguồn gửi (Origin) không hợp lệ."
                        else -> knownBusinessMsg
                            ?: backendMessage?.takeIf { it.isNotBlank() }
                            ?: "Tài khoản không khả dụng hoặc không có quyền thực hiện thao tác này."
                    }
                )
                statusCode == 404 -> BackendApiException(
                    kind = BackendFailureKind.NOT_FOUND,
                    statusCode = 404,
                    backendCode = backendCode ?: "NOT_FOUND",
                    message = knownBusinessMsg
                        ?: backendMessage?.takeIf { it.isNotBlank() }
                        ?: "Chức năng hoặc dữ liệu không tồn tại trên máy chủ."
                )
                statusCode == 409 -> BackendApiException(
                    kind = BackendFailureKind.CONFLICT,
                    statusCode = 409,
                    backendCode = backendCode ?: "VERSION_CONFLICT",
                    message = knownBusinessMsg
                        ?: backendMessage?.takeIf { it.isNotBlank() }
                        ?: "Dữ liệu đã thay đổi trên máy chủ (xung đột phiên bản). Vui lòng tải lại và thử lại."
                )
                statusCode == 413 -> BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = 413,
                    backendCode = backendCode ?: "BODY_TOO_LARGE",
                    message = knownBusinessMsg
                        ?: backendMessage?.takeIf { it.isNotBlank() }
                        ?: "Tệp hoặc ảnh gửi lên có dung lượng quá lớn (tối đa 10 MB). Vui lòng chụp lại và thử lại."
                )
                statusCode == 422 -> BackendApiException(
                    kind = BackendFailureKind.VALIDATION,
                    statusCode = 422,
                    backendCode = backendCode ?: "VALIDATION_FAILED",
                    message = when (backendCode) {
                        "AUTH_PASSWORD_TOO_WEAK" -> "Mật khẩu mới chưa đủ độ mạnh hoặc không được phép sử dụng."
                        else -> knownBusinessMsg
                            ?: backendMessage?.takeIf { it.isNotBlank() }
                            ?: "Dữ liệu gửi lên chưa hợp lệ. Vui lòng kiểm tra lại thông tin và thử lại."
                    }
                )
                statusCode == 429 -> BackendApiException(
                    kind = BackendFailureKind.RATE_LIMITED,
                    statusCode = 429,
                    backendCode = backendCode ?: "RATE_LIMITED",
                    message = "Thao tác quá nhanh. Vui lòng thử lại sau ít giây."
                )
                statusCode in 500..599 -> BackendApiException(
                    kind = BackendFailureKind.SERVER_UNAVAILABLE,
                    statusCode = statusCode,
                    backendCode = backendCode ?: "SERVER_UNAVAILABLE",
                    message = knownBusinessMsg
                        ?: backendMessage?.takeIf { it.isNotBlank() }
                        ?: if (backendCode == "MAINTENANCE_MODE") {
                            "Hệ thống đang tạm dừng để bảo trì. Vui lòng thử lại sau."
                        } else {
                            "Máy chủ tạm thời không khả dụng. Vui lòng thử lại sau."
                        }
                )
                else -> BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = statusCode,
                    backendCode = backendCode ?: "REQUEST_INVALID",
                    message = knownBusinessMsg
                        ?: backendMessage?.takeIf { it.isNotBlank() }
                        ?: "Yêu cầu không hợp lệ (${backendCode ?: statusCode})."
                )
            }
        }
    }

    private val securityAndOriginInterceptor = Interceptor { chain ->
        val original = chain.request()
        if (!allowCleartextHttp && original.url.scheme != "https") {
            throw IOException("HTTPS_REQUIRED")
        }
        val origin = extractOrigin(original.url)
        val builder = original.newBuilder()
            .removeHeader("X-Client-Platform")
            .header("X-App-Version", BuildConfig.VERSION_NAME)
            .header("X-App-Build", BuildConfig.VERSION_CODE.toString())
            .header("X-App-Id", APP_ID_HEADER_VALUE)
            .tag(BiRequestOriginTag::class.java, BiRequestOriginTag(origin))

        if (original.method.uppercase() in MUTATION_METHODS) {
            builder.header("Origin", origin)
        }
        chain.proceed(builder.build())
    }

    // Runs per wire hop (including 302 redirects to external R2/S3 hosts) to prevent leaking BI headers or cookies.
    private val crossOriginRedirectGuardInterceptor = Interceptor { chain ->
        val req = chain.request()
        if (!allowCleartextHttp && req.url.scheme != "https") {
            throw IOException("HTTPS_REQUIRED")
        }
        val initialBiOrigin = req.tag(BiRequestOriginTag::class.java)?.origin
        val currentOrigin = extractOrigin(req.url)
        if (initialBiOrigin != null && !currentOrigin.equals(initialBiOrigin, ignoreCase = true)) {
            val sanitized = req.newBuilder()
                .removeHeader("Cookie")
                .removeHeader("Authorization")
                .removeHeader("Origin")
                .removeHeader("X-App-Version")
                .removeHeader("X-App-Build")
                .removeHeader("X-App-Id")
                .removeHeader("X-Client-Platform")
                .build()
            chain.proceed(sanitized)
        } else {
            chain.proceed(req)
        }
    }

    // Read/write timeouts allow multi-document R2 staging + sequential server-side promotion on full-profile batches
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .cookieJar(cookieJar)
        .addInterceptor(securityAndOriginInterceptor)
        .addNetworkInterceptor(crossOriginRedirectGuardInterceptor)
        .build()

    // Dedicated cookie-free, Origin-free, X-App-*-free client for presigned R2 object storage PUT uploads
    private val externalStorageHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .cookieJar(CookieJar.NO_COOKIES)
        .build()

    fun createImageLoader(context: Context): ImageLoader {
        return ImageLoader.Builder(context.applicationContext)
            .okHttpClient(okHttpClient)
            .build()
    }

    suspend fun resolveUrl(relativeOrPath: String): HttpUrl {
        val base = normalizeBaseUrl(baseUrlProvider(), allowCleartextHttp)
        val normalizedPath = if (relativeOrPath.startsWith("/")) relativeOrPath else "/$relativeOrPath"
        return "$base$normalizedPath".toHttpUrlOrNull() ?: throw BackendApiException(
            kind = BackendFailureKind.INVALID_REQUEST,
            statusCode = null,
            backendCode = "URL_BUILD_INVALID",
            message = "Không thể tạo đường dẫn truy vấn máy chủ."
        )
    }

    suspend fun getJson(
        pathWithQuery: String,
        requireOkTrue: Boolean = true,
        clearSessionOn401: Boolean = true
    ): JSONObject {
        val url = resolveUrl(pathWithQuery)
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .build()
        return executeJson(request, requireOkTrue = requireOkTrue, clearSessionOn401 = clearSessionOn401)
    }

    suspend fun postJson(
        path: String,
        bodyJson: JSONObject,
        idempotencyKey: String? = null,
        requireOkTrue: Boolean = true,
        clearSessionOn401: Boolean = true
    ): JSONObject {
        val url = resolveUrl(path)
        val builder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
        if (!idempotencyKey.isNullOrBlank()) {
            builder.header("Idempotency-Key", idempotencyKey)
        }
        return executeJson(builder.build(), requireOkTrue = requireOkTrue, clearSessionOn401 = clearSessionOn401)
    }

    suspend fun patchJson(
        path: String,
        bodyJson: JSONObject,
        idempotencyKey: String? = null,
        requireOkTrue: Boolean = true,
        clearSessionOn401: Boolean = true
    ): JSONObject {
        val url = resolveUrl(path)
        val builder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .patch(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
        if (!idempotencyKey.isNullOrBlank()) {
            builder.header("Idempotency-Key", idempotencyKey)
        }
        return executeJson(builder.build(), requireOkTrue = requireOkTrue, clearSessionOn401 = clearSessionOn401)
    }

    suspend fun postMultipartJson(
        path: String,
        multipartBody: RequestBody,
        idempotencyKey: String? = null,
        requireOkTrue: Boolean = true,
        clearSessionOn401: Boolean = true
    ): JSONObject {
        val url = resolveUrl(path)
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .post(multipartBody)
        if (!idempotencyKey.isNullOrBlank()) {
            builder.header("Idempotency-Key", idempotencyKey)
        }
        return executeJson(builder.build(), requireOkTrue = requireOkTrue, clearSessionOn401 = clearSessionOn401)
    }

    suspend fun postNoContent(path: String) {
        val url = resolveUrl(path)
        val request = Request.Builder()
            .url(url)
            .post(ByteArray(0).toRequestBody(null))
            .build()
        executeNoContent(request)
    }

    suspend fun deleteNoContent(path: String) {
        val url = resolveUrl(path)
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .delete()
            .build()
        executeNoContent(request)
    }

    suspend fun deleteWithJsonNoContent(path: String, bodyJson: JSONObject) {
        val url = resolveUrl(path)
        val request = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .delete(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        executeNoContent(request)
    }

    suspend fun deleteJson(
        path: String,
        bodyJson: JSONObject? = null,
        idempotencyKey: String? = null,
        requireOkTrue: Boolean = true,
        clearSessionOn401: Boolean = true
    ): JSONObject {
        val url = resolveUrl(path)
        val requestBody = bodyJson?.toString()?.toRequestBody(JSON_MEDIA_TYPE)
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .delete(requestBody)
        if (requestBody != null) {
            builder.header("Content-Type", "application/json")
        }
        if (!idempotencyKey.isNullOrBlank()) {
            builder.header("Idempotency-Key", idempotencyKey)
        }
        return executeJson(builder.build(), requireOkTrue = requireOkTrue, clearSessionOn401 = clearSessionOn401)
    }

    suspend fun postForBinary(
        path: String,
        bodyJson: JSONObject
    ): Pair<ByteArray, String?> {
        val url = resolveUrl(path)
        val request = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        return executeBinary(request)
    }

    suspend fun getBinary(path: String): Pair<ByteArray, String?> {
        val url = resolveUrl(path)
        val request = Request.Builder()
            .url(url)
            .get()
            .build()
        return executeBinary(request)
    }

    suspend fun putBinaryToSignedUrl(
        signedUrl: String,
        headers: Map<String, String>,
        bytes: ByteArray,
        fallbackMimeType: String
    ) = withContext(Dispatchers.IO) {
        val parsedUrl = signedUrl.trim().toHttpUrlOrNull() ?: throw BackendApiException(
            kind = BackendFailureKind.CONTRACT_INVALID,
            statusCode = null,
            backendCode = "SIGNED_UPLOAD_URL_INVALID",
            message = "Đường dẫn tải tệp lên kho lưu trữ không hợp lệ."
        )
        if (!allowCleartextHttp && parsedUrl.scheme != "https") {
            throw BackendApiException(
                kind = BackendFailureKind.INVALID_REQUEST,
                statusCode = null,
                backendCode = "HTTPS_REQUIRED",
                message = "Bản phát hành chính thức chỉ cho phép kết nối HTTPS bảo mật."
            )
        }
        val contentTypeHeader = headers.entries
            .firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }
            ?.value
            ?.takeIf { it.isNotBlank() }
            ?: fallbackMimeType

        val builder = Request.Builder()
            .url(parsedUrl)
            .put(bytes.toRequestBody(contentTypeHeader.toMediaType()))
        headers.forEach { (k, v) ->
            val lower = k.trim().lowercase(Locale.ROOT)
            if (lower.isNotEmpty() &&
                lower !in setOf("cookie", "origin", "authorization", "x-app-version", "x-app-build", "x-app-id")
            ) {
                builder.header(k, v)
            }
        }
        try {
            externalStorageHttpClient.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    throw BackendApiException(
                        kind = BackendFailureKind.SERVER_UNAVAILABLE,
                        statusCode = response.code,
                        backendCode = "SIGNED_UPLOAD_PUT_FAILED",
                        message = "Tải ảnh/giấy tờ lên kho lưu trữ thất bại (HTTP ${response.code})."
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: BackendApiException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw BackendApiException(
                kind = BackendFailureKind.NETWORK,
                statusCode = null,
                backendCode = "NETWORK_TIMEOUT",
                message = "Tải ảnh/giấy tờ quá thời gian chờ mạng.",
                cause = e
            )
        } catch (e: IOException) {
            throw BackendApiException(
                kind = BackendFailureKind.NETWORK,
                statusCode = null,
                backendCode = "NETWORK_ERROR",
                message = "Mất kết nối mạng khi tải ảnh/giấy tờ đính kèm.",
                cause = e
            )
        }
    }

    suspend fun executeJson(
        request: Request,
        requireOkTrue: Boolean = true,
        clearSessionOn401: Boolean = true
    ): JSONObject = withContext(Dispatchers.IO) {
        try {
            okHttpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val (code, msg) = extractErrorCodeAndMessage(bodyStr)
                    val shouldPurgeSession = clearSessionOn401 && (
                        response.code == 401 ||
                            (response.code == 403 && code in setOf("ACCOUNT_NOT_AVAILABLE", "AUTH_LOGIN_MODE_MISMATCH"))
                        )
                    if (shouldPurgeSession) {
                        onUnauthorizedResponse?.invoke()
                    }
                    throw mapHttpError(response.code, code, msg)
                }
                val parsed = try {
                    JSONObject(bodyStr)
                } catch (e: Exception) {
                    throw BackendApiException(
                        kind = BackendFailureKind.CONTRACT_INVALID,
                        statusCode = response.code,
                        backendCode = "CONTRACT_INVALID",
                        message = "Phản hồi máy chủ không đúng định dạng hợp đồng JSON.",
                        cause = e
                    )
                }
                if (requireOkTrue && !parsed.optBoolean("ok", false)) {
                    throw BackendApiException(
                        kind = BackendFailureKind.CONTRACT_INVALID,
                        statusCode = response.code,
                        backendCode = parsed.optString("code").ifBlank { "CONTRACT_INVALID" },
                        message = "Máy chủ trả dữ liệu thiếu cờ xác nhận hợp lệ."
                    )
                }
                parsed
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: BackendApiException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw BackendApiException(
                kind = BackendFailureKind.NETWORK,
                statusCode = null,
                backendCode = "NETWORK_TIMEOUT",
                message = "Máy chủ xử lý quá thời gian chờ. Vui lòng bấm gửi lại (hệ thống tự chống tạo trùng).",
                cause = e
            )
        } catch (e: InterruptedIOException) {
            throw BackendApiException(
                kind = BackendFailureKind.NETWORK,
                statusCode = null,
                backendCode = "NETWORK_TIMEOUT",
                message = "Máy chủ xử lý quá thời gian chờ. Vui lòng bấm gửi lại (hệ thống tự chống tạo trùng).",
                cause = e
            )
        } catch (e: IOException) {
            if (e.message == "HTTPS_REQUIRED") {
                throw BackendApiException(
                    kind = BackendFailureKind.INVALID_REQUEST,
                    statusCode = null,
                    backendCode = "HTTPS_REQUIRED",
                    message = "Bản phát hành chính thức chỉ cho phép kết nối HTTPS bảo mật.",
                    cause = e
                )
            }
            throw BackendApiException(
                kind = BackendFailureKind.NETWORK,
                statusCode = null,
                backendCode = "NETWORK_ERROR",
                message = "Không thể kết nối tới máy chủ. Vui lòng kiểm tra mạng.",
                cause = e
            )
        }
    }

    private suspend fun executeNoContent(request: Request) = withContext(Dispatchers.IO) {
        try {
            okHttpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val (code, msg) = extractErrorCodeAndMessage(bodyStr)
                    throw mapHttpError(response.code, code, msg)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: BackendApiException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw BackendApiException(
                kind = BackendFailureKind.NETWORK,
                statusCode = null,
                backendCode = "NETWORK_TIMEOUT",
                message = "Máy chủ xử lý quá thời gian chờ. Vui lòng thử lại.",
                cause = e
            )
        } catch (e: IOException) {
            throw BackendApiException(
                kind = BackendFailureKind.NETWORK,
                statusCode = null,
                backendCode = "NETWORK_ERROR",
                message = "Không thể kết nối tới máy chủ.",
                cause = e
            )
        }
    }

    private suspend fun executeBinary(request: Request): Pair<ByteArray, String?> = withContext(Dispatchers.IO) {
        try {
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val bodyStr = response.body?.string().orEmpty()
                    val (code, msg) = extractErrorCodeAndMessage(bodyStr)
                    if (response.code == 401) {
                        onUnauthorizedResponse?.invoke()
                    }
                    throw mapHttpError(response.code, code, msg)
                }
                val bytes = response.body?.bytes() ?: ByteArray(0)
                val contentType = response.header("Content-Type")
                bytes to contentType
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: BackendApiException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw BackendApiException(
                kind = BackendFailureKind.NETWORK,
                statusCode = null,
                backendCode = "NETWORK_TIMEOUT",
                message = "Tải tệp quá thời gian chờ. Vui lòng thử lại.",
                cause = e
            )
        } catch (e: IOException) {
            throw BackendApiException(
                kind = BackendFailureKind.NETWORK,
                statusCode = null,
                backendCode = "NETWORK_ERROR",
                message = "Không thể tải tệp từ máy chủ.",
                cause = e
            )
        }
    }
}
