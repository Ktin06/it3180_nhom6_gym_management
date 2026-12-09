package vn.edu.hust.nhom6.gym.feature.report.export;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.Column;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.ColumnType;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.Metadata;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.SummaryRow;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportScopeResolver;

/**
 * Kết xuất {@link ReportTable} sang file Excel {@code .xlsx} một sheet bằng Apache POI
 * (T038, BR-F16-11, research R7).
 *
 * <p>Ô tiền ({@code MONEY}) và ô số ({@code NUMBER}) luôn ghi dưới dạng ô số định dạng {@code #,##0}
 * để tính tổng được trong Excel; ô tỷ lệ ({@code PERCENT}) định dạng {@code 0.0"%"} và để trống nếu {@code null}.
 */
@Component
public class ReportExcelWriter {
    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter VN_DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String INTEGER_FORMAT = "#,##0";
    private static final String PERCENT_FORMAT = "0.0\"%\"";

    public byte[] write(ReportTable table) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(table.sheetName());
            Styles styles = new Styles(workbook);

            int colCount = table.columns().size();
            int[] maxChars = new int[colCount];
            for (int c = 0; c < colCount; c++) {
                maxChars[c] = Math.max(10, table.columns().get(c).label().length() + 2);
            }

            int rowIdx = writeMetadata(sheet, table.title(), table.meta(), styles);
            rowIdx++; // Dòng trống ngăn cách phần đầu và bảng số liệu

            rowIdx = writeHeaderRow(sheet, rowIdx, table.columns(), styles);

            if (table.rows().isEmpty()) {
                Row emptyRow = sheet.createRow(rowIdx++);
                Cell cell = emptyRow.createCell(0);
                cell.setCellValue(ReportTable.EMPTY_MESSAGE);
                cell.setCellStyle(styles.note);
                maxChars[0] = Math.max(maxChars[0], ReportTable.EMPTY_MESSAGE.length());
            } else {
                for (List<Object> data : table.rows()) {
                    rowIdx = writeDataRow(sheet, rowIdx, table.columns(), data, styles, false, maxChars);
                }
            }

            for (SummaryRow summary : table.summaryRows()) {
                rowIdx = writeDataRow(
                    sheet, rowIdx, table.columns(), summary.cells(), styles, summary.emphasized(), maxChars);
            }

            if (!table.notes().isEmpty()) {
                rowIdx++;
                for (String note : table.notes()) {
                    Row noteRow = sheet.createRow(rowIdx++);
                    Cell cell = noteRow.createCell(0);
                    cell.setCellValue(sanitizeFormula(note));
                    cell.setCellStyle(styles.note);
                }
            }

            // Đặt độ rộng cột theo độ dài ký tự để không phụ thuộc font AWT trên môi trường Linux headless.
            for (int c = 0; c < colCount; c++) {
                int width = Math.min(Math.max(maxChars[c] * 280 + 700, 3200), 15000);
                sheet.setColumnWidth(c, width);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể kết xuất báo cáo Excel: " + table.title(), ex);
        }
    }

    private int writeMetadata(Sheet sheet, String title, Metadata meta, Styles styles) {
        int rowIdx = 0;
        Row titleRow = sheet.createRow(rowIdx++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue(title);
        titleCell.setCellStyle(styles.title);

        String branchLabel = ReportScopeResolver.CHAIN_BRANCH_CODE.equals(meta.branchCode())
            ? meta.branchName()
            : meta.branchName() + " (" + meta.branchCode() + ")";
        rowIdx = writeMetaLine(sheet, rowIdx, "Chi nhánh:", branchLabel, styles);
        rowIdx = writeMetaLine(sheet, rowIdx, "Kỳ báo cáo:",
            meta.from().format(VN_DATE) + " – " + meta.to().format(VN_DATE), styles);
        rowIdx = writeMetaLine(sheet, rowIdx, "Người xuất:", meta.exportedBy(), styles);
        rowIdx = writeMetaLine(sheet, rowIdx, "Thời điểm xuất:", formatVnDateTime(meta.exportedAt()), styles);
        return rowIdx;
    }

    private int writeMetaLine(Sheet sheet, int rowIdx, String label, String value, Styles styles) {
        Row row = sheet.createRow(rowIdx);
        Cell labelCell = row.createCell(0);
        labelCell.setCellValue(label);
        labelCell.setCellStyle(styles.metaLabel);

        Cell valueCell = row.createCell(1);
        valueCell.setCellValue(sanitizeFormula(value));
        valueCell.setCellStyle(styles.metaValue);
        return rowIdx + 1;
    }

    private int writeHeaderRow(Sheet sheet, int rowIdx, List<Column> columns, Styles styles) {
        Row header = sheet.createRow(rowIdx);
        header.setHeightInPoints(22f);
        for (int c = 0; c < columns.size(); c++) {
            Column col = columns.get(c);
            Cell cell = header.createCell(c);
            cell.setCellValue(col.label());
            cell.setCellStyle(col.type() == ColumnType.TEXT ? styles.headerLeft : styles.headerRight);
        }
        return rowIdx + 1;
    }

    private int writeDataRow(Sheet sheet, int rowIdx, List<Column> columns, List<Object> values,
            Styles styles, boolean emphasized, int[] maxChars) {
        Row row = sheet.createRow(rowIdx);
        for (int c = 0; c < columns.size(); c++) {
            Column col = columns.get(c);
            Object val = c < values.size() ? values.get(c) : null;
            Cell cell = row.createCell(c);
            switch (col.type()) {
                case TEXT -> {
                    cell.setCellStyle(emphasized ? styles.textBold : styles.text);
                    if (val != null) {
                        String text = sanitizeFormula(val.toString());
                        cell.setCellValue(text);
                        maxChars[c] = Math.max(maxChars[c], text.length());
                    }
                }
                case NUMBER, MONEY -> {
                    cell.setCellStyle(emphasized ? styles.integerBold : styles.integer);
                    if (val instanceof Number n) {
                        cell.setCellValue(n.doubleValue());
                        maxChars[c] = Math.max(maxChars[c], String.valueOf(n.longValue()).length() + 4);
                    }
                }
                case PERCENT -> {
                    cell.setCellStyle(emphasized ? styles.percentBold : styles.percent);
                    if (val instanceof BigDecimal bd) {
                        cell.setCellValue(bd.doubleValue());
                        maxChars[c] = Math.max(maxChars[c], bd.toPlainString().length() + 2);
                    } else if (val instanceof Number n) {
                        cell.setCellValue(n.doubleValue());
                        maxChars[c] = Math.max(maxChars[c], 7);
                    }
                }
            }
        }
        return rowIdx + 1;
    }

    private static String formatVnDateTime(OffsetDateTime instant) {
        if (instant == null) {
            return "—";
        }
        return instant.atZoneSameInstant(VnTime.ZONE).format(VN_DATE_TIME);
    }

    /** Chống Excel formula injection cho ô chữ bắt đầu bằng {@code =, +, -, @, \t, \r}. */
    static String sanitizeFormula(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        char first = value.charAt(0);
        if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
            return "'" + value;
        }
        return value;
    }

    private static final class Styles {
        final CellStyle title;
        final CellStyle metaLabel;
        final CellStyle metaValue;
        final CellStyle headerLeft;
        final CellStyle headerRight;
        final CellStyle text;
        final CellStyle textBold;
        final CellStyle integer;
        final CellStyle integerBold;
        final CellStyle percent;
        final CellStyle percentBold;
        final CellStyle note;

        Styles(XSSFWorkbook wb) {
            DataFormat fmt = wb.createDataFormat();
            short intFmt = fmt.getFormat(INTEGER_FORMAT);
            short pctFmt = fmt.getFormat(PERCENT_FORMAT);

            Font titleFont = wb.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 14);

            Font boldFont = wb.createFont();
            boldFont.setBold(true);

            Font italicFont = wb.createFont();
            italicFont.setItalic(true);
            italicFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());

            this.title = wb.createCellStyle();
            this.title.setFont(titleFont);

            this.metaLabel = wb.createCellStyle();
            this.metaLabel.setFont(boldFont);

            this.metaValue = wb.createCellStyle();

            this.headerLeft = bordered(wb, HorizontalAlignment.LEFT);
            this.headerLeft.setFont(boldFont);
            this.headerLeft.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            this.headerLeft.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            this.headerRight = bordered(wb, HorizontalAlignment.RIGHT);
            this.headerRight.setFont(boldFont);
            this.headerRight.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            this.headerRight.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            this.text = bordered(wb, HorizontalAlignment.LEFT);
            this.textBold = emphasized(wb, HorizontalAlignment.LEFT, boldFont);

            this.integer = bordered(wb, HorizontalAlignment.RIGHT);
            this.integer.setDataFormat(intFmt);

            this.integerBold = emphasized(wb, HorizontalAlignment.RIGHT, boldFont);
            this.integerBold.setDataFormat(intFmt);

            this.percent = bordered(wb, HorizontalAlignment.RIGHT);
            this.percent.setDataFormat(pctFmt);

            this.percentBold = emphasized(wb, HorizontalAlignment.RIGHT, boldFont);
            this.percentBold.setDataFormat(pctFmt);

            this.note = wb.createCellStyle();
            this.note.setFont(italicFont);
        }

        private static CellStyle bordered(XSSFWorkbook wb, HorizontalAlignment align) {
            CellStyle style = wb.createCellStyle();
            style.setAlignment(align);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            style.setBorderTop(BorderStyle.THIN);
            style.setBorderBottom(BorderStyle.THIN);
            style.setBorderLeft(BorderStyle.THIN);
            style.setBorderRight(BorderStyle.THIN);
            return style;
        }

        private static CellStyle emphasized(XSSFWorkbook wb, HorizontalAlignment align, Font boldFont) {
            CellStyle style = bordered(wb, align);
            style.setFont(boldFont);
            style.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
            style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            return style;
        }
    }
}
