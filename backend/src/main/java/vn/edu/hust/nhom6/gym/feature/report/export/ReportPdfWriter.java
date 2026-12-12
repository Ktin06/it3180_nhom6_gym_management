package vn.edu.hust.nhom6.gym.feature.report.export;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.Column;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.ColumnType;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.Metadata;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.SummaryRow;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportScopeResolver;

/**
 * Kết xuất {@link ReportTable} sang file PDF khổ A4 bằng OpenPDF (T039, BR-F16-11, research R7).
 *
 * <p>Nhúng font DejaVu Sans ({@code resources/fonts/DejaVuSans*.ttf}) theo quy ước của {@code InvoicePdfRenderer}
 * để hiển thị đầy đủ dấu tiếng Việt và trích được văn bản Unicode bằng {@code PdfTextExtractor};
 * bảng đặt {@code setHeaderRows(1)} để lặp dòng tiêu đề khi sang trang.
 */
@Component
public class ReportPdfWriter {
    private static final String REGULAR_FONT_PATH = "fonts/DejaVuSans.ttf";
    private static final String BOLD_FONT_PATH = "fonts/DejaVuSans-Bold.ttf";
    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter VN_DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color HEADER_BG = new Color(240, 244, 248);
    private static final Color SUMMARY_BG = new Color(235, 245, 255);
    private static final Color BORDER_COLOR = new Color(210, 216, 222);

    private final byte[] regularFontBytes;
    private final byte[] boldFontBytes;

    public ReportPdfWriter() {
        this.regularFontBytes = loadFontBytes(REGULAR_FONT_PATH);
        this.boldFontBytes = loadFontBytes(BOLD_FONT_PATH);
    }

    public byte[] write(ReportTable table) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            BaseFont regularBase = BaseFont.createFont(
                "DejaVuSans.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, false, regularFontBytes, null);
            BaseFont boldBase = BaseFont.createFont(
                "DejaVuSans-Bold.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, false, boldFontBytes, null);

            Font titleFont = new Font(boldBase, 14);
            Font boldFont = new Font(boldBase, 8.5f);
            Font regularFont = new Font(regularBase, 8.5f);
            Font noteFont = new Font(regularBase, 8.5f, Font.NORMAL, Color.DARK_GRAY);

            Rectangle pageSize = table.columns().size() >= 7 ? PageSize.A4.rotate() : PageSize.A4;
            Document doc = new Document(pageSize, 32, 32, 32, 32);
            PdfWriter.getInstance(doc, out);
            doc.open();

            addTitle(doc, table.title(), titleFont);
            addMetadata(doc, table.meta(), boldFont, regularFont);
            addDataTable(doc, table, boldFont, regularFont, noteFont);
            addNotes(doc, table.notes(), noteFont);

            doc.close();
            return out.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new IllegalStateException("Không thể kết xuất báo cáo PDF: " + table.title(), ex);
        }
    }

    private void addTitle(Document doc, String title, Font titleFont) throws DocumentException {
        Paragraph heading = new Paragraph(title, titleFont);
        heading.setAlignment(Element.ALIGN_CENTER);
        heading.setSpacingAfter(10f);
        doc.add(heading);
    }

    private void addMetadata(Document doc, Metadata meta, Font boldFont, Font regularFont) throws DocumentException {
        PdfPTable metaTable = new PdfPTable(new float[]{1.3f, 2.7f, 1.4f, 2.6f});
        metaTable.setWidthPercentage(100);
        metaTable.setSpacingAfter(12f);

        String branchLabel = ReportScopeResolver.CHAIN_BRANCH_CODE.equals(meta.branchCode())
            ? meta.branchName()
            : meta.branchName() + " (" + meta.branchCode() + ")";
        addMetaCell(metaTable, "Chi nhánh:", boldFont);
        addMetaCell(metaTable, branchLabel, regularFont);
        addMetaCell(metaTable, "Người xuất:", boldFont);
        addMetaCell(metaTable, meta.exportedBy(), regularFont);

        addMetaCell(metaTable, "Kỳ báo cáo:", boldFont);
        addMetaCell(metaTable, meta.from().format(VN_DATE) + " – " + meta.to().format(VN_DATE), regularFont);
        addMetaCell(metaTable, "Thời điểm xuất:", boldFont);
        addMetaCell(metaTable, formatVnDateTime(meta.exportedAt()), regularFont);

        doc.add(metaTable);
    }

    private void addDataTable(Document doc, ReportTable table, Font boldFont, Font regularFont, Font noteFont)
            throws DocumentException {
        List<Column> columns = table.columns();
        float[] weights = new float[columns.size()];
        for (int i = 0; i < columns.size(); i++) {
            weights[i] = columns.get(i).pdfWidthWeight();
        }

        PdfPTable pdfTable = new PdfPTable(weights);
        pdfTable.setWidthPercentage(100);
        pdfTable.setHeaderRows(1); // Lặp dòng tiêu đề khi bảng tràn sang trang mới (T039)
        pdfTable.setSpacingAfter(10f);

        for (Column col : columns) {
            addHeaderCell(pdfTable, col.label(), boldFont, alignmentOf(col.type()));
        }

        if (table.rows().isEmpty()) {
            PdfPCell empty = new PdfPCell(new Phrase(ReportTable.EMPTY_MESSAGE, noteFont));
            empty.setColspan(columns.size());
            empty.setBorderColor(BORDER_COLOR);
            empty.setHorizontalAlignment(Element.ALIGN_CENTER);
            empty.setPadding(10f);
            pdfTable.addCell(empty);
        } else {
            for (List<Object> row : table.rows()) {
                for (int c = 0; c < columns.size(); c++) {
                    Column col = columns.get(c);
                    Object val = c < row.size() ? row.get(c) : null;
                    addDataCell(pdfTable, formatValue(val, col.type()), regularFont, alignmentOf(col.type()), null);
                }
            }
        }

        for (SummaryRow summary : table.summaryRows()) {
            addSummaryRow(pdfTable, columns, summary, boldFont, regularFont);
        }

        doc.add(pdfTable);
    }

    private void addSummaryRow(PdfPTable pdfTable, List<Column> columns, SummaryRow summary,
            Font boldFont, Font regularFont) {
        List<Object> cells = summary.cells();
        Font font = summary.emphasized() ? boldFont : regularFont;
        Color bg = summary.emphasized() ? SUMMARY_BG : null;

        if (isSparseLabelValueSummary(columns.size(), cells)) {
            PdfPCell labelCell = new PdfPCell(new Phrase(String.valueOf(cells.get(0)), font));
            labelCell.setColspan(columns.size() - 1);
            labelCell.setBorderColor(BORDER_COLOR);
            labelCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            labelCell.setPadding(5f);
            if (bg != null) {
                labelCell.setBackgroundColor(bg);
            }
            pdfTable.addCell(labelCell);

            Column lastCol = columns.getLast();
            Object lastVal = cells.get(columns.size() - 1);
            addDataCell(pdfTable, formatValue(lastVal, lastCol.type()), font, alignmentOf(lastCol.type()), bg);
            return;
        }

        for (int c = 0; c < columns.size(); c++) {
            Column col = columns.get(c);
            Object val = c < cells.size() ? cells.get(c) : null;
            addDataCell(pdfTable, formatValue(val, col.type()), font, alignmentOf(col.type()), bg);
        }
    }

    /** Kiểm tra dòng tổng dạng [nhãn, null, ..., null, giá trị] (báo cáo doanh thu theo gói). */
    private static boolean isSparseLabelValueSummary(int colCount, List<Object> cells) {
        if (colCount < 3 || cells.size() < colCount || cells.get(0) == null || cells.get(colCount - 1) == null) {
            return false;
        }
        for (int i = 1; i < colCount - 1; i++) {
            if (cells.get(i) != null) {
                return false;
            }
        }
        return true;
    }

    private void addNotes(Document doc, List<String> notes, Font noteFont) throws DocumentException {
        for (String note : notes) {
            Paragraph p = new Paragraph("Ghi chú: " + note, noteFont);
            p.setSpacingBefore(4f);
            doc.add(p);
        }
    }

    private static int alignmentOf(ColumnType type) {
        return type == ColumnType.TEXT ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT;
    }

    private static String formatValue(Object val, ColumnType type) {
        if (val == null) {
            return "—";
        }
        return switch (type) {
            case TEXT -> val.toString();
            case NUMBER -> formatInteger(((Number) val).longValue());
            case MONEY -> formatInteger(((Number) val).longValue()) + " đ";
            case PERCENT -> formatPercent((BigDecimal) val);
        };
    }

    private static String formatInteger(long value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator('.');
        return new DecimalFormat("#,###", symbols).format(value);
    }

    private static String formatPercent(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setDecimalSeparator(',');
        return new DecimalFormat("0.0", symbols).format(value) + "%";
    }

    private static String formatVnDateTime(OffsetDateTime instant) {
        if (instant == null) {
            return "—";
        }
        return instant.atZoneSameInstant(VnTime.ZONE).format(VN_DATE_TIME);
    }

    private static void addMetaCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPaddingTop(2.5f);
        cell.setPaddingBottom(2.5f);
        table.addCell(cell);
    }

    private static void addHeaderCell(PdfPTable table, String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(HEADER_BG);
        cell.setBorderColor(BORDER_COLOR);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(5f);
        table.addCell(cell);
    }

    private static void addDataCell(PdfPTable table, String text, Font font, int alignment, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorderColor(BORDER_COLOR);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(5f);
        if (bg != null) {
            cell.setBackgroundColor(bg);
        }
        table.addCell(cell);
    }

    private static byte[] loadFontBytes(String classpathLocation) {
        ClassPathResource resource = new ClassPathResource(classpathLocation);
        try (InputStream in = resource.getInputStream()) {
            return in.readAllBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể nạp file font PDF: " + classpathLocation, ex);
        }
    }
}
