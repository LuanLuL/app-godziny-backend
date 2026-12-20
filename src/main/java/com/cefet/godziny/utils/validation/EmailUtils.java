package com.cefet.godziny.utils.validation;

import org.apache.commons.validator.routines.EmailValidator;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class EmailUtils {

    public static boolean isValid(String email) {
        return EmailValidator.getInstance().isValid(email);
    }
}
