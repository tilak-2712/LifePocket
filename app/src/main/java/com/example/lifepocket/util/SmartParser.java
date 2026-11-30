package com.example.lifepocket.util;

import com.example.lifepocket.model.ItemType;
import com.example.lifepocket.model.Priority;

import java.util.Calendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Smart capture: turns "Pay hostel fee friday 6pm urgent" into a clean title plus
 * type, date, time and priority. Fully offline, rule-based (no network, no AI service).
 */
public final class SmartParser {
    private SmartParser() {}

    public static final class Result {
        public String title;
        public ItemType type;      // null = not detected
        public Long date;          // local midnight of the due day, null = not detected
        public Integer minutes;    // minutes since midnight, null = no time given
        public Priority priority;  // null = not detected
    }

    private static final Pattern HIGH = Pattern.compile("(?i)(!{2,}|\\b(urgent|asap|important|high priority)\\b)");
    private static final Pattern LOW = Pattern.compile("(?i)\\b(low priority|whenever|someday)\\b");
    private static final Pattern REL = Pattern.compile("(?i)\\bin\\s+(\\d{1,3})\\s*(minutes?|mins?|hours?|hrs?|days?)\\b");
    private static final Pattern DAY_WORD = Pattern.compile("(?i)\\b(?:on\\s+)?(today|tonight|tomorrow|tmrw|tmr)\\b");
    private static final Pattern WEEKDAY = Pattern.compile("(?i)\\b(?:on\\s+)?(next\\s+)?(monday|tuesday|wednesday|thursday|friday|saturday|sunday|mon|tues|tue|wed|thurs|thur|thu|fri|sat|sun)\\b");
    private static final Pattern T_AMPM = Pattern.compile("(?i)\\b(?:at\\s+)?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)\\b");
    private static final Pattern T_AT = Pattern.compile("(?i)\\bat\\s+(\\d{1,2})(?::(\\d{2}))?\\b");
    private static final Pattern T_24 = Pattern.compile("\\b([01]?\\d|2[0-3]):([0-5]\\d)\\b");
    private static final Pattern T_WORD = Pattern.compile("(?i)\\b(?:at\\s+|in the\\s+)?(noon|morning|afternoon|evening)\\b");

    private static final Pattern P_PAY = Pattern.compile("\\b(pay|bill|fee|fees|rent|emi|deadline|submit|due|invoice|recharge|subscription|premium)\\b");
    private static final Pattern P_APPT = Pattern.compile("\\b(appointment|meeting|meet|doctor|dentist|interview|class|lecture|exam|viva)\\b");
    private static final Pattern P_SHOP = Pattern.compile("\\b(buy|purchase|grocery|groceries|shopping)\\b");
    private static final Pattern P_REMIND = Pattern.compile("\\b(remind|remember|carry|bring|call|don't forget|dont forget)\\b");

    public static Result parse(String input, long now) {
        Result r = new Result();
        String original = input == null ? "" : input.trim();
        String lower = original.toLowerCase(Locale.ROOT);
        String work = original;

        Matcher m = HIGH.matcher(work);
        if (m.find()) {
            r.priority = Priority.HIGH;
            work = cut(work, m);
        } else if ((m = LOW.matcher(work)).find()) {
            r.priority = Priority.LOW;
            work = cut(work, m);
        }

        Long date = null;
        Integer minutes = null;
        long today = DateUtils.startOfDay(now);

        m = REL.matcher(work);
        if (m.find()) {
            int n = Integer.parseInt(m.group(1));
            String unit = m.group(2).toLowerCase(Locale.ROOT);
            work = cut(work, m);
            if (unit.startsWith("d")) {
                date = addDays(today, n);
            } else {
                long target = now + n * (unit.startsWith("h") ? 3_600_000L : 60_000L);
                date = DateUtils.startOfDay(target);
                minutes = (int) ((target - date) / 60_000L);
            }
        } else {
            boolean tonight = false;
            m = DAY_WORD.matcher(work);
            if (m.find()) {
                String w = m.group(1).toLowerCase(Locale.ROOT);
                if (w.equals("today")) {
                    date = today;
                } else if (w.equals("tonight")) {
                    date = today;
                    tonight = true;
                } else {
                    date = addDays(today, 1);
                }
                work = cut(work, m);
            } else if ((m = WEEKDAY.matcher(work)).find()) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(now);
                int diff = (dow(m.group(2)) - c.get(Calendar.DAY_OF_WEEK) + 7) % 7;
                if (diff == 0) diff = 7;
                date = addDays(today, diff);
                work = cut(work, m);
            }

            Matcher t = T_AMPM.matcher(work);
            if (t.find()) {
                int h = Integer.parseInt(t.group(1));
                int mi = t.group(2) == null ? 0 : Integer.parseInt(t.group(2));
                if (h >= 1 && h <= 12 && mi < 60) {
                    if (h == 12) h = 0;
                    if (t.group(3).equalsIgnoreCase("pm")) h += 12;
                    minutes = h * 60 + mi;
                    work = cut(work, t);
                }
            }
            if (minutes == null && (t = T_AT.matcher(work)).find()) {
                int h = Integer.parseInt(t.group(1));
                int mi = t.group(2) == null ? 0 : Integer.parseInt(t.group(2));
                if (h <= 23 && mi < 60) {
                    if (h >= 1 && h <= 6) h += 12; // "at 5" almost always means 5 PM
                    minutes = h * 60 + mi;
                    work = cut(work, t);
                }
            }
            if (minutes == null && (t = T_24.matcher(work)).find()) {
                minutes = Integer.parseInt(t.group(1)) * 60 + Integer.parseInt(t.group(2));
                work = cut(work, t);
            }
            if (minutes == null && (t = T_WORD.matcher(work)).find()) {
                String w = t.group(1).toLowerCase(Locale.ROOT);
                minutes = w.equals("noon") ? 12 * 60 : w.equals("morning") ? 9 * 60
                        : w.equals("afternoon") ? 15 * 60 : 18 * 60;
                work = cut(work, t);
            }
            if (minutes == null && tonight) minutes = 20 * 60;
        }

        // A time with no day means "the next time that clock time happens".
        if (date == null && minutes != null) {
            date = today + minutes * 60_000L > now ? today : addDays(today, 1);
        }

        r.type = detectType(lower);
        r.date = date;
        r.minutes = minutes;
        r.title = cleanTitle(work, original);
        return r;
    }

    private static ItemType detectType(String lower) {
        if (P_PAY.matcher(lower).find()) return ItemType.PAYMENT_DEADLINE;
        if (P_APPT.matcher(lower).find()) return ItemType.APPOINTMENT;
        if (P_SHOP.matcher(lower).find()) return ItemType.SHOPPING;
        if (P_REMIND.matcher(lower).find()) return ItemType.REMINDER;
        return null;
    }

    private static String cleanTitle(String work, String original) {
        String t = work.replaceAll("\\s+", " ").trim();
        t = t.replaceAll("(?i)(\\s+(on|at|by|before|this|next|for|due|in))+$", "").trim();
        t = t.replaceAll("^[\\s,;:-]+|[\\s,;:-]+$", "");
        if (t.isEmpty()) t = original;
        return t.isEmpty() ? t : Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    private static String cut(String s, Matcher m) {
        return s.substring(0, m.start()) + " " + s.substring(m.end());
    }

    private static long addDays(long dayStart, int days) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(dayStart);
        c.add(Calendar.DAY_OF_YEAR, days);
        return c.getTimeInMillis();
    }

    private static int dow(String w) {
        String s = w.toLowerCase(Locale.ROOT);
        if (s.startsWith("mon")) return Calendar.MONDAY;
        if (s.startsWith("tue")) return Calendar.TUESDAY;
        if (s.startsWith("wed")) return Calendar.WEDNESDAY;
        if (s.startsWith("thu")) return Calendar.THURSDAY;
        if (s.startsWith("fri")) return Calendar.FRIDAY;
        if (s.startsWith("sat")) return Calendar.SATURDAY;
        return Calendar.SUNDAY;
    }
}
