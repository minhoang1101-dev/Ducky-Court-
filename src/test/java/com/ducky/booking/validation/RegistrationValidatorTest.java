package com.ducky.booking.validation;

import static org.junit.jupiter.api.Assertions.*;

import com.ducky.booking.config.AppConfig;
import com.ducky.booking.exception.BusinessException;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RegistrationValidatorTest {
  private Map<String, Object> form(String email) {
    return Map.of(
        "fullName",
        "Nguyen Minh Anh",
        "email",
        email,
"phone",
        "0901234567",
        "password",
        "TestingPassword123!");
  }

  @Test
  void acceptsStudentEmailsIncludingUppercaseDomain() {
    for (String email : new String[] {"10423153@student.vgu.edu.vn", "Student@STUDENT.VGU.EDU.VN"})
      assertDoesNotThrow(() -> RegistrationValidator.check(form(email), new AppConfig()));
  }

  @Test
  void acceptsOtherValidEmailDomains() {
    for (String email :
        new String[] {
          "name@gmail.com",
          "name@outlook.com",
          "name@vgu.edu.vn",
          "name@student.vgu.edu.vn.example",
          "name@sub.student.vgu.edu.vn"
        }) assertDoesNotThrow(() -> RegistrationValidator.check(form(email), new AppConfig()));
  }

  @Test
  void stillRejectsMalformedEmails() {
    for (String email :
        new String[] {
          "", "not-an-email", "user@", "@gmail.com", "user name@gmail.com", "user@@gmail.com"
        })
      assertThrows(
          BusinessException.class, () -> RegistrationValidator.check(form(email), new AppConfig()));
  }
}
