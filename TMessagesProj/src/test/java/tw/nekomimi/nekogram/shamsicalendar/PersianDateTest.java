package tw.nekomimi.nekogram.shamsicalendar;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;

public class PersianDateTest {

    private final PersianDate pd = new PersianDate(0L);

    @Test
    public void nowruzDates() {
        assertArrayEquals(new int[]{1402, 1, 1}, pd.toJalali(2023, 3, 21));
        assertArrayEquals(new int[]{1403, 1, 1}, pd.toJalali(2024, 3, 20));
        assertArrayEquals(new int[]{1404, 1, 1}, pd.toJalali(2025, 3, 21));
        // previously off by one year because of a hard-coded 2029 patch
        assertArrayEquals(new int[]{1408, 1, 1}, pd.toJalali(2029, 3, 20));
    }

    @Test
    public void lastDayOfLeapYears() {
        // 30 Esfand only exists in leap years
        assertArrayEquals(new int[]{1403, 12, 30}, pd.toJalali(2025, 3, 20));
        // 1387 is a leap year; the old 33-year table omitted it
        assertArrayEquals(new int[]{1387, 12, 30}, pd.toJalali(2009, 3, 20));
    }

    @Test
    public void leapYears() {
        for (int y : new int[]{1375, 1379, 1383, 1387, 1391, 1395, 1399, 1403, 1408, 1412, 1416, 1420}) {
            assertTrue("leap " + y, pd.isLeap(y));
        }
        for (int y : new int[]{1400, 1401, 1402, 1404, 1405, 1406, 1407}) {
            assertFalse("not leap " + y, pd.isLeap(y));
        }
    }

    @Test
    public void monthDays() {
        assertEquals(31, pd.getMonthDays(1404, 1));
        assertEquals(30, pd.getMonthDays(1404, 7));
        assertEquals(29, pd.getMonthDays(1404, 12));
        assertEquals(30, pd.getMonthDays(1403, 12));
    }

    /**
     * Every Gregorian day from 1990 to 2040 converts to a Jalali date that follows the previous
     * day's date by exactly one day, and converts back to itself.
     */
    @Test
    public void consecutiveDaysAndRoundTrip() {
        LocalDate d = LocalDate.of(1990, 1, 1);
        int[] prev = pd.toJalali(d.getYear(), d.getMonthValue(), d.getDayOfMonth());
        for (d = d.plusDays(1); d.getYear() <= 2040; d = d.plusDays(1)) {
            int[] j = pd.toJalali(d.getYear(), d.getMonthValue(), d.getDayOfMonth());
            assertArrayEquals("next day after " + d.minusDays(1), nextJalaliDay(prev), j);

            int[] g = pd.toGregorian(j[0], j[1], j[2]);
            assertArrayEquals("round trip " + d, new int[]{d.getYear(), d.getMonthValue(), d.getDayOfMonth()}, g);
            prev = j;
        }
    }

    private int[] nextJalaliDay(int[] j) {
        int length = j[1] <= 6 ? 31 : j[1] <= 11 ? 30 : (pd.isLeap(j[0]) ? 30 : 29);
        if (j[2] < length) {
            return new int[]{j[0], j[1], j[2] + 1};
        }
        return j[1] < 12 ? new int[]{j[0], j[1] + 1, 1} : new int[]{j[0] + 1, 1, 1};
    }
}
