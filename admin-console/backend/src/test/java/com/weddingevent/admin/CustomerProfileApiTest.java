package com.weddingevent.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** CR-25: who looks after a customer (FN-ADM-CRM-01) and the customer's profile (FN-ADM-CRM-02) */
class CustomerProfileApiTest extends IntegrationTest {

    private String staffProfileOf(String token) throws Exception {
        return read(body(get("/api/v1/admin/auth/me"), token), "$.data.staffId");
    }

    private String pipelineItem(String token, String leadId) throws Exception {
        List<Object> found = JsonPath.read(body(get("/api/v1/admin/crm/pipeline"), token), "$.data[?(@.id=='%s')]".formatted(leadId));
        assertThat(found).hasSize(1);
        return com.jayway.jsonpath.JsonPath.parse(found.getFirst()).jsonString();
    }

    @Test
    void theCreatorLooksAfterTheNewCustomerAndTheCardShowsTheMainContract() throws Exception {
        String staff = staffToken();
        String phone = uniquePhone();
        String id = createLead(staff, phone);

        String item = pipelineItem(staff, id);
        assertThat(read(item, "$.assigneeId")).isEqualTo(staffProfileOf(staff));
        assertThat(read(item, "$.assigneeName")).isNotBlank();
        assertThat(read(item, "$.contract")).isEqualTo("null");
        assertThat(read(item, "$.contractCount")).isEqualTo("0");

        String contractId = createContract(adminToken(), phone, 20_000_000, 6_000_000);
        item = pipelineItem(staff, id);
        assertThat(read(item, "$.contract.id")).isEqualTo(contractId);
        assertThat(read(item, "$.contract.contractNumber")).startsWith("HD-");
        assertThat(read(item, "$.contract.paidAmount")).isEqualTo("6000000");
        assertThat(read(item, "$.contract.totalAmount")).isEqualTo("20000000");
        assertThat(read(item, "$.contractCount")).isEqualTo("1");

        // A manager without a staff profile leaves the customer unassigned
        String unassigned = createLead(adminToken(), uniquePhone());
        assertThat(read(pipelineItem(staff, unassigned), "$.assigneeId")).isEqualTo("null");
    }

    @Test
    void theContractShowsWhoLooksAfterItsCustomer() throws Exception {
        String staff = staffToken();
        String admin = adminToken();
        String phone = uniquePhone();
        String lead = createLead(staff, phone);
        String assignee = read(pipelineItem(staff, lead), "$.assigneeName");

        String contract = createContract(admin, phone, 10_000_000, 1_000_000);
        mvc.perform(authed(get("/api/v1/admin/contracts/" + contract), staff))
                .andExpect(jsonPath("$.data.contract.assigneeName").value(assignee));
        mvc.perform(authed(get("/api/v1/admin/contracts"), admin))
                .andExpect(jsonPath("$.data[?(@.id=='%s')].assigneeName".formatted(contract)).value(assignee));

        // CR-32: a customer nobody looks after yet gives no name
        String other = uniquePhone();
        createLead(admin, other);
        String unassigned = createContract(admin, other, 10_000_000, 0);
        mvc.perform(authed(get("/api/v1/admin/contracts/" + unassigned), admin))
                .andExpect(jsonPath("$.data.contract.assigneeName").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void onlyTheAssigneeOrWhoeverHandsCustomersOverMovesTheCard() throws Exception {
        String admin = adminToken();
        String staff = staffToken();
        String mine = staffProfileOf(staff);
        List<String> profiles = JsonPath.read(body(get("/api/v1/admin/staff"), admin), "$.data[*].id");
        String someoneElse = profiles.stream().filter(id -> !id.equals(mine)).findFirst().orElseThrow();
        String lead = createLead(admin, uniquePhone());
        String stage = "/api/v1/admin/crm/customers/" + lead + "/stage";

        // CR-35: nobody looks after the customer yet, so any CUSTOMER_MANAGE account may move it
        mvc.perform(authed(patch(stage), staff).content(json("{'stage':'IN_CONSULTATION'}"))).andExpect(status().isOk());

        mvc.perform(authed(patch("/api/v1/admin/crm/customers/" + lead + "/assignee"), admin)
                .content(json("{'assigneeId':'%s'}".formatted(someoneElse)))).andExpect(status().isOk());
        mvc.perform(authed(patch(stage), staff).content(json("{'stage':'AWAITING_DEPOSIT'}")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Khách này do ")));
        mvc.perform(authed(patch(stage), admin).content(json("{'stage':'AWAITING_DEPOSIT'}"))).andExpect(status().isOk());

        // the assignee moves their own customer
        String own = createLead(staff, uniquePhone());
        mvc.perform(authed(patch("/api/v1/admin/crm/customers/" + own + "/stage"), staff).content(json("{'stage':'IN_CONSULTATION'}")))
                .andExpect(status().isOk());
    }

    @Test
    void aCustomerWhoPaidADepositCannotGoBackBeforeIt() throws Exception {
        String admin = adminToken();
        String phone = uniquePhone();
        String lead = createLead(admin, phone);
        createContract(admin, phone, 10_000_000, 3_000_000);
        String stage = "/api/v1/admin/crm/customers/" + lead + "/stage";
        for (String earlier : List.of("NEW_LEAD", "IN_CONSULTATION", "AWAITING_DEPOSIT")) {
            mvc.perform(authed(patch(stage), admin).content(json("{'stage':'%s'}".formatted(earlier))))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
        }
        mvc.perform(authed(patch(stage), admin).content(json("{'stage':'COMPLETED'}"))).andExpect(status().isOk());

        // a draft (no deposit yet) does not lock the earlier stages
        String draftPhone = uniquePhone();
        String draftLead = createLead(admin, draftPhone);
        createContract(admin, draftPhone, 10_000_000, 0);
        mvc.perform(authed(patch("/api/v1/admin/crm/customers/" + draftLead + "/stage"), admin).content(json("{'stage':'IN_CONSULTATION'}")))
                .andExpect(status().isOk());
    }

    @Test
    void handingACustomerOverNeedsThePermissionAndTellsTheNewAssignee() throws Exception {
        String admin = adminToken();
        String staff = staffToken();
        String id = createLead(admin, uniquePhone());
        String url = "/api/v1/admin/crm/customers/" + id + "/assignee";
        String profile = staffProfileOf(staff);

        mvc.perform(authed(patch(url), staff).content(json("{'assigneeId':'%s'}".formatted(profile)))).andExpect(status().isForbidden());
        mvc.perform(authed(patch(url), admin).content(json("{'assigneeId':'%s'}".formatted(UUID.randomUUID()))))
                .andExpect(status().isNotFound());

        mvc.perform(authed(patch(url), admin).content(json("{'assigneeId':'%s'}".formatted(profile))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assigneeId").value(profile));
        mvc.perform(authed(get("/api/v1/admin/notifications"), staff))
                .andExpect(jsonPath("$.data[?(@.title=='Bạn được giao khách 👤')].description", hasItem(containsString("Khách Hành Trình"))));

        mvc.perform(authed(patch(url), admin).content(json("{'assigneeId':null}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.assigneeId").doesNotExist());
    }

    @Test
    void theProfileHoldsContractsBookingsAndTheTimeline() throws Exception {
        String admin = adminToken();
        String phone = uniquePhone();
        String id = createLead(admin, phone);
        String base = "/api/v1/admin/crm/customers/" + id;

        mvc.perform(authed(put(base), admin).content(json("{'name':'Lê Minh Thư','phone':'%s','hasZalo':false,'interest':'Gói Kim Cương'}".formatted(phone))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Lê Minh Thư"));
        mvc.perform(authed(put(base), admin).content(json("{'name':'','phone':'123'}"))).andExpect(status().isBadRequest());

        mvc.perform(authed(post(base + "/activities"), admin).content(json("{'channel':'CALL','content':'Khách hẹn thứ 7 qua xem váy'}")))
                .andExpect(status().isCreated());
        mvc.perform(authed(post(base + "/activities"), admin).content(json("{'channel':'CALL','content':' '}")))
                .andExpect(status().isBadRequest());
        mvc.perform(authed(patch(base + "/stage"), admin).content(json("{'stage':'IN_CONSULTATION'}"))).andExpect(status().isOk());

        String contractId = createContract(admin, phone, 10_000_000, 0);
        String bookingId = createContractBooking(admin, contractId);

        String profile = body(get(base), admin);
        assertThat(read(profile, "$.data.name")).isEqualTo("Lê Minh Thư");
        assertThat(read(profile, "$.data.contracts[0].id")).isEqualTo(contractId);
        assertThat(read(profile, "$.data.bookings[0].id")).isEqualTo(bookingId);
        List<String> channels = JsonPath.read(profile, "$.data.activities[*].channel");
        List<String> contents = JsonPath.read(profile, "$.data.activities[*].content");
        assertThat(channels.getFirst()).isEqualTo("SYSTEM");
        assertThat(contents.getFirst()).contains("Đang tư vấn");
        assertThat(contents).contains("Khách hẹn thứ 7 qua xem váy");
        assertThat(contents.getLast()).contains("Tạo khách");
        assertThat(read(profile, "$.data.activities[1].actorName")).isNotBlank();

        mvc.perform(authed(get("/api/v1/admin/crm/customers/" + UUID.randomUUID()), admin)).andExpect(status().isNotFound());
    }

    /** A stage moved by a contract is written down too, naming the contract */
    @Test
    void aDepositMovesTheCustomerAndTheTimelineSaysWhy() throws Exception {
        String admin = adminToken();
        String phone = uniquePhone();
        String id = createLead(admin, phone);
        createContract(admin, phone, 10_000_000, 3_000_000);

        String first = read(body(get("/api/v1/admin/crm/customers/" + id), admin), "$.data.activities[0].content");
        assertThat(first).startsWith("Chuyển giai đoạn: Mới hỏi → Đang thực hiện (hợp đồng HD-");
    }
}
