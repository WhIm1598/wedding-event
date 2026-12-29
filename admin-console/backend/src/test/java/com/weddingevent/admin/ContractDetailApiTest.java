package com.weddingevent.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** CR-21: contract detail, edit, payment and cancellation (FN-ADM-CONTR-02) */
class ContractDetailApiTest extends IntegrationTest {

    private static final String CONTRACTS = "/api/v1/admin/contracts/";

    @Autowired
    JdbcTemplate sql;

    private String admin;

    @BeforeEach
    void signIn() throws Exception {
        admin = adminToken();
    }

    private String detail(String id) throws Exception {
        return body(get(CONTRACTS + id), admin);
    }

    private List<String> history(String id) throws Exception {
        return JsonPath.read(detail(id), "$.data.history[*].description");
    }

    private String newPackage(String name) throws Exception {
        return read(body(post("/api/v1/admin/packages").content(json(
                "{'name':'%s','type':'Combo','price':8000000,'features':['Quyền lợi gốc']}".formatted(name))), admin), "$.data.id");
    }

    private static String line(String pkg, long price) {
        return "{'servicePackageId':%s,'unitPrice':%d}".formatted(pkg == null ? "null" : "'" + pkg + "'", price);
    }

    private String packageOf(String id) throws Exception {
        return read(detail(id), "$.data.contract.items[0].servicePackageId");
    }

    /** The edit form's request with the version on screen now; {@code extra} is added last */
    private ResultActions edit(String id, String items, String extra) throws Exception {
        return edit(id, read(detail(id), "$.data.version"), items, extra);
    }

    private ResultActions edit(String id, String version, String items, String extra) throws Exception {
        String phone = read(detail(id), "$.data.contract.phone");
        return mvc.perform(authed(put(CONTRACTS + id), admin).content(json("""
                {'version':%s,'customerName':'Phạm Thu Hà','phone':'%s','customerAddress':'45 Lê Lợi, Q1','eventDate':'2099-11-15','items':[%s]%s}
                """.formatted(version, phone, items, extra))));
    }

    private ResultActions pay(String id, long amount, LocalDate date) throws Exception {
        return mvc.perform(authed(post(CONTRACTS + id + "/payments"), admin).content(json(
                "{'amount':%d,'transactionDate':'%s','description':'Thu đợt 2'}".formatted(amount, date))));
    }

    private ResultActions cancel(String id, long refund) throws Exception {
        return mvc.perform(authed(post(CONTRACTS + id + "/cancel"), admin).content(json(
                "{'version':%s,'reason':'Khách hoãn cưới','refundAmount':%d}".formatted(read(detail(id), "$.data.version"), refund))));
    }

    /** "type amount category" of the contract's cash-book entries, newest first */
    private List<String> cashBook(String id) {
        return sql.queryForList("select type || ' ' || amount || ' ' || category from payment_transactions where contract_id = ? order by created_at desc",
                String.class, UUID.fromString(id));
    }

    private void accept(String id) {
        sql.update("update contracts set accepted_at = now(), accepted_ip = '1.2.3.4', accepted_user_agent = 'x' where id = ?", UUID.fromString(id));
    }

    @Test
    void theDetailShowsPaymentsAndWhoRecordedThem() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 3_000_000);
        pay(id, 2_000_000, LocalDate.now()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.paidAmount").value(5_000_000)).andExpect(jsonPath("$.data.remainingAmount").value(5_000_000));
        // Studio costs of the contract are not the customer's payments
        mvc.perform(authed(post("/api/v1/admin/financials/transactions"), admin).content(income(400_000, id, LocalDate.now())
                .replace("INCOME", "EXPENSE").replace("Doanh thu HĐ", "Chi phí in ấn"))).andExpect(status().isCreated());

        String name = read(body(get("/api/v1/admin/auth/me"), admin), "$.data.name");
        mvc.perform(authed(get(CONTRACTS + id), staffToken())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contract.id").value(id))
                .andExpect(jsonPath("$.data.payments.length()").value(2))
                .andExpect(jsonPath("$.data.payments[0].amount").value(2_000_000))
                .andExpect(jsonPath("$.data.payments[0].type").value("INCOME"))
                .andExpect(jsonPath("$.data.payments[0].description").value("Thu đợt 2"))
                .andExpect(jsonPath("$.data.payments[0].recordedBy").value(name))
                .andExpect(jsonPath("$.data.payments[1].amount").value(3_000_000))
                .andExpect(jsonPath("$.data.history[0].actorName").value(name))
                .andExpect(jsonPath("$.data.history[0].description").value(containsString("2.000.000đ")));
        assertThat(history(id)).hasSize(3).last().asString().contains("Tạo hợp đồng");
    }

    @Test
    void anUnknownContractIsNotFound() throws Exception {
        mvc.perform(authed(get(CONTRACTS + UUID.randomUUID()), admin)).andExpect(status().isNotFound());
    }

    @Test
    void aPaymentFollowsTheCashBookRules() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 0);
        pay(id, 10_000_001, LocalDate.now()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PAYMENT_EXCEEDS_REMAINING"));
        pay(id, 1_000, LocalDate.now().plusDays(2)).andExpect(status().isBadRequest());
        pay(id, 0, LocalDate.now()).andExpect(status().isBadRequest());
        pay(id, 1_000, LocalDate.now()).andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("DEPOSITED"));
    }

    @Test
    void aKeptPackageStaysAsAgreedAndANewOneIsAdded() throws Exception {
        String kept = newPackage("Gói Đã Ký"), added = newPackage("Gói Thêm");
        String id = createContract(admin, uniquePhone(), 10_000_000, 3_000_000);
        edit(id, line(kept, 10_000_000), "").andExpect(status().isOk());
        mvc.perform(authed(put("/api/v1/admin/packages/" + kept), admin).content(json(
                "{'name':'Gói Đổi Tên','type':'Combo','price':1,'features':['Quyền lợi mới']}"))).andExpect(status().isOk());

        edit(id, line(added, 4_000_000) + "," + line(kept, 9_000_000), "").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].packageName").value("Gói Thêm"))
                .andExpect(jsonPath("$.data.items[1].packageName").value("Gói Đã Ký"))
                .andExpect(jsonPath("$.data.items[1].features[0]").value("Quyền lợi gốc"))
                .andExpect(jsonPath("$.data.totalAmount").value(13_000_000))
                .andExpect(jsonPath("$.data.paidAmount").value(3_000_000))
                .andExpect(jsonPath("$.data.remainingAmount").value(10_000_000))
                .andExpect(jsonPath("$.data.status").value("DEPOSITED"));
        assertThat(history(id).getFirst()).contains("Gói Đã Ký (10.000.000đ) → Gói Thêm (4.000.000đ), Gói Đã Ký (9.000.000đ)", "10.000.000đ → 13.000.000đ");
    }

    @Test
    void changingOnlyALinesDiscountIsAnEditAndIsWrittenDown() throws Exception {
        String pkg = newPackage("Gói Giảm Sau");
        String id = createContract(admin, uniquePhone(), 10_000_000, 1_000_000);
        edit(id, line(pkg, 10_000_000), "").andExpect(status().isOk());

        // CR-29: same package and price, 10% off now
        edit(id, "{'servicePackageId':'%s','unitPrice':10000000,'discountPercent':10}".formatted(pkg), "").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].discountPercent").value(10))
                .andExpect(jsonPath("$.data.items[0].amount").value(9_000_000))
                .andExpect(jsonPath("$.data.totalAmount").value(9_000_000))
                .andExpect(jsonPath("$.data.remainingAmount").value(8_000_000));
        assertThat(history(id).getFirst()).contains("Gói Giảm Sau (10.000.000đ) → Gói Giảm Sau (10.000.000đ −10% = 9.000.000đ)", "10.000.000đ → 9.000.000đ");

        // the same discount again changes nothing
        int written = history(id).size();
        edit(id, "{'servicePackageId':'%s','unitPrice':10000000,'discountPercent':10}".formatted(pkg), "").andExpect(status().isOk());
        assertThat(history(id)).hasSize(written);
    }

    /** Contracts from before packages were linked have a line without one */
    @Test
    void anOldLineWithoutAPackageCanBeKept() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 0);
        sql.update("update contract_items set service_package_id = null, package_name = 'Gói Cũ' where contract_id = ?", UUID.fromString(id));
        edit(id, line(null, 10_000_000) + "," + line(newPackage("Gói Kèm"), 1_000_000), "").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].packageName").value("Gói Cũ"));
        edit(id, line(null, 1) + "," + line(null, 1), "").andExpect(status().isBadRequest());
    }

    @Test
    void theOtherFieldsCanBeCorrected() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 0);
        String phone = uniquePhone();
        mvc.perform(authed(put(CONTRACTS + id), admin).content(json("""
                {'version':%s,'customerName':'Tên Mới','phone':'%s','customerAddress':'Địa chỉ mới','eventDate':'2020-01-02','items':[%s],'notes':'Ghi chú mới'}
                """.formatted(read(detail(id), "$.data.version"), phone, line(packageOf(id), 10_000_000)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customerName").value("Tên Mới"))
                .andExpect(jsonPath("$.data.phone").value(phone))
                .andExpect(jsonPath("$.data.customerAddress").value("Địa chỉ mới"))
                .andExpect(jsonPath("$.data.eventDate").value("2020-01-02"))
                .andExpect(jsonPath("$.data.notes").value("Ghi chú mới"));
        assertThat(history(id).getFirst()).contains("Phạm Thu Hà → Tên Mới", "15/11/2099 → 02/01/2020", "Địa chỉ", "Ghi chú").doesNotContain("Tổng");
    }

    @Test
    void aTotalBelowThePaidAmountNeedsTheExactRefund() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 6_000_000);
        String cheaper = line(newPackage("Gói Rẻ"), 4_000_000);
        for (String refund : List.of("", ",'refundAmount':1000000", ",'refundAmount':2000001")) {
            edit(id, cheaper, refund).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("REFUND_NOT_CONFIRMED"))
                    .andExpect(jsonPath("$.message").value(containsString("2.000.000đ")));
        }
        assertThat(contractField(admin, id, "totalAmount")).isEqualTo(10_000_000);

        edit(id, cheaper, ",'refundAmount':2000000").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalAmount").value(4_000_000))
                .andExpect(jsonPath("$.data.paidAmount").value(4_000_000))
                .andExpect(jsonPath("$.data.remainingAmount").value(0));
        assertThat(cashBook(id)).containsExactly("EXPENSE 2000000 Hoàn tiền HĐ", "INCOME 6000000 Doanh thu HĐ");
        assertThat(history(id).getFirst()).contains("hoàn khách 2.000.000đ");
        assertThat(read(detail(id), "$.data.payments[0].type")).isEqualTo("EXPENSE");
    }

    @Test
    void loweringADeliveredContractToThePaidAmountCompletesIt() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 6_000_000);
        mvc.perform(authed(post(CONTRACTS + id + "/deliver"), admin)).andExpect(status().isOk());
        edit(id, line(packageOf(id), 6_000_000), "").andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }

    @Test
    void whoeverSavesSecondMustReload() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 0);
        String seen = read(detail(id), "$.data.version");
        pay(id, 1_000_000, LocalDate.now()).andExpect(status().isCreated());
        edit(id, seen, line(packageOf(id), 500_000), "").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));
        mvc.perform(authed(post(CONTRACTS + id + "/cancel"), admin).content(json("{'version':%s,'reason':'x','refundAmount':0}".formatted(seen))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));
    }

    @Test
    void onlyARealChangeClearsTheCustomersAgreement() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 0);
        String pkg = packageOf(id);
        accept(id);
        sql.update("update contracts set public_token_hash = ?, share_expires_at = now() + interval '1 day' where id = ?", UUID.randomUUID().toString(), UUID.fromString(id));
        edit(id, line(pkg, 10_000_000), "").andExpect(status().isOk());
        assertThat(history(id)).hasSize(1);
        assertThat(read(detail(id), "$.data.shareExpiresAt")).isNotEqualTo("null");
        assertThat(read(detail(id), "$.data.acceptedAt")).isNotEqualTo("null");

        edit(id, line(pkg, 11_000_000), "").andExpect(status().isOk());
        assertThat(read(detail(id), "$.data.acceptedAt")).isEqualTo("null");
        assertThat(history(id).getFirst()).contains("khách cần đồng ý lại");
        // A page the customer still has open must not agree to terms they haven't seen
        assertThat(sql.queryForObject("select public_token_hash from contracts where id = ?", String.class, UUID.fromString(id))).isNull();
        assertThat(sql.queryForObject("select accepted_ip from contracts where id = ?", String.class, UUID.fromString(id))).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"'items':[]", "'version':null", "'customerName':' '", "'phone':'123'", "'customerAddress':''", "'eventDate':null", "'refundAmount':-1"})
    void theEditIsValidated(String broken) throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 0);
        String valid = "'version':0,'customerName':'A','phone':'0901234567','customerAddress':'B','eventDate':'2099-11-15','items':[%s],'refundAmount':0"
                .formatted(line(packageOf(id), 1_000));
        // The last of two equal keys wins
        mvc.perform(authed(put(CONTRACTS + id), admin).content(json("{" + valid + "," + broken + "}")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void cancellingFreesTheCalendarTheDressAndTheLink() throws Exception {
        String phone = uniquePhone();
        String lead = createLead(admin, phone);
        String id = createContract(admin, phone, 10_000_000, 3_000_000);
        String coming = createContractBooking(admin, id), running = createContractBooking(admin, id);
        moveBooking(admin, running, "IN_PROGRESS");
        LocalDate date = uniqueFutureDate();
        String code = "HUY-" + String.format("%03d", new java.util.Random().nextInt(100_000));
        mvc.perform(authed(post("/api/v1/admin/assets"), admin).content(json(
                "{'code':'%s','name':'Váy Hủy','category':'DRESS','size':'M','maintenanceBufferDays':0}".formatted(code)))).andExpect(status().isCreated());
        String reserve = "{'assetId':'%s','rentalStartDate':'%s','rentalEndDate':'%s'".formatted(code, date, date);
        mvc.perform(authed(post("/api/v1/admin/assets/booking"), admin).content(json(reserve + ",'bookingId':'" + coming + "'}"))).andExpect(status().isCreated());
        sql.update("update contracts set public_token_hash = ?, share_expires_at = now() + interval '1 day' where id = ?", UUID.randomUUID().toString(), UUID.fromString(id));

        cancel(id, 3_000_001).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("REFUND_EXCEEDS_PAID"));
        cancel(id, 1_000_000).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.paidAmount").value(2_000_000))
                .andExpect(jsonPath("$.data.remainingAmount").value(0));

        assertThat(cashBook(id)).containsExactly("EXPENSE 1000000 Hoàn tiền HĐ", "INCOME 3000000 Doanh thu HĐ");
        assertThat(history(id).getFirst()).contains("Khách hoãn cưới", "1.000.000đ");
        assertThat(bookingStatus(coming)).isEqualTo("CANCELLED");
        assertThat(bookingStatus(running)).isEqualTo("IN_PROGRESS");
        mvc.perform(authed(post("/api/v1/admin/assets/booking"), admin).content(json(reserve + "}"))).andExpect(status().isCreated());
        assertThat(read(detail(id), "$.data.shareExpiresAt")).isEqualTo("null");

        // Lost customers stay out of the board unless asked for, and can be picked up again
        assertThat(leadStage(admin, lead)).isNull();
        String withLost = body(get("/api/v1/admin/crm/pipeline?includeLost=true"), admin);
        assertThat(first(withLost, "$.data[?(@.id=='%s')].stage".formatted(lead))).isEqualTo("LOST");
        assertThat(first(withLost, "$.data[?(@.id=='%s')].eventDate".formatted(lead))).isNull();
        mvc.perform(authed(patch("/api/v1/admin/crm/customers/" + lead + "/stage"), admin).content(json("{'stage':'IN_PROGRESS'}")))
                .andExpect(status().isConflict());
        createContract(admin, phone, 5_000_000, 1_000_000);
        assertThat(leadStage(admin, lead)).isEqualTo("IN_PROGRESS");
    }

    private String bookingStatus(String booking) {
        return sql.queryForObject("select status from bookings where id = ?", String.class, UUID.fromString(booking));
    }

    @Test
    void aCancelledContractIsClosed() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 0);
        String pkg = packageOf(id);
        mvc.perform(authed(post(CONTRACTS + id + "/cancel"), admin).content(json("{'version':0,'reason':' ','refundAmount':0}"))).andExpect(status().isBadRequest());
        cancel(id, 0).andExpect(status().isOk());

        cancel(id, 0).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
        edit(id, line(pkg, 1_000), "").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONTRACT_LOCKED"));
        pay(id, 1_000, LocalDate.now()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONTRACT_NOT_PAYABLE"));
        mvc.perform(authed(post(CONTRACTS + id + "/share-zalo"), admin)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONTRACT_LOCKED"));
        mvc.perform(authed(post("/api/v1/admin/bookings"), admin).content(json(
                        "{'clientName':'A','type':'Thử váy','contractId':'%s','eventDate':'%s','eventTime':'09:00','staffIds':[]}".formatted(id, uniqueFutureDate()))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONTRACT_LOCKED"));
    }

    @Test
    void aCompletedContractCannotBeEditedOrCancelled() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 10_000_000);
        mvc.perform(authed(post(CONTRACTS + id + "/deliver"), admin)).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("COMPLETED"));
        edit(id, line(packageOf(id), 1_000), "").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONTRACT_LOCKED"));
        cancel(id, 1_000).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
        assertThat(cashBook(id)).containsExactly("INCOME 10000000 Doanh thu HĐ");
    }

    @Test
    void theCustomerIsLostOnlyWithoutAnyOtherContract() throws Exception {
        String phone = uniquePhone();
        String lead = createLead(admin, phone);
        String first = createContract(admin, phone, 10_000_000, 1_000_000), draft = createContract(admin, phone, 10_000_000, 0);
        cancel(first, 0).andExpect(status().isOk());
        assertThat(leadStage(admin, lead)).isEqualTo("IN_PROGRESS");

        String done = createContract(admin, phone, 10_000_000, 10_000_000);
        mvc.perform(authed(post(CONTRACTS + done + "/deliver"), admin)).andExpect(status().isOk());
        cancel(draft, 0).andExpect(status().isOk());
        assertThat(leadStage(admin, lead)).isEqualTo("COMPLETED");
    }

    private String session(String token, String contractId, LocalDate date, String time) throws Exception {
        return read(body(post("/api/v1/admin/bookings").content(json("""
                {'clientName':'Phạm Thu Hà','type':'Thử Váy / Vest','contractId':'%s','eventDate':'%s','eventTime':'%s'}
                """.formatted(contractId, date, time))), token), "$.data.id");
    }

    /** CR-15 */
    @Test
    void theDetailListsTheContractsSessionsByDateAndTime() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 0);
        createContractBooking(admin, createContract(admin, uniquePhone(), 10_000_000, 0));
        LocalDate day = uniqueFutureDate();
        String late = session(admin, id, day, "14:00");
        String next = session(admin, id, day.plusDays(1), "08:00");
        String early = session(admin, id, day, "09:00");
        sql.update("update bookings set status = 'CANCELLED' where id = ?", UUID.fromString(next));

        String detail = detail(id);
        assertThat(JsonPath.<List<String>>read(detail, "$.data.bookings[*].id")).containsExactly(early, late, next);
        assertThat(read(detail, "$.data.bookings[2].status")).isEqualTo("CANCELLED");
        String number = read(detail, "$.data.contract.contractNumber");
        assertThat(read(body(get("/api/v1/admin/bookings/calendar?view=day&date=" + day), admin), "$.data[0].contractNumber")).isEqualTo(number);
    }

    /** CR-15: the contract doesn't open up a calendar the caller may not see */
    @Test
    void withoutBookingViewAllTheDetailListsOnlyTheCallersSessions() throws Exception {
        String id = createContract(admin, uniquePhone(), 10_000_000, 0);
        LocalDate day = uniqueFutureDate();
        session(admin, id, day, "09:00");
        String own = session(staffToken(), id, day, "14:00");

        assertThat(JsonPath.<List<String>>read(body(get(CONTRACTS + id), staffToken()), "$.data.bookings[*].id")).containsExactly(own);
    }
}
