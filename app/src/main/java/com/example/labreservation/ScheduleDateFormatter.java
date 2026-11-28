package com.example.labreservation;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

final class ScheduleDateFormatter {

    private static final String DATABASE_DATE_PATTERN = "MMMM d, yyyy";

    private ScheduleDateFormatter() {
    }

    static String dateForOffset(int daysFromToday) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, daysFromToday);
        return new SimpleDateFormat(DATABASE_DATE_PATTERN, Locale.US)
                .format(calendar.getTime());
    }

    static String shortDate(String date) {
        try {
            SimpleDateFormat parser =
                    new SimpleDateFormat(DATABASE_DATE_PATTERN, Locale.US);
            parser.setLenient(false);
            Date parsedDate = parser.parse(date);
            if (parsedDate == null) {
                throw new IllegalArgumentException("Invalid reservation date: " + date);
            }
            return new SimpleDateFormat("EEE\nMMM d", Locale.US)
                    .format(parsedDate);
        } catch (ParseException exception) {
            throw new IllegalArgumentException(
                    "Invalid reservation date: " + date, exception);
        }
    }
}
