package com.qiji.cps.module.cps.client.common;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Set;

/** JOS order.row.query contract: finishTime is receipt, payMonth is the latest settlement date. */
public final class JdOrderSemantics {
    private JdOrderSemantics() { }
    private static final Set<Integer> INVALID=Set.of(2,3,4,5,6,7,8,9,11,13,14,19,20,21,22,23,25,26,27,28,29,30,31,33,34,35,36,37,38,39,40,41,42,43,44);
    public static int status(int validCode,String payMonth,LocalDate today) {
        if(INVALID.contains(validCode)) return -1;
        if(validCode==16) return 1;
        if(validCode==17) return settledDate(payMonth,today)==null ? 2 : 3;
        return 0;
    }
    public static boolean known(int validCode) { return INVALID.contains(validCode)||Set.of(-1,0,15,16,17,24).contains(validCode); }
    public static LocalDate settledDate(String payMonth,LocalDate today) {
        if(payMonth==null || !payMonth.matches("\\d{8}")) return null;
        try { LocalDate date=LocalDate.parse(payMonth,DateTimeFormatter.BASIC_ISO_DATE);return date.isBefore(today) ? date : null; }
        catch(java.time.format.DateTimeParseException invalid) { return null; }
    }
    public static String settlementTime(String payMonth) {
        LocalDate date=settledDate(payMonth,LocalDate.now(ZoneId.of("Asia/Shanghai")));
        // Platform supplies a date, not a timestamp. End-of-day is a conservative freeze boundary.
        return date==null ? null : date.atTime(23,59,59).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
