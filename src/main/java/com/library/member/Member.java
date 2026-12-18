package com.library.member;

import com.library.common.entity.BaseAuditableEntity;
import com.library.common.exception.BusinessRuleException;
import com.library.common.util.DomainPreconditions;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Rich domain entity representing a library reader and card eligibility rules.
 */
@Entity
@Table(
        name = "members",
        indexes = {
                @Index(name = "idx_members_code", columnList = "member_code"),
                @Index(name = "idx_members_email", columnList = "email")
        }
)
public class Member extends BaseAuditableEntity {

    public static final BigDecimal MAX_ALLOWED_UNPAID_FINE = new BigDecimal("50000");

    @Column(name = "member_code", nullable = false, unique = true, length = 30)
    private String memberCode;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 30)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "member_type", nullable = false, length = 20)
    private MemberType memberType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemberStatus status = MemberStatus.ACTIVE;

    @Column(name = "expired_at", nullable = false)
    private LocalDate expiredAt;

    @Version
    private Long version;

    protected Member() {
    }

    public Member(
            String memberCode,
            String fullName,
            String email,
            String phone,
            MemberType memberType,
            LocalDate expiredAt) {
        this.memberCode = DomainPreconditions.requireNonBlank(memberCode, "Member code");
        this.fullName = DomainPreconditions.requireNonBlank(fullName, "Full name");
        this.email = DomainPreconditions.requireNonBlank(email, "Email");
        this.phone = DomainPreconditions.trimToNull(phone);
        this.memberType = Objects.requireNonNull(memberType, "MemberType must not be null");
        this.expiredAt = Objects.requireNonNull(expiredAt, "Expiration date must not be null");
        this.status = MemberStatus.ACTIVE;
    }

    /**
     * Verifies card status, expiration against {@code today}, borrow limit, and unpaid fine threshold.
     */
    public void validateCanBorrow(int activeLoanCount, BigDecimal unpaidFines, LocalDate today) {
        DomainPreconditions.requireNonNegative(activeLoanCount, "Active loan count");
        DomainPreconditions.requireNonNegative(unpaidFines, "Unpaid fines");
        Objects.requireNonNull(today, "Current date must not be null");

        validateActiveAndNotExpired(today);

        int maxLimit = this.memberType.getMaxBorrowLimit();
        if (activeLoanCount >= maxLimit) {
            throw new BusinessRuleException(
                    "Độc giả " + fullName + " đã đạt giới hạn mượn tối đa ("
                            + activeLoanCount + "/" + maxLimit + " cuốn)."
            );
        }

        validateUnpaidFinesWithinLimit(unpaidFines);
    }

    /**
     * Verifies card eligibility for loan renewal. Reaching {@code maxBorrowLimit} does not block renewal.
     */
    public void validateCanRenew(BigDecimal unpaidFines, LocalDate today) {
        DomainPreconditions.requireNonNegative(unpaidFines, "Unpaid fines");
        Objects.requireNonNull(today, "Current date must not be null");

        validateActiveAndNotExpired(today);
        validateUnpaidFinesWithinLimit(unpaidFines);
    }

    public void renewMembership(LocalDate newExpiredAt) {
        Objects.requireNonNull(newExpiredAt, "New expiration date must not be null");
        if (this.status == MemberStatus.SUSPENDED) {
            throw new BusinessRuleException("Không thể gia hạn thẻ đang bị khóa.");
        }
        if (!newExpiredAt.isAfter(this.expiredAt)) {
            throw new BusinessRuleException("Ngày hết hạn mới phải sau ngày hết hạn hiện tại.");
        }
        this.expiredAt = newExpiredAt;
        this.status = MemberStatus.ACTIVE;
    }

    public void suspend() {
        if (this.status == MemberStatus.SUSPENDED) {
            throw new BusinessRuleException("Thẻ độc giả đã bị khóa trước đó.");
        }
        this.status = MemberStatus.SUSPENDED;
    }

    public void activate(LocalDate today) {
        Objects.requireNonNull(today, "Current date must not be null");
        if (this.expiredAt.isBefore(today)) {
            throw new BusinessRuleException("Không thể kích hoạt thẻ đã hết hạn; vui lòng gia hạn thẻ trước.");
        }
        this.status = MemberStatus.ACTIVE;
    }

    public void markAsExpired(LocalDate today) {
        Objects.requireNonNull(today, "Current date must not be null");
        if (!this.expiredAt.isBefore(today)) {
            throw new BusinessRuleException("Thẻ độc giả chưa quá hạn.");
        }
        if (this.status == MemberStatus.ACTIVE) {
            this.status = MemberStatus.EXPIRED;
        }
    }

    public void changeMemberType(MemberType newMemberType) {
        this.memberType = Objects.requireNonNull(newMemberType, "MemberType must not be null");
    }

    public void updateContactInfo(String fullName, String email, String phone) {
        this.fullName = DomainPreconditions.requireNonBlank(fullName, "Full name");
        this.email = DomainPreconditions.requireNonBlank(email, "Email");
        this.phone = DomainPreconditions.trimToNull(phone);
    }

    private void validateActiveAndNotExpired(LocalDate today) {
        if (this.status != MemberStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "Thẻ độc giả " + memberCode + " hiện không hoạt động (trạng thái: " + status + ")."
            );
        }
        if (this.expiredAt.isBefore(today)) {
            throw new BusinessRuleException(
                    "Thẻ độc giả " + memberCode + " đã hết hạn từ ngày " + expiredAt + "."
            );
        }
    }

    private void validateUnpaidFinesWithinLimit(BigDecimal unpaidFines) {
        if (unpaidFines.compareTo(MAX_ALLOWED_UNPAID_FINE) > 0) {
            throw new BusinessRuleException(
                    "Độc giả " + fullName + " đang nợ tiền phạt " + unpaidFines
                            + " VNĐ, vượt ngưỡng cho phép (" + MAX_ALLOWED_UNPAID_FINE + " VNĐ)."
            );
        }
    }

    public String getMemberCode() {
        return memberCode;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public MemberType getMemberType() {
        return memberType;
    }

    public MemberStatus getStatus() {
        return status;
    }

    public LocalDate getExpiredAt() {
        return expiredAt;
    }

    public Long getVersion() {
        return version;
    }
}
