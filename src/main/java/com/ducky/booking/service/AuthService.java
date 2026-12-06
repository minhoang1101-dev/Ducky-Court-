
package com.ducky.booking.service;

import com.ducky.booking.config.AppConfig;
import com.ducky.booking.dao.*;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.integration.email.EmailSender;
import com.ducky.booking.security.*;
import com.ducky.booking.validation.RegistrationValidator;
import java.time.*;
import java.util.*;

public final class AuthService extends ServiceSupport {

    private final JdbcTransactionManager tx;
    private final AppConfig config;
    private final EmailSender mail;

    private final UserDao users = new UserDao();
    private final EmailVerificationDao codes = new EmailVerificationDao();

    private static final String DUMMY =
            PasswordHasher.hash(SecureTokenGenerator.token());

    public AuthService(
            JdbcTransactionManager tx,
            AppConfig config,
            EmailSender mail) {

        this.tx = tx;
        this.config = config;
        this.mail = mail;
    }

    // REGISTER
    public Map<String, Object> register(Map<String, Object> input) {

        RegistrationValidator.check(input, config);

        boolean verificationRequired =
                config.bool("EMAIL_VERIFICATION_REQUIRED", false);

        String id = SecureTokenGenerator.id();
        String verification = SecureTokenGenerator.id();
        String code = SecureTokenGenerator.code();

        String email =
                text(input, "email").toLowerCase(Locale.ROOT);

        return tx.transaction(c -> {

            if (users.credentials(c, email) != null) {
                throw new BusinessException(
                        "Email này đã được đăng ký. Nếu chưa xác minh email, "
                        + "vui lòng quay lại trang Đăng nhập bằng email và mật khẩu "
                        + "đã tạo để tiếp tục xác minh OTP."
                );
            }

            users.insert(
                    c,
                    id,
                    text(input, "fullName"),
                    email,
                    text(input, "phone"),
                    PasswordHasher.hash(
                            String.valueOf(input.get("password"))
                    ),
                    "USER",
                    !verificationRequired
            );

            if (!verificationRequired) {
                return authenticatedUser(users.find(c, id));
            }

            codes.insert(
                    c,
                    verification,
                    id,
                    PasswordHasher.hash(code)
            );

            mail.sendVerification(email, code);

            return safePending(
                    codes.find(c, verification, false)
            );
        });
    }

    // PENDING VERIFICATION
    public Map<String, Object> pending(String id) {

        if (id == null) {
            return null;
        }

        return tx.read(
                c -> safePending(codes.find(c, id, false))
        );
    }

    // LOGIN
    public Map<String, Object> login(String email, String password) {

        Map<String, Object> u = credentials(email, password);

        if (!Boolean.TRUE.equals(u.get("verified"))
                && !config.bool("EMAIL_VERIFICATION_REQUIRED", false)) {

            return tx.transaction(c -> {
                users.verify(c, String.valueOf(u.get("id")));

                return authenticatedUser(
                        users.find(c, String.valueOf(u.get("id")))
                );
            });
        }

        if (!Boolean.TRUE.equals(u.get("verified"))) {
            throw new BusinessException(
                    "EMAIL_UNVERIFIED",
                    "Vui lòng xác minh email trước khi đăng nhập.",
                    403
            );
        }

        return authenticatedUser(u);
    }

    // RESUME EMAIL VERIFICATION
    public Map<String, Object> resumeVerification(
            String email,
            String password) {

        Map<String, Object> u = credentials(email, password);

        if (Boolean.TRUE.equals(u.get("verified"))) {
            throw new BusinessException(
                    "Tài khoản đã xác minh. Vui lòng đăng nhập lại."
            );
        }

        return tx.read(c ->
                safePending(
                        found(
                                codes.forAccount(
                                        c,
                                        String.valueOf(u.get("id"))
                                )
                        )
                )
        );
    }

    // CHECK CREDENTIALS
    private Map<String, Object> credentials(
            String email,
            String password) {

        if (email == null
                || password == null
                || password.length() > 128) {

            throw new BusinessException(
                    "Email hoặc mật khẩu chưa đúng."
            );
        }

        Map<String, Object> u = tx.read(c ->
                users.credentials(
                        c,
                        email.trim().toLowerCase(Locale.ROOT)
                )
        );

        boolean valid = PasswordHasher.verify(
                password,
                u == null
                        ? DUMMY
                        : String.valueOf(u.get("passwordHash"))
        );

        if (u == null || !valid) {
            throw new BusinessException(
                    "Email hoặc mật khẩu chưa đúng."
            );
        }

        return u;
    }

    // VERIFY OTP
    public Map<String, Object> verify(String id, String code) {

        Map<String, Object> result = tx.transaction(c -> {

            Map<String, Object> p =
                    found(codes.find(c, id, true));

            var verification =
                    com.ducky.booking.model.EmailVerification.from(p);

            if (verification.expired(Instant.now())) {
                return Map.of(
                        "error",
                        "Mã xác minh đã hết hạn."
                );
            }

            if (verification.exhausted()) {
                return Map.of(
                        "error",
                        "Đã thử đủ 5 lần. Hãy gửi lại mã."
                );
            }

            codes.attempt(c, id);

            if (code == null
                    || !PasswordHasher.verify(
                            code,
                            String.valueOf(p.get("codeHash"))
                    )) {

                return Map.of(
                        "error",
                        "Mã xác minh chưa đúng."
                );
            }

            users.verify(
                    c,
                    String.valueOf(p.get("accountId"))
            );

            return authenticatedUser(
                    users.find(
                            c,
                            String.valueOf(p.get("accountId"))
                    )
            );
        });

        if (result.containsKey("error")) {
            throw new BusinessException(
                    String.valueOf(result.get("error"))
            );
        }

        return result;
    }

    // RESEND OTP
    public Map<String, Object> resend(String id) {

        return tx.transaction(c -> {

            Map<String, Object> p =
                    found(codes.find(c, id, true));

            if (instant(p, "lastSentAt")
                    .plusSeconds(60)
                    .isAfter(Instant.now())) {

                throw new BusinessException(
                        "Vui lòng chờ 60 giây trước khi gửi lại."
                );
            }

            if (num(p, "sends") >= 5) {
                throw new BusinessException(
                        "Đã đạt giới hạn gửi mã. Vui lòng liên hệ quản trị."
                );
            }

            String code = SecureTokenGenerator.code();

            codes.resend(
                    c,
                    id,
                    PasswordHasher.hash(code)
            );

            mail.sendVerification(
                    String.valueOf(p.get("email")),
                    code
            );

            return safePending(
                    codes.find(c, id, false)
            );
        });
    }

    // SAFE PENDING RESPONSE
    private Map<String, Object> safePending(
            Map<String, Object> p) {

        if (p == null) {
            return null;
        }

        Map<String, Object> out = new LinkedHashMap<>(p);

        out.remove("codeHash");
        out.remove("accountId");

        return out;
    }

    private Map<String, Object> authenticatedUser(Map<String, Object> row) {
        Map<String, Object> user = publicUser(row);
        user.put("authVersion", row.get("authVersion"));
        return user;
    }

    public boolean sessionValid(String id, Object version) {
        if (!(version instanceof Number number)) return false;
        return tx.read(c -> {
            Map<String, Object> user = users.find(c, id);
            return user != null && Boolean.TRUE.equals(user.get("verified"))
                    && number.longValue() == ((Number) user.get("authVersion")).longValue();
        });
    }

    // BOOTSTRAP ADMIN
    public void bootstrapAdmin() {

        String email = config.get("ADMIN_EMAIL", "");
        String password = config.get("ADMIN_PASSWORD", "");

        if (email.isBlank() || password.isBlank()) {
            return;
        }

        if (password.length() < 12 || password.length() > 128) {
            throw new IllegalArgumentException(
                    "ADMIN_PASSWORD requires 12-128 characters"
            );
        }

        tx.transaction(c -> {

            Map<String, Object> existing =
                    users.credentials(
                            c,
                            email.toLowerCase(Locale.ROOT)
                    );

            if (existing != null) {

                if (!"ADMIN".equals(existing.get("role"))) {
                    throw new IllegalStateException(
                            "ADMIN_EMAIL belongs to a non-admin account"
                    );
                }

                return null;
            }

            users.insert(
                    c,
                    SecureTokenGenerator.id(),
                    config.get("ADMIN_NAME", "Quản trị viên"),
                    email.toLowerCase(Locale.ROOT),
                    null,
                    PasswordHasher.hash(password),
                    "ADMIN",
                    true
            );

            return null;
        });
    }
}
