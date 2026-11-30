package com.example.lifepocket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.lifepocket.model.ItemType;
import com.example.lifepocket.model.Priority;
import com.example.lifepocket.util.SmartParser;

import org.junit.Test;

import java.util.Calendar;

public class SmartParserTest {
    // Monday 16 Nov 2026, 10:00 local time
    private static final long NOW = at(2026, Calendar.NOVEMBER, 16, 10, 0);

    private static long at(int y, int mo, int d, int h, int mi) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, mo, d, h, mi, 0);
        return c.getTimeInMillis();
    }

    private static long day(int d) {
        return at(2026, Calendar.NOVEMBER, d, 0, 0);
    }

    @Test
    public void paymentWithWeekdayAndTime() {
        SmartParser.Result r = SmartParser.parse("Pay hostel fee friday 6pm", NOW);
        assertEquals("Pay hostel fee", r.title);
        assertEquals(ItemType.PAYMENT_DEADLINE, r.type);
        assertEquals(Long.valueOf(day(20)), r.date);
        assertEquals(Integer.valueOf(18 * 60), r.minutes);
    }

    @Test
    public void shoppingTomorrowDateOnly() {
        SmartParser.Result r = SmartParser.parse("Buy groceries tomorrow", NOW);
        assertEquals("Buy groceries", r.title);
        assertEquals(ItemType.SHOPPING, r.type);
        assertEquals(Long.valueOf(day(17)), r.date);
        assertNull(r.minutes);
    }

    @Test
    public void futureClockTimeIsToday() {
        SmartParser.Result r = SmartParser.parse("Call mom at 8pm", NOW);
        assertEquals(ItemType.REMINDER, r.type);
        assertEquals(Long.valueOf(day(16)), r.date);
        assertEquals(Integer.valueOf(20 * 60), r.minutes);
    }

    @Test
    public void passedClockTimeRollsToTomorrow() {
        SmartParser.Result r = SmartParser.parse("Carry lab record 8:30am", NOW);
        assertEquals("Carry lab record", r.title);
        assertEquals(ItemType.REMINDER, r.type);
        assertEquals(Long.valueOf(day(17)), r.date);
        assertEquals(Integer.valueOf(8 * 60 + 30), r.minutes);
    }

    @Test
    public void sameWeekdayMeansNextWeekAndUrgentIsHigh() {
        SmartParser.Result r = SmartParser.parse("Submit assignment urgent monday", NOW);
        assertEquals("Submit assignment", r.title);
        assertEquals(Priority.HIGH, r.priority);
        assertEquals(Long.valueOf(day(23)), r.date);
    }

    @Test
    public void relativeDays() {
        SmartParser.Result r = SmartParser.parse("Dentist in 3 days", NOW);
        assertEquals("Dentist", r.title);
        assertEquals(ItemType.APPOINTMENT, r.type);
        assertEquals(Long.valueOf(day(19)), r.date);
    }

    @Test
    public void relativeHours() {
        SmartParser.Result r = SmartParser.parse("Meet advisor in 2 hours", NOW);
        assertEquals(Long.valueOf(day(16)), r.date);
        assertEquals(Integer.valueOf(12 * 60), r.minutes);
    }

    @Test
    public void plainTextDetectsNothing() {
        SmartParser.Result r = SmartParser.parse("just a note", NOW);
        assertEquals("Just a note", r.title);
        assertNull(r.type);
        assertNull(r.date);
        assertNull(r.priority);
    }

    @Test
    public void onlyDateAndTimeKeepsSomeTitle() {
        SmartParser.Result r = SmartParser.parse("tomorrow 6pm", NOW);
        assertEquals(Long.valueOf(day(17)), r.date);
        assertEquals(Integer.valueOf(18 * 60), r.minutes);
        assertEquals("Tomorrow 6pm", r.title);
    }
}
