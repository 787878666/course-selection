package com.example.selectcourse.util;

import java.math.BigDecimal;

/**
 * 绩点换算工具（4 档简单映射）：
 * >=90 -> 4.0；80~89 -> 3.0；70~79 -> 2.0；60~69 -> 1.0；<60 -> 0.0。
 */
public final class GradePointUtil {

    private GradePointUtil() {
    }

    public static double convert(BigDecimal score) {
        if (score == null) {
            return 0.0;
        }
        double s = score.doubleValue();
        if (s >= 90) {
            return 4.0;
        }
        if (s >= 80) {
            return 3.0;
        }
        if (s >= 70) {
            return 2.0;
        }
        if (s >= 60) {
            return 1.0;
        }
        return 0.0;
    }
}
