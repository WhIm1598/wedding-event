package com.weddingevent.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** CR-19: importing wardrobe items from a CSV or Excel file (FN-ADM-ASSET-05) */
class AssetImportApiTest extends IntegrationTest {

    private static final String URL = "/api/v1/admin/assets/import";
    private static final String HEADER = "Mã,Tên,Loại,Size,Số ngày giặt hấp\n";
    private static final Random RANDOM = new Random();

    private static String code() {
        return "IMP-" + String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    private ResultActions send(String token, String fileName, byte[] file, boolean apply, boolean updateExisting) throws Exception {
        return mvc.perform(authed(post(URL), token).content(json("{'fileName':'%s','content':'%s','apply':%s,'updateExisting':%s}"
                .formatted(fileName, Base64.getEncoder().encodeToString(file), apply, updateExisting))));
    }

    private static byte[] csv(String body) {
        return (HEADER + body).getBytes(StandardCharsets.UTF_8);
    }

    private void createAsset(String token, String code, String category) throws Exception {
        mvc.perform(authed(post("/api/v1/admin/assets"), token).content(json(
                "{'code':'%s','name':'Cũ','category':'%s','size':'S','maintenanceBufferDays':1}".formatted(code, category))))
                .andExpect(status().isCreated());
    }

    @Test
    void thePreviewSaysWhatEachRowWouldDoAndWritesNothing() throws Exception {
        String admin = adminToken();
        String fresh = code(), existing = code();
        createAsset(admin, existing, "DRESS");
        byte[] file = csv("""
                %s,Váy đuôi cá,Váy,M,3
                %s,Váy cũ,váy,,2
                ABCDEFGHIJKLMNOPQRSTU,Mã dài quá,Váy,M,3
                %s,Trùng trong file,Vest,L,1
                %s,Máy ảnh,Máy bay,N/A,0

                %s,Thiếu ngày,Vest,L,
                """.formatted(fresh, existing, fresh, code(), code()));

        send(admin, "kho.csv", file, false, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applied").value(false))
                .andExpect(jsonPath("$.data.created").value(1))
                .andExpect(jsonPath("$.data.skipped").value(1))
                .andExpect(jsonPath("$.data.errors").value(4))
                .andExpect(jsonPath("$.data.rows[0].row").value(2))
                .andExpect(jsonPath("$.data.rows[0].status").value("NEW"))
                .andExpect(jsonPath("$.data.rows[0].category").value("DRESS"))
                .andExpect(jsonPath("$.data.rows[1].status").value("SKIP"))
                .andExpect(jsonPath("$.data.rows[2].status").value("ERROR"))
                .andExpect(jsonPath("$.data.rows[2].error").value("Mã bắt buộc, tối đa 20 ký tự"))
                .andExpect(jsonPath("$.data.rows[3].error").value("Trùng mã trong file"))
                .andExpect(jsonPath("$.data.rows[4].status").value("ERROR"))
                .andExpect(jsonPath("$.data.rows[5].row").value(8))
                .andExpect(jsonPath("$.data.rows[5].status").value("ERROR"));

        mvc.perform(authed(get("/api/v1/admin/assets"), admin))
                .andExpect(jsonPath("$.data[?(@.code=='%s')]".formatted(fresh)).isEmpty());
    }

    @Test
    void importingAddsNewItemsAndUpdatesExistingOnesWhenAsked() throws Exception {
        String admin = adminToken();
        String fresh = code(), existing = code(), suit = code();
        createAsset(admin, existing, "DRESS");
        createAsset(admin, suit, "SUIT");
        byte[] file = csv("""
                %s,Váy mới,Váy,M,3
                %s,Váy đổi tên,DRESS,XL,5
                %s,Đổi loại,Thiết bị,,0
                """.formatted(fresh.toLowerCase(), existing.toLowerCase(), suit));

        send(admin, "kho.csv", file, true, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applied").value(true))
                .andExpect(jsonPath("$.data.created").value(1))
                .andExpect(jsonPath("$.data.updated").value(1))
                .andExpect(jsonPath("$.data.errors").value(1))
                // codes stay as typed (CR-36); an existing one is found whatever its case
                .andExpect(jsonPath("$.data.rows[0].code").value(fresh.toLowerCase()))
                .andExpect(jsonPath("$.data.rows[1].status").value("UPDATE"))
                .andExpect(jsonPath("$.data.rows[2].error").value("Loại khác với món đã có trong kho"));

        String list = body(get("/api/v1/admin/assets"), admin);
        assertThat(read(list, "$.data[?(@.code=='%s')].name".formatted(fresh.toLowerCase()))).isEqualTo("[\"Váy mới\"]");
        assertThat(read(list, "$.data[?(@.code=='%s')].name".formatted(existing))).isEqualTo("[\"Váy đổi tên\"]");
        assertThat(read(list, "$.data[?(@.code=='%s')].size".formatted(existing))).isEqualTo("[\"XL\"]");
        assertThat(read(list, "$.data[?(@.code=='%s')].maintenanceBufferDays".formatted(existing))).isEqualTo("[5]");
        assertThat(read(list, "$.data[?(@.code=='%s')].category".formatted(suit))).isEqualTo("[\"SUIT\"]");
    }

    /** Excel in Vietnamese locales saves CSV with ';' and a BOM; a quoted cell may hold the delimiter */
    @Test
    void aSemicolonCsvWithBomAndQuotesIsRead() throws Exception {
        String c = code();
        byte[] body = ("\uFEFFMã;Tên;Loại;Size;Số ngày giặt hấp\r\n%s;\"Vest xám; 3 mảnh\";Vest;42R;1\r\n".formatted(c)).getBytes(StandardCharsets.UTF_8);
        send(adminToken(), "kho.CSV", body, false, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rows[0].name").value("Vest xám; 3 mảnh"))
                .andExpect(jsonPath("$.data.rows[0].size").value("42R"))
                .andExpect(jsonPath("$.data.rows[0].status").value("NEW"));
    }

    @Test
    void anExcelFileIsRead() throws Exception {
        String c = code();
        byte[] xlsx = xlsx(List.of(
                List.of("Mã", "Tên", "Loại", "Size", "Số ngày giặt hấp"),
                List.of(c, "Sony A7IV", "Thiết bị", "", 0)));
        send(adminToken(), "kho.xlsx", xlsx, true, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created").value(1))
                .andExpect(jsonPath("$.data.rows[0].category").value("CAMERA_EQUIPMENT"))
                .andExpect(jsonPath("$.data.rows[0].size").value("N/A"))
                .andExpect(jsonPath("$.data.rows[0].maintenanceBufferDays").value(0));
    }

    private static final List<Object> SHEET_HEADER = List.of("Mã", "Tên", "Loại", "Size", "Số ngày giặt hấp");

    /** CR-19: every sheet laid out like the template is read by default; a guide sheet is listed but left out */
    @Test
    void byDefaultEverySheetLaidOutLikeTheTemplateIsRead() throws Exception {
        String dress = code(), suit = code();
        var sheets = new java.util.LinkedHashMap<String, List<List<Object>>>();
        sheets.put("Hướng dẫn", List.of(List.of("Điền mỗi món một dòng"), List.of("Loại: Váy, Vest, Thiết bị")));
        sheets.put("Váy", List.of(SHEET_HEADER, List.of(dress, "Váy A", "Váy", "M", 3)));
        sheets.put("Vest", List.of(List.of("ma", "TEN", "Loai", "Size", "Ngày"), List.of(suit, "Vest B", "Vest", "48", 1), List.of(dress, "Trùng", "Váy", "S", 1)));

        send(adminToken(), "kho.xlsx", xlsx(sheets), false, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sheets.length()").value(3))
                .andExpect(jsonPath("$.data.sheets[0].name").value("Hướng dẫn"))
                .andExpect(jsonPath("$.data.sheets[0].matches").value(false))
                .andExpect(jsonPath("$.data.sheets[0].selected").value(false))
                .andExpect(jsonPath("$.data.sheets[1].matches").value(true))
                .andExpect(jsonPath("$.data.sheets[1].rows").value(1))
                .andExpect(jsonPath("$.data.sheets[2].selected").value(true))
                .andExpect(jsonPath("$.data.sheets[2].rows").value(2))
                .andExpect(jsonPath("$.data.created").value(2))
                .andExpect(jsonPath("$.data.rows[0].sheet").value("Váy"))
                .andExpect(jsonPath("$.data.rows[1].sheet").value("Vest"))
                .andExpect(jsonPath("$.data.rows[1].row").value(2))
                .andExpect(jsonPath("$.data.rows[2].error").value("Trùng mã trong file"));
    }

    /** The sheets picked by hand are read, whatever their header; an unknown name is refused */
    @Test
    void theChosenSheetsAreReadAndNoOthers() throws Exception {
        String admin = adminToken();
        String suit = code();
        var sheets = new java.util.LinkedHashMap<String, List<List<Object>>>();
        sheets.put("Váy", List.of(SHEET_HEADER, List.of(code(), "Váy A", "Váy", "M", 3)));
        sheets.put("Vest", List.of(SHEET_HEADER, List.of(suit, "Vest B", "Vest", "48", 1)));
        String content = Base64.getEncoder().encodeToString(xlsx(sheets));

        mvc.perform(authed(post(URL), admin).content(json(
                        "{'fileName':'kho.xlsx','content':'%s','apply':false,'sheets':['Vest']}".formatted(content))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sheets[0].selected").value(false))
                .andExpect(jsonPath("$.data.sheets[1].selected").value(true))
                .andExpect(jsonPath("$.data.rows.length()").value(1))
                .andExpect(jsonPath("$.data.rows[0].code").value(suit));
        mvc.perform(authed(post(URL), admin).content(json(
                        "{'fileName':'kho.xlsx','content':'%s','apply':false,'sheets':['Áo dài']}".formatted(content))))
                .andExpect(status().isBadRequest());
    }

    /** Over 1000 rows: the preview still lists the sheets so some can be unticked; importing is refused */
    @Test
    void tooManyRowsStillListsTheSheetsInThePreview() throws Exception {
        String admin = adminToken();
        java.util.List<List<Object>> big = new java.util.ArrayList<>(List.of(SHEET_HEADER));
        for (int i = 0; i < 600; i++) {
            big.add(List.of("BIG-" + (100000 + i), "Váy", "Váy", "M", 1));
        }
        var sheets = new java.util.LinkedHashMap<String, List<List<Object>>>();
        sheets.put("Váy", big);
        sheets.put("Vest", big);
        byte[] file = xlsx(sheets);

        send(admin, "kho.xlsx", file, false, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tooManyRows").value(true))
                .andExpect(jsonPath("$.data.sheets.length()").value(2))
                .andExpect(jsonPath("$.data.sheets[1].rows").value(600))
                .andExpect(jsonPath("$.data.rows.length()").value(0));
        send(admin, "kho.xlsx", file, true, false).andExpect(status().isBadRequest());
    }

    /** No sheet looks like the template: the first one is read, so its errors show */
    @Test
    void withoutATemplateSheetTheFirstOneIsRead() throws Exception {
        var sheets = new java.util.LinkedHashMap<String, List<List<Object>>>();
        sheets.put("Sheet1", List.of(List.of("Code", "Name"), List.of("ABC", "x")));
        sheets.put("Sheet2", List.of(List.of("Ghi chú")));
        send(adminToken(), "kho.xlsx", xlsx(sheets), false, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sheets[0].selected").value(true))
                .andExpect(jsonPath("$.data.sheets[1].selected").value(false))
                .andExpect(jsonPath("$.data.rows[0].status").value("ERROR"));
    }

    @Test
    void aFileThatCannotBeImportedIsRefusedWhole() throws Exception {
        String admin = adminToken();
        send(admin, "kho.pdf", csv(""), false, false).andExpect(status().isBadRequest());
        send(admin, "kho.xlsx", "not a zip".getBytes(StandardCharsets.UTF_8), false, false).andExpect(status().isBadRequest());
        send(admin, "kho.csv", csv("IMP-000001,A,Váy,M,1\n".repeat(1001)), true, false).andExpect(status().isBadRequest());
        mvc.perform(authed(post(URL), admin).content(json("{'fileName':'kho.csv','content':'***','apply':false}"))).andExpect(status().isBadRequest());
        send(staffToken(), "kho.csv", csv(""), false, false).andExpect(status().isForbidden());
    }

    /** A minimal .xlsx: one sheet, inline strings and numbers */
    static byte[] xlsx(List<List<Object>> rows) throws Exception {
        return xlsx(new java.util.LinkedHashMap<>(java.util.Map.of("Kho", rows)));
    }

    /** A minimal .xlsx with these sheets, in this order */
    static byte[] xlsx(java.util.LinkedHashMap<String, List<List<Object>>> sheets) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        StringBuilder types = new StringBuilder(), list = new StringBuilder(), rels = new StringBuilder();
        int n = 0;
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (var e : sheets.entrySet()) {
                n++;
                put(zip, "xl/worksheets/sheet" + n + ".xml", sheetXml(e.getValue()));
                types.append("<Override PartName=\"/xl/worksheets/sheet").append(n)
                        .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
                list.append("<sheet name=\"").append(e.getKey()).append("\" sheetId=\"").append(n).append("\" r:id=\"rId").append(n).append("\"/>");
                rels.append("<Relationship Id=\"rId").append(n)
                        .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                        .append(n).append(".xml\"/>");
            }
            put(zip, "[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                    + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" + types + "</Types>");
            put(zip, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
            put(zip, "xl/workbook.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                    + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>" + list + "</sheets></workbook>");
            put(zip, "xl/_rels/workbook.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + rels + "</Relationships>");
        }
        return out.toByteArray();
    }

    private static String sheetXml(List<List<Object>> rows) {
        StringBuilder sheet = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
        for (int r = 0; r < rows.size(); r++) {
            sheet.append("<row r=\"").append(r + 1).append("\">");
            for (int c = 0; c < rows.get(r).size(); c++) {
                Object v = rows.get(r).get(c);
                String ref = (char) ('A' + c) + String.valueOf(r + 1);
                if (v instanceof Number) {
                    sheet.append("<c r=\"").append(ref).append("\"><v>").append(v).append("</v></c>");
                } else if (!v.toString().isEmpty()) {
                    sheet.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t>").append(v).append("</t></is></c>");
                }
            }
            sheet.append("</row>");
        }
        return sheet.append("</sheetData></worksheet>").toString();
    }

    private static void put(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
