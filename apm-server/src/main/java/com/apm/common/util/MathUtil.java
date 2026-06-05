package com.apm.common.util;

import java.util.List;

/**
 * 数学计算工具
 */
public final class MathUtil {

    private MathUtil() {
        // utility class
    }

    /**
     * 计算已排序列表的百分位数
     *
     * @param sorted 已排序的整数列表
     * @param p      百分位（0.0 ~ 1.0）
     * @return 百分位对应的值，列表为空时返回 0
     */
    public static int percentile(List<Integer> sorted, double p) {
        if (sorted.isEmpty()) return 0;
        int index = (int) Math.ceil(p * sorted.size()) - 1;
        index = Math.max(0, Math.min(index, sorted.size() - 1));
        return sorted.get(index);
    }
}
