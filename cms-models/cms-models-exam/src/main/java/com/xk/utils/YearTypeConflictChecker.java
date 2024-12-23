package com.xk.utils;

import com.xk.entity.YearType;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class YearTypeConflictChecker {

    /**
     * 检查YearType的时间是否与list中的YearType的时间不相交
     *
     * @param yearType 待验证的YearType
     * @param yearTypeList 年度列表
     * @return true表示时间不相交，false表示时间有交集
     */
    public static boolean isNonOverlapping(YearType yearType, List<YearType> yearTypeList) {
        Date newBeginTime = yearType.getBeginTime();
        Date newEndTime = yearType.getEndTime();

        for (YearType existing : yearTypeList) {
            Date existingBeginTime = existing.getBeginTime();
            Date existingEndTime = existing.getEndTime();

            // 判断是否存在交集
            if (!(newEndTime.before(existingBeginTime) || newBeginTime.after(existingEndTime))) {
                return false; // 有交集
            }
        }
        return true; // 全部无交集
    }

    public static void main(String[] args) {
        // 示例数据
        YearType yearType = new YearType();
        yearType.setBeginTime(new Date(2024, 3, 1, 0, 0, 0));
        yearType.setEndTime(new Date(2024, 3, 31, 23, 59, 59));

        List<YearType> yearTypeList = new ArrayList<>();
        yearTypeList.add(new YearType(1L, "2024年", new Date(2024, 3, 32, 00, 00, 00), new Date(2024, 3, 32, 23, 59, 59), "备注", null, null, null, null));
        yearTypeList.add(new YearType(2L, "2025年", new Date(2025, 3, 1), new Date(2025, 3, 31), "备注", null, null, null, null));
        yearTypeList.add(new YearType(3L, "2026年", new Date(2026, 3, 1), new Date(2026, 3, 31), "备注", null, null, null, null));

        boolean result = isNonOverlapping(yearType, yearTypeList);
        System.out.println("时间是否不相交: " + result);
    }
}
