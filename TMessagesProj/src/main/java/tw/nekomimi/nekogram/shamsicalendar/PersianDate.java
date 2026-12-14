package tw.nekomimi.nekogram.shamsicalendar;

import android.annotation.SuppressLint;

import androidx.annotation.NonNull;

import org.telegram.messenger.FileLog;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

import tw.nekomimi.nekogram.NekoConfig;

@SuppressLint("SimpleDateFormat")
public class PersianDate {

    /*----- Define Variable ---*/
    private Long timeInMilliSecond;
    public static final int AM = 1;
    public static final int PM = 2;
    public static final String AM_SHORT_NAME = "ق.ظ";
    public static final String PM_SHORT_NAME = "ب.ظ";
    public static final String AM_NAME = "قبل از ظهر";
    public static final String PM_NAME = "بعد از ظهر";
    private int shYear;
    private int shMonth;
    private int shDay;
    private int grgYear;
    private int grgMonth;
    private int grgDay;
    private int hour;
    private int minute;
    private int second;

    public enum Dialect {
        AFGHAN,
        IRANIAN,
        KURDISH,
        PASHTO,
        LATIN
    }

    /**
     * Contractor
     */
    public PersianDate() {
        this.timeInMilliSecond = new Date().getTime();
        this.changeTime();
    }

    /**
     * Contractor
     */
    public PersianDate(Long timeInMilliSecond) {
        this.timeInMilliSecond = timeInMilliSecond;
        this.changeTime();
    }

    /**
     * ---- Don not change---
     */
    private final int[][] grgSumOfDays = {
            {0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334, 365},
            {0, 31, 60, 91, 121, 152, 182, 213, 244, 274, 305, 335, 366}};
    private final int[][] hshSumOfDays = {
            {0, 31, 62, 93, 124, 155, 186, 216, 246, 276, 306, 336, 365},
            {0, 31, 62, 93, 124, 155, 186, 216, 246, 276, 306, 336, 366}};
    private final String[] dayNames = {"شنبه", "یک‌شنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه",
            "جمعه"};
    private final String[] monthNames = {"فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"};
    private final String[] monthNamesLatin = {"Farvardin", "Ordibehesht", "Khordad", "Tir", "Mordad", "Shahrivar",
            "Mehr", "Aban", "Azar", "Dey", "Bahman", "Esfand"};
    private final String[] AfghanMonthNames = {"حمل", "ثور", "جوزا", "سرطان", "اسد", "سنبله", "میزان",
            "عقرب", "قوس", "جدی", "دلو", "حوت"};
    private final String[] KurdishMonthNames = {"جیژنان", "گولان", "زه ردان", "په رپه ر", "گه لاویژ",
            "نوخشان", "به ران", "خه زان", "ساران", "بفران", "به ندان", "رمشان"};
    private final String[] PashtoMonthNames = {"وری", "غويی", "غبرګولی", "چنګاښ", "زمری", "وږی",
            "تله", "لړم", "ليندۍ", "مرغومی", "سلواغه", "كب"};
    private String delimiter = "/";

    /*---- Setter And getter ----*/
    public int getShYear() {
        return shYear;
    }

    public PersianDate setShYear(int shYear) {
        this.shYear = shYear;
        this.prepareDate2(this.getShYear(), this.getShMonth(), this.getShDay());
        return this;
    }

    public int getShMonth() {
        return shMonth;
    }

    public PersianDate setShMonth(int shMonth) {
        this.shMonth = shMonth;
        this.prepareDate2(this.getShYear(), this.getShMonth(), this.getShDay());
        return this;
    }

    public int getShDay() {
        return shDay;
    }

    @SuppressWarnings("UnusedReturnValue")
    public PersianDate setShDay(int shDay) {
        this.shDay = shDay;
        this.prepareDate2(this.getShYear(), this.getShMonth(), this.getShDay());
        return this;
    }

    public int getGrgYear() {
        return grgYear;
    }

    public PersianDate setGrgYear(int grgYear) {
        this.grgYear = grgYear;
        prepareDate();
        return this;
    }

    public int getGrgMonth() {
        return grgMonth;
    }

    public PersianDate setGrgMonth(int grgMonth) {
        this.grgMonth = grgMonth;
        prepareDate();
        return this;
    }

    public int getGrgDay() {
        return grgDay;
    }

    public PersianDate setGrgDay(int grgDay) {
        this.grgDay = grgDay;
        prepareDate();
        return this;
    }

    public int getHour() {
        return hour;
    }

    public PersianDate setHour(int hour) {
        this.hour = hour;
        prepareDate();
        return this;
    }

    public int getMinute() {
        return minute;
    }

    public PersianDate setMinute(int minute) {
        this.minute = minute;
        prepareDate();
        return this;
    }

    public int getSecond() {
        return second;
    }

    public PersianDate setSecond(int second) {
        this.second = second;
        prepareDate();
        return this;
    }

    public String getDelimiter() {
        return this.delimiter;
    }

    public void setDelimiter(String delimiter) {
        this.delimiter = delimiter;
    }

    public String getPersianNormalDate() {
        if (NekoConfig.displayPersianCalendarByLatin.Bool()) {
            return this.getShDay() + " " + this.monthNamesLatin() + " " + this.getShYear();
        } else {
            return LanguageUtils.getPersianNumbers(String.valueOf(this.getShDay())) + " " + this.monthName() + " " + LanguageUtils.getPersianNumbers(String.valueOf(this.getShYear()));
        }
    }

    // like 9 شهریور
    public String getPersianMonthDay() {
        if (NekoConfig.displayPersianCalendarByLatin.Bool()) {
            return this.getShDay() + " " + this.monthNamesLatin();
        } else {
            return LanguageUtils.getPersianNumbers(String.valueOf(this.getShDay())) + " " + this.monthName();
        }
    }

    /**
     * init with Grg data
     *
     * @param year   Year in Grg
     * @param month  Month in Grg
     * @param day    day in Grg
     * @param hour   hour
     * @param minute min
     * @param second second
     */
    public void initGrgDate(int year, int month, int day, int hour, int minute, int second) {
        this.grgYear = year;
        this.grgMonth = month;
        this.grgDay = day;
        this.hour = hour;
        this.minute = minute;
        this.second = second;
        this.setGrgYear(year)
                .setGrgMonth(month)
                .setGrgDay(day)
                .setHour(hour)
                .setMinute(minute)
                .setSecond(second);
        int[] convert = this.toJalali(year, month, day);
        this.shYear = convert[0];
        this.shMonth = convert[1];
        this.shDay = convert[2];
        this.setShYear(convert[0])
                .setShMonth(convert[1])
                .setShDay(convert[2]);
    }

    /**
     * Helper function for initialize jalali date
     *
     * @param year  Year
     * @param month Month
     * @param day   Day
     */
    private void prepareDate2(int year, int month, int day) {
        int[] convert = this.toGregorian(year, month, day);
        this.grgYear = convert[0];
        this.grgMonth = convert[1];
        this.setGrgDay(convert[2]);
    }

    /**
     * Helper function for initialize
     */
    private void prepareDate() {
        String dtStart = this.textNumberFilter("" + this.getGrgYear()) + "-" + this
                .textNumberFilter("" + this.getGrgMonth()) + "-" + this
                .textNumberFilter("" + this.getGrgDay())
                + "T" + this.textNumberFilter("" + this.getHour()) + ":" + this
                .textNumberFilter("" + this.getMinute()) + ":" + this
                .textNumberFilter("" + this.getSecond()) + "Z";
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
        int[] convert = this.toJalali(this.getGrgYear(), this.getGrgMonth(), this.getGrgDay());
        this.shYear = convert[0];
        this.shMonth = convert[1];
        this.shDay = convert[2];
        Date date;
        try {
            date = format.parse(dtStart);
            this.timeInMilliSecond = date != null ? date.getTime() : 0;
        } catch (ParseException e) {
            FileLog.e(e);
        }
    }

    /**
     * return time in long value
     *
     * @return Value of time in mile
     */
    public Long getTime() {
        return this.timeInMilliSecond;
    }

    /**
     * Check Grg year is leap
     *
     * @param Year Year
     * @return boolean
     */
    public boolean grgIsLeap(int Year) {
        return ((Year % 4) == 0 && ((Year % 100) != 0 || (Year % 400) == 0));
    }

    /**
     * Check year in Leap
     *
     * @return true or false
     */
    public boolean isLeap() {
        return this.isLeap(this.shYear);
    }

    /**
     * Check custom year is leap
     *
     * @param year int year
     * @return true or false
     */
    public boolean isLeap(int year) {
        return jalCal(year)[0] == 0;
    }

    /**
     * Convert Grg date to jalali date
     *
     * @param year year in Grg date
     * @param month month in Grg date
     * @param day day in Grg date
     * @return a int[year][month][day] in jalali date
     */
    public int[] toJalali(int year, int month, int day) {
        return jdnToJalali(gregorianToJdn(year, month, day));
    }

    /**
     * Convert Jalali date to Grg
     *
     * @param year Year in jalali
     * @param month Month in Jalali
     * @param day Day in Jalali
     * @return int[year][month][day]
     */
    public int[] toGregorian(int year, int month, int day) {
        return jdnToGregorian(jalaliToJdn(year, month, day));
    }

    // ---- Calendar arithmetic -------------------------------------------------------------
    // Standard Jalali <-> Gregorian conversion via Julian Day Numbers (Borkowski's algorithm,
    // as used by jalaali-js). Valid for Jalali years -61..3177. Replaces the earlier
    // table-based code, which mis-handled 33-year-cycle leap years (e.g. 1387, 1420) and
    // relied on hard-coded patches for 1989 and every 4th year from 2029.

    private static final int[] JALALI_BREAKS = {-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178};

    /** Truncating modulo, matching the reference implementation. */
    private static int mod(int a, int b) {
        return a - (a / b) * b;
    }

    /**
     * @return {leap, gregorianYear, march}: leap == 0 for a leap year (0..4 = years since the
     * last leap year), and the March day of the Gregorian year on which 1 Farvardin falls.
     */
    private static int[] jalCal(int jy) {
        int gy = jy + 621;
        int leapJ = -14;
        int jp = JALALI_BREAKS[0];
        int jump = 0;
        for (int i = 1; i < JALALI_BREAKS.length; i++) {
            int jm = JALALI_BREAKS[i];
            jump = jm - jp;
            if (jy < jm) {
                break;
            }
            leapJ = leapJ + (jump / 33) * 8 + mod(jump, 33) / 4;
            jp = jm;
        }
        int n = jy - jp;
        leapJ = leapJ + (n / 33) * 8 + (mod(n, 33) + 3) / 4;
        if (mod(jump, 33) == 4 && jump - n == 4) {
            leapJ += 1;
        }
        int leapG = gy / 4 - ((gy / 100 + 1) * 3) / 4 - 150;
        int march = 20 + leapJ - leapG;
        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33;
        }
        int leap = mod(mod(n + 1, 33) - 1, 4);
        if (leap == -1) {
            leap = 4;
        }
        return new int[]{leap, gy, march};
    }

    private static int gregorianToJdn(int gy, int gm, int gd) {
        int d = ((gy + (gm - 8) / 6 + 100100) * 1461) / 4
                + (153 * mod(gm + 9, 12) + 2) / 5
                + gd - 34840408;
        return d - (((gy + 100100 + (gm - 8) / 6) / 100) * 3) / 4 + 752;
    }

    private static int[] jdnToGregorian(int jdn) {
        int j = 4 * jdn + 139361631;
        j = j + (((4 * jdn + 183187720) / 146097) * 3 / 4) * 4 - 3908;
        int i = (mod(j, 1461) / 4) * 5 + 308;
        int gd = mod(i, 153) / 5 + 1;
        int gm = mod(i / 153, 12) + 1;
        int gy = j / 1461 - 100100 + (8 - gm) / 6;
        return new int[]{gy, gm, gd};
    }

    private static int jalaliToJdn(int jy, int jm, int jd) {
        int[] r = jalCal(jy);
        return gregorianToJdn(r[1], 3, r[2]) + (jm - 1) * 31 - (jm / 7) * (jm - 7) + jd - 1;
    }

    private static int[] jdnToJalali(int jdn) {
        int gy = jdnToGregorian(jdn)[0];
        int jy = gy - 621;
        int[] r = jalCal(jy);
        int k = jdn - gregorianToJdn(gy, 3, r[2]);
        if (k >= 0) {
            if (k <= 185) {
                return new int[]{jy, 1 + k / 31, mod(k, 31) + 1};
            }
            k -= 186;
        } else {
            jy -= 1;
            k += 179;
            if (r[0] == 1) {
                k += 1;
            }
        }
        return new int[]{jy, 7 + k / 30, mod(k, 30) + 1};
    }

    /**
     * calc day of week
     *
     * @return int
     */
    public int dayOfWeek() {
        return this.dayOfWeek(this);
    }

    /**
     * Get day of week from PersianDate object
     *
     * @param date persianDate
     * @return int
     */
    public int dayOfWeek(PersianDate date) {
        return this.dayOfWeek(date.toDate());
    }

    /**
     * Get day of week from Date object
     *
     * @param date Date
     * @return int
     */
    public int dayOfWeek(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY) {
            return 0;
        }
        return (cal.get(Calendar.DAY_OF_WEEK));
    }

    /**
     * return month name
     *
     * @return string
     */
    public String monthName(Dialect dialect) {
        return monthName(this.getShMonth(), dialect);
    }

    /**
     * Return month name
     *
     * @param month Month
     */
    public String monthName(int month, Dialect dialect) {
        return switch (dialect) {
            case AFGHAN -> this.AfghanMonthNames[month - 1];
            case KURDISH -> this.KurdishMonthNames[month - 1];
            case PASHTO -> this.PashtoMonthNames[month - 1];
            case LATIN -> this.monthNamesLatin[month - 1];
            default -> this.monthNames[month - 1];
        };
    }

    /**
     * Get current month name in Persian
     */
    public String monthName() {
        return monthName(Dialect.IRANIAN);
    }

    /**
     * Get month name in Afghan
     */
    public String AfghanMonthName(int month) {
        return this.AfghanMonthNames[month - 1];
    }

    /**
     * Get current date Afghan month name
     */
    public String AfghanMonthName() {
        return this.AfghanMonthName(this.getShMonth());
    }

    /**
     * Get month name in Kurdish
     */
    public String KurdishMonthName(int month) {
        return this.KurdishMonthNames[month - 1];
    }

    /**
     * Get current date Kurdish month name
     */
    public String KurdishMonthName() {
        return this.KurdishMonthName(this.getShMonth());
    }

    /**
     * Get month name in Pashto
     */
    public String PashtoMonthName(int month) {
        return this.PashtoMonthNames[month - 1];
    }

    /**
     * Get current date Pashto month name
     */
    public String PashtoMonthName() {
        return this.PashtoMonthName(this.getShMonth());
    }


    /**
     * Get month name in monthNamesLatin
     */
    public String monthNamesLatin(int month) {
        return this.monthNamesLatin[month - 1];
    }

    /**
     * Get current date monthNamesLatin month name
     */
    public String monthNamesLatin() {
        return this.monthNamesLatin(this.getShMonth());
    }


    /**
     * get day name
     */
    public String dayName() {
        return this.dayName(this);
    }

    /**
     * Get Day Name
     */
    public String dayName(PersianDate date) {
        return this.dayNames[this.dayOfWeek(date)];
    }

    /**
     * Number days of month
     *
     * @return return days
     */
    public int getMonthDays() {
        return this.getMonthDays(this.getShYear(), this.getShMonth());
    }

    /**
     * calc count of day in month
     */
    public int getMonthDays(int Year, int month) {
        if (month == 12 && !this.isLeap(Year)) {
            return 29;
        }
        if (month <= 6) {
            return 31;
        } else {
            return 30;
        }
    }

    /**
     * calculate day in year
     */
    public int getDayInYear() {
        return this.getDayInYear(this.getShMonth(), getShDay());
    }

    /**
     * Calc day of the year
     *
     * @param month Month
     * @param day Day
     */
    public int getDayInYear(int month, int day) {
        for (int i = 1; i < month; i++) {
            if (i <= 6) {
                day += 31;
            } else {
                day += 30;
            }
        }
        return day;
    }

    /**
     * add date
     *
     * @param year   Number of Year you want add
     * @param month  Number of month you want add
     * @param day    Number of day you want add
     * @param hour   Number of hour you want add
     * @param minute Number of minute you want add
     * @param second Number of second you want add
     */
    public void addDate(long year, long month, long day, long hour, long minute, long second) {
        if (month >= 12) {
            year += month / 12;
            month = month % 12;
        }
        for (long i = (year - 1); i >= 0; i--) {
            if (this.isLeap(this.getShYear() + (int) i)) {
                day += 366;
            } else {
                day += 365;
            }
        }
        for (long i = (month - 1); i >= 0; i--) {
            int monthTmp = this.getShMonth() + (int) i;
            int yearTmp = this.getShYear();
            if (monthTmp > 12) {
                monthTmp -= 12;
                yearTmp++;
            }
            day += this.getMonthLength(yearTmp, monthTmp);
        }
        this.timeInMilliSecond += (day * 24 * 3_600 * 1_000);
        this.timeInMilliSecond += ((second + (hour * 3600) + (minute * 60)) * 1_000);
        this.changeTime();
    }

    public void addDay(long day) {
        this.addDate(0, 0, day, 0, 0, 0);
    }

    /**
     * Compare 2 date
     *
     * @param dateInput PersianDate type
     */
    public Boolean after(PersianDate dateInput) {
        return (this.timeInMilliSecond < dateInput.getTime());
    }

    /**
     * compare to data
     *
     * @param dateInput Input
     */
    public Boolean before(PersianDate dateInput) {
        return (!this.after(dateInput));
    }

    /**
     * Check date equals
     */
    public Boolean equals(PersianDate dateInput) {
        return (this.timeInMilliSecond.equals(dateInput.getTime()));
    }

    /**
     * compare two data
     *
     * @return 0 = equal,1=data1 > anotherDate,-1=data1 > anotherDate
     */
    public int compareTo(PersianDate anotherDate) {
        return (this.timeInMilliSecond.compareTo(anotherDate.getTime()));
    }

    @NonNull
    @Override
    public String toString() {
        return PersianDateFormat.format(this, null);
    }
    /*----- Helper Function-----*/

    /**
     * convert PersianDate class to date
     */
    public Date toDate() {
        return new Date(this.timeInMilliSecond);
    }

    /**
     * Helper function
     */
    private String textNumberFilter(String date) {
        if (date.length() < 2) {
            return "0" + date;
        }
        return date;
    }

    /**
     * initialize with time in millisecond
     */
    private void changeTime() {
        this.initGrgDate(Integer.parseInt(new SimpleDateFormat("yyyy").format(this.timeInMilliSecond)),
                Integer.parseInt(new SimpleDateFormat("MM").format(this.timeInMilliSecond)),
                Integer.parseInt(new SimpleDateFormat("dd").format(this.timeInMilliSecond)),
                Integer.parseInt(new SimpleDateFormat("HH").format(this.timeInMilliSecond)),
                Integer.parseInt(new SimpleDateFormat("mm").format(this.timeInMilliSecond)),
                Integer.parseInt(new SimpleDateFormat("ss").format(this.timeInMilliSecond)));
    }

    /**
     * Return today
     */
    public static PersianDate today() {
        PersianDate persianDate = new PersianDate();
        persianDate.setHour(0).setMinute(0).setSecond(0);
        return persianDate;
    }

    /**
     * Get tomorrow
     */
    public static PersianDate tomorrow() {
        PersianDate persianDate = new PersianDate();
        persianDate.addDay(1);
        persianDate.setHour(0).setMinute(0).setSecond(0);
        return persianDate;
    }

    /**
     * Check is midNight
     */
    public Boolean isMidNight() {
        return (this.hour < 12);
    }

    /**
     * Get short name time of the day
     */
    public String getShortTimeOfTheDay() {
        return (this.isMidNight()) ? AM_SHORT_NAME : PM_SHORT_NAME;
    }

    /**
     * Get time of the day
     */
    public String getTimeOfTheDay() {
        return (this.isMidNight()) ? AM_NAME : PM_NAME;
    }

    /**
     * Get number of days in month
     *
     * @param year Jalali year
     * @param month Jalali month
     * @return number of days in month
     */
    public Integer getMonthLength(Integer year, Integer month) {
        if (month <= 6) {
            return 31;
        } else if (month <= 11) {
            return 30;
        } else {
            if (this.isLeap(year)) {
                return 30;
            } else {
                return 29;
            }
        }
    }
}
