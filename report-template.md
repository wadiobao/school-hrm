## **HỌC VIỆN NÔNG NGHIỆP VIỆT NAM**
### **KHOA CÔNG NGHỆ THÔNG TIN**

---

# **KHÓA LUẬN TỐT NGHIỆP**

**TÊN ĐỀ TÀI:** **“XÂY DỰNG ỨNG DỤNG WEB QUẢN LÝ NHÂN SỰ VÀ ĐIỀU HÀNH GIẢNG DẠY TRƯỜNG HỌC (SCHOOL HRM)”**

- **Sinh viên thực hiện:** **TRẦN NGUYỄN MINH HÙNG**
- **Khóa:** **67**
- **Ngành:** **CÔNG NGHỆ THÔNG TIN**
- **Chuyên ngành:** **CÔNG NGHỆ PHẦN MỀM**
- **Giảng viên hướng dẫn:** **ThS. NGUYỄN THỊ LAN**

**HÀ NỘI - 2026**

---

## **MỤC LỤC**

| Nội dung |
|---|
| **DANH MỤC BẢNG** |
| **DANH MỤC HÌNH & BIỂU ĐỒ** |
| **LỜI CẢM ƠN** |
| **PHẦN I: MỞ ĐẦU** |
| **1.1 Tên đề tài** |
| **1.2 Đặt vấn đề** |
| **1.3 Mục đích và yêu cầu** |
| **1.3.1 Mục đích** |
| **1.3.2 Yêu cầu** |
| **PHẦN II: TỔNG QUAN TÌNH HÌNH NGHIÊN CỨU TRONG VÀ NGOÀI NƯỚC** |
| **2.1 Tình hình nghiên cứu trong nước** |
| **2.2 Tình hình nghiên cứu ngoài nước** |
| **2.3 Tên Đề tài và tính thời sự, tầm quan trọng của Đề tài** |
| **PHẦN III: NỘI DUNG VÀ PHƯƠNG PHÁP NGHIÊN CỨU** |
| **3.1 Địa điểm và thời gian nghiên cứu** |
| **3.2 Nội dung nghiên cứu** |
| **3.3 Phương pháp nghiên cứu** |
| **PHẦN IV: KẾT QUẢ VÀ THẢO LUẬN** |
| **4.1 Tổng quan lý thuyết** |
| **4.1.1 Ngôn ngữ lập trình Java 17** |
| **4.1.2 Framework Spring Boot & Spring Security (JWT + RBAC)** |
| **4.1.3 Giao diện Web với Thymeleaf, Bootstrap 5 & Fetch REST API** |
| **4.1.4 Hệ quản trị cơ sở dữ liệu PostgreSQL & Spring Data JPA / Hibernate** |
| **4.1.5 Cơ sở pháp lý và bài toán phân bổ định mức tiết dạy trường học** |
| **4.2 Phân tích hệ thống** |
| **4.2.1 Đặc tả yêu cầu chức năng** |
| **4.2.2 Đặc tả yêu cầu phi chức năng** |
| **4.3 Phân tích thiết kế hệ thống** |
| **4.3.1 Biểu đồ Use Case** |
| **4.3.2 Biểu đồ Tuần tự (Sequence Diagrams)** |
| **4.3.3 Biểu đồ Lớp (Class Diagram)** |
| **4.3.4 Thiết kế Cơ sở dữ liệu** |
| **4.4 Kết quả xây dựng chương trình** |
| **4.4.1 Màn hình Đăng nhập & Xác thực JWT** |
| **4.4.2 Trang Tổng quan Quản trị (Dashboard)** |
| **4.4.3 Quản lý Hồ sơ Nhân sự, Giáo viên & Tài khoản Hệ thống** |
| **4.4.4 Quản lý Tổ Bộ môn / Phòng ban** |
| **4.4.5 Quản lý Chức danh & Định mức Giảm trừ Chức vụ** |
| **4.4.6 Quản lý Hợp đồng Lao động & Lịch sử Lương** |
| **4.4.7 Quản lý Điểm danh – Chấm công, Ca làm việc & Tổng hợp Công** |
| **4.4.8 Cổng Kết nối Thiết bị Máy Chấm công & Công cụ Giả lập Kiểm thử (Device Simulator)** |
| **4.4.9 Quản lý Nghỉ phép, Quỹ phép Năm & Quy trình Phê duyệt Đa cấp** |
| **4.4.10 Quản lý Phân công Giảng dạy & Hồ sơ Năng lực Chuyên môn Giáo viên** |
| **4.4.11 Động cơ Phân bổ Giáo viên & Xếp Thời khóa biểu Tự động theo Học kỳ** |
| **4.4.12 Ma trận Thời khóa biểu theo Giáo viên & Phân quyền 3 Tầng** |
| **4.4.13 Quản lý Dạy thay, Đổi lịch & Tự động Đồng bộ Nghỉ phép – Chấm công** |
| **4.4.14 Quản lý Bảng lương, Tính lương Thừa giờ, Bảo hiểm & Thuế TNCN** |
| **PHẦN V: KẾT LUẬN VÀ ĐỀ NGHỊ** |
| **5.1 Kết luận** |
| **5.2 Đề nghị** |
| **PHẦN VI: TÀI LIỆU THAM KHẢO** |

---

## **DANH MỤC BẢNG**

- **Bảng 1:** Danh sách đặc tả các nhóm chức năng chính của hệ thống Quản lý Trường học (School HRM)
- **Bảng 2:** Cấu trúc thực thể cơ sở `BaseEntity` dùng chung cho toàn bộ hệ thống
- **Bảng 3:** Danh sách chi tiết các bảng cơ sở dữ liệu trong PostgreSQL của hệ thống School HRM
- **Bảng 4:** Phân phối số tiết/tuần của 10 môn học bắt buộc cấp THCS theo Thông tư 32/2018/TT-BGDĐT và Công văn 4567/BGDĐT-GDPT

---

## **DANH MỤC HÌNH & BIỂU ĐỒ**

- **Hình 1:** Kiến trúc thực thi của ngôn ngữ Java trên máy ảo JVM
- **Hình 2:** Kiến trúc phân tầng Modular Monolith của hệ thống School HRM trên nền tảng Spring Boot
- **Hình 3:** Biểu đồ Use Case tổng quát của hệ thống School HRM
- **Hình 4:** Biểu đồ Use Case chức năng của Ban Giám hiệu và Trưởng phòng Nhân sự (`BOARD_OF_DIRECTORS` / `HR_MANAGER`)
- **Hình 5:** Biểu đồ Use Case chức năng của Tổ trưởng Chuyên môn (`HEAD_OF_DEPARTMENT`)
- **Hình 6:** Biểu đồ Use Case chức năng của Giáo viên và Nhân viên Hành chính (`TEACHER` / `STAFF`)
- **Hình 7:** Biểu đồ tuần tự chức năng Đăng nhập và Cấp phát JWT Token
- **Hình 8:** Biểu đồ tuần tự Quản lý Hồ sơ Nhân viên, Khởi tạo Tài khoản và Quỹ phép năm
- **Hình 9:** Biểu đồ tuần tự Ghi nhận Dữ liệu từ Thiết bị Máy chấm công và Tổng hợp Công theo Ca làm việc
- **Hình 10:** Biểu đồ tuần tự Quy trình Xin nghỉ phép, Duyệt phép và Tự động tạo Yêu cầu Dạy thay
- **Hình 11:** Biểu đồ tuần tự Phân bổ Giáo viên và Sinh Thời khóa biểu Tự động 2 Giai đoạn theo Học kỳ
- **Hình 12:** Biểu đồ tuần tự Xem Thời khóa biểu Ma trận Giáo viên theo Phân quyền 3 Tầng
- **Hình 13:** Biểu đồ tuần tự Quy trình Tính lương, Phụ cấp Thừa giờ, Bảo hiểm và Phê duyệt Bảng lương (State Machine)
- **Hình 14:** Biểu đồ Lớp (Class Diagram) tổng thể của hệ thống School HRM

---

## **LỜI CẢM ƠN**

Trước tiên, em xin bày tỏ lòng biết ơn sâu sắc đến Ban Giám đốc Học viện Nông nghiệp Việt Nam cùng toàn thể các thầy giáo, cô giáo trong Khoa Công nghệ Thông tin, những người đã tận tình giảng dạy, truyền đạt kiến thức chuyên môn vững chắc và tạo điều kiện thuận lợi nhất để em hoàn thành chương trình học tập cũng như thực hiện khóa luận tốt nghiệp này.

Đặc biệt, em xin gửi lời cảm ơn chân thành và sâu sắc nhất đến giảng viên hướng dẫn – **ThS. Nguyễn Thị Lan**, người đã tận tình định hướng, chỉ bảo và đóng góp những ý kiến chuyên môn quý báu trong suốt quá trình em nghiên cứu, phân tích thiết kế và xây dựng hệ thống. Sự tận tâm của Cô đã giúp em hoàn thiện tư duy kiến trúc phần mềm và giải quyết triệt để các bài toán nghiệp vụ phức tạp của đề tài.

Cuối cùng, em xin cảm ơn gia đình, thầy cô và bạn bè đã luôn ở bên động viên, khích lệ và đồng hành cùng em trong suốt quá trình học tập và hoàn thành khóa luận tốt nghiệp.

#### **Em xin chân thành cảm ơn!**

_Sinh viên thực hiện_  
_Trần Nguyễn Minh Hùng_

---

## **PHẦN I: MỞ ĐẦU**

### **1.1 Tên đề tài**

**Đề tài:** **“Xây dựng ứng dụng Web quản lý nhân sự và điều hành giảng dạy trường học (School HRM)”**

### **1.2 Đặt vấn đề**

Trong bối cảnh chuyển đổi số ngành Giáo dục và Đào tạo đang diễn ra mạnh mẽ tại Việt Nam, công tác quản trị nguồn nhân lực và điều hành chuyên môn tại các trường phổ thông – đặc biệt là bậc Trung học cơ sở (THCS) theo Chương trình Giáo dục phổ thông 2018 – đặt ra những yêu cầu rất đặc thù mà các phần mềm quản lý nhân sự doanh nghiệp thông thường không thể đáp ứng trọn vẹn.

Khác với mô hình nhân sự văn phòng thuần túy, bài toán quản lý trường học là sự giao thoa chặt chẽ giữa **quản trị hành chính – nhân sự (HRM)** và **quản trị chuyên môn học vụ (Academic & Timetable Scheduling)**:

1. **Đặc thù về tổ chức chuyên môn và định mức tiết dạy:** Đội ngũ giáo viên trong trường được tổ chức thành 10 Tổ bộ môn chuẩn (Ngữ văn, Toán, Ngoại ngữ 1, Giáo dục công dân, Lịch sử và Địa lí, Khoa học tự nhiên, Công nghệ, Tin học, Giáo dục thể chất, Nghệ thuật) cùng khối Hành chính – Văn phòng. Theo **Thông tư 05/2025/TT-BGDĐT**, định mức tiết dạy chuẩn của giáo viên THCS là **19 tiết/tuần**, kèm theo các chế độ giảm trừ kiêm nhiệm nghiêm ngặt (Giáo viên chủ nhiệm giảm 4 tiết/tuần, Tổ trưởng chuyên môn giảm 3 tiết/tuần) và trần dạy thêm không quá **200 tiết/năm học** theo **Thông tư 21/2025/TT-BGDĐT**.
2. **Bài toán phân công chuyên môn và xếp thời khóa biểu phức tạp:** Việc phân công giáo viên vào từng lớp học sao cho đúng năng lực chuyên môn (Qualifications), cân bằng tải tiết dạy giữa các giáo viên trong tổ, không trùng tiết của giáo viên, không trùng tiết của lớp, không vượt quá 5 tiết/buổi hoặc 7 tiết/ngày, đồng thời ưu tiên môn chính vào đầu buổi và rải đều môn học trong tuần thường khiến Ban Giám hiệu mất rất nhiều thời gian xử lý thủ công trên bảng tính Excel mỗi đầu học kỳ.
3. **Sự đứt gãy giữa dữ liệu Chấm công – Nghỉ phép – Dạy thay – Tính lương:** Tại nhiều trường học hiện nay, việc điểm danh giáo viên hàng ngày, duyệt đơn xin nghỉ phép, bố trí giáo viên dạy thay khi có người nghỉ và tính tiền lương thừa giờ cuối tháng vẫn được thực hiện rời rạc. Khi một giáo viên xin nghỉ phép được duyệt, tổ chuyên môn phải rà soát thời khóa biểu bằng tay để tìm người dạy thay; cuối tháng bộ phận nhân sự – kế toán lại phải tổng hợp thủ công số ngày công, số tiết dạy thay và số tiết vượt định mức để tính lương, BHXH, BHYT, BHTN và thuế TNCN.
4. **Nhu cầu chuẩn hóa cổng kết nối với thiết bị chấm công ngoại vi:** Hệ thống quản lý trường học cần cung cấp sẵn các chuẩn giao tiếp API/Webhook để nhận dữ liệu quẹt thẻ hoặc nhận diện khuôn mặt từ các máy chấm công vật lý đặt tại cổng trường/phòng hội đồng, đồng thời hỗ trợ công cụ giả lập thiết bị (Device Simulator) để kiểm thử đầy đủ luồng tổng hợp công trước khi đấu nối phần cứng thật.

Xuất phát từ những yêu cầu thực tiễn cấp thiết đó, em đã lựa chọn đề tài **“Xây dựng ứng dụng Web quản lý nhân sự và điều hành giảng dạy trường học (School HRM)”**. Hệ thống được phát triển trên nền tảng **Java 17 & Spring Boot 4.1.0**, cơ sở dữ liệu **PostgreSQL** và giao diện **Thymeleaf & Bootstrap 5**, nhằm tạo ra một nền tảng quản trị trường học đồng bộ, chính xác và tự động hóa cao.

---

### **1.3 Mục đích và yêu cầu**

#### **1.3.1 Mục đích**

- **Về mặt học thuật và công nghệ:**
  - Vận dụng toàn diện kiến thức về lập trình hướng đối tượng (OOP), kiến trúc phần mềm **Modular Monolith** kết hợp phân tầng (**Layered Architecture**: Controller – Service – Repository – Entity/DTO) trên nền tảng **Spring Boot 4.1.0** và **Java 17**.
  - Áp dụng các mẫu thiết kế phần mềm hiện đại như **State Machine Pattern** (trong quy trình vòng đời nhân sự, quy trình phê duyệt bảng lương và quy trình thời khóa biểu), **Heuristic Constraint Satisfaction Algorithm** (trong động cơ phân bổ giáo viên và xếp thời khóa biểu tự động 2 giai đoạn), và **AES-256 Encryption Converter** (mã hóa dữ liệu nhạy cảm như số CCCD trong cơ sở dữ liệu).
  - Thiết kế kiến trúc cổng tiếp nhận sự kiện chấm công (`AttendanceRawLog` & REST Webhook API) sẵn sàng tích hợp với máy chấm công thực tế, đi kèm bộ giả lập thiết bị (Web & Python Simulator) để kiểm thử luồng chấm công đầu-cuối.
- **Về mặt thực tiễn:**
  - Xây dựng một hệ thống phần mềm hoàn chỉnh phục vụ công tác quản lý hồ sơ nhân sự, hợp đồng, chấm công, quản lý nghỉ phép, tự động xếp thời khóa biểu, điều phối dạy thay và tính lương cho trường học, tuân thủ đúng các quy định pháp quy hiện hành của Bộ Giáo dục và Đào tạo (Thông tư 32/2018/TT-BGDĐT, Thông tư 05/2025/TT-BGDĐT, Thông tư 21/2025/TT-BGDĐT) và Luật Lao động / Luật Thuế TNCN.

#### **1.3.2 Yêu cầu**

##### **A. Yêu cầu chức năng theo vai trò người dùng (Actors)**

1. **Ban Giám hiệu & Quản trị hệ thống (`BOARD_OF_DIRECTORS` / `SUPER_ADMIN`):**
   - **HRM-1.1:** Theo dõi Dashboard tổng quan toàn trường (tổng số nhân sự, biến động hợp đồng, tỷ lệ chuyên cần, tổng quỹ lương, cảnh báo giấy phép lao động).
   - **HRM-1.2:** Quản lý cấu hình năm học, học kỳ, lớp học, môn học và chính sách xếp lịch giảng dạy toàn trường (`SchoolSchedulingPolicy`).
   - **HRM-1.3:** Kích hoạt **Động cơ Phân bổ Giáo viên & Xếp Thời khóa biểu Tự động 2 Giai đoạn** cho toàn bộ các lớp trong học kỳ; kiểm duyệt, khóa (`LOCKED`) và xuất bản (`PUBLISHED`) thời khóa biểu chính thức.
   - **HRM-1.4:** Xem ma trận thời khóa biểu tổng thể của toàn bộ giáo viên và toàn bộ lớp học trong trường.
   - **HRM-1.5:** Phê duyệt cuối cùng bảng lương hàng tháng (`REVIEWED -> APPROVED -> PAID`) và phê duyệt đơn nghỉ phép dài ngày.

2. **Trưởng phòng Nhân sự (`HR_MANAGER`):**
   - **HRM-2.1:** Quản lý hồ sơ nhân sự (thêm mới, chỉnh sửa, tra cứu, chuyển trạng thái vòng đời nhân sự: Thử việc -> Chính thức -> Tạm hoãn -> Nghỉ việc / Nghỉ hưu).
   - **HRM-2.2:** Khởi tạo tài khoản đăng nhập hệ thống và cập nhật ảnh mẫu định danh khuôn mặt cho nhân viên để đồng bộ với thiết bị máy chấm công.
   - **HRM-2.3:** Quản lý 10 Tổ bộ môn chuyên môn và các phòng ban hành chính, chức danh và hệ số giảm trừ định mức tiết dạy.
   - **HRM-2.4:** Quản lý hợp đồng lao động, lịch sử điều chỉnh lương và theo dõi hạn Visa/Giấy phép lao động cho giáo viên nước ngoài.
   - **HRM-2.5:** Quản lý ca làm việc, tiếp nhận dữ liệu từ máy chấm công, tổng hợp công hàng ngày và xử lý đơn giải trình chấm công.
   - **HRM-2.6:** Quản lý cấu hình lương, khởi tạo kỳ lương, chạy động cơ tính lương tự động (lương cơ bản theo ngày công, phụ cấp chức vụ, lương dạy thêm/thừa giờ từ nhật ký giảng dạy, khấu trừ BHXH 8% – BHYT 1.5% – BHTN 1%, giảm trừ gia cảnh và thuế TNCN lũy tiến 7 bậc).

3. **Tổ trưởng Chuyên môn (`HEAD_OF_DEPARTMENT`):**
   - **HRM-3.1:** Quản lý hồ sơ năng lực giảng dạy (`TeacherSubjectQualification`) và định mức tiết dạy của các giáo viên trong tổ bộ môn mình phụ trách.
   - **HRM-3.2:** Xem ma trận thời khóa biểu của toàn bộ giáo viên thuộc tổ bộ môn mình quản lý (Phân quyền tầng `DEPARTMENT`).
   - **HRM-3.3:** Phê duyệt đơn xin nghỉ phép cấp bộ môn (`PENDING_DEPT`) và phân công giáo viên dạy thay (`SubstituteRequest`) khi giáo viên trong tổ nghỉ phép.

4. **Giáo viên & Nhân viên Hành chính (`TEACHER` / `STAFF`):**
   - **HRM-4.1:** Thực hiện chấm công vào ca (`IN`) và tan ca (`OUT`) qua thiết bị chấm công hoặc cổng Web; tra cứu bảng công cá nhân và gửi đơn giải trình khi quên chấm công.
   - **HRM-4.2:** Xem thời khóa biểu giảng dạy cá nhân theo tuần/học kỳ (Phân quyền tầng `INDIVIDUAL` – bảo mật, chỉ xem được lịch dạy của chính mình).
   - **HRM-4.3:** Ghi nhận nhật ký tiết dạy thực tế, gửi yêu cầu đổi tiết hoặc dạy thay khi có việc đột xuất.
   - **HRM-4.4:** Đăng ký đơn xin nghỉ phép trực tuyến, theo dõi số dư quỹ phép năm (`LeaveBalance`) và xem phiếu lương chi tiết hàng tháng của cá nhân.

##### **B. Yêu cầu công nghệ**

- **Backend (Java 17 & Spring Boot 4.1.0):**
  - *Lý do chọn:* Hệ sinh thái chuẩn công nghiệp cho các hệ thống quản trị tổ chức/trường học (HRM/ERP), hỗ trợ mạnh mẽ Dependency Injection, quản lý giao dịch toàn vẹn (`@Transactional`), lập lịch tác vụ ngầm (`@Scheduled`) và bảo mật đa tầng với Spring Security 6 & JWT.
  - *Ưu điểm:* Hiệu năng xử lý đa luồng ổn định, kiểu dữ liệu chặt chẽ, tích hợp ORM mạnh mẽ qua Spring Data JPA / Hibernate.
- **Frontend (Thymeleaf, Bootstrap 5, JavaScript ES6 Fetch API):**
  - *Lý do chọn:* Kết hợp ưu thế render khung giao diện chuẩn xác từ Server (SSR Layout Fragment) với khả năng tương tác bất đồng bộ mượt mà qua RESTful API (`fetchApi`), giúp giao diện phản hồi tức thời mà không cần tải lại trang.
- **Cơ sở dữ liệu (PostgreSQL):**
  - *Lý do chọn:* Hệ quản trị CSDL quan hệ mã nguồn mở mạnh mẽ nhất hiện nay, đảm bảo tính toàn vẹn ACID tuyệt đối cho các nghiệp vụ nhạy cảm như tính lương, chấm công, quỹ phép và ràng buộc thời khóa biểu.
- **Công cụ hỗ trợ & Kiểm thử tích hợp thiết bị:**
  - **Git & Maven:** Quản lý mã nguồn và tự động hóa quy trình build dự án.
  - **Attendance Device Simulator (`cam-simulation`):** Mô-đun giả lập máy chấm công nhận diện khuôn mặt bằng Python OpenCV giúp kiểm thử đầy đủ luồng webhook chấm công thời gian thực trước khi kết nối với thiết bị phần cứng thật tại trường.

---

## **PHẦN II: TỔNG QUAN TÌNH HÌNH NGHIÊN CỨU TRONG VÀ NGOÀI NƯỚC**

### **2.1 Tình hình nghiên cứu trong nước**

Tại Việt Nam, các trường phổ thông hiện đang sử dụng một số phần mềm phục vụ quản lý giáo dục như vnEdu, SMAS (Viettel), hoặc phần mềm quản lý cán bộ công chức MISA QLTH.

- **Ưu điểm của các hệ thống hiện có:**
  - Phù hợp với biểu mẫu báo cáo hành chính của Sở/Phòng Giáo dục và Đào tạo.
  - Hỗ trợ tốt việc quản lý điểm số học sinh, sổ liên lạc điện tử và hồ sơ lý lịch trích ngang của giáo viên.
- **Hạn chế:**
  - **Tách rời giữa phần mềm xếp thời khóa biểu và phần mềm nhân sự – tính lương:** Các trường thường phải dùng một phần mềm độc lập (như TKB Application trên Desktop) để xếp lịch, sau đó nhập tay số tiết dạy và số tiết dạy thay sang Excel để tính phụ cấp thừa giờ.
  - **Thiếu cơ chế tự động hóa liên thông khi giáo viên nghỉ phép:** Khi giáo viên xin nghỉ phép vào ngày có lịch dạy, các phần mềm truyền thống không tự động quét thời khóa biểu để sinh yêu cầu bố trí giáo viên dạy thay.
  - **Chấm công khuôn mặt chưa gắn liền với quy trình tạo hồ sơ nhân sự:** Nhiều trường lắp máy chấm công độc lập, việc đồng bộ mã nhân viên và ảnh mẫu phải thực hiện thủ công qua cổng USB hoặc phần mềm trung gian phức tạp.

### **2.2 Tình hình nghiên cứu ngoài nước**

Trên thế giới, các nền tảng quản trị trường học hiện đại như **PowerSchool**, ** Alma SIS**, **Frontline Education (Absence & Substitute Management)** hay **Odoo Education ERP** đã phát triển theo hướng hợp nhất (Unified School ERP).

- **Xu hướng công nghệ quốc tế:**
  - **Tự động hóa điều phối dạy thay (Automated Substitute Dispatch):** Khi giáo viên đăng ký nghỉ phép được phê duyệt, hệ thống tự động đối chiếu với lịch giảng dạy trong ngày để tách các tiết bị trống và tìm giáo viên cùng bộ môn đang rảnh tiết.
  - **Động cơ xếp lịch dựa trên ràng buộc (Constraint-Based Auto-Scheduling):** Áp dụng các thuật toán tối ưu hóa tổ hợp và Heuristic để vừa phân bổ giáo viên vào lớp theo định mức, vừa rải tiết vào các khung giờ hợp lý.
  - **Điểm danh sinh trắc học không chạm (Touchless Biometric Attendance):** Tích hợp Camera AI nhận diện khuôn mặt tại cổng trường/phòng hội đồng, đẩy dữ liệu thời gian thực về hệ thống tổng hợp công.

### **2.3 Tên Đề tài và tính thời sự, tầm quan trọng của Đề tài**

- **Tên Đề tài:** **XÂY DỰNG ỨNG DỤNG WEB QUẢN LÝ NHÂN SỰ VÀ ĐIỀU HÀNH GIẢNG DẠY TRƯỜNG HỌC (SCHOOL HRM)**
- **Tính thời sự:**
  - Năm 2025, Bộ Giáo dục và Đào tạo ban hành **Thông tư 05/2025/TT-BGDĐT** (quy định chế độ làm việc đối với giáo viên phổ thông, dự bị đại học) và **Thông tư 21/2025/TT-BGDĐT** (quy định chế độ trả lương dạy thêm giờ), đặt ra yêu cầu chuẩn hóa cách tính định mức 19 tiết/tuần ở cấp THCS, cách quy đổi giảm trừ kiêm nhiệm (GVCN, Tổ trưởng chuyên môn) và kiểm soát trần 200 tiết thừa giờ/năm.
  - Việc xây dựng một hệ thống quản trị trường học tích hợp đồng bộ từ hồ sơ nhân sự, phân công giảng dạy, xếp thời khóa biểu tự động đến chấm công, nghỉ phép và tính lương giúp hiện thực hóa mục tiêu chuyển đổi số toàn diện trong quản trị nhà trường.
- **Tầm quan trọng:**
  - Giải quyết trọn vẹn chuỗi nghiệp vụ khép kín của nhà trường: **Quản lý hồ sơ nhân sự & Hợp đồng -> Phân công chuyên môn & Tự động xếp thời khóa biểu học kỳ -> Tiếp nhận dữ liệu chấm công hàng ngày -> Xin nghỉ phép & Tự động sinh phiếu dạy thay -> Tự động tính lương, bảo hiểm, thuế TNCN và phụ cấp thừa giờ**.

---

## **PHẦN III: NỘI DUNG VÀ PHƯƠNG PHÁP NGHIÊN CỨU**

### **3.1 Địa điểm và thời gian nghiên cứu**

- **Địa điểm nghiên cứu:** Khoa Công nghệ Thông tin – Học viện Nông nghiệp Việt Nam và khảo sát quy trình nghiệp vụ thực tế tại các trường Trung học cơ sở.
- **Thời gian thực hiện:** Năm học 2025 – 2026.

### **3.2 Nội dung nghiên cứu**

1. **Nghiên cứu lý thuyết và văn bản quy phạm pháp luật:**
   - Nghiên cứu kiến trúc ứng dụng Web phân tầng với **Spring Boot 4.1.0**, cơ chế xác thực phi trạng thái (**Stateless JWT Authentication**) và phân quyền theo vai trò (**RBAC – Role-Based Access Control**).
   - Nghiên cứu mô hình toán học phân bổ tiết dạy và quy định chế độ làm việc của giáo viên theo Thông tư 32/2018/TT-BGDĐT, Thông tư 05/2025/TT-BGDĐT và Thông tư 21/2025/TT-BGDĐT.
   - Nghiên cứu cơ chế tích hợp cổng dữ liệu chấm công (`AttendanceRawLog`) với các thiết bị máy chấm công ngoại vi thông qua RESTful API.
2. **Phân tích và thiết kế hệ thống:**
   - Xác định các tác nhân (Actors) và phân tích yêu cầu chức năng, phi chức năng cho 7 phân hệ cốt lõi: `core`, `employee`, `attendance`, `leave`, `academic`, `teaching/scheduling`, `payroll`.
   - Thiết kế biểu đồ Use Case, biểu đồ Tuần tự (Sequence Diagrams), biểu đồ Lớp (Class Diagram) và lược đồ Cơ sở dữ liệu quan hệ trên PostgreSQL.
3. **Xây dựng và tích hợp phần mềm:**
   - Phát triển Backend Spring Boot với 348 lớp Java được tổ chức theo cấu trúc Modular Monolith rõ ràng.
   - Phát triển giao diện Web quản trị trường học và cổng thông tin giáo viên với Thymeleaf & Bootstrap 5.
   - Xây dựng mô-đun giả lập thiết bị máy chấm công (`cam-simulation`) để kiểm thử luồng tiếp nhận sự kiện chấm công và tổng hợp bảng công tự động khi chưa kết nối phần cứng máy chấm công vật lý.
4. **Kiểm thử và đánh giá:**
   - Kiểm thử luồng nghiệp vụ đầu-cuối (End-to-End): từ khởi tạo 10 ban chuyên môn (30 giáo viên), ký hợp đồng, chạy thuật toán xếp thời khóa biểu tự động cho toàn trường, giả lập tín hiệu từ máy chấm công, duyệt đơn nghỉ phép – dạy thay đến tính bảng lương tháng.

### **3.3 Phương pháp nghiên cứu**

- **Phương pháp nghiên cứu tài liệu:** Tổng hợp các tài liệu kỹ thuật của Spring Framework, PostgreSQL, OpenCV cùng các Thông tư hướng dẫn định mức lao động giáo viên của Bộ GD&ĐT và quy định tính thuế TNCN, BHXH hiện hành.
- **Phương pháp mô hình hóa và thiết kế hướng miền (Domain-Driven Modeling):** Mô hình hóa các quy tắc nghiệp vụ trường học thành các ràng buộc cứng (`Hard Constraints SCH-01..SCH-08`) và ràng buộc mềm (`Soft Constraints`) trong động cơ xếp lịch, cũng như các máy trạng thái hữu hạn (`Finite State Machines`) cho hồ sơ nhân sự và bảng lương.
- **Phương pháp thực nghiệm phần mềm:** Xây dựng nguyên mẫu hoạt động đầy đủ, nạp dữ liệu mô phỏng thực tế của một trường THCS hoàn chỉnh để kiểm chứng độ chính xác của thuật toán xếp thời khóa biểu và độ nhạy của mô-đun nhận diện khuôn mặt AI.

---

## **PHẦN IV: KẾT QUẢ VÀ THẢO LUẬN**

### **4.1 Tổng quan lý thuyết**

#### **4.1.1 Ngôn ngữ lập trình Java 17**

Java là ngôn ngữ lập trình hướng đối tượng (Object-Oriented Programming – OOP), định kiểu tĩnh mạnh và độc lập nền tảng theo nguyên lý *"Write Once, Run Anywhere"*. Phiên bản **Java 17 (LTS – Long-Term Support)** mang lại nhiều cải tiến vượt trội về hiệu năng bộ nhớ, cú pháp hiện đại (`Switch Expressions`, `Records`, `Pattern Matching`, `Sealed Classes`) và khả năng xử lý đa luồng an toàn.

Khi biên dịch chương trình Java, mã nguồn (`.java`) được trình biên dịch `javac` chuyển đổi thành mã trung gian **Bytecode (`.class`)**. Máy ảo **JVM (Java Virtual Machine)** cùng trình biên dịch tức thời **JIT (Just-In-Time Compiler)** sẽ dịch Bytecode sang mã máy bản địa tối ưu cho từng hệ điều hành.

```mermaid
flowchart LR
    A["Mã nguồn Java (.java)"] -->|"Trình biên dịch javac"| B["Java Bytecode (.class)"]
    B -->|"Nạp lớp (ClassLoader)"| C["Máy ảo JVM (JIT Compiler & Garbage Collector)"]
    C -->|"Thực thi mã máy"| D["Hệ điều hành (Windows / Linux / macOS)"]
```
_Hình 1: Quá trình chuyển đổi từ mã nguồn Java sang mã máy thông qua JVM_

#### **4.1.2 Framework Spring Boot & Spring Security (JWT + RBAC)**

**Spring Boot** là framework phát triển ứng dụng Java doanh nghiệp hàng đầu thuộc hệ sinh thái Spring. Spring Boot cung cấp cơ chế **Auto-Configuration**, **Inversion of Control (IoC) / Dependency Injection (DI)** và máy chủ Web nhúng (**Embedded Tomcat**), giúp triển khai các hệ thống RESTful API và Web MVC với cấu hình tối giản và độ ổn định cao.

Trong đề tài này, hệ thống được tổ chức theo kiến trúc **Modular Monolith** kết hợp phân tầng (**Layered Architecture**), chia thành 7 phân hệ nghiệp vụ độc lập nhưng dùng chung hạt nhân bảo mật và cơ sở dữ liệu:

```mermaid
flowchart TD
    subgraph ClientLayer ["Tầng Giao diện & Thiết bị Ngoại vi (Presentation & Edge AI)"]
        WebUI["Giao diện Web (Thymeleaf + Bootstrap 5 + Fetch API)"]
        PyCam["Python OpenCV Camera AI (cam-simulation/camera_client.py)"]
    end

    subgraph SecurityLayer ["Tầng Bảo mật (Spring Security 6 + JwtAuthFilter)"]
        JWT["Xác thực JWT Token & Phân quyền RBAC (@PreAuthorize)"]
    end

    subgraph AppModules ["Tầng Phân hệ Nghiệp vụ (Spring Boot Modular Monolith)"]
        M1["Module Core (User, Role, Department, Position, Auth)"]
        M2["Module Employee (Employee, Contract, SalaryHistory, FaceID Dataset)"]
        M3["Module Attendance (Shift, RawLog, AttendanceRecord, FaceAttendance)"]
        M4["Module Leave (LeaveType, LeaveBalance, LeaveRequest)"]
        M5["Module Academic (AcademicYear, Semester, SchoolClass, Subject)"]
        M6["Module Teaching & Scheduling (Qualification, Assignment, AutoScheduleEngine, Substitute)"]
        M7["Module Payroll (PayrollConfig, PayrollPeriod,Payslip, Tax & Insurance Engine)"]
    end

    subgraph DataLayer ["Tầng Lưu trữ (Persistence Layer)"]
        JPA["Spring Data JPA / Hibernate ORM + AES-256 Encryption Converter"]
        PG[("CSDL PostgreSQL")]
        Dataset[("Kho Ảnh Khuôn mặt Mẫu (cam-simulation/dataset/*.jpg)")]
    end

    WebUI --> JWT
    PyCam -->|"POST /api/v1/attendance/scan-face"| JWT
    JWT --> AppModules
    AppModules --> JPA
    M2 --> Dataset
    PyCam -->|"Hot-Reload & LBPH Recognition"| Dataset
    JPA --> PG
```
_Hình 2: Kiến trúc tổng quan của hệ thống School HRM trên nền tảng Spring Boot & Python AI_

#### **4.1.3 Giao diện Web với Thymeleaf, Bootstrap 5 & Fetch REST API**

Hệ thống kết hợp **Thymeleaf Template Engine** để quản lý bố cục khung trang thống nhất (`main-layout.html` gồm Sidebar điều hướng thông minh theo quyền, Header thông báo và khu vực nội dung động) với **Bootstrap 5** và **JavaScript Fetch API**. Mọi thao tác nghiệp vụ (tìm kiếm, phân trang, tạo nhân viên kèm chụp ảnh Webcam, xếp lịch tự động, duyệt bảng lương) đều giao tiếp qua các RESTful endpoint `/api/v1/**` trả về định dạng chuẩn `ApiResponse<T>`, mang lại trải nghiệm mượt mà như một ứng dụng Single Page Application (SPA).

#### **4.1.4 Hệ quản trị cơ sở dữ liệu PostgreSQL & Spring Data JPA / Hibernate**

**PostgreSQL** là hệ quản trị cơ sở dữ liệu quan hệ – đối tượng (ORDBMS) nổi tiếng với độ tin cậy cao, tuân thủ nghiêm ngặt chuẩn SQL và nguyên lý **ACID**. Hệ thống sử dụng **Spring Data JPA / Hibernate** để ánh xạ các thực thể hướng đối tượng sang các bảng quan hệ, kết hợp với bộ chuyển đổi `CccdEncryptionConverter` sử dụng thuật toán **AES-256** để tự động mã hóa số Căn cước công dân (`citizen_id`) trước khi ghi xuống đĩa và giải mã trong suốt khi đọc lên tầng ứng dụng.

#### **4.1.5 Cơ sở pháp lý và bài toán phân bổ định mức tiết dạy trường học**

Hệ thống hiện thực hóa chính xác các công thức định mức giảng dạy bậc THCS theo quy định của Bộ Giáo dục và Đào tạo:

1. **Định mức tiết dạy thực tế của giáo viên $g$ trong tuần ($ĐM_{\text{tuần}}(g)$):**
   $$ĐM_{\text{tuần}}(g) = \max\left(0,\; 19 - \max_{r \in \text{VaiTrò}(g)} \text{GiảmTrừ}(r)\right)$$
   Trong đó định mức chuẩn cấp THCS là **19 tiết/tuần** (Điều 6 Thông tư 05/2025/TT-BGDĐT); Giáo viên chủ nhiệm được giảm **4 tiết/tuần**, Tổ trưởng chuyên môn được giảm **3 tiết/tuần** (nguyên tắc chỉ lấy mức giảm cao nhất nếu kiêm nhiệm nhiều chức vụ theo Điều 11 Thông tư 05/2025/TT-BGDĐT).
2. **Nhu cầu tiết dạy của từng môn và từng lớp:** Mỗi lớp THCS học **25 tiết/tuần** cho 10 môn học bắt buộc:

_Bảng 4: Phân phối số tiết/tuần của 10 môn học bắt buộc cấp THCS_

| STT | Mã Ban | Môn học | Số tiết/năm (35 tuần) | Số tiết/tuần/lớp | Giới hạn tối đa/buổi/lớp |
|---|---|---|---:|---:|---:|
| 1 | `BAN-VAN` | Ngữ văn | 140 | **4 tiết** | 2 tiết |
| 2 | `BAN-TOAN` | Toán | 140 | **4 tiết** | 2 tiết |
| 3 | `BAN-NN1` | Ngoại ngữ 1 (Tiếng Anh) | 105 | **3 tiết** | 1 tiết |
| 4 | `BAN-KHTN` | Khoa học tự nhiên (Lí – Hóa – Sinh) | 140 | **4 tiết** | 2 tiết |
| 5 | `BAN-SUDIA` | Lịch sử và Địa lí | 105 | **3 tiết** | 1 tiết |
| 6 | `BAN-GDTC` | Giáo dục thể chất | 70 | **2 tiết** | 1 tiết |
| 7 | `BAN-NGHETHUAT` | Nghệ thuật (Âm nhạc & Mỹ thuật) | 70 | **2 tiết** | 1 tiết |
| 8 | `BAN-GDCD` | Giáo dục công dân | 35 | **1 tiết** | 1 tiết |
| 9 | `BAN-CN` | Công nghệ | 35 | **1 tiết** | 1 tiết |
| 10 | `BAN-TIN` | Tin học | 35 | **1 tiết** | 1 tiết |
| **Tổng** | **10 Ban** | **10 môn học bắt buộc** | **875 tiết/năm** | **25 tiết/tuần** | **Tối đa 5 tiết/buổi** |

---

### **4.2 Phân tích hệ thống**

#### **4.2.1 Đặc tả yêu cầu chức năng**

_Bảng 1: Danh sách chức năng chính của hệ thống School HRM_

| Nhóm người dùng | Chức năng con | Mô tả chi tiết |
|---|---|---|
| **Chức năng chung** | Đăng nhập & Xác thực JWT | Đăng nhập bằng tài khoản được cấp; hệ thống xác thực mật khẩu băm BCrypt và cấp phát JWT Token kèm thông tin vai trò (`RoleCode`) và mã nhân viên. |
| | Đăng xuất tài khoản | Kết thúc phiên làm việc và xóa thông tin xác thực trên trình duyệt. |
| | Chấm công Khuôn mặt AI | Đứng trước Camera AI (Python OpenCV hoặc Web Camera) để hệ thống tự động nhận diện khuôn mặt và ghi nhận lượt chấm công Vào ca (`IN`) hoặc Tan ca (`OUT`). |
| **Giáo viên & Nhân viên (`TEACHER`, `STAFF`)** | Xem Thời khóa biểu cá nhân | Xem lịch giảng dạy của riêng mình dưới dạng ma trận tuần (`Thứ 2 .. Thứ 7`, `Tiết 1 .. Tiết 10`) hoặc danh sách chi tiết từng tiết dạy. |
| | Xem Bảng công & Gửi giải trình | Tra cứu lịch sử chấm công hàng ngày (giờ đến, giờ về, số phút đi trễ/về sớm) và gửi đơn giải trình (`AttendanceExplanation`) khi có sai sót. |
| | Đăng ký Nghỉ phép & Xem Quỹ phép | Xem số ngày phép năm được cấp, đã dùng, còn lại và gửi đơn xin nghỉ phép trực tuyến. |
| | Quản lý Dạy thay & Nhật ký giảng dạy | Nhận lịch dạy thay được phân công, gửi yêu cầu nhờ dạy thay và cập nhật trạng thái hoàn thành tiết dạy. |
| | Xem Phiếu lương cá nhân | Xem chi tiết bảng lương hàng tháng (lương cơ bản, phụ cấp chức vụ, tiền dạy thừa giờ, các khoản trích nộp BHXH/BHYT/BHTN và thuế TNCN). |
| **Tổ trưởng Chuyên môn (`HEAD_OF_DEPARTMENT`)** | Xem Thời khóa biểu Tổ bộ môn | Theo dõi toàn bộ ma trận lịch giảng dạy của các giáo viên thuộc tổ bộ môn mình phụ trách (Phân quyền tầng `DEPARTMENT`). |
| | Quản lý Năng lực Chuyên môn | Cập nhật chứng chỉ/năng lực giảng dạy môn học (`TeacherSubjectQualification`) cho các giáo viên trong tổ. |
| | Duyệt nghỉ phép cấp Tổ & Phân công Dạy thay | Xem xét duyệt đơn xin nghỉ phép của giáo viên trong tổ và chỉ định giáo viên cùng chuyên môn dạy thay các tiết bị trống. |
| **Trưởng phòng Nhân sự (`HR_MANAGER`)** | Quản lý Hồ sơ Nhân sự & Tài khoản | Thêm mới, cập nhật, tìm kiếm, lọc hồ sơ nhân viên theo phòng ban; tạo tài khoản đăng nhập và **upload/chụp ảnh khuôn mặt mẫu Face ID**. |
| | Quản lý Vòng đời Nhân sự | Thực hiện chuyển đổi trạng thái nhân sự theo State Machine: Hoàn thành thử việc, Tạm đình chỉ, Quay lại làm việc, Nghỉ việc, Nghỉ hưu. |
| | Quản lý Tổ bộ môn & Chức danh | Thêm, sửa, xóa các tổ chuyên môn/phòng ban, cấu hình chức danh, phụ cấp trách nhiệm và số tiết giảm trừ định mức. |
| | Quản lý Hợp đồng & Giấy phép lao động | Lập hợp đồng lao động, kích hoạt/chấm dứt hợp đồng, theo dõi lịch sử lương và cảnh báo Visa/Work Permit sắp hết hạn. |
| | Quản lý Ca làm việc & Điểm danh | Cấu hình ca làm việc (`Shift`), giám sát luồng sự kiện Camera AI thời gian thực, tổng hợp công và phê duyệt giải trình chấm công. |
| | Quản lý Kỳ lương & Tính lương tự động | Cấu hình tham số bảo hiểm/thuế, mở kỳ lương tháng, chạy động cơ tính lương tự động cho toàn trường và trình duyệt bảng lương. |
| **Ban Giám hiệu (`BOARD_OF_DIRECTORS`)** | Quản lý Học vụ (Năm học, Học kỳ, Lớp, Môn) | Khởi tạo năm học, học kỳ, danh sách lớp học (gắn giáo viên chủ nhiệm) và danh mục môn học với số tiết chuẩn/tuần. |
| | Động cơ Phân bổ & Xếp Thời khóa biểu Tự động | Cấu hình chính sách xếp lịch (`SchoolSchedulingPolicy`), chạy thuật toán tự động phân bổ giáo viên và tự động xếp thời khóa biểu cho toàn bộ các lớp trong học kỳ. |
| | Kiểm duyệt & Xuất bản Thời khóa biểu | Xem ma trận thời khóa biểu toàn trường (Phân quyền tầng `ALL`), kiểm tra xung đột, khóa (`LOCK`) và công bố (`PUBLISH`) thời khóa biểu. |
| | Phê duyệt Bảng lương & Báo cáo Tổng hợp | Phê duyệt bảng lương (`APPROVED`), xác nhận chi trả (`PAID`) và theo dõi thống kê điều hành toàn trường trên Dashboard. |

---

#### **4.2.2 Đặc tả yêu cầu phi chức năng**

#####  **Bảo mật (Security)**
- **Mã hóa mật khẩu & Xác thực JWT:** Mật khẩu người dùng được băm một chiều bằng thuật toán **BCrypt** trước khi lưu vào bảng `users`. Phiên đăng nhập được xác thực phi trạng thái qua **JSON Web Token (JWT)** ký bằng thuật toán HMAC-SHA256.
- **Mã hóa dữ liệu định danh nhạy cảm (AES-256):** Số Căn cước công dân (`citizen_id`) của nhân sự được tự động mã hóa hai chiều bằng chuẩn **AES-256** thông qua `CccdEncryptionConverter` ở tầng JPA trước khi lưu xuống PostgreSQL.
- **Phân quyền 3 tầng dữ liệu (3-Tier Data Scoping & RBAC):** Áp dụng kiểm soát truy cập chặt chẽ ở cả tầng Method (`@PreAuthorize`) và tầng dữ liệu nghiệp vụ (`ALL` cho Ban Giám hiệu/HR, `DEPARTMENT` cho Tổ trưởng chuyên môn, `INDIVIDUAL` cho Giáo viên).

#####  **Hiệu năng (Performance)**
- **Nhận diện khuôn mặt thời gian thực:** Luồng xử lý ảnh OpenCV Haar Cascade + LBPH mất trung bình `< 15ms/khung hình`, kết hợp cơ chế gửi HTTP bất đồng bộ (`Multi-threaded Async Worker`) và cơ chế chống trùng lặp (`Cooldown 15–30 giây`) giúp Camera hoạt động mượt ở tốc độ 30 FPS mà không gây nghẽn mạng.
- **Thuật toán xếp thời khóa biểu tốc độ cao:** Động cơ xếp lịch tự động 2 giai đoạn giải bài toán phân bổ 30 giáo viên và xếp 25 tiết/tuần cho toàn bộ các lớp trong trường với thời gian thực thi `< 1.5 giây`.

#####  **Tính toàn vẹn và Độ tin cậy (Integrity & Reliability)**
- **Kiểm soát giao dịch (`@Transactional`):** Toàn bộ các nghiệp vụ phức hợp như tạo nhân viên kèm tạo tài khoản và khởi tạo quỹ phép, duyệt nghỉ phép kèm sinh yêu cầu dạy thay, hoặc tính bảng lương hàng loạt đều được bọc trong giao dịch CSDL đảm bảo tính nguyên tử (Atomicity).
- **Kiểm soát trạng thái bằng State Machine:** Ngăn chặn tuyệt đối các thao tác chuyển trạng thái bất hợp lệ (ví dụ: không thể sửa bảng lương đã khóa `APPROVED`/`PAID`, không thể xóa tiết học trong thời khóa biểu đã `PUBLISHED`).

#####  **Khả năng mở rộng và Tương thích (Scalability & Compatibility)**
- Mã nguồn được chia theo từng module độc lập (`core`, `employee`, `attendance`, `leave`, `academic`, `teaching`, `payroll`), dễ dàng nâng cấp hoặc tách thành các Microservices khi mở rộng quy mô lên hệ thống liên trường.
- Giao diện Web chuẩn Responsive với Bootstrap 5, tương thích hoàn toàn trên cả máy tính để bàn, laptop và máy tính bảng.

---

### **4.3 Phân tích thiết kế hệ thống**

#### **4.3.1 Biểu đồ Use Case**

```mermaid
flowchart LR
    subgraph Actors ["Tác nhân hệ thống"]
        A1["Ban Giám hiệu (BOARD_OF_DIRECTORS)"]
        A2["Trưởng phòng Nhân sự (HR_MANAGER)"]
        A3["Tổ trưởng Chuyên môn (HEAD_OF_DEPARTMENT)"]
        A4["Giáo viên / Nhân viên (TEACHER / STAFF)"]
        A5["Thiết bị Máy Chấm công (Attendance Terminal / Simulator)"]
    end

    subgraph UC_System ["Hệ thống Quản lý Nhân sự & Điều hành Giảng dạy Trường học (School HRM)"]
        UC1(["Đăng nhập & Xác thực JWT"])
        UC2(["Quản lý Hồ sơ Nhân sự & Tài khoản Hệ thống"])
        UC3(["Quản lý Tổ bộ môn, Chức danh & Hợp đồng lao động"])
        UC4(["Tiếp nhận Sự kiện Chấm công & Tổng hợp Bảng công"])
        UC5(["Đăng ký Nghỉ phép, Duyệt phép & Tự động Tạo phiếu Dạy thay"])
        UC6(["Quản lý Năm học, Học kỳ, Lớp học & Môn học"])
        UC7(["Phân bổ Giáo viên & Xếp Thời khóa biểu Tự động 2 Giai đoạn"])
        UC8(["Xem Thời khóa biểu Ma trận theo Phân quyền 3 Tầng"])
        UC9(["Tính lương Tự động, Phụ cấp Thừa giờ, BHXH & Thuế TNCN"])
    end

    A1 --> UC1
    A1 --> UC6
    A1 --> UC7
    A1 --> UC8
    A1 --> UC9

    A2 --> UC1
    A2 --> UC2
    A2 --> UC3
    A2 --> UC4
    A2 --> UC5
    A2 --> UC9

    A3 --> UC1
    A3 --> UC5
    A3 --> UC8

    A4 --> UC1
    A4 --> UC4
    A4 --> UC5
    A4 --> UC8
    A4 --> UC9

    A5 --> UC4
```
_Hình 3: Biểu đồ Use Case tổng quát của hệ thống School HRM_

```mermaid
flowchart LR
    BGH["Ban Giám hiệu & Trưởng phòng Nhân sự"]
    BGH --> UC_B1(["Quản lý Hồ sơ Nhân viên & Tạo Tài khoản"])
    BGH --> UC_B2(["Quản lý Vòng đời Nhân sự (Thử việc / Chính thức / Nghỉ việc)"])
    BGH --> UC_B3(["Quản lý 10 Tổ Bộ môn & Chức danh"])
    BGH --> UC_B4(["Quản lý Hợp đồng & Lịch sử Lương"])
    BGH --> UC_B5(["Cấu hình Chính sách & Xếp TKB Tự động Học kỳ"])
    BGH --> UC_B6(["Khóa & Xuất bản Thời khóa biểu Toàn trường"])
    BGH --> UC_B7(["Tổng hợp Công, Tính lương & Phê duyệt Bảng lương"])
    UC_B1 -.->|"<<include>>"| UC_B2
```
_Hình 4: Biểu đồ Use Case chức năng của Ban Giám hiệu và Trưởng phòng Nhân sự_

```mermaid
flowchart LR
    HOD["Tổ trưởng Chuyên môn (HEAD_OF_DEPARTMENT)"]
    HOD --> UC_H1(["Xem Ma trận Thời khóa biểu Giáo viên trong Tổ"])
    HOD --> UC_H2(["Quản lý Năng lực Chuyên môn Giáo viên trong Tổ"])
    HOD --> UC_H3(["Phê duyệt Đơn xin nghỉ phép cấp Bộ môn"])
    HOD --> UC_H4(["Phân công Giáo viên Dạy thay tiết trống"])
    UC_H3 -.->|"<<extend>>"| UC_H4
```
_Hình 5: Biểu đồ Use Case chức năng của Tổ trưởng Chuyên môn_

```mermaid
flowchart LR
    GV["Giáo viên / Nhân viên (TEACHER / STAFF)"]
    GV --> UC_T1(["Chấm công Vào ca / Tan ca (IN / OUT)"])
    GV --> UC_T2(["Xem Thời khóa biểu Cá nhân"])
    GV --> UC_T3(["Xem Bảng công & Gửi Đơn giải trình"])
    GV --> UC_T4(["Đăng ký Nghỉ phép & Tra cứu Quỹ phép"])
    GV --> UC_T5(["Nhận lịch Dạy thay & Ghi nhận Nhật ký tiết dạy"])
    GV --> UC_T6(["Xem Phiếu lương chi tiết hàng tháng"])
```
_Hình 6: Biểu đồ Use Case chức năng của Giáo viên và Nhân viên_

---

#### **4.3.2 Biểu đồ Tuần tự (Sequence Diagrams)**

##### **1. Biểu đồ tuần tự chức năng Đăng nhập và Cấp phát JWT Token**

```mermaid
sequenceDiagram
    actor User as Người dùng
    participant UI as Giao diện Đăng nhập (/login)
    participant AuthCtrl as AuthController
    participant UserSvc as UserService / JwtUtils
    participant DB as CSDL PostgreSQL

    User->>UI: Nhập Username/Email & Mật khẩu, nhấn "Đăng nhập"
    UI->>AuthCtrl: POST /api/v1/auth/login (username, password)
    AuthCtrl->>DB: Truy vấn tài khoản theo Username hoặc Email
    DB-->>AuthCtrl: Trả về thực thể User + Role + Employee
    alt Tài khoản không tồn tại hoặc sai mật khẩu BCrypt
        AuthCtrl-->>UI: HTTP 401 Unauthorized (Thông báo lỗi xác thực)
        UI-->>User: Hiển thị thông báo "Sai tên đăng nhập hoặc mật khẩu"
    else Thông tin hợp lệ & Tài khoản đang ACTIVE
        AuthCtrl->>UserSvc: Sinh JWT Token (chứa username, roleCode, employeeId)
        UserSvc-->>AuthCtrl: Trả về chuỗi JWT Token
        AuthCtrl-->>UI: HTTP 200 OK (token, username, role, employeeId, fullName)
        UI->>UI: Lưu JWT Token vào localStorage & chuyển hướng về Dashboard (/)
        UI-->>User: Hiển thị giao diện làm việc theo phân quyền
    end
```
_Hình 7: Biểu đồ tuần tự đăng nhập và xác thực JWT_

##### **2. Biểu đồ tuần tự Quản lý Hồ sơ Nhân viên, Khởi tạo Tài khoản và Quỹ phép năm**

```mermaid
sequenceDiagram
    actor HR as Trưởng phòng Nhân sự
    participant UI as Giao diện Nhân sự (/employees)
    participant EmpCtrl as EmployeeController
    participant EmpSvc as EmployeeServiceImpl
    participant LeaveSvc as LeaveBalanceService
    participant DB as CSDL PostgreSQL

    HR->>UI: Nhập thông tin hồ sơ nhân viên, phòng ban, chức vụ & thông tin tài khoản
    UI->>EmpCtrl: POST /api/v1/employees (EmployeeCreateRequest)
    EmpCtrl->>EmpSvc: createEmployee(request)
    EmpSvc->>DB: Kiểm tra trùng Mã NV, Email, CCCD (tự động mã hóa AES-256)
    EmpSvc->>DB: Tạo tài khoản User mới (mã hóa mật khẩu BCrypt, gán RoleCode)
    EmpSvc->>DB: Lưu thực thể Employee (trạng thái WORKING, liên kết User, Department, Position)
    EmpSvc->>LeaveSvc: initializeBalanceForEmployee(savedEmployee, currentYear, 12 ngày)
    LeaveSvc->>DB: Khởi tạo bản ghi LeaveBalance (totalDays = 12, usedDays = 0)
    DB-->>EmpSvc: Hoàn tất giao dịch (@Transactional)
    EmpSvc-->>EmpCtrl: EmployeeResponse
    EmpCtrl-->>UI: HTTP 201 Created
    UI-->>HR: Hiển thị thông báo thành công & cập nhật danh sách nhân sự
```
_Hình 8: Biểu đồ tuần tự quản lý hồ sơ nhân viên, khởi tạo tài khoản và quỹ phép năm_

##### **3. Biểu đồ tuần tự Ghi nhận Dữ liệu từ Thiết bị Máy chấm công và Tổng hợp Công theo Ca làm việc**

```mermaid
sequenceDiagram
    actor GV as Giáo viên / Nhân viên
    participant Device as Máy Chấm công (hoặc Device Simulator)
    participant AttCtrl as FaceAttendanceController / RawLogController
    participant RawSvc as AttendanceRawLogServiceImpl
    participant AggSvc as AttendanceAggregationServiceImpl
    participant DB as CSDL PostgreSQL

    GV->>Device: Thực hiện chấm công tại thiết bị (Quét mặt / Quẹt thẻ)
    Device->>AttCtrl: POST /api/v1/attendance/scan-face (employee_code, device_id, event_time)
    AttCtrl->>DB: Tìm nhân viên theo employeeCode & lấy danh sách log trong ngày
    alt Khoảng cách từ lần chấm gần nhất < 30 giây (Cooldown chống trùng lặp)
        AttCtrl-->>Device: Status = "COOLDOWN" (Đã ghi nhận trước đó)
    else Hợp lệ (Lần đầu trong ngày -> IN, Lần tiếp theo -> OUT)
        AttCtrl->>RawSvc: recordEvent(employeeId, eventTime, eventType=IN/OUT, source=FACE)
        RawSvc->>DB: Lưu bản ghi gốc vào bảng AttendanceRawLog
        RawSvc->>AggSvc: aggregateForEmployeeAndDate(employeeId, workDate)
        AggSvc->>DB: Đối chiếu Ca làm việc (Shift), tính LateMinutes, EarlyLeaveMinutes, WorkedMinutes
        AggSvc->>DB: Cập nhật bảng tổng hợp AttendanceRecord & Attendance
        AttCtrl-->>Device: Status = "SUCCESS", type = IN/OUT, time, attendanceStatus
    end
```
_Hình 9: Biểu đồ tuần tự ghi nhận dữ liệu từ thiết bị máy chấm công và tổng hợp công theo ca làm việc_

##### **4. Biểu đồ tuần tự Quy trình Xin nghỉ phép, Duyệt phép và Tự động tạo Yêu cầu Dạy thay**

```mermaid
sequenceDiagram
    actor GV as Giáo viên
    actor Manager as Tổ trưởng / Trưởng phòng NS
    participant LeaveCtrl as LeaveRequestController
    participant LeaveSvc as LeaveRequestServiceImpl
    participant SubSvc as SubstituteRequestService
    participant DB as CSDL PostgreSQL

    GV->>LeaveCtrl: POST /api/v1/leaves/requests (leaveTypeId, startDate, endDate, reason)
    LeaveCtrl->>LeaveSvc: createRequest(request)
    LeaveSvc->>DB: Kiểm tra số dư phép khả dụng (Remaining >= RequestedDays)
    LeaveSvc->>DB: Tăng số ngày phép đang chờ duyệt (pendingDays) & Lưu đơn (PENDING_DEPT / PENDING_HR)
    LeaveSvc-->>GV: Thông báo gửi đơn nghỉ phép thành công

    Manager->>LeaveCtrl: POST /api/v1/leaves/requests/{id}/approve
    LeaveCtrl->>LeaveSvc: approveByHr(id, approverId, comment)
    LeaveSvc->>DB: Chuyển trạng thái đơn -> APPROVED & Khấu trừ chính thức vào LeaveBalance
    LeaveSvc->>DB: Tự động ghi nhận trạng thái chấm công ON_LEAVE cho các ngày nghỉ
    LeaveSvc->>DB: Truy vấn các tiết giảng dạy (ScheduleSlot) của giáo viên trong khoảng ngày nghỉ
    loop Với mỗi tiết dạy bị ảnh hưởng trong thời khóa biểu đã xuất bản
        LeaveSvc->>SubSvc: Tự động khởi tạo phiếu yêu cầu dạy thay (SubstituteRequest = OPEN)
    end
    LeaveSvc-->>Manager: Hoàn tất phê duyệt & thông báo số tiết cần bố trí dạy thay
```
_Hình 10: Biểu đồ tuần tự quy trình xin nghỉ phép, duyệt phép và tự động tạo phiếu dạy thay_

##### **5. Biểu đồ tuần tự Phân bổ Giáo viên và Sinh Thời khóa biểu Tự động 2 Giai đoạn**

```mermaid
sequenceDiagram
    actor BGH as Ban Giám hiệu
    participant UI as Giao diện Thời khóa biểu (/scheduling)
    participant AutoCtrl as AutoScheduleController
    participant Engine as AutoScheduleEngineServiceImpl
    participant DB as CSDL PostgreSQL

    BGH->>UI: Chọn Học kỳ & nhấn "Phân bổ GV & Xếp TKB Tự động Toàn trường"
    UI->>AutoCtrl: POST /api/v1/scheduling/auto-generate?semesterId={id}&overwrite=true
    AutoCtrl->>Engine: autoAllocateAndGenerateSemesterSchedule(semesterId, true)
    Engine->>DB: Nạp Chính sách xếp lịch (SchoolSchedulingPolicy), Lớp học, Môn học, Giáo viên & Năng lực
    
    rect rgb(235, 248, 255)
        Note over Engine,DB: GIAI ĐOẠN 1: Tự động phân bổ Giáo viên cho từng Lớp & Môn học
        Engine->>Engine: Tính định mức tuần thực tế của từng GV: ĐM = 19 - max(Giảm trừ GVCN 4, Tổ trưởng 3)
        Engine->>Engine: Ưu tiên gán GVCN dạy môn chuyên môn tại lớp chủ nhiệm
        Engine->>Engine: Phân bổ các lớp còn lại cho GV trong tổ có tải thấp nhất & không vượt trần thừa giờ
        Engine->>DB: Lưu danh sách phân công TeachingAssignment
    end

    rect rgb(240, 253, 244)
        Note over Engine,DB: GIAI ĐOẠN 2: Tự động rải tiết vào Thời khóa biểu Học kỳ
        Engine->>Engine: Khởi tạo lưới tiết học (Thứ 2..Thứ 7, Tiết 1..5 sáng, Tiết 6..10 chiều)
        Engine->>Engine: Cố định Tiết 1 Thứ 2 (Chào cờ) & Tiết 5 Thứ 7 (Sinh hoạt lớp với GVCN)
        Engine->>Engine: Sắp xếp môn học theo độ khó (Toán, Văn, KHTN trước) & chấm điểm Heuristic cho từng ô
        Engine->>Engine: Kiểm tra ràng buộc cứng (Không trùng GV, không trùng lớp, <= 2 tiết/môn/buổi, <= 5 tiết/buổi)
        Engine->>DB: Lưu ClassSchedule & toàn bộ các tiết ScheduleSlot
    end

    Engine-->>AutoCtrl: AutoScheduleResultResponse (Thống kê số lớp, số tiết, tải GV, cảnh báo)
    AutoCtrl-->>UI: HTTP 200 OK
    UI-->>BGH: Hiển thị báo cáo kết quả phân bổ & tự động tải Ma trận Thời khóa biểu
```
_Hình 11: Biểu đồ tuần tự phân bổ giáo viên và sinh thời khóa biểu tự động 2 giai đoạn_

##### **6. Biểu đồ tuần tự Xem Thời khóa biểu Ma trận Giáo viên theo Phân quyền 3 Tầng**

```mermaid
sequenceDiagram
    actor User as Người dùng (BGH / Tổ trưởng / Giáo viên)
    participant UI as Giao diện Thời khóa biểu (/scheduling)
    participant MatrixCtrl as ScheduleSlotController
    participant MatrixSvc as ScheduleSlotServiceImpl
    participant DB as CSDL PostgreSQL

    User->>UI: Mở tab "TKB Theo Giáo viên (Ma trận)" & chọn Học kỳ
    UI->>MatrixCtrl: GET /api/v1/scheduling/slots/teacher-matrix?semesterId={id}
    MatrixCtrl->>MatrixSvc: getTeacherScheduleMatrix(semesterId, currentUser)
    MatrixSvc->>DB: Xác định RoleCode và Employee gắn với tài khoản đăng nhập
    alt Vai trò là BOARD_OF_DIRECTORS, SUPER_ADMIN hoặc HR_MANAGER
        MatrixSvc->>DB: Lấy danh sách toàn bộ giáo viên và toàn bộ tiết dạy trong trường (Scope = ALL)
    else Vai trò là HEAD_OF_DEPARTMENT (Tổ trưởng Chuyên môn)
        MatrixSvc->>DB: Chỉ lấy các giáo viên cùng thuộc Tổ bộ môn (departmentId) của Tổ trưởng (Scope = DEPARTMENT)
    else Vai trò là TEACHER hoặc STAFF
        MatrixSvc->>DB: Chỉ lấy duy nhất dữ liệu thời khóa biểu của chính giáo viên đang đăng nhập (Scope = INDIVIDUAL)
    end
    DB-->>MatrixSvc: Danh sách giáo viên và các tiết ScheduleSlot tương ứng
    MatrixSvc-->>MatrixCtrl: TeacherScheduleMatrixResponse (scope, departmentName, rows)
    MatrixCtrl-->>UI: HTTP 200 OK
    UI-->>User: Hiển thị bảng ma trận (Giáo viên | Thứ 2 | Thứ 3 | Thứ 4 | Thứ 5 | Thứ 6 | Thứ 7)
```
_Hình 12: Biểu đồ tuần tự xem thời khóa biểu ma trận giáo viên theo phân quyền 3 tầng_

##### **7. Biểu đồ tuần tự Quy trình Tính lương, Phụ cấp Thừa giờ, Bảo hiểm và Phê duyệt Bảng lương**

```mermaid
sequenceDiagram
    actor HR as Trưởng phòng Nhân sự
    actor BGH as Ban Giám hiệu
    participant PayCtrl as PayrollController
    participant PaySvc as PayrollServiceImpl
    participant DB as CSDL PostgreSQL

    HR->>PayCtrl: POST /api/v1/payroll/periods/{periodId}/calculate
    PayCtrl->>PaySvc: calculatePayrollForPeriod(periodId)
    PaySvc->>DB: Kiểm tra kỳ lương đang ở trạng thái OPEN hoặc REVIEWED
    PaySvc->>DB: Nạp PayrollConfig (Tỷ lệ BHXH 8%, BHYT 1.5%, BHTN 1%, Giảm trừ bản thân 11tr, Người phụ thuộc 4.4tr)
    loop Với mỗi Nhân viên đang làm việc và có Hợp đồng ACTIVE
        PaySvc->>DB: Đếm số ngày công thực tế (AttendanceRecord) & số ngày nghỉ phép hưởng lương
        PaySvc->>DB: Tổng hợp số tiết dạy thực tế, số tiết dạy thay & tính tiền dạy thừa giờ
        PaySvc->>PaySvc: Tính Tổng thu nhập (Gross), Khấu trừ Bảo hiểm, Thu nhập tính thuế & Thuế TNCN lũy tiến 7 bậc
        PaySvc->>DB: Lưu Payslip và chi tiết các khoản cấu thành PayslipItem
    end
    PaySvc-->>HR: Trả về danh sách phiếu lương đã tính toán

    HR->>PayCtrl: POST /api/v1/payroll/periods/{periodId}/submit-review
    PayCtrl->>DB: Chuyển trạng thái kỳ lương: OPEN -> REVIEWED

    BGH->>PayCtrl: POST /api/v1/payroll/periods/{periodId}/approve
    PayCtrl->>DB: Chuyển trạng thái kỳ lương: REVIEWED -> APPROVED (Khóa toàn bộ Payslip)

    BGH->>PayCtrl: POST /api/v1/payroll/periods/{periodId}/mark-paid
    PayCtrl->>DB: Chuyển trạng thái kỳ lương: APPROVED -> PAID
```
_Hình 13: Biểu đồ tuần tự quy trình tính lương và phê duyệt bảng lương theo State Machine_

---

#### **4.3.3 Biểu đồ Lớp (Class Diagram)**

```mermaid
classDiagram
    class BaseEntity {
        <<abstract>>
        +Long id
        +LocalDateTime createdAt
        +LocalDateTime updatedAt
        +String createdBy
        +String updatedBy
    }

    class User {
        +String username
        +String passwordHash
        +String email
        +String phone
        +UserStatus status
    }

    class Role {
        +RoleCode roleCode
        +String description
    }

    class Department {
        +String name
        +String code
        +String description
        +Long managerId
    }

    class Position {
        +String name
        +String code
        +BigDecimal baseAllowance
        +Integer standardTeachingHours
        +Integer reducedHours
    }

    class Employee {
        +String employeeCode
        +String fullName
        +LocalDate dateOfBirth
        +String gender
        +String email
        +String phone
        +String citizenId
        +String faceImageUrl
        +EmployeeStatus status
        +Integer dependentCount
        +changeStatus(EmployeeStatus target)
    }

    class Contract {
        +String contractNumber
        +ContractType contractType
        +LocalDate startDate
        +LocalDate endDate
        +BigDecimal baseSalary
        +BigDecimal hourlyRate
        +ContractStatus status
    }

    class Shift {
        +String code
        +String name
        +LocalTime startTime
        +LocalTime endTime
        +Integer graceMinutes
        +Integer breakMinutes
    }

    class AttendanceRawLog {
        +LocalDateTime eventTime
        +AttendanceEventType eventType
        +AttendanceSource source
        +String deviceId
    }

    class AttendanceRecord {
        +LocalDate workDate
        +LocalDateTime firstCheckIn
        +LocalDateTime lastCheckOut
        +Integer lateMinutes
        +Integer earlyLeaveMinutes
        +Integer workedMinutes
        +AttendanceStatus status
        +Boolean locked
    }

    class LeaveBalance {
        +Integer year
        +BigDecimal totalDays
        +BigDecimal usedDays
        +BigDecimal pendingDays
        +getRemainingDays()
    }

    class LeaveRequest {
        +LocalDate startDate
        +LocalDate endDate
        +BigDecimal totalDays
        +String reason
        +LeaveRequestStatus status
    }

    class SchoolClass {
        +String name
        +Integer gradeLevel
        +String roomName
        +Integer studentCount
    }

    class Subject {
        +String code
        +String name
        +Integer defaultPeriodsPerWeek
        +BigDecimal coefficient
    }

    class TeachingAssignment {
        +Integer assignedHoursPerWeek
        +Integer totalAssignedHours
    }

    class ClassSchedule {
        +String name
        +ScheduleStatus status
        +Integer version
    }

    class ScheduleSlot {
        +DayOfWeek dayOfWeek
        +Integer period
        +String roomName
        +SlotStatus status
    }

    class SubstituteRequest {
        +LocalDate teachDate
        +SubstituteStatus status
        +String reason
    }

    class PayrollPeriod {
        +Integer month
        +Integer year
        +PayrollStatus status
    }

    class Payslip {
        +BigDecimal standardWorkDays
        +BigDecimal actualWorkDays
        +BigDecimal baseSalarySnap
        +BigDecimal positionAllowance
        +BigDecimal overtimePay
        +BigDecimal bhxhEmployee
        +BigDecimal bhytEmployee
        +BigDecimal bhtnEmployee
        +BigDecimal personalIncomeTax
        +BigDecimal netSalary
    }

    BaseEntity <|-- User
    BaseEntity <|-- Employee
    BaseEntity <|-- Department
    BaseEntity <|-- Position
    BaseEntity <|-- Contract
    BaseEntity <|-- AttendanceRawLog
    BaseEntity <|-- AttendanceRecord
    BaseEntity <|-- LeaveRequest
    BaseEntity <|-- ClassSchedule
    BaseEntity <|-- ScheduleSlot
    BaseEntity <|-- Payslip

    Role "1" --> "0..*" User
    User "0..1" <-- "1" Employee
    Department "1" --> "0..*" Employee
    Position "1" --> "0..*" Employee
    Employee "1" --> "0..*" Contract
    Employee "1" --> "0..*" AttendanceRawLog
    Employee "1" --> "0..*" AttendanceRecord
    Shift "1" --> "0..*" AttendanceRecord
    Employee "1" --> "0..*" LeaveBalance
    Employee "1" --> "0..*" LeaveRequest
    Employee "1" --> "0..*" TeachingAssignment
    SchoolClass "1" --> "0..*" TeachingAssignment
    Subject "1" --> "0..*" TeachingAssignment
    SchoolClass "1" --> "0..*" ClassSchedule
    ClassSchedule "1" --> "0..*" ScheduleSlot
    TeachingAssignment "0..1" --> "0..*" ScheduleSlot
    ScheduleSlot "1" --> "0..*" SubstituteRequest
    PayrollPeriod "1" --> "0..*" Payslip
    Employee "1" --> "0..*" Payslip
```
_Hình 14: Biểu đồ Lớp (Class Diagram) tổng thể của hệ thống School HRM_

---

#### **4.3.4 Thiết kế Cơ sở dữ liệu**

##### **A. Cấu trúc bảng cơ sở dùng chung (`BaseEntity`)**

_Bảng 2: BaseEntity – Cấu trúc các cột kiểm toán (Auditing) dùng chung cho tất cả các bảng_

| STT | COLUMN | DATATYPE | CONSTRAINT | DESCRIPTION |
|---:|---|---|---|---|
| 1 | `id` | `BIGSERIAL` | `PRIMARY KEY` | Khóa chính tự tăng của bản ghi |
| 2 | `created_at` | `TIMESTAMP` | `NOT NULL` | Thời điểm tạo bản ghi (Spring Auditing `@CreatedDate`) |
| 3 | `updated_at` | `TIMESTAMP` | `NULL` | Thời điểm cập nhật bản ghi gần nhất (`@LastModifiedDate`) |
| 4 | `created_by` | `VARCHAR(100)` | `NULL` | Tài khoản người tạo bản ghi (`@CreatedBy`) |
| 5 | `updated_by` | `VARCHAR(100)` | `NULL` | Tài khoản người chỉnh sửa gần nhất (`@LastModifiedBy`) |

##### **B. Danh sách các bảng cơ sở dữ liệu chính trong hệ thống**

_Bảng 3: Danh sách chi tiết các bảng trong cơ sở dữ liệu PostgreSQL của hệ thống School HRM_

| STT | TÊN BẢNG / CỘT | KIỂU DỮ LIỆU | RÀNG BUỘC | MÔ TẢ CHI TIẾT |
|---:|---|---|---|---|
| **1** | **`roles`** | | | **Bảng danh mục vai trò phân quyền** |
| | `role_code` | `VARCHAR(50)` | `UNIQUE, NOT NULL` | Mã vai trò (`SUPER_ADMIN`, `BOARD_OF_DIRECTORS`, `HR_MANAGER`, `HEAD_OF_DEPARTMENT`, `TEACHER`, `STAFF`) |
| | `description` | `VARCHAR(255)` | `NULL` | Mô tả chi tiết quyền hạn của vai trò |
| | *Kế thừa `BaseEntity`* | | | |
| **2** | **`users`** | | | **Bảng tài khoản người dùng đăng nhập hệ thống** |
| | `username` | `VARCHAR(50)` | `UNIQUE, NOT NULL` | Tên đăng nhập |
| | `password_hash` | `VARCHAR(255)` | `NOT NULL` | Mật khẩu đã băm bằng thuật toán BCrypt |
| | `email` | `VARCHAR(100)` | `UNIQUE, NOT NULL` | Địa chỉ email đăng nhập và nhận thông báo |
| | `phone` | `VARCHAR(20)` | `NULL` | Số điện thoại liên hệ |
| | `role_id` | `BIGINT` | `FK -> roles(id), NOT NULL` | Vai trò phân quyền của tài khoản |
| | `status` | `VARCHAR(20)` | `NOT NULL` | Trạng thái (`ACTIVE`, `INACTIVE`, `SUSPENDED`) |
| | *Kế thừa `BaseEntity`* | | | |
| **3** | **`departments`** | | | **Bảng Tổ bộ môn chuyên môn / Phòng ban hành chính** |
| | `code` | `VARCHAR(20)` | `UNIQUE, NOT NULL` | Mã ban (VD: `BAN-VAN`, `BAN-TOAN`, `BAN-KHTN`...) |
| | `name` | `VARCHAR(100)` | `UNIQUE, NOT NULL` | Tên tổ bộ môn hoặc phòng ban |
| | `description` | `VARCHAR(255)` | `NULL` | Mô tả chức năng, nhiệm vụ chuyên môn |
| | `manager_id` | `BIGINT` | `NULL` | ID nhân sự giữ chức Tổ trưởng / Trưởng phòng |
| | *Kế thừa `BaseEntity`* | | | |
| **4** | **`positions`** | | | **Bảng danh mục Chức vụ & Định mức tiết dạy** |
| | `code` | `VARCHAR(20)` | `UNIQUE, NOT NULL` | Mã chức danh (`POS-GV`, `POS-TTCM`, `POS-HT`...) |
| | `name` | `VARCHAR(100)` | `NOT NULL` | Tên chức vụ (Giáo viên, Tổ trưởng CM, Hiệu trưởng...) |
| | `base_allowance` | `NUMERIC(15,2)` | `NULL` | Phụ cấp chức vụ/trách nhiệm hàng tháng (VNĐ) |
| | `standard_teaching_hours` | `INTEGER` | `NULL` | Định mức tiết dạy chuẩn/tuần (THCS: 19 tiết) |
| | `reduced_hours` | `INTEGER` | `NULL` | Số tiết được giảm trừ định mức/tuần (Tổ trưởng: 3 tiết) |
| | *Kế thừa `BaseEntity`* | | | |
| **5** | **`employees`** | | | **Bảng hồ sơ Nhân sự / Giáo viên** |
| | `user_id` | `BIGINT` | `FK -> users(id), UNIQUE` | Tài khoản đăng nhập liên kết 1-1 |
| | `employee_code` | `VARCHAR(20)` | `UNIQUE, NOT NULL` | Mã nhân sự (đồng thời là tên file ảnh mẫu `<Mã_NV>.jpg`) |
| | `full_name` | `VARCHAR(100)` | `NOT NULL` | Họ và tên đầy đủ |
| | `date_of_birth` | `DATE` | `NULL` | Ngày tháng năm sinh |
| | `gender` | `VARCHAR(10)` | `NULL` | Giới tính (`NAM`, `NU`, `KHAC`) |
| | `email` | `VARCHAR(100)` | `UNIQUE, NOT NULL` | Email công vụ |
| | `phone` | `VARCHAR(20)` | `UNIQUE, NULL` | Số điện thoại di động |
| | `citizen_id` | `VARCHAR(255)` | `UNIQUE, NOT NULL` | Số CCCD (được mã hóa AES-256 tự động) |
| | `teacher_type` | `VARCHAR(20)` | `NULL` | Phân loại (`LOCAL`, `EXPAT`, `BILINGUAL`) |
| | `department_id` | `BIGINT` | `FK -> departments(id), NOT NULL` | Tổ bộ môn / Phòng ban trực thuộc |
| | `position_id` | `BIGINT` | `FK -> positions(id), NOT NULL` | Chức vụ hiện tại |
| | `join_date` | `DATE` | `NULL` | Ngày tiếp nhận công tác |
| | `status` | `VARCHAR(20)` | `NOT NULL` | Trạng thái (`PROBATION`, `WORKING`, `SUSPENDED`, `RESIGNED`, `RETIRED`) |
| | `dependent_count` | `INTEGER` | `NULL` | Số người phụ thuộc giảm trừ gia cảnh thuế TNCN |
| | `face_image_url` | `VARCHAR(255)` | `NULL` | Đường dẫn API ảnh khuôn mặt mẫu dùng cho Face ID |
| | *Kế thừa `BaseEntity`* | | | |
| **6** | **`contracts`** | | | **Bảng Hợp đồng lao động** |
| | `employee_id` | `BIGINT` | `FK -> employees(id), NOT NULL` | Nhân viên ký hợp đồng |
| | `contract_number` | `VARCHAR(50)` | `UNIQUE, NOT NULL` | Số hiệu hợp đồng lao động |
| | `contract_type` | `VARCHAR(30)` | `NOT NULL` | Loại hợp đồng (`PROBATION`, `FIXED_TERM`, `INDEFINITE`, `VISITING`) |
| | `start_date` | `DATE` | `NOT NULL` | Ngày bắt đầu hiệu lực |
| | `end_date` | `DATE` | `NULL` | Ngày hết hạn hợp đồng |
| | `base_salary` | `NUMERIC(15,2)` | `NOT NULL` | Mức lương cơ bản theo tháng |
| | `hourly_rate` | `NUMERIC(15,2)` | `NULL` | Đơn giá 1 tiết dạy thêm / thừa giờ |
| | `status` | `VARCHAR(20)` | `NOT NULL` | Trạng thái (`DRAFT`, `ACTIVE`, `EXPIRED`, `TERMINATED`) |
| | *Kế thừa `BaseEntity`* | | | |
| **7** | **`shifts`** | | | **Bảng cấu hình Ca làm việc** |
| | `code` | `VARCHAR(30)` | `UNIQUE, NOT NULL` | Mã ca làm việc (VD: `HC-THCS`) |
| | `name` | `VARCHAR(100)` | `NOT NULL` | Tên ca làm việc |
| | `start_time` | `TIME` | `NOT NULL` | Giờ bắt đầu ca chuẩn (VD: `07:00:00`) |
| | `end_time` | `TIME` | `NOT NULL` | Giờ kết thúc ca chuẩn (VD: `17:00:00`) |
| | `grace_minutes` | `INTEGER` | `NOT NULL` | Số phút ân hạn cho phép đi muộn |
| | `break_minutes` | `INTEGER` | `NOT NULL` | Thời gian nghỉ trưa (phút) |
| | *Kế thừa `BaseEntity`* | | | |
| **8** | **`attendance_raw_logs`** | | | **Bảng nhật ký sự kiện quét mặt / quẹt thẻ gốc** |
| | `employee_id` | `BIGINT` | `FK -> employees(id), NOT NULL` | Nhân viên được nhận diện |
| | `event_time` | `TIMESTAMP` | `NOT NULL` | Thời điểm chính xác ghi nhận từ Camera AI |
| | `event_type` | `VARCHAR(10)` | `NOT NULL` | Loại sự kiện (`IN` hoặc `OUT`) |
| | `source` | `VARCHAR(20)` | `NOT NULL` | Nguồn dữ liệu (`FACE`, `CARD`, `WEB`, `ADMIN_ADJUST`) |
| | `device_id` | `VARCHAR(50)` | `NULL` | Mã thiết bị Camera AI (VD: `CAM-GATE-AI-01`) |
| | *Kế thừa `BaseEntity`* | | | |
| **9** | **`attendance_records`** | | | **Bảng tổng hợp công theo ngày của từng nhân viên** |
| | `employee_id` | `BIGINT` | `FK -> employees(id), NOT NULL` | Nhân viên (Unique cùng `work_date`) |
| | `shift_id` | `BIGINT` | `FK -> shifts(id)` | Ca làm việc áp dụng |
| | `work_date` | `DATE` | `NOT NULL` | Ngày làm việc |
| | `first_check_in` | `TIMESTAMP` | `NULL` | Thời điểm quét mặt vào ca sớm nhất |
| | `last_check_out` | `TIMESTAMP` | `NULL` | Thời điểm quét mặt tan ca muộn nhất |
| | `late_minutes` | `INTEGER` | `NULL` | Số phút đi muộn sau thời gian ân hạn |
| | `early_leave_minutes` | `INTEGER` | `NULL` | Số phút về sớm |
| | `worked_minutes` | `INTEGER` | `NULL` | Tổng số phút làm việc thực tế trong ngày |
| | `status` | `VARCHAR(20)` | `NOT NULL` | Trạng thái (`PRESENT`, `LATE`, `EARLY_LEAVE`, `INCOMPLETE`, `ABSENT`, `ON_LEAVE`) |
| | *Kế thừa `BaseEntity`* | | | |
| **10** | **`leave_balances`** | | | **Bảng theo dõi quỹ phép năm của nhân viên** |
| | `employee_id` | `BIGINT` | `FK -> employees(id), NOT NULL` | Nhân viên |
| | `leave_type_id` | `BIGINT` | `FK -> leave_types(id), NOT NULL` | Loại nghỉ phép (Phép năm, Nghỉ ốm, Thai sản...) |
| | `year` | `INTEGER` | `NOT NULL` | Năm tính phép |
| | `total_days` | `NUMERIC(5,2)` | `NOT NULL` | Tổng số ngày phép được cấp trong năm (12 ngày) |
| | `used_days` | `NUMERIC(5,2)` | `NOT NULL` | Số ngày phép đã sử dụng |
| | `pending_days` | `NUMERIC(5,2)` | `NOT NULL` | Số ngày phép đang trong đơn chờ duyệt |
| | *Kế thừa `BaseEntity`* | | | |
| **11** | **`leave_requests`** | | | **Bảng đơn xin nghỉ phép** |
| | `employee_id` | `BIGINT` | `FK -> employees(id), NOT NULL` | Người làm đơn xin nghỉ |
| | `leave_type_id` | `BIGINT` | `FK -> leave_types(id), NOT NULL` | Loại nghỉ phép |
| | `start_date` | `DATE` | `NOT NULL` | Ngày bắt đầu nghỉ |
| | `end_date` | `DATE` | `NOT NULL` | Ngày kết thúc nghỉ |
| | `total_days` | `NUMERIC(5,2)` | `NOT NULL` | Tổng số ngày xin nghỉ |
| | `reason` | `TEXT` | `NULL` | Lý do xin nghỉ |
| | `status` | `VARCHAR(30)` | `NOT NULL` | Trạng thái (`PENDING_DEPT`, `PENDING_HR`, `APPROVED`, `REJECTED`, `CANCELLED`) |
| | *Kế thừa `BaseEntity`* | | | |
| **12** | **`academic_years` & `semesters`** | | | **Bảng Năm học và Học kỳ** |
| | `name` | `VARCHAR(50)` | `NOT NULL` | Tên năm học (VD: `2025-2026`) / Học kỳ (`Học kỳ 1`, `Học kỳ 2`) |
| | `start_date` / `end_date` | `DATE` | `NOT NULL` | Ngày bắt đầu và kết thúc |
| | `total_weeks` | `INTEGER` | `NOT NULL` | Số tuần thực học (HK1: 18 tuần, HK2: 17 tuần) |
| | *Kế thừa `BaseEntity`* | | | |
| **13** | **`school_classes`** | | | **Bảng Lớp học THCS** |
| | `academic_year_id` | `BIGINT` | `FK -> academic_years(id), NOT NULL` | Năm học |
| | `name` | `VARCHAR(50)` | `NOT NULL` | Tên lớp (VD: `6A1`, `6A2`, `7A1`, `8A1`, `9A1`...) |
| | `grade_level` | `INTEGER` | `NOT NULL` | Khối lớp (`6`, `7`, `8`, `9`) |
| | `homeroom_teacher_id` | `BIGINT` | `FK -> employees(id)` | Giáo viên chủ nhiệm lớp (được giảm trừ 4 tiết/tuần) |
| | `room_name` | `VARCHAR(50)` | `NULL` | Phòng học cố định |
| | *Kế thừa `BaseEntity`* | | | |
| **14** | **`subjects`** | | | **Bảng Môn học theo Chương trình GDPT 2018** |
| | `code` | `VARCHAR(30)` | `UNIQUE, NOT NULL` | Mã môn học (`SUB-TOAN`, `SUB-VAN`, `SUB-KHTN`...) |
| | `name` | `VARCHAR(100)` | `NOT NULL` | Tên môn học |
| | `department_id` | `BIGINT` | `FK -> departments(id)` | Tổ bộ môn chuyên trách giảng dạy |
| | `default_periods_per_week` | `INTEGER` | `NOT NULL` | Số tiết chuẩn/tuần/lớp (4, 3, 2 hoặc 1 tiết) |
| | *Kế thừa `BaseEntity`* | | | |
| **15** | **`teacher_subject_qualifications`** | | | **Bảng Hồ sơ Năng lực Chuyên môn Giáo viên** |
| | `teacher_id` | `BIGINT` | `FK -> employees(id), NOT NULL` | Giáo viên |
| | `subject_id` | `BIGINT` | `FK -> subjects(id), NOT NULL` | Môn học đủ điều kiện đứng lớp |
| | `qualification_level` | `VARCHAR(150)` | `NULL` | Trình độ/Chứng chỉ chuyên môn |
| | `status` | `VARCHAR(20)` | `NOT NULL` | Trạng thái thẩm định (`APPROVED`, `PENDING`, `REVOKED`) |
| | *Kế thừa `BaseEntity`* | | | |
| **16** | **`teaching_assignments`** | | | **Bảng Phân công Giảng dạy theo Học kỳ** |
| | `teacher_id` | `BIGINT` | `FK -> employees(id), NOT NULL` | Giáo viên được phân công |
| | `school_class_id` | `BIGINT` | `FK -> school_classes(id), NOT NULL` | Lớp học được phân công |
| | `subject_id` | `BIGINT` | `FK -> subjects(id), NOT NULL` | Môn học đảm nhiệm |
| | `semester_id` | `BIGINT` | `FK -> semesters(id), NOT NULL` | Học kỳ áp dụng |
| | `assigned_hours_per_week` | `INTEGER` | `NOT NULL` | Số tiết phân công mỗi tuần |
| | *Kế thừa `BaseEntity`* | | | |
| **17** | **`class_schedules` & `schedule_slots`** | | | **Bảng Thời khóa biểu Lớp học và Chi tiết từng Tiết học** |
| | `class_schedule_id` | `BIGINT` | `FK -> class_schedules(id), NOT NULL` | Thời khóa biểu của lớp trong học kỳ |
| | `teaching_assignment_id` | `BIGINT` | `FK -> teaching_assignments(id)` | Phân công giảng dạy tương ứng |
| | `teacher_id` | `BIGINT` | `FK -> employees(id)` | Giáo viên đứng lớp tiết học đó |
| | `subject_id` | `BIGINT` | `FK -> subjects(id)` | Môn học |
| | `day_of_week` | `VARCHAR(15)` | `NOT NULL` | Thứ trong tuần (`MONDAY` .. `SATURDAY`) |
| | `period` | `INTEGER` | `NOT NULL` | Tiết thứ mấy trong ngày (`1..5` Sáng, `6..10` Chiều) |
| | `status` | `VARCHAR(20)` | `NOT NULL` | Trạng thái (`ACTIVE`, `SUBSTITUTED`, `CANCELLED`) |
| | *Kế thừa `BaseEntity`* | | | |
| **18** | **`substitute_requests`** | | | **Bảng Yêu cầu & Phân công Dạy thay** |
| | `schedule_slot_id` | `BIGINT` | `FK -> schedule_slots(id), NOT NULL` | Tiết học cần dạy thay |
| | `requester_id` | `BIGINT` | `FK -> employees(id), NOT NULL` | Giáo viên nghỉ cần người dạy thay |
| | `substitute_teacher_id` | `BIGINT` | `FK -> employees(id)` | Giáo viên nhận dạy thay |
| | `teach_date` | `DATE` | `NOT NULL` | Ngày dạy thay thực tế |
| | `status` | `VARCHAR(20)` | `NOT NULL` | Trạng thái (`OPEN`, `ASSIGNED`, `APPROVED`, `COMPLETED`) |
| | *Kế thừa `BaseEntity`* | | | |
| **19** | **`payroll_periods` & `payslips`** | | | **Bảng Kỳ lương và Phiếu lương Nhân viên** |
| | `payroll_period_id` | `BIGINT` | `FK -> payroll_periods(id), NOT NULL` | Kỳ lương (Tháng/Năm) |
| | `employee_id` | `BIGINT` | `FK -> employees(id), NOT NULL` | Nhân viên nhận lương |
| | `actual_work_days` | `NUMERIC(5,2)` | `NOT NULL` | Số ngày công thực tế hưởng lương |
| | `base_salary_snap` | `NUMERIC(15,2)` | `NOT NULL` | Lương cơ bản theo hợp đồng tại thời điểm tính |
| | `position_allowance` | `NUMERIC(15,2)` | `NOT NULL` | Phụ cấp chức vụ |
| | `overtime_pay` | `NUMERIC(15,2)` | `NOT NULL` | Tiền lương dạy thêm / thừa giờ và dạy thay |
| | `bhxh_employee` / `bhyt` / `bhtn` | `NUMERIC(15,2)` | `NOT NULL` | Các khoản trích nộp bảo hiểm bắt buộc (8%, 1.5%, 1%) |
| | `personal_income_tax` | `NUMERIC(15,2)` | `NOT NULL` | Thuế Thu nhập cá nhân lũy tiến 7 bậc |
| | `net_salary` | `NUMERIC(15,2)` | `NOT NULL` | Thực lĩnh (Net Salary) chuyển khoản cho nhân viên |
| | *Kế thừa `BaseEntity`* | | | |

##### **C. Mối quan hệ giữa các bảng**

- `users` và `employees` có quan hệ **1 – 1**: Mỗi hồ sơ giáo viên/nhân viên liên kết với một tài khoản đăng nhập hệ thống.
- `departments` có quan hệ **1 – N** với `employees` và `subjects`: Mỗi tổ bộ môn quản lý nhiều giáo viên và phụ trách chuyên môn một hoặc nhiều môn học.
- `positions` có quan hệ **1 – N** với `employees`: Một chức danh được gán cho nhiều nhân sự cùng cấp bậc.
- `employees` có quan hệ **1 – N** với `contracts`, `salary_histories`, `attendance_raw_logs`, `attendance_records`, `leave_balances`, `leave_requests`, và `payslips`.
- `employees` và `subjects` có quan hệ **N – N** thông qua bảng `teacher_subject_qualifications` (Hồ sơ năng lực giảng dạy) và bảng `teaching_assignments` (Phân công chuyên môn theo lớp và học kỳ).
- `school_classes` và `semesters` có quan hệ **1 – N** với `class_schedules`; mỗi `class_schedules` có quan hệ **1 – N** với `schedule_slots` (chi tiết từng tiết học trong tuần).
- `schedule_slots` có quan hệ **1 – N** với `substitute_requests` và `teaching_logs`, tạo nên chuỗi liên kết xuyên suốt từ **Thời khóa biểu -> Nghỉ phép -> Dạy thay -> Tính lương thừa giờ**.

---

### **4.4 Kết quả xây dựng chương trình**

#### **Công nghệ sử dụng trong chương trình:**
- **Backend:** Java 17, Spring Boot 4.1.0 (Spring Web MVC, Spring Security 6 + JWT, Spring Data JPA / Hibernate, Bean Validation), Lombok.
- **Frontend:** Thymeleaf Layout Dialect, Bootstrap 5.3, Bootstrap Icons, JavaScript ES6 Fetch REST API, HTML5 WebRTC MediaDevices (chụp ảnh khuôn mặt trực tiếp trên trình duyệt).
- **Cơ sở dữ liệu:** PostgreSQL.
- **Mô-đun AI Camera:** Python 3.12, OpenCV Contrib (`cv2.CascadeClassifier`, `cv2.createCLAHE`, `cv2.face.LBPHFaceRecognizer`), NumPy, Requests.

---

#### **4.4.1 Màn hình Đăng nhập & Xác thực JWT (`/login`)**
- **Chức năng chính:** Cho phép Ban Giám hiệu, Trưởng phòng Nhân sự, Tổ trưởng chuyên môn và Giáo viên đăng nhập vào hệ thống.
- **Giao diện & Xử lý:** Form đăng nhập hiện đại với kiểm tra dữ liệu đầu vào; khi xác thực thành công qua `POST /api/v1/auth/login`, hệ thống lưu JWT Token kèm thông tin vai trò (`RoleCode`) để tự động ẩn/hiện các mục menu tương ứng trên Sidebar.

#### **4.4.2 Trang Tổng quan Quản trị – Dashboard (`/`)**
- **Chức năng chính:** Cung cấp bức tranh toàn cảnh theo thời gian thực về tình hình nhân sự, chấm công, nghỉ phép và quỹ lương của nhà trường.
- **Giao diện:** Hiển thị các thẻ KPI trực quan (Tổng số cán bộ giáo viên, số hợp đồng đang hiệu lực, số lượt chấm công khuôn mặt trong ngày, danh sách đơn xin nghỉ phép đang chờ duyệt và cảnh báo Visa/Giấy phép lao động sắp hết hạn).

#### **4.4.3 Quản lý Hồ sơ Nhân sự, Giáo viên & Tài khoản Hệ thống (`/employees`)**
- **Chức năng chính:** Quản lý toàn bộ vòng đời hồ sơ cán bộ, giáo viên, nhân viên trong trường; hỗ trợ tìm kiếm theo từ khóa, lọc theo 10 Tổ bộ môn và phân trang.
- **Giao diện & Nghiệp vụ:**
  - Trong Modal **Thêm mới / Chỉnh sửa Nhân viên**, Trưởng phòng Nhân sự nhập thông tin hồ sơ cá nhân, phòng ban, chức vụ, đồng thời khởi tạo **Tài khoản đăng nhập hệ thống** (`Username`, `Password`, `Role`).
  - Hỗ trợ đính kèm ảnh khuôn mặt mẫu của nhân viên (tải file ảnh hoặc chụp từ Webcam) để phục vụ đồng bộ dữ liệu mẫu xuống thiết bị máy chấm công.
  - Tự động khởi tạo quỹ phép năm chuẩn (12 ngày/năm) cho nhân viên mới ngay khi hồ sơ được lưu thành công.

#### **4.4.4 Quản lý Tổ Bộ môn / Phòng ban (`/departments`)**
- **Chức năng chính:** Quản lý cơ cấu tổ chức của trường THCS, bao gồm **10 Ban chuyên môn chuẩn Chương trình GDPT 2018** (`BAN-VAN`, `BAN-TOAN`, `BAN-NN1`, `BAN-GDCD`, `BAN-SUDIA`, `BAN-KHTN`, `BAN-CN`, `BAN-TIN`, `BAN-GDTC`, `BAN-NGHETHUAT`) và các phòng ban hành chính.
- **Giao diện:** Cho phép thêm mới, chỉnh sửa thông tin tổ bộ môn và bổ nhiệm Tổ trưởng chuyên môn (`managerId`).

#### **4.4.5 Quản lý Chức danh & Định mức Giảm trừ Chức vụ (`/positions`)**
- **Chức năng chính:** Cấu hình danh mục chức vụ trong trường học kèm theo mức phụ cấp trách nhiệm (`baseAllowance`), định mức tiết dạy chuẩn (`standardTeachingHours = 19`) và số tiết giảm trừ kiêm nhiệm (`reducedHours`, ví dụ Tổ trưởng chuyên môn được giảm 3 tiết/tuần).

#### **4.4.6 Quản lý Hợp đồng Lao động & Phụ lục Lương (`/contracts`)**
- **Chức năng chính:** Quản lý hợp đồng thử việc, hợp đồng có thời hạn, hợp đồng không xác định thời hạn và hợp đồng thỉnh giảng; ghi nhận mức lương cơ bản, đơn giá tiết dạy thêm giờ và tự động lưu vết vào bảng lịch sử lương (`SalaryHistory`).

#### **4.4.7 Quản lý Điểm danh – Chấm công, Ca làm việc & Tổng hợp Công (`/attendance` – Tab 1, 2, 3)**
- **Chức năng chính:**
  - **Tab 1 (Bảng công Tổng hợp):** Hiển thị danh sách công đã tổng hợp theo ngày (`firstCheckIn`, `lastCheckOut`, số phút đi trễ, số phút về sớm, tổng số phút làm việc và trạng thái `PRESENT`, `LATE`, `EARLY_LEAVE`, `INCOMPLETE`).
  - **Tab 2 (Quản lý Ca làm việc):** Thiết lập giờ vào ca, giờ tan ca, số phút ân hạn đi muộn (`graceMinutes`) và thời gian nghỉ trưa.
  - **Tab 3 (Lịch sử Điểm danh & Điều chỉnh):** Cho phép HR tra cứu theo ngày và điều chỉnh/xử lý đơn giải trình chấm công.

#### **4.4.8 Cổng Kết nối Thiết bị Máy Chấm công & Công cụ Giả lập Kiểm thử (`/attendance` – Tab 4 & `cam-simulation`)**
- **Chức năng chính:** Cung cấp cổng API tiếp nhận sự kiện chấm công (`POST /api/v1/attendance/scan-face` và `POST /api/attendance-raw-logs`) để đấu nối với máy chấm công thực tế tại trường.
- **Giả lập kiểm thử thiết bị (Device Simulator):**
  - Để phục vụ kiểm thử đầy đủ luồng nghiệp vụ chấm công khi chưa lắp đặt máy chấm công vật lý, hệ thống tích hợp sẵn **Tab Giả lập Thiết bị Chấm công trên Web** và client giả lập **`cam-simulation/camera_client.py`**.
  - Công cụ giả lập cho phép gửi tín hiệu chấm công theo đúng giao thức của máy thật (hoặc quét ảnh mẫu qua Webcam) với các kịch bản thực tế (Vào ca đúng giờ `06:55`, Đi trễ `07:32`, Tan ca `17:05`, Về sớm `16:10`), giúp kiểm chứng chính xác thuật toán tự động phân loại lượt `IN`/`OUT` và tổng hợp bảng công theo thời gian thực.

#### **4.4.9 Quản lý Nghỉ phép, Quỹ phép Năm & Quy trình Phê duyệt Đa cấp (`/leaves`)**
- **Chức năng chính:** Giáo viên tra cứu số dư phép năm (12 ngày/năm) và gửi đơn xin nghỉ phép. Tổ trưởng chuyên môn và Trưởng phòng Nhân sự phê duyệt đơn theo quy trình 2 cấp (`PENDING_DEPT -> PENDING_HR -> APPROVED`).
- **Tự động hóa liên phân hệ:** Ngay khi đơn nghỉ phép được duyệt, hệ thống tự động trừ quỹ phép, đánh dấu chấm công `ON_LEAVE` và tự động quét thời khóa biểu để tạo các phiếu yêu cầu dạy thay (`SubstituteRequest`) cho các tiết học bị trống.

#### **4.4.10 Quản lý Phân công Giảng dạy & Thẩm định Năng lực Giáo viên (`/teaching` & `/scheduling`)**
- **Chức năng chính:** Quản lý hồ sơ năng lực chuyên môn (`TeacherSubjectQualification` – giáo viên nào đủ điều kiện dạy môn nào) và bảng phân công chuyên môn (`TeachingAssignment`) của từng giáo viên cho từng lớp trong học kỳ.

#### **4.4.11 Động cơ Phân bổ Giáo viên & Xếp Thời khóa biểu Tự động 2 Giai đoạn (`/scheduling`)**
- **Chức năng chính:** Chỉ với 1 thao tác bấm **"Phân bổ GV & Xếp TKB Tự động"**, hệ thống thực thi thuật toán 2 giai đoạn tuân thủ Thông tư 05/2025/TT-BGDĐT và Thông tư 21/2025/TT-BGDĐT:
  - **Giai đoạn 1 (Auto Teacher Allocation):** Tính định mức tuần thực tế của từng giáo viên ($19 - \text{Giảm trừ chức vụ/GVCN}$), ưu tiên phân công GVCN dạy môn chuyên môn tại lớp mình chủ nhiệm, sau đó phân bổ cân bằng tải (`Load-Balancing`) cho các giáo viên trong cùng tổ bộ môn.
  - **Giai đoạn 2 (Heuristic Constraint-Satisfaction Timetabling):** Tự động cố định tiết Chào cờ (Tiết 1 Thứ 2) và Sinh hoạt lớp (Tiết 5 Thứ 7), sau đó rải 25 tiết/tuần của 10 môn học vào lưới thời khóa biểu sao cho không trùng tiết giáo viên, không vượt quá 2 tiết/môn/buổi, không vượt quá 5 tiết/buổi, ưu tiên các môn tư duy cao (Toán, Ngữ văn, KHTN) vào các tiết đầu buổi và rải đều các ngày trong tuần.

#### **4.4.12 Ma trận Thời khóa biểu theo Giáo viên & Phân quyền 3 Tầng (`/scheduling`)**
- **Chức năng chính:** Hiển thị bảng tổng hợp thời khóa biểu theo dạng ma trận (`Giáo viên | Thứ 2 | Thứ 3 | Thứ 4 | Thứ 5 | Thứ 6 | Thứ 7`) với cơ chế phân quyền 3 tầng tự động:
  - **Ban Giám hiệu & HR (`ALL`):** Xem được toàn bộ giáo viên toàn trường và có bộ lọc theo từng Tổ bộ môn.
  - **Tổ trưởng Chuyên môn (`DEPARTMENT`):** Xem được danh sách các giáo viên thuộc Tổ bộ môn mình quản lý.
  - **Giáo viên (`INDIVIDUAL`):** Chỉ xem được dòng thời khóa biểu của chính bản thân mình.

#### **4.4.13 Quản lý Dạy thay, Đổi lịch & Tự động Đồng bộ Nghỉ phép – Chấm công (`/scheduling` – Tab Dạy thay)**
- **Chức năng chính:** Hiển thị danh sách các tiết cần dạy thay (được sinh tự động khi giáo viên xin nghỉ phép hoặc do giáo viên chủ động tạo), gợi ý danh sách giáo viên có cùng năng lực bộ môn và đang trống tiết tại khung giờ đó để Tổ trưởng phân công và phê duyệt.

#### **4.4.14 Quản lý Bảng lương, Tính lương Thừa giờ, Bảo hiểm & Thuế TNCN (`/payroll`)**
- **Chức năng chính:**
  - Tự động tính lương hàng tháng cho toàn bộ cán bộ, giáo viên dựa trên dữ liệu thực tế từ phân hệ Hợp đồng, Chấm công, Nghỉ phép và Nhật ký giảng dạy / Dạy thay.
  - Tự động bóc tách rõ ràng các khoản thu nhập (Lương ngày công thực tế, Phụ cấp chức vụ, Phụ cấp dạy thêm/thừa giờ) và các khoản khấu trừ theo luật định (BHXH 8%, BHYT 1.5%, BHTN 1%, Giảm trừ gia cảnh bản thân 11.000.000đ + 4.400.000đ/người phụ thuộc, và biểu thuế TNCN lũy tiến từng phần 7 bậc).
  - Quản lý quy trình duyệt bảng lương chặt chẽ qua 4 trạng thái: `OPEN -> REVIEWED -> APPROVED -> PAID`.

---

## **PHẦN V: KẾT LUẬN VÀ ĐỀ NGHỊ**

### **5.1 Kết luận**

Qua quá trình nghiên cứu lý thuyết, khảo sát nghiệp vụ thực tế và triển khai xây dựng hệ thống **“Ứng dụng Web quản lý nhân sự và điều hành giảng dạy trường học (School HRM)”**, khóa luận đã đạt được những kết quả cụ thể như sau:

1. **Hoàn thiện phân tích thiết kế hệ thống quản trị trường học quy mô lớn:** Đã phân tích và mô hình hóa toàn diện 7 phân hệ nghiệp vụ cốt lõi của nhà trường (`core`, `employee`, `attendance`, `leave`, `academic`, `teaching/scheduling`, `payroll`), thiết kế đầy đủ hệ thống biểu đồ Use Case, biểu đồ Tuần tự, biểu đồ Lớp và cơ sở dữ liệu quan hệ chuẩn hóa trên PostgreSQL.
2. **Xây dựng kiến trúc Backend vững chắc và bảo mật:** Ứng dụng thành công **Spring Boot 4.1.0 & Java 17** theo kiến trúc Modular Monolith phân tầng rõ ràng, tích hợp xác thực **JWT**, phân quyền **RBAC 3 tầng dữ liệu**, kiểm soát quy trình bằng **State Machine** và mã hóa dữ liệu nhạy cảm CCCD bằng thuật toán **AES-256**.
3. **Hiện thực hóa thành công Động cơ Phân bổ Giáo viên & Xếp Thời khóa biểu Tự động 2 Giai đoạn:** Tự động hóa hoàn toàn bài toán phân công chuyên môn cho 10 Tổ bộ môn THCS (30 giáo viên) và xếp thời khóa biểu 25 tiết/tuần cho toàn bộ các lớp học, tuân thủ chính xác định mức 19 tiết/tuần, chế độ giảm trừ kiêm nhiệm (GVCN giảm 4 tiết, Tổ trưởng giảm 3 tiết) và trần 200 tiết thừa giờ/năm theo **Thông tư 05/2025/TT-BGDĐT** và **Thông tư 21/2025/TT-BGDĐT**.
4. **Chuẩn hóa cổng tích hợp máy chấm công kèm bộ giả lập kiểm thử thực tế:** Thiết kế hoàn chỉnh kiến trúc tiếp nhận sự kiện chấm công (`AttendanceRawLog`) và tự động tổng hợp bảng công theo ca làm việc (`AttendanceRecord`), đồng thời xây dựng bộ công cụ giả lập thiết bị chấm công (`cam-simulation` & Web Simulator) giúp kiểm thử đầy đủ luồng kết nối phần cứng.
5. **Liên thông tự động toàn bộ chuỗi nghiệp vụ Chấm công – Nghỉ phép – Dạy thay – Tính lương:** Tự động sinh yêu cầu dạy thay khi giáo viên nghỉ phép được duyệt và tự động tổng hợp ngày công, tiết dạy thay, tiết thừa giờ, bảo hiểm bắt buộc và thuế TNCN lũy tiến vào bảng lương cuối tháng.

### **5.2 Đề nghị**

Để hệ thống tiếp tục được hoàn thiện và mở rộng phạm vi ứng dụng thực tiễn tại các trường phổ thông trong thời gian tới, em xin đề xuất một số hướng phát triển tiếp theo:

1. **Đấu nối trực tiếp với các dòng máy chấm công phần cứng phổ biến tại trường học (ZKTeco, Hikvision Face Terminal):** Triển khai cầu nối TCP/IP hoặc Webhook đẩy dữ liệu trực tiếp từ thiết bị vật lý tại cổng trường vào endpoint `/api/v1/attendance/scan-face` đã xây dựng sẵn.
2. **Tối ưu hóa thời khóa biểu đa mục tiêu bằng Giải thuật Di truyền (Genetic Algorithm / Simulated Annealing):** Cho phép nhà trường tùy chỉnh thêm các nguyện vọng mềm cá nhân của từng giáo viên (ví dụ: ưu tiên gom tiết cho giáo viên có con nhỏ hoặc giáo viên thỉnh giảng).
3. **Phát triển ứng dụng di động (Mobile App) và tích hợp thông báo đẩy (Zalo ZNS / Firebase Push Notification):** Giúp giáo viên nhận thông báo tức thời trên điện thoại ngay khi được phân công lịch dạy thay đột xuất hoặc khi có phiếu lương tháng mới.

---

## **PHẦN VI: TÀI LIỆU THAM KHẢO**

1. Bộ Giáo dục và Đào tạo (2018), *Thông tư số 32/2018/TT-BGDĐT ngày 26/12/2018 ban hành Chương trình giáo dục phổ thông tổng thể*.
2. Bộ Giáo dục và Đào tạo (2025), *Thông tư số 05/2025/TT-BGDĐT ngày 07/03/2025 quy định chế độ làm việc đối với giáo viên phổ thông, dự bị đại học*.
3. Bộ Giáo dục và Đào tạo (2025), *Thông tư số 21/2025/TT-BGDĐT ngày 23/09/2025 quy định chế độ trả lương dạy thêm giờ đối với nhà giáo trong các cơ sở giáo dục công lập*.
4. Trần Thị Thu Huyền (2023), *Giáo trình Phân tích và Thiết kế Hệ thống Thông tin*, Học viện Nông nghiệp Việt Nam.
5. Lê Thị Nhung (2024), *Giáo trình Phân tích yêu cầu phần mềm*, Khoa Công nghệ Thông tin, Học viện Nông nghiệp Việt Nam.
6. Ngô Công Thắng (2024), *Giáo trình Lập trình Hướng đối tượng (Object-Oriented Programming)*, Khoa Công nghệ Thông tin, Học viện Nông nghiệp Việt Nam.
7. Spring Boot Reference Documentation: https://docs.spring.io/spring-boot/index.html
8. Spring Security & JWT Architecture Guide: https://docs.spring.io/spring-security/reference/index.html
9. PostgreSQL Official Documentation: https://www.postgresql.org/docs/
10. OpenCV Contrib Face Recognition (`cv2.face.LBPHFaceRecognizer`) Documentation: https://docs.opencv.org/4.x/df/d6c/tutorial_face_main.html
