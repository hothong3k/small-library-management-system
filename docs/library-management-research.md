# Nghiên cứu Tổng quan: Hệ thống Quản lý Thư viện nhỏ (Java & Spring Boot Web)

> **Mục đích tài liệu:** Cung cấp nền tảng phân tích nghiệp vụ, thiết kế hướng đối tượng (OOP), kiến trúc phần mềm và lộ trình triển khai một **Hệ thống Quản lý Thư viện nhỏ** sử dụng **Java** và **Spring Boot Web** (cập nhật theo chuẩn 2026). Tài liệu được thiết kế để vừa học sâu tư duy **OOP / SOLID / Design Patterns**, vừa thực hành các kỹ thuật phát triển backend công nghiệp hiện đại.

---

## 1. Tổng quan & Mục tiêu học tập (Overview & Learning Goals)

### 1.1. Phạm vi bài toán
Hệ thống hướng đến các thư viện quy mô vừa và nhỏ (thư viện trường học, thư viện khoa/bộ môn, câu lạc bộ hoặc thư viện cộng đồng) với đặc điểm:
- **Quy mô dữ liệu:** Khoảng vài trăm đến vài chục nghìn bản sách vật lý; vài trăm đến vài nghìn độc giả.
- **Tải sử dụng:** Số lượng giao dịch mượn/trả đồng thời ở mức vừa phải, nhưng đòi hỏi **tính nhất quán dữ liệu cao** (không để 2 người mượn cùng 1 cuốn sách vật lý) và **lịch sử giao dịch minh bạch** (tính phạt quá hạn chính xác).

### 1.2. Mục tiêu kép khi thực hiện dự án
1. **Làm chủ Tư duy Hướng đối tượng (OOP), SOLID & Design Patterns:**
   - Thoát khỏi lối viết code kiểu "túi chứa dữ liệu" (*Anemic Domain Model* — chỉ có getter/setter).
   - Đặt quy tắc nghiệp vụ và kiểm soát chuyển đổi trạng thái vào chính các đối tượng miền (*Rich Domain Model*).
   - Áp dụng 5 nguyên lý SOLID và các Design Patterns phổ biến ngay trên nghiệp vụ thực tế thay vì ví dụ lý thuyết rời rạc.
2. **Làm chủ Spring Boot Web chuẩn công nghiệp:**
   - Xây dựng RESTful API theo kiến trúc phân tầng (*Layered Architecture*).
   - Thao tác CSDL quan hệ qua Spring Data JPA / Hibernate và quản lý schema bằng Flyway.
   - Bảo mật cơ bản với Spring Security (BCrypt, RBAC, JWT), xử lý ngoại lệ chuẩn RFC 7807 (`ProblemDetail`) và viết kiểm thử tự động (Unit Test & Integration Test).

---

## 2. Phân tích Nghiệp vụ & Yêu cầu Hệ thống (Requirements Analysis)

### 2.1. Tác nhân & Phân quyền (Actors & Roles)
| Vai trò (`Role`) | Mô tả & Quyền hạn chính |
|---|---|
| **`ADMIN`** | Quản trị hệ thống: quản lý tài khoản thủ thư (`LIBRARIAN`), cấu hình tham số hệ thống (mức phạt mặc định, hạn mức thẻ), xem toàn bộ báo cáo thống kê. |
| **`LIBRARIAN`** | Vận hành hàng ngày: thêm/sửa/thanh lý đầu sách và bản sao, cấp/gia hạn/khóa thẻ độc giả, thực hiện mượn – trả – gia hạn sách, xác nhận thu tiền phạt. |
| **`MEMBER`** | Độc giả: tra cứu danh mục sách công khai, xem lịch sử mượn/trả, xem tiền phạt hiện tại và các sách sắp đến hạn của bản thân. |
| **Khách (Public)** | Chỉ có quyền tra cứu/tìm kiếm đầu sách và kiểm tra trạng thái còn/hết (read-only). |

### 2.2. Các phân hệ chức năng cốt lõi (Functional Modules)
1. **Quản lý Danh mục & Bản sao vật lý (Catalog & Physical Copy Management):**
   - Quản lý thể loại (`Category`), đầu sách (`Book`: ISBN, tiêu đề, tác giả, nhà xuất bản, năm xuất bản).
   - Tách riêng **bản sao vật lý** (`BookCopy` với mã vạch `barcode`, vị trí kệ `shelfLocation`, trạng thái `CopyStatus`: `AVAILABLE`, `BORROWED`, `DAMAGED`, `LOST`) thay vì chỉ lưu một cột số lượng.
2. **Quản lý Độc giả & Thẻ thư viện (Member & Card Management):**
   - Quản lý hồ sơ độc giả (`Member`), trạng thái thẻ (`MemberStatus`: `ACTIVE`, `SUSPENDED`, `EXPIRED`) và phân hạng độc giả (`MemberType`: `STANDARD`, `STUDENT`, `VIP`) với hạn mức mượn và số ngày mượn tối đa khác nhau.
3. **Nghiệp vụ Lưu thông sách (Circulation — Mượn / Trả / Gia hạn / Thu phạt):**
   - **Mượn sách (`Borrow`):** Kiểm tra điều kiện độc giả (có xét ngày hiện tại `today`) và bản sao, tạo phiếu mượn `Loan`, chuyển trạng thái bản sao sang `BORROWED`.
   - **Trả sách (`Return`):** Ghi nhận ngày trả thực tế và tình trạng sách khi trả (`ReturnCondition`: `GOOD`, `DAMAGED`, `LOST`), tự động tính tổng tiền phạt (phạt trễ hạn + phụ phí hư hỏng/mất sách nếu có), cập nhật trạng thái bản sao tương ứng (`AVAILABLE`, `DAMAGED` hoặc `LOST`).
   - **Gia hạn (`Renew`):** Kéo dài hạn trả nếu phiếu chưa quá hạn, chưa vượt số lần gia hạn, đồng thời thẻ độc giả vẫn còn hiệu lực (`ACTIVE`, chưa hết hạn) và nợ phạt chưa vượt ngưỡng.
   - **Thanh toán phạt (`Pay Fine`):** Thủ thư xác nhận thu tiền phạt cho các phiếu đã trả có phát sinh phạt (`fineAmount > 0`), ghi nhận thời điểm thu (`finePaidAt`) để phục vụ thống kê doanh thu phạt theo tháng và mở lại quyền mượn khi tổng nợ về dưới ngưỡng.
4. **Tra cứu, Lọc & Phân trang (Search, Filter & Pagination):**
   - Tìm kiếm đa tiêu chí (theo tiêu đề, tác giả, ISBN, thể loại, chỉ lọc sách đang còn bản sao `AVAILABLE`), hỗ trợ phân trang (`Pageable`) và sắp xếp.
5. **Xác thực/Phân quyền & Báo cáo cơ bản (Auth & Reporting):**
   - Đăng nhập, phân quyền theo vai trò trên từng endpoint.
   - Thống kê: danh sách phiếu mượn quá hạn, top sách được mượn nhiều nhất, tổng quan kho sách theo trạng thái, tổng tiền phạt thu được theo tháng.

### 2.3. Quy tắc nghiệp vụ cốt lõi (Business Rules / Invariants)
- **Thẻ hợp lệ:** Độc giả chỉ được mượn khi trạng thái là `ACTIVE` và chưa quá ngày hết hạn (`!expiredAt.isBefore(today)`).
- **Hạn mức mượn:** Số phiếu mượn đang mở (`BORROWED` / `OVERDUE`) không được vượt quá `maxBorrowLimit` theo hạng thẻ (ví dụ: `STANDARD` = 3 cuốn / 14 ngày, `STUDENT` = 5 cuốn / 21 ngày, `VIP` = 8 cuốn / 30 ngày).
- **Ngưỡng nợ phạt:** Không cho phép mượn mới nếu tổng tiền phạt chưa thanh toán vượt ngưỡng cho phép (ví dụ: 50.000 VNĐ).
- **Điều kiện bản sao:** Chỉ bản sao ở trạng thái `AVAILABLE` mới được phép cho mượn.
- **Cơ chế xác định và cập nhật `OVERDUE`:**
  - *Nguồn sự thật (Source of Truth) — Computed on Read:* Mọi kiểm tra nghiệp vụ và endpoint `GET /api/v1/loans/overdue` luôn xác định trạng thái quá hạn theo thời gian thực bằng biểu thức `returnDate == null && today.isAfter(dueDate)` (không phụ thuộc hoàn toàn vào cột `status` có kịp đồng bộ hay chưa).
  - *Scheduled Job đồng bộ & nhắc hạn:* Thiết lập một tác vụ định kỳ (`OverdueLoanScheduler` chạy `@Scheduled(cron = "0 5 0 * * *")` lúc 00:05 hằng ngày) để chuyển các phiếu đang `BORROWED` có `dueDate < today` sang `OVERDUE` trong CSDL và kích hoạt `NotificationService` gửi thông báo nhắc hạn. *(Ghi chú tối giản: Nếu chưa cần gửi nhắc hạn tự động hoặc muốn giảm ghi DB, có thể bỏ giá trị `OVERDUE` khỏi DB và tính động hoàn toàn khi đọc).*
- **Điều kiện gia hạn (`Renew`):**
  - *Điều kiện phiếu mượn:* Phiếu đang mở (chưa trả, `status == BORROWED`), chưa quá hạn tại thời điểm gia hạn (`!today.isAfter(dueDate)`), và chưa đạt giới hạn số lần gia hạn (ví dụ: `renewalCount < 1`, mỗi lần cộng thêm 7 ngày vào `dueDate`).
  - *Điều kiện độc giả:* Thẻ độc giả phải đang ở trạng thái `ACTIVE`, chưa hết hạn (`!expiredAt.isBefore(today)`), và tổng tiền phạt chưa thanh toán không vượt ngưỡng cho phép (≤ 50.000 VNĐ). Lưu ý: gia hạn **không** bị chặn nếu độc giả đang chạm `maxBorrowLimit` (ví dụ 3/3 cuốn) vì gia hạn không làm tăng tổng số sách đang mượn.
- **Quy tắc phạt trễ hạn & sự cố `DAMAGED` / `LOST`:**
  - Tổng tiền phạt khi trả sách được tính theo công thức: `totalFine = overdueFine + incidentFine`.
  - `overdueFine`: Tính theo `FineCalculationStrategy.calculateFine(overdueDays)` nếu `returnDate.isAfter(dueDate)`, ngược lại bằng `0`.
  - `incidentFine` theo `ReturnCondition`:
    - `GOOD`: `0 VNĐ` (bản sao chuyển về `CopyStatus.AVAILABLE`).
    - `DAMAGED` (hư hỏng): phụ phí cố định **50.000 VNĐ** (bản sao chuyển sang `CopyStatus.DAMAGED`, không thể cho mượn tiếp cho tới khi sửa chữa).
    - `LOST` (làm mất): phí bồi thường cố định **200.000 VNĐ** (bản sao chuyển sang `CopyStatus.LOST`).
  - *Phạm vi v1 (chưa hỗ trợ):* Hệ thống v1 **chưa hỗ trợ** tính tiền bồi thường động theo giá bìa từng đầu sách (`book.price`) hay chia nhiều mức độ hư hại chi tiết (`MINOR` / `MAJOR`); các mở rộng này được đưa vào Giai đoạn 4.
- **Quy tắc thanh toán phạt (`Pay Fine`):**
  - Chỉ cho phép thu phạt khi phiếu mượn đã ở trạng thái `RETURNED`, có `fineAmount > 0` và `finePaid == false` (chống thu trùng nhiều lần).
  - Phiên bản v1 áp dụng **thanh toán toàn phần theo từng phiếu mượn** (`finePaid = true`, ghi nhận `finePaidAt`). Thanh toán từng phần hoặc theo nhiều phương thức sẽ mở rộng qua bảng `fine_payments` ở Giai đoạn 4.

### 2.4. Yêu cầu phi chức năng (Non-Functional Requirements)
- **Toàn vẹn giao dịch (ACID & Concurrency):**
  - Mọi thao tác mượn/trả/gia hạn/thu phạt phải nằm trong `@Transactional`.
  - Trên **`BookCopy`**: sử dụng khóa lạc quan (`@Version` Optimistic Locking) để chống xung đột khi hai thủ thư thao tác cùng một bản sao vật lý.
  - Trên **`Member`**: kết hợp `@Version` (chống ghi đè khi cập nhật hồ sơ/gia hạn thẻ đồng thời) và **Pessimistic Write Lock** (`@Lock(LockModeType.PESSIMISTIC_WRITE)` — `SELECT ... FOR UPDATE`) khi bắt đầu luồng mượn sách nhằm tuần tự hóa các giao dịch mượn của cùng một độc giả, ngăn hai yêu cầu song song cùng vượt qua `maxBorrowLimit` hoặc ngưỡng nợ phạt.
- **Bảo mật cơ bản:** Mật khẩu băm bằng `BCryptPasswordEncoder`, kiểm tra dữ liệu đầu vào bằng Bean Validation (`@Valid`), phân quyền chặt ở backend.
- **Hiệu năng truy vấn:** Tránh lỗi N+1 query trong JPA khi tải danh sách sách hoặc phiếu mượn; đánh index hợp lý ở CSDL.
- **Khả năng kiểm thử & Tài liệu hóa:** Logic nghiệp vụ tách khỏi web framework để unit test nhanh; tích hợp OpenAPI / Swagger UI để thử nghiệm API trực quan.

---

## 3. Trọng tâm học OOP, SOLID & Design Patterns qua dự án

### 3.1. Bốn trụ cột OOP ánh xạ trực tiếp vào bài toán thư viện

1. **Đóng gói (Encapsulation) & Rich Domain Model vs. Anemic Domain Model:**
   - *Sai lầm phổ biến (Anemic Model):* Entity chỉ chứa `private` fields cùng `@Getter`/`@Setter`, còn mọi kiểm tra `if (copy.getStatus() != AVAILABLE)` bị ném hết vào tầng Service. Khi nghiệp vụ phình to, trạng thái có thể bị sửa tùy tiện từ bất kỳ đâu.
   - *Cách làm đúng (Rich Domain Model):* Đóng gói trạng thái và bảo vệ bất biến (*invariants*) ngay trong Entity. Hạn chế `public` setter cho các trường nhạy cảm như `status`, `fineAmount`; thay bằng các phương thức nghiệp vụ có ý nghĩa:
     - `bookCopy.markAsBorrowed()`
     - `bookCopy.markAsReturned(ReturnCondition condition)`
     - `member.validateCanBorrow(int activeLoanCount, BigDecimal unpaidFines, LocalDate today)` *(truyền `today` từ ngoài vào giúp kiểm tra `expiredAt` thuần khiết, dễ viết unit test mà không phụ thuộc đồng hồ hệ thống)*
     - `member.validateCanRenew(BigDecimal unpaidFines, LocalDate today)`
     - `loan.completeReturn(LocalDate returnDate, FineCalculationStrategy fineStrategy, ReturnCondition condition)`
     - `loan.renew(LocalDate today, BigDecimal unpaidFines)` và `loan.payFine(Instant paidAt)`

2. **Trừu tượng hóa (Abstraction):**
   - Định nghĩa các interface đại diện cho hành vi cốt lõi để tách biệt *"cái cần làm"* khỏi *"cách làm chi tiết"*:
     - `FineCalculationStrategy`: Trừu tượng hóa công thức tính tiền phạt (tuyến tính theo ngày, miễn giảm cho sinh viên, hay lũy tiến).
     - `NotificationService`: Trừu tượng hóa việc gửi thông báo nhắc hạn (Console log khi dev, Email SMTP khi production).
     - `LoanRepository`: Trừu tượng hóa việc truy xuất dữ liệu khỏi chi tiết SQL.

3. **Kế thừa (Inheritance — dùng có chọn lọc):**
   - Chỉ sử dụng kế thừa khi có quan hệ **"IS-A"** thực sự và ổn định:
     - `@MappedSuperclass` `BaseAuditableEntity`: chứa `id`, `createdAt`, `updatedAt` dùng chung cho các bảng cần audit.
     - Cây ngoại lệ nghiệp vụ: `LibraryException` (abstract/base) -> `ResourceNotFoundException`, `BusinessRuleException`, `DuplicateResourceException`.

4. **Đa hình (Polymorphism) & Ưu tiên Hợp thành hơn Kế thừa (Composition over Inheritance):**
   - Thay vì tạo các subclass JPA cứng như `StudentMember extends Member` hay `VipMember extends Member` (rất khó chuyển đổi nếu một sinh viên nâng cấp lên VIP hoặc ra trường), ta dùng **Hợp thành (Composition)**: `Member` sở hữu thuộc tính `MemberType` (enum chứa cấu hình hạn mức/số ngày mượn).
   - Kết hợp **Đa hình** ở tầng tính toán: `Loan.completeReturn(...)` chỉ nhận vào interface `FineCalculationStrategy` và gọi `calculateFine(overdueDays)` mà không cần `if/else` theo từng chính sách phạt.

#### Ví dụ 1: Rich Domain Entity (`BookCopy`) bảo vệ bất biến trạng thái
```java
@Entity
@Table(name = "book_copies")
public class BookCopy extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false, unique = true, length = 50)
    private String barcode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CopyStatus status = CopyStatus.AVAILABLE;

    @Version
    private Long version; // Chống race condition khi 2 người mượn cùng lúc

    protected BookCopy() { } // Bắt buộc cho JPA

    public BookCopy(Book book, String barcode) {
        this.book = Objects.requireNonNull(book, "Book must not be null");
        this.barcode = Objects.requireNonNull(barcode, "Barcode must not be null");
        this.status = CopyStatus.AVAILABLE;
    }

    // Hành vi nghiệp vụ thay cho setStatus(...) trần trụi
    public void markAsBorrowed() {
        if (this.status != CopyStatus.AVAILABLE) {
            throw new BusinessRuleException(
                "Bản sao mã " + barcode + " hiện không sẵn sàng (trạng thái: " + status + ")"
            );
        }
        this.status = CopyStatus.BORROWED;
    }

    public void markAsReturned(ReturnCondition condition) {
        if (this.status != CopyStatus.BORROWED) {
            throw new BusinessRuleException("Không thể trả bản sao chưa được mượn");
        }
        Objects.requireNonNull(condition, "ReturnCondition must not be null");
        this.status = condition.toCopyStatus(); // GOOD -> AVAILABLE, DAMAGED -> DAMAGED, LOST -> LOST
    }
}
```

#### Ví dụ 2: Strategy Pattern & Dependency Inversion trong `LoanService`
```java
public interface FineCalculationStrategy {
    boolean supports(MemberType memberType);
    BigDecimal calculateFine(long overdueDays);
}

@Component
public class StandardFineStrategy implements FineCalculationStrategy {
    private static final BigDecimal DAILY_RATE = new BigDecimal("5000"); // 5.000 VNĐ/ngày

    @Override
    public boolean supports(MemberType memberType) {
        return memberType == MemberType.STANDARD;
    }

    @Override
    public BigDecimal calculateFine(long overdueDays) {
        if (overdueDays <= 0) {
            return BigDecimal.ZERO;
        }
        return DAILY_RATE.multiply(BigDecimal.valueOf(overdueDays));
    }
}

@Service
public class LoanService {
    private final LoanRepository loanRepository;
    private final BookCopyRepository copyRepository;
    private final List<FineCalculationStrategy> fineStrategies;

    // Constructor Injection: tuân thủ Dependency Inversion Principle (DIP)
    public LoanService(
            LoanRepository loanRepository,
            BookCopyRepository copyRepository,
            List<FineCalculationStrategy> fineStrategies) {
        this.loanRepository = loanRepository;
        this.copyRepository = copyRepository;
        this.fineStrategies = fineStrategies;
    }

    @Transactional
    public LoanResponse returnBook(Long loanId, ReturnCondition condition) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu mượn #" + loanId));

        FineCalculationStrategy strategy = fineStrategies.stream()
                .filter(s -> s.supports(loan.getMember().getMemberType()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Chưa cấu hình chính sách phạt"));

        loan.completeReturn(LocalDate.now(), strategy, condition);
        return LoanMapper.toResponse(loan);
    }
}
```

### 3.2. Áp dụng 5 nguyên lý SOLID
- **S — Single Responsibility Principle (Đơn trách nhiệm):** `LoanController` chỉ nhận HTTP request/trả HTTP response; `LoanService` điều phối transaction; `Loan` & `BookCopy` thực thi quy tắc nghiệp vụ; `LoanMapper` chuyển đổi Entity <-> DTO.
- **O — Open/Closed Principle (Đóng/Mở):** Khi thư viện thêm chính sách phạt mới (ví dụ `ProgressiveFineStrategy` phạt tăng dần theo tuần), chỉ cần tạo class mới implement `FineCalculationStrategy` và gắn `@Component` — **không sửa code** của `LoanService` hay `Loan`.
- **L — Liskov Substitution Principle (Thay thế Liskov):** Mọi implementation của `FineCalculationStrategy` phải đảm bảo hợp đồng chung: truyền `overdueDays <= 0` luôn trả về `BigDecimal.ZERO` (không bao giờ trả về số âm hoặc ném `NullPointerException`).
- **I — Interface Segregation Principle (Phân tách Interface):** Tách nhỏ các service/port thay vì tạo một `LibraryFacadeService` khổng lồ: `BookCatalogService`, `CirculationService`, `ReportService` tách biệt rõ ràng.
- **D — Dependency Inversion Principle (Đảo ngược phụ thuộc):** `LoanService` phụ thuộc vào abstraction (`LoanRepository`, `FineCalculationStrategy`), sử dụng **Constructor Injection** với các field `private final` thay vì `@Autowired` trực tiếp lên field.

### 3.3. Các Design Patterns xuất hiện tự nhiên
- **Strategy Pattern:** `FineCalculationStrategy` chọn động thuật toán tính phạt theo loại thẻ.
- **Repository Pattern:** Spring Data JPA tách biệt truy vấn dữ liệu khỏi business logic.
- **DTO (Data Transfer Object) Pattern:** Dùng Java `record` (`CreateBookRequest`, `LoanResponse`) để tránh lộ cấu trúc Entity nội bộ ra API.
- **Static Factory Method:** `Loan.borrow(member, copy, borrowDate)` giúp khởi tạo đối tượng luôn hợp lệ, tự động tính `dueDate` theo `member.getMemberType()`.
- **Global Exception Handler / AOP-style Cross-cutting:** `@RestControllerAdvice` gom toàn bộ xử lý lỗi vào một nơi thống nhất.

---

## 4. Kiến trúc Hệ thống & Tech Stack Spring Boot Web (Cập nhật 2026)

### 4.1. Bảng lựa chọn công nghệ (Tech Stack)

| Thành phần | Công nghệ đề xuất (2026) | Lý do lựa chọn & Ghi chú học tập |
|---|---|---|
| **Ngôn ngữ (JDK)** | **Java 21 LTS** hoặc **Java 25 LTS** | Spring Boot 4.x yêu cầu tối thiểu Java 17 và hỗ trợ tối ưu cho Java 21/25. Tận dụng `record` cho DTO, `switch` pattern matching, và `java.time`. |
| **Framework cốt lõi** | **Spring Boot 4.x** *(nền tảng Spring Framework 7)* | Thế hệ Spring Boot OSS hiện hành (2026). *(Lưu ý: nhiều tài liệu cũ dùng Spring Boot 3.5.x — cả hai đều dùng namespace `jakarta.*`, nên kiến thức cốt lõi tương thích rất cao).* |
| **Tầng Web** | **Spring Web MVC (RESTful API JSON)** | Tập trung học thiết kế API chuẩn trước; có thể gắn thêm **Swagger UI** để test, hoặc mở rộng **Thymeleaf** / **React/Vue** sau. |
| **CSDL & ORM** | **Spring Data JPA (Hibernate)** + **PostgreSQL** (Docker) & **H2** (test) | Dùng H2 in-memory để chạy test cực nhanh và PostgreSQL qua Docker để tiệm cận môi trường production. |
| **Quản lý Schema DB** | **Flyway** | Quản lý tiến hóa bảng CSDL bằng các file SQL có phiên bản (`V1__init.sql`), thay vì phụ thuộc `hibernate.ddl-auto=update`. |
| **Validation & Error** | **Jakarta Bean Validation (`@Valid`)** + **RFC 7807 `ProblemDetail`** | Chuẩn hóa kiểm tra dữ liệu đầu vào và trả lỗi JSON nhất quán qua `@RestControllerAdvice`. |
| **Bảo mật** | **Spring Security** (`BCryptPasswordEncoder`, RBAC, JWT) | Giai đoạn đầu dùng cấu hình cơ bản/in-memory hoặc HTTP Basic; giai đoạn sau nâng cấp lên JWT stateless. |
| **Tài liệu API** | **SpringDoc OpenAPI (Swagger UI)** | Tự động sinh giao diện test API tại `/swagger-ui.html`. |
| **Mapping DTO** | Java `record` + **Manual Mapper** *(hoặc MapStruct)* | Khi đang học OOP, viết Mapper thủ công giúp kiểm soát rõ luồng dữ liệu; tránh dùng Lombok `@Data` trên JPA `@Entity`. |
| **Build & Công cụ** | **Maven (`mvnw`)**, **Docker Compose**, IntelliJ IDEA / VS Code | Maven Wrapper giúp đồng bộ phiên bản build không cần cài Maven toàn cục phức tạp. |
| **Kiểm thử** | **JUnit 5**, **Mockito**, **AssertJ**, **Spring Boot Test** | Bộ công cụ kiểm thử tiêu chuẩn từ unit test thuần đến integration test. |

### 4.2. Kiến trúc phân tầng (Layered Architecture)

```mermaid
flowchart LR
    Client["Client (Swagger UI / Postman / Frontend)"] --> Controller["Controller Layer (@RestController, @Valid)"]
    Controller --> Service["Service Layer (@Service, @Transactional)"]
    Service --> Domain["Domain Layer (Rich Entities, Enums, Strategies)"]
    Service --> Repo["Repository Layer (Spring Data JPA)"]
    Repo --> DB[("PostgreSQL / H2 Database")]
```

### 4.3. Cấu trúc thư mục dự án Maven đề xuất (Package-by-Feature)
Tổ chức package theo từng module nghiệp vụ (`package-by-feature`) giúp code gắn kết cao hơn cách chia tất cả controller vào một chỗ khi dự án lớn dần:

```text
library-management/
├── pom.xml
├── compose.yaml                          # PostgreSQL cho môi trường dev
└── src/
    ├── main/
    │   ├── java/com/library/
    │   │   ├── LibraryApplication.java
    │   │   ├── common/                   # BaseAuditableEntity, GlobalExceptionHandler, exceptions, OpenApiConfig
    │   │   ├── book/                     # Category, Book, BookCopy, CopyStatus, BookController, BookService, Repositories, DTOs
    │   │   ├── member/                   # Member, MemberType, MemberStatus, MemberController, MemberService, DTOs
    │   │   ├── loan/                     # Loan, LoanStatus, ReturnCondition, FineCalculationStrategy (+ impls), OverdueLoanScheduler, LoanController, LoanService
    │   │   ├── auth/                     # User, Role, SecurityConfig, AuthController, JwtService
    │   │   └── report/                   # ReportController, ReportService, ReportDTOs
    │   └── resources/
    │       ├── application.yml
    │       └── db/migration/
    │           ├── V1__init_schema.sql
    │           └── V2__seed_sample_data.sql
    └── test/
        └── java/com/library/
            ├── loan/                     # Unit tests thuần cho Loan, FineCalculationStrategy, LoanService
            └── integration/              # Integration tests (@SpringBootTest + MockMvc)
```

---

## 5. Thiết kế Mô hình Đối tượng (Class Diagram) & Cơ sở dữ liệu (ERD)

### 5.1. Sơ đồ lớp hướng đối tượng (Class Diagram)

```mermaid
classDiagram
    class BaseAuditableEntity {
        <<mappedSuperclass>>
        -Long id
        -Instant createdAt
        -Instant updatedAt
    }

    class Category {
        -String name
        -String description
    }

    class Book {
        -String isbn
        -String title
        -String author
        -String publisher
        -Integer publishYear
        -Category category
    }

    class BookCopy {
        -String barcode
        -String shelfLocation
        -CopyStatus status
        -Long version
        +markAsBorrowed() void
        +markAsReturned(ReturnCondition condition) void
        +markAsLost() void
    }

    class CopyStatus {
        <<enumeration>>
        AVAILABLE
        BORROWED
        DAMAGED
        LOST
    }

    class ReturnCondition {
        <<enumeration>>
        GOOD
        DAMAGED
        LOST
        +getPenaltyAmount() BigDecimal
        +toCopyStatus() CopyStatus
    }

    class Member {
        -String memberCode
        -String fullName
        -String email
        -String phone
        -MemberType memberType
        -MemberStatus status
        -LocalDate expiredAt
        -Long version
        +validateCanBorrow(int activeLoans, BigDecimal unpaidFines, LocalDate today) void
        +validateCanRenew(BigDecimal unpaidFines, LocalDate today) void
        +renewMembership(LocalDate newExpiredAt) void
    }

    class MemberType {
        <<enumeration>>
        STANDARD
        STUDENT
        VIP
        +getMaxBorrowLimit() int
        +getLoanDurationDays() int
    }

    class MemberStatus {
        <<enumeration>>
        ACTIVE
        SUSPENDED
        EXPIRED
    }

    class Loan {
        -LocalDate borrowDate
        -LocalDate dueDate
        -LocalDate returnDate
        -int renewalCount
        -BigDecimal fineAmount
        -boolean finePaid
        -Instant finePaidAt
        -LoanStatus status
        +borrow(Member member, BookCopy copy, LocalDate borrowDate)$ Loan
        +completeReturn(LocalDate returnDate, FineCalculationStrategy strategy, ReturnCondition condition) void
        +renew(LocalDate today, BigDecimal unpaidFines) void
        +payFine(Instant paidAt) void
        +isOverdue(LocalDate today) boolean
        +markAsOverdue(LocalDate today) void
    }

    class LoanStatus {
        <<enumeration>>
        BORROWED
        RETURNED
        OVERDUE
    }

    class FineCalculationStrategy {
        <<interface>>
        +supports(MemberType type) boolean
        +calculateFine(long overdueDays) BigDecimal
    }

    class StandardFineStrategy {
        +supports(MemberType type) boolean
        +calculateFine(long overdueDays) BigDecimal
    }

    class ProgressiveFineStrategy {
        +supports(MemberType type) boolean
        +calculateFine(long overdueDays) BigDecimal
    }

    BaseAuditableEntity <|-- Category
    BaseAuditableEntity <|-- Book
    BaseAuditableEntity <|-- BookCopy
    BaseAuditableEntity <|-- Member
    BaseAuditableEntity <|-- Loan

    Category "1" --> "0..*" Book : categorizes
    Book "1" *-- "0..*" BookCopy : has copies
    BookCopy --> CopyStatus
    BookCopy ..> ReturnCondition : uses
    Member --> MemberType
    Member --> MemberStatus
    Member "1" --> "0..*" Loan : borrows
    BookCopy "1" --> "0..*" Loan : loaned in
    Loan --> LoanStatus
    Loan ..> ReturnCondition : uses
    Loan ..> FineCalculationStrategy : uses
    FineCalculationStrategy <|.. StandardFineStrategy
    FineCalculationStrategy <|.. ProgressiveFineStrategy
```

### 5.2. Sơ đồ quan hệ thực thể (ERD)

```mermaid
erDiagram
    categories ||--o{ books : "has"
    books ||--o{ book_copies : "owns"
    members ||--o{ loans : "borrows"
    book_copies ||--o{ loans : "tracked_in"
    users ||--o| members : "linked_to"

    categories {
        bigint id PK
        varchar name UK
        varchar description
    }

    books {
        bigint id PK
        varchar isbn UK
        varchar title
        varchar author
        varchar publisher
        int publish_year
        bigint category_id FK
        timestamp created_at
        timestamp updated_at
    }

    book_copies {
        bigint id PK
        bigint book_id FK
        varchar barcode UK
        varchar shelf_location
        varchar status
        bigint version
        timestamp created_at
        timestamp updated_at
    }

    members {
        bigint id PK
        varchar member_code UK
        varchar full_name
        varchar email UK
        varchar phone
        varchar member_type
        varchar status
        date expired_at
        bigint version
        timestamp created_at
        timestamp updated_at
    }

    loans {
        bigint id PK
        bigint copy_id FK
        bigint member_id FK
        date borrow_date
        date due_date
        date return_date
        int renewal_count
        numeric fine_amount
        boolean fine_paid
        timestamp fine_paid_at
        varchar status
        timestamp created_at
        timestamp updated_at
    }

    users {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar role
        boolean enabled
        bigint member_id FK
    }
```

### 5.3. Ghi chú thiết kế CSDL quan trọng
1. **Vì sao tách `books` và `book_copies`:** Một đầu sách *Clean Code* có 5 cuốn vật lý trên kệ. Nếu chỉ lưu `quantity = 5` trong `books`, hệ thống không thể biết **cuốn có mã vạch nào** đang bị quá hạn, bị rách bìa hay thất lạc.
2. **Kiểu dữ liệu chuẩn cho tiền & ngày:**
   - Tiền phạt luôn dùng `BigDecimal` trong Java và `NUMERIC(12, 2)` trong SQL (tuyệt đối không dùng `double`/`float` để tránh sai số dấu phẩy động).
   - Ngày mượn, hạn trả, ngày trả dùng `LocalDate` (`DATE` trong SQL) kết hợp `ChronoUnit.DAYS.between(dueDate, returnDate)`.
3. **Chống tranh chấp đồng thời trên `BookCopy` và `Member`:**
   - **Trên `BookCopy` (`@Version` Optimistic Locking):** Cột `version` kích hoạt kiểm soát lạc quan của JPA. Nếu hai thủ thư nhấn mượn cùng một mã vạch tại cùng thời điểm, giao dịch sau sẽ nhận `OptimisticLockingFailureException` (trả về HTTP `409 Conflict`) thay vì ghi đè sai dữ liệu.
   - **Trên `Member` (`@Version` + `PESSIMISTIC_WRITE`):**
     - `Member` có cột `version` (`@Version`) để chống xung đột khi nhiều thao tác cùng cập nhật hồ sơ hoặc gia hạn thẻ độc giả.
     - Riêng trong luồng mượn sách (`borrowBook`), nếu chỉ dựa vào `@Version` thông thường trên `Member` thì Hibernate sẽ **không** tăng `version` vì giao dịch mượn không sửa cột nào của bảng `members` — hai giao dịch mượn 2 cuốn sách khác nhau cho cùng 1 độc giả vẫn có thể vượt qua `maxBorrowLimit` hoặc ngưỡng nợ phạt. Do đó, `LoanService.borrowBook` nạp độc giả bằng `MemberRepository.findByIdForUpdate(memberId)` gắn `@Lock(LockModeType.PESSIMISTIC_WRITE)` (`SELECT ... FOR UPDATE`) *(hoặc `OPTIMISTIC_FORCE_INCREMENT`)* để tuần tự hóa kiểm tra hạn mức.
     - **Quy tắc tránh Deadlock:** Luôn khóa theo thứ tự nhất quán `Member` (biên giới bắt đầu giao dịch) -> `BookCopy` (kiểm tra `@Version` khi commit).
4. **Các Index thiết yếu:** Đánh index trên `books(isbn)`, `book_copies(barcode)`, `loans(member_id, status)` (kiểm tra nhanh số sách đang mượn), `loans(member_id, fine_paid)` (tính tổng nợ phạt chưa thanh toán), và `loans(status, due_date)` (phục vụ cả truy vấn quá hạn theo thời gian thực lẫn job định kỳ).
5. **Cơ chế quản lý trạng thái `OVERDUE` (Computed on Read + Scheduled Job):**
   - Mọi truy vấn nghiệp vụ (danh sách quá hạn `/api/v1/loans/overdue`, đếm sách đang giữ) luôn dùng điều kiện thời gian thực `WHERE return_date IS NULL AND due_date < :today` làm nguồn sự thật.
   - Song song đó, `OverdueLoanScheduler` (`@Scheduled(cron = "0 5 0 * * *")`) chạy lúc 00:05 hằng ngày để cập nhật các phiếu `BORROWED` quá hạn sang `OVERDUE` phục vụ báo cáo trạng thái và kích hoạt `NotificationService` nhắc hạn. *(Nếu muốn kiến trúc tối giản, có thể không lưu trạng thái `OVERDUE` vào DB mà tính động hoàn toàn khi đọc).*

---

## 6. Thiết kế RESTful API & Luồng nghiệp vụ tiêu biểu

### 6.1. Bảng các API Endpoints cốt lõi (`/api/v1`)

| Nhóm | Method | Endpoint | Quyền hạn | Mô tả |
|---|---|---|---|---|
| **Auth** | `POST` | `/api/v1/auth/login` | Public | Đăng nhập, trả về JWT token & thông tin role |
| **Books** | `GET` | `/api/v1/books` | Public / Member | Tìm kiếm & lọc đầu sách (hỗ trợ `?keyword=&categoryId=&availableOnly=&page=&size=`) |
| **Books** | `POST` | `/api/v1/books` | `LIBRARIAN`, `ADMIN` | Tạo đầu sách mới |
| **Copies** | `POST` | `/api/v1/books/{bookId}/copies` | `LIBRARIAN`, `ADMIN` | Nhập thêm bản sao vật lý mới cho đầu sách |
| **Members** | `POST` | `/api/v1/members` | `LIBRARIAN`, `ADMIN` | Cấp thẻ độc giả mới |
| **Members** | `GET` | `/api/v1/members/{id}` | `LIBRARIAN`, `ADMIN`, chính `MEMBER` | Xem hồ sơ và trạng thái thẻ |
| **Members** | `GET` | `/api/v1/members/{id}/fines` | `LIBRARIAN`, `ADMIN`, chính `MEMBER` | Xem danh sách phiếu có phạt và tổng nợ phạt chưa thanh toán |
| **Loans** | `POST` | `/api/v1/loans` | `LIBRARIAN`, `ADMIN` | Tạo phiếu mượn sách (`memberId`, `barcode`) |
| **Loans** | `POST` | `/api/v1/loans/{id}/return` | `LIBRARIAN`, `ADMIN` | Trả sách (truyền `condition`: `GOOD` \| `DAMAGED` \| `LOST`), tự động tính phạt quá hạn + phụ phí sự cố |
| **Loans** | `POST` | `/api/v1/loans/{id}/renew` | `LIBRARIAN`, `MEMBER` | Gia hạn phiếu mượn (kiểm tra phiếu chưa quá hạn, số lần gia hạn, thẻ `ACTIVE` và ngưỡng nợ phạt) |
| **Loans** | `POST` | `/api/v1/loans/{id}/pay-fine` | `LIBRARIAN`, `ADMIN` | Xác nhận thu toàn bộ tiền phạt của một phiếu mượn đã trả |
| **Loans** | `GET` | `/api/v1/loans/overdue` | `LIBRARIAN`, `ADMIN` | Danh sách các phiếu mượn đang quá hạn (computed on read: `returnDate IS NULL AND dueDate < today`) |
| **Reports** | `GET` | `/api/v1/reports/summary` | `LIBRARIAN`, `ADMIN` | Báo cáo tổng quan kho sách, lượt mượn, tiền phạt |

### 6.2. Luồng nghiệp vụ Mượn sách (`POST /api/v1/loans`)

```mermaid
sequenceDiagram
    actor Librarian as Thủ thư
    participant Ctrl as "LoanController"
    participant Svc as "LoanService (@Transactional)"
    participant MemberRepo as "MemberRepository"
    participant CopyRepo as "BookCopyRepository"
    participant LoanRepo as "LoanRepository"
    participant Domain as "Member / BookCopy / Loan"

    Librarian->>Ctrl: POST /api/v1/loans (memberId, barcode)
    Ctrl->>Svc: borrowBook(request)
    Svc->>MemberRepo: findByIdForUpdate(memberId) [PESSIMISTIC_WRITE]
    MemberRepo-->>Svc: Member (locked)
    Svc->>LoanRepo: countActiveLoans & sumUnpaidFines(memberId)
    LoanRepo-->>Svc: activeCount, unpaidFines
    Svc->>Domain: member.validateCanBorrow(activeCount, unpaidFines, today)
    alt Không đủ điều kiện mượn
        Domain-->>Svc: throws BusinessRuleException
        Svc-->>Ctrl: Exception -> GlobalExceptionHandler (409 Conflict)
    else Đủ điều kiện mượn
        Svc->>CopyRepo: findByBarcode(barcode)
        CopyRepo-->>Svc: BookCopy
        Svc->>Domain: Loan.borrow(member, copy, today)
        Domain->>Domain: copy.markAsBorrowed()
        Domain-->>Svc: Loan (status=BORROWED, dueDate calculated)
        Svc->>LoanRepo: save(loan)
        Note over Svc,CopyRepo: Commit transaction kiểm tra @Version trên BookCopy & giải phóng lock Member
        Svc-->>Ctrl: LoanResponse (201 Created)
    end
```

### 6.3. Luồng nghiệp vụ Thanh toán phạt (`POST /api/v1/loans/{id}/pay-fine`)

```mermaid
sequenceDiagram
    actor Librarian as Thủ thư
    participant Ctrl as "LoanController"
    participant Svc as "LoanService (@Transactional)"
    participant LoanRepo as "LoanRepository"
    participant Domain as "Loan"

    Librarian->>Ctrl: POST /api/v1/loans/{id}/pay-fine
    Ctrl->>Svc: payFine(loanId)
    Svc->>LoanRepo: findById(loanId)
    alt Không tìm thấy phiếu
        LoanRepo-->>Svc: Optional.empty()
        Svc-->>Ctrl: throws ResourceNotFoundException (404 Not Found)
    else Tìm thấy phiếu
        LoanRepo-->>Svc: Loan
        Svc->>Domain: loan.payFine(Instant.now())
        alt Vi phạm bất biến (chưa trả / fineAmount <= 0 / đã thu trước đó)
            Domain-->>Svc: throws BusinessRuleException (409 Conflict)
        else Hợp lệ
            Domain-->>Svc: finePaid = true, finePaidAt = now
            Note over Svc,LoanRepo: Dirty Checking lưu fine_paid & fine_paid_at khi commit
            Svc-->>Ctrl: LoanResponse (200 OK)
        end
    end
```

- **Bất biến được bảo vệ trong `Loan.payFine(Instant paidAt)`:**
  1. Phiếu mượn phải đã hoàn tất trả (`status == LoanStatus.RETURNED`).
  2. Số tiền phạt phải lớn hơn `0` (`fineAmount.compareTo(BigDecimal.ZERO) > 0`).
  3. Phạt chưa từng được thanh toán trước đó (`!finePaid`) để tránh bấm thu trùng.
- **Tác động tức thì:** Sau khi commit, `sumUnpaidFines(memberId)` giảm xuống tương ứng; nếu tổng nợ phạt của độc giả giảm về `<= 50.000 VNĐ`, độc giả lập tức được phép mượn/gia hạn trở lại mà không cần mở khóa thủ công.
- **Ghi chú mở rộng:** Phiên bản v1 thanh toán toàn phần trên từng phiếu (`finePaid`, `finePaidAt`); khi cần thanh toán từng phần, in biên lai hoặc phân loại phương thức (`CASH` / `QR` / `TRANSFER`), tách thành thực thể và bảng `fine_payments` ở Giai đoạn 4.

### 6.4. Chuẩn phản hồi lỗi RFC 7807 (`ProblemDetail`)
Spring Boot hỗ trợ sẵn `org.springframework.http.ProblemDetail`, giúp API trả lỗi nhất quán mà không cần tự thiết kế format rời rạc:

```json
{
  "type": "https://library.example.com/errors/business-rule-violation",
  "title": "Business Rule Violation",
  "status": 409,
  "detail": "Độc giả Nguyễn Văn A đã đạt giới hạn mượn tối đa (3/3 cuốn).",
  "instance": "/api/v1/loans",
  "timestamp": "2026-12-18T10:55:00Z"
}
```

---

## 7. Chiến lược Kiểm thử (Testing) & Các lỗi người mới hay gặp

### 7.1. Kim tự tháp kiểm thử 3 tầng
1. **Tầng 1 — Pure Unit Tests (Không khởi động Spring Context, chạy trong vài mili-giây):**
   - Test trực tiếp các phương thức của `BookCopy`, `Member`, `Loan`, `FineCalculationStrategy` với JUnit 5 + AssertJ.
   - Tập trung các ca biên (*edge cases*): trả đúng hạn (phạt = 0), trễ 1 ngày, trả với `ReturnCondition.DAMAGED` / `LOST` (tổng phạt = phạt trễ hạn + phụ phí sự cố), `validateCanBorrow(..., today)` vào đúng ngày và sau ngày `expiredAt`, gia hạn khi đã quá hạn, gia hạn khi thẻ `SUSPENDED`/`EXPIRED` hoặc vượt ngưỡng nợ phạt, gia hạn khi đang chạm `maxBorrowLimit` (phải thành công), `payFine` khi phạt = 0 / chưa trả sách / thu trùng, mượn sách đang `DAMAGED`.
   - Test `LoanService` bằng Mockito mock các Repository.
2. **Tầng 2 — Slice Tests:**
   - `@DataJpaTest`: kiểm tra câu query tùy biến JPQL/Specification (bao gồm truy vấn quá hạn theo `dueDate < today`), ràng buộc `UNIQUE` và hành vi `@Version` với H2.
   - `@WebMvcTest`: kiểm tra routing, `@Valid` validation và `@RestControllerAdvice` format JSON.
3. **Tầng 3 — Integration Tests:**
   - `@SpringBootTest` + `MockMvc`: test luồng hoàn chỉnh từ HTTP Request -> Security -> Service -> JPA DB -> HTTP Response (bao gồm kiểm chứng đồng thời mượn 2 cuốn cho cùng 1 `Member` khi sát hạn mức).

### 7.2. Sáu lỗi kinh điển cần tránh khi học OOP + Spring Boot

| # | Lỗi hay gặp | Hậu quả | Cách khắc phục chuẩn |
|---|---|---|---|
| 1 | **Anemic Domain Model** | Service phình to hàng nghìn dòng `if/else`, dễ làm sai trạng thái Entity. | Đưa kiểm tra bất biến và chuyển trạng thái vào phương thức của Entity (`markAsBorrowed`, `completeReturn`). |
| 2 | **Dùng Lombok `@Data` trên `@Entity`** | `@ToString`/`@EqualsAndHashCode` kích hoạt lazy-loading gây `StackOverflowError` hoặc lỗi `HashSet` khi ID chưa sinh. | Tự viết constructor/getter có kiểm soát, hoặc chỉ dùng `@Getter`; tránh `@Data` trên `@Entity`. |
| 3 | **Trả trực tiếp `@Entity` từ Controller** | Lộ thông tin nhạy cảm (`passwordHash`), lỗi vòng lặp vô hạn khi serialize JSON hai chiều, khó đổi schema API. | Luôn map sang Java `record` DTO ở biên giới Controller/Service. |
| 4 | **Lỗi truy vấn N+1 trong JPA** | Tải 50 cuốn sách làm phát sinh 1 + 50 câu SQL lấy `Category`. | Đặt `@ManyToOne(fetch = FetchType.LAZY)` làm mặc định và dùng `@EntityGraph` hoặc `JOIN FETCH` khi cần lấy kèm. |
| 5 | **Field Injection (`@Autowired private ...`)** | Khó viết Unit Test thuần không có Spring, che giấu việc một class có quá nhiều phụ thuộc. | Dùng **Constructor Injection** với các field `private final`. |
| 6 | **Thiếu `@Transactional` hoặc khóa đồng thời** | Tạo phiếu mượn thành công nhưng sách không đổi trạng thái khi có lỗi giữa chừng, 2 người mượn trùng 1 cuốn, hoặc 1 độc giả mượn vượt `maxBorrowLimit` khi bấm song song. | Gắn `@Transactional` ở tầng Service, `@Version` trên `BookCopy` & `Member`, và `PESSIMISTIC_WRITE` khi kiểm tra hạn mức trên `Member`. |

---

## 8. Lộ trình Học tập & Triển khai từng bước (4-Phase Roadmap)

### Giai đoạn 0: Chuẩn bị môi trường (Setup)
> *Lưu ý hiện trạng máy cục bộ:* Lệnh kiểm tra hiện tại cho thấy `java` và `mvn` chưa có trong biến môi trường `PATH`. Trước khi khởi tạo mã nguồn, cần hoàn tất bước chuẩn bị sau:
1. Cài đặt **JDK 21 LTS** hoặc **JDK 25 LTS** (khuyến nghị bản phân phối miễn phí như Eclipse Temurin / Amazon Corretto) và cấu hình `JAVA_HOME` + `PATH`.
2. Cài **IDE** (IntelliJ IDEA Community Edition hoặc VS Code + Extension Pack for Java & Spring Boot).
3. Tạo khung dự án từ `start.spring.io` (Maven, Java 21/25, Spring Boot 4.x) với các starter ban đầu: `Spring Web`, `Spring Data JPA`, `Validation`, `H2 Database` (chạy nhanh ngay không cần cài DB server).
4. Kiểm tra chạy `./mvnw spring-boot:run` và mở thành công `http://localhost:8080/swagger-ui.html`.

### Giai đoạn 1: Core OOP First (Chưa cần Web/Security phức tạp)
- Thiết kế và cài đặt các Enum (`CopyStatus`, `ReturnCondition`, `MemberType`, `MemberStatus`, `LoanStatus`) và Rich Entities (`Book`, `BookCopy`, `Member`, `Loan`).
- Cài đặt `validateCanBorrow(..., LocalDate today)`, `validateCanRenew(...)`, `completeReturn(..., ReturnCondition)`, `payFine(Instant)` và ít nhất 2 chiến lược `FineCalculationStrategy`.
- Viết bộ **Pure Unit Tests (JUnit 5)** kiểm tra toàn bộ quy tắc nghiệp vụ mượn/trả/gia hạn/tính phạt/thu phạt mà chưa cần chạy server web.

### Giai đoạn 2: REST API & Lưu trữ dữ liệu (Persistence)
- Nối tầng Repository (Spring Data JPA), cấu hình **Flyway** + **PostgreSQL** (qua `compose.yaml`) hoặc H2.
- Xây dựng CRUD cho `Book`, `BookCopy`, `Member` và luồng `Loan` (Borrow / Return / Renew / Pay Fine), danh sách quá hạn theo thời gian thực và `OverdueLoanScheduler`.
- Áp dụng DTO (`record`), `@Valid` validation và `@RestControllerAdvice` trả chuẩn `ProblemDetail`.

### Giai đoạn 3: Bảo mật, Tìm kiếm & Kiểm soát đồng thời
- Tích hợp **Spring Security** (`BCryptPasswordEncoder`, phân quyền `@PreAuthorize` hoặc theo URL cho `ADMIN` / `LIBRARIAN` / `MEMBER`, và JWT).
- Cài đặt tìm kiếm đa tiêu chí với `Pageable` và **JPA `Specification`**.
- Kiểm chứng `@Version` Optimistic Locking trên `BookCopy` & `Member`, `PESSIMISTIC_WRITE` trên `Member` trong luồng mượn và viết Integration Tests (`@SpringBootTest` + `MockMvc`).

### Giai đoạn 4: Mở rộng thực tế (Extensions)
- Chức năng đặt trước sách (*Book Reservation*) khi tất cả bản sao đang được mượn.
- Tách bảng `fine_payments` hỗ trợ thanh toán phạt từng phần / đa phương thức, và bổ sung trường giá bìa (`book.price`) để tính bồi thường động cho `DAMAGED` / `LOST`.
- Báo cáo thống kê & xuất file CSV.
- Đóng gói ứng dụng bằng `Dockerfile` + `compose.yaml`, và (tùy chọn) xây dựng giao diện web bằng Thymeleaf hoặc React/Vue tiêu thụ API đã viết.

---

## 9. Chủ đề & Tài liệu khuyến nghị học song song

Để khai thác tối đa giá trị từ dự án này, bạn nên học song song 4 chủ đề cốt lõi sau theo đúng thứ tự triển khai:
1. **Thiết kế OOP & Java hiện đại:** *Effective Java* (Joshua Bloch — đặc biệt các mục về Immutability, Composition over Inheritance, Static Factory Methods) và *Head First Design Patterns* (Strategy, Factory).
2. **Cơ chế lõi của Spring:** Hiểu cách hoạt động của IoC Container, Dependency Injection, và cơ chế **Dynamic Proxy** đứng sau `@Transactional` (vì sao gọi nội bộ cùng class không kích hoạt transaction).
3. **Vòng đời Entity trong JPA/Hibernate:** Phân biệt 4 trạng thái (`Transient`, `Managed/Persistent`, `Detached`, `Removed`), Lazy vs. Eager Loading, Dirty Checking và Optimistic Locking.
4. **Thiết kế REST API chuẩn mực:** Ý nghĩa HTTP Methods & Status Codes (`200`, `201`, `400`, `401`, `403`, `404`, `409`), phân trang và chuẩn lỗi RFC 7807.
