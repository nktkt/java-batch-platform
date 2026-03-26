package com.example.batch.common.util;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public final class BusinessDateUtils {

    private static final DateTimeFormatter BASIC_DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    private BusinessDateUtils() {
    }

    public static LocalDate resolve(String input, Clock clock) {
        return Optional.ofNullable(input)
            .filter(value -> !value.isBlank())
            .map(value -> LocalDate.parse(value, BASIC_DATE))
            .orElseGet(() -> LocalDate.now(clock));
    }
}
