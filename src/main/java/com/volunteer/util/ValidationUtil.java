package com.volunteer.util;

import com.volunteer.dao.BusinessException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** 表单与业务参数校验。 */
public final class ValidationUtil {

    public static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private ValidationUtil() {
    }

    public static String required(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new BusinessException(fieldName + "不能为空。");
        }
        return value.trim();
    }

    public static int positiveInt(String value, String fieldName) {
        String text = required(value, fieldName);
        try {
            int number = Integer.parseInt(text);
            if (number <= 0) {
                throw new BusinessException(fieldName + "必须是大于 0 的整数。");
            }
            return number;
        } catch (NumberFormatException e) {
            throw new BusinessException(fieldName + "必须是大于 0 的整数。");
        }
    }

    public static LocalDateTime parseActivityTime(String value) {
        String text = required(value, "活动时间");
        try {
            LocalDateTime dateTime = LocalDateTime.parse(text, DATE_TIME_FORMATTER);
            ensureActivityDateNotPast(dateTime.toLocalDate());
            return dateTime;
        } catch (DateTimeParseException ignored) {
            // 同时兼容只输入日期 yyyy-MM-dd。
            try {
                LocalDate date = LocalDate.parse(text);
                ensureActivityDateNotPast(date);
                return date.atStartOfDay();
            } catch (DateTimeParseException e) {
                throw new BusinessException("活动时间格式应为 yyyy-MM-dd HH:mm，例如 2026-12-31 09:00。");
            }
        }
    }

    private static void ensureActivityDateNotPast(LocalDate activityDate) {
        if (activityDate.isBefore(LocalDate.now())) {
            throw new BusinessException("活动时间不能早于当前日期。");
        }
    }

    public static BigDecimal parseServiceHours(String value) {
        String text = required(value, "服务时长");
        BigDecimal hours;
        try {
            hours = new BigDecimal(text);
        } catch (NumberFormatException e) {
            throw new BusinessException("服务时长必须是数字，单位为小时。");
        }
        if (hours.compareTo(new BigDecimal("0.5")) < 0) {
            throw new BusinessException("服务时长至少为 0.5 小时。");
        }
        if (hours.scale() > 1) {
            hours = hours.setScale(1, BigDecimal.ROUND_HALF_UP);
        }
        return hours;
    }

    public static void validatePhone(String phone) {
        String text = required(phone, "联系方式");
        String digits = text.replaceAll("[\\s\\-+]", "");
        if (!digits.matches("\\d{6,20}")) {
            throw new BusinessException("联系方式格式不正确，请输入 6-20 位数字（可含 +、- 和空格）。");
        }
    }
}
