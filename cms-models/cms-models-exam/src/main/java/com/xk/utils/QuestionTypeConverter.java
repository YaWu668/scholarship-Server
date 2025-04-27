package com.xk.utils;

import com.alibaba.excel.converters.Converter;
import com.alibaba.excel.enums.CellDataTypeEnum;
import com.alibaba.excel.exception.ExcelCommonException;
import com.alibaba.excel.exception.ExcelDataConvertException;
import com.alibaba.excel.metadata.GlobalConfiguration;
import com.alibaba.excel.metadata.data.ReadCellData;
import com.alibaba.excel.metadata.property.ExcelContentProperty;

/**
 * @author lanke
 * @date 2025/4/26 下午4:36
 * @description:
 */
public class QuestionTypeConverter implements Converter<Long>{
    @Override
    public Class<Long> supportJavaTypeKey() {
        return Long.class;
    }

    @Override
    public CellDataTypeEnum supportExcelTypeKey() {
        return CellDataTypeEnum.STRING;
    }

    @Override
    public Long convertToJavaData(ReadCellData<?> cellData, ExcelContentProperty contentProperty, GlobalConfiguration globalConfiguration) {

        String cellValue = cellData.getStringValue().trim();

        switch (cellValue) {
            case "单选题":
                return 1L;
            case "多选题":
                return 2L;
            case "判断题":
                return 3L;
            default:
                String errorMsg = String.format("第%d行第%d列发现非法题型：'%s'，支持类型：单选题/多选题/判断题",
                        cellData.getRowIndex() + 1,
                        cellData.getColumnIndex() + 1,
                        cellValue);

                throw new ExcelDataConvertException(
                        cellData.getRowIndex(),
                        cellData.getColumnIndex(),
                        cellData,
                        contentProperty,
                        errorMsg
                );

        }
    }
}
