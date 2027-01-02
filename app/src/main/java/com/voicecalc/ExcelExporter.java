package com.voicecalc;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ExcelExporter {

    private ExcelExporter() {
    }

    public static void write(
            OutputStream output,
            List<CalculationHistory.Entry> entries
    ) throws IOException {

        ZipOutputStream zip = new ZipOutputStream(
                output,
                StandardCharsets.UTF_8
        );

        addFile(zip,
                "[Content_Types].xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                + "</Types>"
        );

        addFile(zip,
                "_rels/.rels",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>"
        );

        addFile(zip,
                "xl/workbook.xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"تاریخچه محاسبات\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                + "</workbook>"
        );

        addFile(zip,
                "xl/_rels/workbook.xml.rels",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                + "</Relationships>"
        );

        StringBuilder sheet = new StringBuilder();

        sheet.append(
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<sheetData>"
        );

        addRow(sheet, 1,
                "ردیف",
                "تاریخ و ساعت",
                "عبارت محاسبه",
                "نتیجه"
        );

        if (entries != null) {
            for (int i = 0; i < entries.size(); i++) {

                CalculationHistory.Entry entry = entries.get(i);

                addRow(sheet, i + 2,
                        String.valueOf(i + 1),
                        entry.date,
                        entry.expression,
                        entry.result
                );
            }
        }

        sheet.append("</sheetData></worksheet>");

        addFile(zip, "xl/worksheets/sheet1.xml", sheet.toString());

        zip.finish();
        zip.flush();
    }

    private static void addRow(
            StringBuilder sheet,
            int rowNumber,
            String... values
    ) {

        sheet.append("<row r=\"")
                .append(rowNumber)
                .append("\">");

        for (int i = 0; i < values.length; i++) {

            String column = columnName(i + 1);
            String value = values[i] == null ? "" : values[i];

            sheet.append("<c r=\"")
                    .append(column)
                    .append(rowNumber)
                    .append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                    .append(xmlEscape(value))
                    .append("</t></is></c>");
        }

        sheet.append("</row>");
    }

    private static String columnName(int number) {

        StringBuilder name = new StringBuilder();

        while (number > 0) {

            int remainder = (number - 1) % 26;

            name.insert(0, (char) ('A' + remainder));

            number = (number - 1) / 26;
        }

        return name.toString();
    }

    private static String xmlEscape(String value) {

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private static void addFile(
            ZipOutputStream zip,
            String fileName,
            String content
    ) throws IOException {

        ZipEntry entry = new ZipEntry(fileName);

        zip.putNextEntry(entry);

        zip.write(content.getBytes(StandardCharsets.UTF_8));

        zip.closeEntry();
    }
}
