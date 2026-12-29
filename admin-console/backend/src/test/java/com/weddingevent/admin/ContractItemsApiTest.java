package com.weddingevent.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** CR-14: one contract, several packages (FN-ADM-CONTR-02) */
class ContractItemsApiTest extends IntegrationTest {

    @Autowired
    DataSource dataSource;

    private String newPackage(String name, String feature) throws Exception {
        return read(body(post("/api/v1/admin/packages").content(json(
                "{'name':'%s','type':'Combo','price':8000000,'features':['%s']}".formatted(name, feature))), adminToken()), "$.data.id");
    }

    private static String item(String pkg, long price) {
        return "{'servicePackageId':'%s','unitPrice':%d}".formatted(pkg, price);
    }

    private ResultActions create(String items) throws Exception {
        return mvc.perform(authed(post("/api/v1/admin/contracts"), adminToken()).content(json("""
                {'customerName':'Khách Nhiều Gói','phone':'%s','customerAddress':'45 Lê Lợi','eventDate':'2099-11-15',%s'depositAmount':0}
                """.formatted(uniquePhone(), items))));
    }

    private String created(String... items) throws Exception {
        return read(create("'items':[" + String.join(",", items) + "],").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.data.id");
    }

    @Test
    void theTotalIsTheSumOfTheLines() throws Exception {
        String shoot = newPackage("Gói Chụp", "Album 20x30");
        String dress = newPackage("Gói Váy", "2 váy");
        create("'items':[%s,%s],'totalAmount':1,".formatted(item(shoot, 7_500_000), item(dress, 4_000_000)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalAmount").value(11_500_000))
                .andExpect(jsonPath("$.data.remainingAmount").value(11_500_000))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].servicePackageId").value(shoot))
                .andExpect(jsonPath("$.data.items[0].packageName").value("Gói Chụp"))
                .andExpect(jsonPath("$.data.items[0].unitPrice").value(7_500_000))
                .andExpect(jsonPath("$.data.items[1].packageName").value("Gói Váy"))
                .andExpect(jsonPath("$.data.items[1].features[0]").value("2 váy"));
    }

    @Test
    void aLineDiscountLowersThatLineOnlyRoundedToTheDong() throws Exception {
        String comboA = newPackage("Combo A", "Chụp");
        String comboB = newPackage("Combo B", "Váy");
        // CR-29: Combo A keeps its price, Combo B gets 15% off; 10.650.001 × 85% = 9.052.500,85 → 9.052.501
        create("'items':[%s,{'servicePackageId':'%s','unitPrice':10650001,'discountPercent':15}],".formatted(item(comboA, 40_000_000), comboB))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.items[0].discountPercent").value(0))
                .andExpect(jsonPath("$.data.items[0].amount").value(40_000_000))
                .andExpect(jsonPath("$.data.items[1].unitPrice").value(10_650_001))
                .andExpect(jsonPath("$.data.items[1].discountPercent").value(15))
                .andExpect(jsonPath("$.data.items[1].amount").value(9_052_501))
                .andExpect(jsonPath("$.data.totalAmount").value(49_052_501))
                .andExpect(jsonPath("$.data.remainingAmount").value(49_052_501));

        // a line given away (100%) is fine while the contract still costs something
        create("'items':[%s,{'servicePackageId':'%s','unitPrice':3000000,'discountPercent':100}],".formatted(item(comboA, 5_000_000), comboB))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.items[1].amount").value(0))
                .andExpect(jsonPath("$.data.totalAmount").value(5_000_000));
        create("'items':[{'servicePackageId':'%s','unitPrice':3000000,'discountPercent':100}],".formatted(comboB))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "101"})
    void aDiscountIsAWholePercentFrom0To100(String percent) throws Exception {
        create("'items':[{'servicePackageId':'%s','unitPrice':1000000,'discountPercent':%s}],".formatted(newPackage("Gói Giảm", "X"), percent))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "'items':[],",
        "'items':[null],",
        "'items':[{'unitPrice':1000}],",
        "'items':[{'servicePackageId':'%s'}],",
        "'items':[{'servicePackageId':'%s','unitPrice':-1}],",
        "'items':[{'servicePackageId':'%s','unitPrice':0}],",
        "'items':[{'servicePackageId':'%s','unitPrice':99999999999999}],",
    })
    void linesAreValidated(String items) throws Exception {
        create(items.formatted(newPackage("Gói Kiểm Tra", "X"))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void anUnknownPackageIsRefused() throws Exception {
        create("'items':[" + item(UUID.randomUUID().toString(), 1_000) + "],").andExpect(status().isNotFound());
    }

    @Test
    void thePrintedContractListsEveryPackage() throws Exception {
        String id = created(item(newPackage("Gói In Một", "Quyền lợi một"), 7_500_000), item(newPackage("Gói In Hai", "Quyền lợi hai"), 4_000_000));
        assertThat(body(get("/api/v1/admin/contracts/" + id + "/preview-html"), adminToken()))
                .containsSubsequence("Gói In Một", "Quyền lợi một", "7.500.000", "Gói In Hai", "Quyền lợi hai", "4.000.000", "11.500.000");
    }

    @Test
    void aPackageOnAnyLineIsInUse() throws Exception {
        String second = newPackage("Gói Dòng Hai", "X");
        created(item(newPackage("Gói Dòng Một", "X"), 1_000), item(second, 1_000));
        mvc.perform(authed(delete("/api/v1/admin/packages/" + second), adminToken()))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PACKAGE_IN_USE"));
    }

    @Test
    void aBookingPicksOneOfTheContractsPackages() throws Exception {
        String second = newPackage("Gói Hẹn Hai", "X");
        String id = created(item(newPackage("Gói Hẹn Một", "X"), 1_000), item(second, 1_000));

        book(id, "'servicePackageId':'%s',".formatted(second)).andExpect(status().isCreated()).andExpect(jsonPath("$.data.packageName").value("Gói Hẹn Hai"));
        // Nothing chosen and more than one to choose from: not guessed
        book(id, "").andExpect(status().isCreated()).andExpect(jsonPath("$.data.packageName").value("—"));
        book(id, "'servicePackageId':'%s',".formatted(newPackage("Gói Ngoài", "X")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("servicePackageId"));
    }

    private ResultActions book(String contract, String pkg) throws Exception {
        return mvc.perform(authed(post("/api/v1/admin/bookings"), adminToken()).content(json("""
                {'clientName':'Khách Nhiều Gói','type':'Thử váy',%s'contractId':'%s','eventDate':'%s','eventTime':'09:00','staffIds':[]}
                """.formatted(pkg, contract, uniqueFutureDate()))));
    }

    /** V24 on a database that already has contracts: same name, benefits and money, on one line */
    @Test
    void oldContractsBecomeOneLine() {
        JdbcTemplate sql = new JdbcTemplate(dataSource);
        sql.execute("create schema v24_test");
        try {
            flyway("23").migrate();
            UUID studio = sql.queryForObject("select id from v24_test.studios", UUID.class);
            UUID pkg = UUID.randomUUID(), contract = UUID.randomUUID(), bare = UUID.randomUUID();
            sql.update("insert into v24_test.service_packages (id, studio_id, name, type, price, created_at, updated_at) values (?, ?, 'Tên Mới', 'Combo', 9, now(), now())", pkg, studio);
            String insert = """
                    insert into v24_test.contracts (id, studio_id, contract_number, customer_name, phone, service_package_id, package_name,
                        total_amount, paid_amount, remaining_amount, contract_date, status, created_at, updated_at)
                    values (?, ?, ?, 'Khách Cũ', '0901234567', ?, 'Tên Lúc Ký', 12000000, 2000000, 10000000, date '2026-01-01', 'DEPOSITED', now(), now())""";
            sql.update(insert, contract, studio, "HD-001", pkg);
            sql.update(insert, bare, studio, "HD-002", null);
            sql.update("insert into v24_test.contract_features values (?, 0, 'Album'), (?, 1, 'Ảnh cổng')", contract, contract);

            flyway("24").migrate();

            String line = "select position || '|' || package_name || '|' || unit_price || '|' || array_to_string(features, ',') "
                    + "|| '|' || coalesce(service_package_id::text, '-') from v24_test.contract_items where contract_id = ?";
            assertThat(sql.queryForList(line, String.class, contract)).containsExactly("0|Tên Lúc Ký|12000000|Album,Ảnh cổng|" + pkg);
            assertThat(sql.queryForList(line, String.class, bare)).containsExactly("0|Tên Lúc Ký|12000000||-");
            assertThat(sql.queryForObject("select sum(total_amount) || '|' || sum(paid_amount) from v24_test.contracts", String.class))
                    .isEqualTo("24000000|4000000");
        } finally {
            sql.execute("drop schema v24_test cascade");
        }
    }

    private Flyway flyway(String target) {
        return Flyway.configure().dataSource(dataSource).schemas("v24_test").target(target).load();
    }
}
