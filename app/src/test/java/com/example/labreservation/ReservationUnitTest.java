package com.example.labreservation;

import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReservationUnitTest {

    @Test
    public void passwordPolicyEnforcesLengthAndConfirmation() {
        assertFalse(PasswordPolicy.isLongEnough("short"));
        assertTrue(PasswordPolicy.isLongEnough("correct-horse"));
        assertFalse(PasswordPolicy.matches("new-password", "different-password"));
        assertTrue(PasswordPolicy.matches("new-password", "new-password"));
    }

    @Test
    public void generatedScheduleDateUsesTheRequestedDayOffset() throws Exception {
        Calendar expected = Calendar.getInstance();
        expected.add(Calendar.DAY_OF_YEAR, 2);

        Date actualDate = new SimpleDateFormat(
                "MMMM d, yyyy", Locale.US)
                .parse(ScheduleDateFormatter.dateForOffset(2));
        Calendar actual = Calendar.getInstance();
        actual.setTime(actualDate);

        assertEquals(expected.get(Calendar.YEAR), actual.get(Calendar.YEAR));
        assertEquals(expected.get(Calendar.DAY_OF_YEAR),
                actual.get(Calendar.DAY_OF_YEAR));
    }

    @Test
    public void cardDateShowsWeekdayAndMonthDay() {
        String date = ScheduleDateFormatter.dateForOffset(1);
        Date parsedDate;
        try {
            parsedDate = new SimpleDateFormat(
                    "MMMM d, yyyy", Locale.US).parse(date);
        } catch (java.text.ParseException exception) {
            throw new AssertionError("Generated date could not be parsed", exception);
        }
        String expected = new SimpleDateFormat(
                "EEE\nMMM d", Locale.US).format(parsedDate);

        assertTrue(expected.contains("\n"));
        assertEquals(expected, ScheduleDateFormatter.shortDate(date));
    }
}
