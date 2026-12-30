package com.weddingevent.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** CR-27: reservations linked to a booking, contract or customer; approval; pickup and return (FN-ADM-ASSET-01/03/04). */
class ReservationApiTest extends IntegrationTest {

    private static final String ASSETS = "/api/v1/admin/assets";
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));

    private String admin;
    private String staff;

    @BeforeEach
    void signIn() throws Exception {
        admin = adminToken();
        staff = staffToken();
    }

    /** A new dress of its own size, so availability lists only it; returns its code */
    private String dress(int buffer) throws Exception {
        String code = "CR" + (char) ('A' + ThreadLocalRandom.current().nextInt(26)) + "-" + ThreadLocalRandom.current().nextInt(100_000, 999_999);
        mvc.perform(authed(post(ASSETS), admin).content(json(
                        "{'code':'%s','name':'Váy %s','category':'DRESS','size':'%s','maintenanceBufferDays':%d}".formatted(code, code, code, buffer))))
                .andExpect(status().isCreated());
        return code;
    }

    private ResultActions reserve(String token, String code, LocalDate start, LocalDate end, String link) throws Exception {
        return mvc.perform(authed(post(ASSETS + "/booking"), token).content(json(
                "{'assetId':'%s','rentalStartDate':'%s','rentalEndDate':'%s'%s}".formatted(code, start, end, link == null ? "" : "," + link))));
    }

    private String reserved(String token, String code, LocalDate start, LocalDate end, String link) throws Exception {
        return read(reserve(token, code, start, end, link).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8), "$.data.id");
    }

    private ResultActions act(String token, String id, String action, String body) throws Exception {
        return mvc.perform(authed(post(ASSETS + "/reservations/" + id + "/" + action), token).content(json(body)));
    }

    private String assetId(String code) throws Exception {
        return String.valueOf(first(body(get(ASSETS), admin), "$.data[?(@.code=='%s')].id".formatted(code)));
    }

    private Object assetField(String code, String field) throws Exception {
        return first(body(get(ASSETS), admin), "$.data[?(@.code=='%s')].%s".formatted(code, field));
    }

    private List<String> inbox(String token, String mention) throws Exception {
        List<Map<String, Object>> all = JsonPath.read(body(get("/api/v1/admin/notifications"), token), "$.data");
        return all.stream().map(n -> n.get("title") + " | " + n.get("description")).filter(n -> n.contains(mention)).toList();
    }

    @Test
    void aReservationBelongsToOneBookingContractOrCustomer() throws Exception {
        String phone = uniquePhone();
        String lead = createLead(admin, phone);
        String contract = createContract(admin, phone, 10_000_000, 1_000_000);
        String booking = createContractBooking(admin, contract);
        String code = dress(0);
        LocalDate day = uniqueFutureDate();

        String byBooking = reserved(admin, code, day, day, "'bookingId':'" + booking + "'");
        reserved(admin, code, day.plusDays(2), day.plusDays(2), "'contractId':'" + contract + "'");
        String byLead = body(post(ASSETS + "/booking").content(json(
                "{'assetId':'%s','rentalStartDate':'%s','rentalEndDate':'%s','leadId':'%s'}".formatted(code, day.plusDays(4), day.plusDays(4), lead))), admin);
        // CR-30: the customer has a contract, so the item is held for that contract
        assertThat(read(byLead, "$.data.contractId")).isEqualTo(contract);
        assertThat(read(byLead, "$.data.status")).isEqualTo("CONFIRMED");
        reserve(admin, code, day.plusDays(6), day.plusDays(6), "'bookingId':'" + booking + "','leadId':'" + lead + "'")
                .andExpect(status().isBadRequest());

        String ofContract = body(get(ASSETS + "/reservations?contractId=" + contract), admin);
        assertThat(JsonPath.<List<String>>read(ofContract, "$.data[*].id")).hasSize(3).contains(byBooking, read(byLead, "$.data.id"));
        assertThat(JsonPath.<List<String>>read(ofContract, "$.data[*].contractNumber")).containsOnly(read(ofContract, "$.data[0].contractNumber"));
        assertThat(read(ofContract, "$.data[0].clientName")).isEqualTo("Phạm Thu Hà");
        mvc.perform(authed(get(ASSETS + "/reservations?bookingId=" + booking), admin)).andExpect(jsonPath("$.data.length()").value(1));
        mvc.perform(authed(get(ASSETS + "/reservations"), admin)).andExpect(status().isBadRequest());
        mvc.perform(authed(get(ASSETS + "/" + assetId(code) + "/reservations"), staff))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].startDate").value(day.plusDays(4).toString()));

        // Cancelling the contract frees what was held through it and through its sessions
        mvc.perform(authed(post("/api/v1/admin/contracts/" + contract + "/cancel"), admin)
                .content(json("{'version':%s,'reason':'Khách hoãn','refundAmount':0}".formatted(read(body(get("/api/v1/admin/contracts/" + contract), admin), "$.data.version")))))
                .andExpect(status().isOk());
        mvc.perform(authed(get(ASSETS + "/reservations?contractId=" + contract), admin)).andExpect(jsonPath("$.data.length()").value(0));
        reserve(admin, code, day, day, "'contractId':'" + contract + "'").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONTRACT_LOCKED"));
        reserve(admin, code, day, day, "'bookingId':'" + booking + "'").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
        reserved(admin, code, day, day, null);
    }

    @Test
    void whatWasHeldForTheCustomerBeforeTheContractShowsOnTheContract() throws Exception {
        String phone = uniquePhone();
        String lead = createLead(admin, phone);
        String code = dress(0);
        LocalDate day = uniqueFutureDate();
        String held = reserved(admin, code, day, day, "'leadId':'" + lead + "'");

        String contract = createContract(admin, phone, 10_000_000, 1_000_000);
        String ofContract = body(get(ASSETS + "/reservations?contractId=" + contract), admin);
        assertThat(JsonPath.<List<String>>read(ofContract, "$.data[*].id")).containsExactly(held);
        // a cancelled contract no longer lists what is still held for the customer
        mvc.perform(authed(post("/api/v1/admin/contracts/" + contract + "/cancel"), admin)
                .content(json("{'version':%s,'reason':'Khách hoãn','refundAmount':0}".formatted(read(body(get("/api/v1/admin/contracts/" + contract), admin), "$.data.version")))))
                .andExpect(status().isOk());
        mvc.perform(authed(get(ASSETS + "/reservations?contractId=" + contract), admin)).andExpect(jsonPath("$.data.length()").value(0));

        // a finished contract doesn't list what is held for the customer's next wedding
        String returning = uniquePhone();
        String returningLead = createLead(admin, returning);
        String done = createContract(admin, returning, 10_000_000, 10_000_000);
        mvc.perform(authed(post("/api/v1/admin/contracts/" + done + "/deliver"), admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("COMPLETED"));
        reserved(admin, code, day.plusDays(4), day.plusDays(4), "'leadId':'" + returningLead + "'");
        mvc.perform(authed(get(ASSETS + "/reservations?contractId=" + done), admin)).andExpect(jsonPath("$.data.length()").value(0));

        // a customer without a contract keeps the item on the customer
        String other = createLead(admin, uniquePhone());
        String byLead = body(post(ASSETS + "/booking").content(json(
                "{'assetId':'%s','rentalStartDate':'%s','rentalEndDate':'%s','leadId':'%s'}".formatted(code, day.plusDays(2), day.plusDays(2), other))), admin);
        assertThat((Object) JsonPath.read(byLead, "$.data.contractId")).isNull();
        assertThat(read(byLead, "$.data.clientName")).isEqualTo("Khách Hành Trình");
    }

    @Test
    void staffReservationsWaitForApprovalButHoldTheItem() throws Exception {
        String code = dress(1);
        LocalDate day = uniqueFutureDate();
        String id = reserved(staff, code, day, day, null);
        mvc.perform(authed(get(ASSETS + "/" + assetId(code) + "/reservations"), admin)).andExpect(jsonPath("$.data[0].status").value("PENDING"));
        reserve(admin, code, day.plusDays(1), day.plusDays(1), null).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ASSET_NOT_AVAILABLE"));
        assertThat(inbox(admin, code)).singleElement().asString().startsWith("Giữ đồ chờ duyệt");
        assertThat(JsonPath.<List<String>>read(body(get(ASSETS + "/handover"), admin), "$.data.pending[*].id")).contains(id);

        act(staff, id, "approve", "{}").andExpect(status().isForbidden());
        act(staff, id, "pickup", "{}").andExpect(status().isConflict());
        act(admin, id, "approve", "{}").andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CONFIRMED"));
        act(admin, id, "approve", "{}").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
        assertThat(inbox(staff, code)).anyMatch(n -> n.startsWith("Giữ đồ đã duyệt"));
    }

    @Test
    void staffCancelTheirOwnAndARejectionTellsWhy() throws Exception {
        String code = dress(0);
        LocalDate day = uniqueFutureDate();
        String byAdmin = reserved(admin, code, day, day, null);
        act(staff, byAdmin, "cancel", "{}").andExpect(status().isForbidden());

        String own = reserved(staff, code, day.plusDays(2), day.plusDays(2), null);
        act(staff, own, "cancel", "{}").andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CANCELLED"));
        act(staff, own, "cancel", "{}").andExpect(status().isConflict());

        String rejected = reserved(staff, code, day.plusDays(2), day.plusDays(2), null);
        act(admin, rejected, "cancel", "{'reason':'%s'}".formatted("x".repeat(201))).andExpect(status().isBadRequest());
        act(admin, rejected, "cancel", "{'reason':'Váy để chụp lookbook'}").andExpect(status().isOk());
        assertThat(inbox(staff, code)).anyMatch(n -> n.startsWith("Giữ đồ bị hủy") && n.contains("Váy để chụp lookbook"));
        reserved(admin, code, day.plusDays(2), day.plusDays(2), null);
    }

    @Test
    void pickupAndReturnFollowWhatReallyHappens() throws Exception {
        String code = dress(2);
        String later = reserved(admin, code, TODAY.plusDays(10), TODAY.plusDays(11), null);
        act(admin, later, "pickup", "{}").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));

        String id = reserved(admin, code, TODAY, TODAY.plusDays(3), null);
        assertThat(JsonPath.<List<String>>read(body(get(ASSETS + "/handover"), admin), "$.data.toPickup[*].id")).contains(id);
        act(staff, id, "pickup", "{}").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PICKED_UP"))
                .andExpect(jsonPath("$.data.pickedUpByName").value("Hương Sale"));
        act(staff, id, "pickup", "{}").andExpect(status().isConflict());
        assertThat(assetField(code, "status")).isEqualTo("IN_USE");

        act(staff, id, "return", "{'returnDate':'%s','condition':'OK'}".formatted(TODAY.minusDays(1))).andExpect(status().isBadRequest());
        act(staff, id, "return", "{'returnDate':'%s','condition':'OK'}".formatted(TODAY.plusDays(1))).andExpect(status().isBadRequest());
        act(staff, id, "return", "{'returnDate':'%s','condition':'WET'}".formatted(TODAY)).andExpect(status().isBadRequest());
        // Back early: the cleaning starts now, and the item is free two days later
        act(staff, id, "return", "{'returnDate':'%s','condition':'OK','note':'Sạch'}".formatted(TODAY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RETURNED"))
                .andExpect(jsonPath("$.data.endDate").value(TODAY.toString()))
                .andExpect(jsonPath("$.data.lockEndDate").value(TODAY.plusDays(2).toString()))
                .andExpect(jsonPath("$.data.returnNote").value("Sạch"));
        assertThat(assetField(code, "status")).isEqualTo("MAINTENANCE");
        assertThat(assetField(code, "outOfService")).isEqualTo(false);
        reserved(admin, code, TODAY.plusDays(3), TODAY.plusDays(3), null);
        act(admin, id, "cancel", "{}").andExpect(status().isConflict());
    }

    @Test
    void aLateReturnKeepsTheItemLockedAndWarnsAboutTheNextRental() throws Exception {
        String code = dress(2);
        String id = reserved(admin, code, TODAY.minusDays(5), TODAY.minusDays(3), null);
        act(admin, id, "pickup", "{}").andExpect(status().isOk());
        // Due back 3 days ago: still out, so it is busy until today + 2 days of cleaning
        String next = reserved(admin, code, TODAY.plusDays(4), TODAY.plusDays(5), null);
        reserve(admin, code, TODAY.plusDays(1), TODAY.plusDays(1), null).andExpect(status().isConflict());
        String availability = body(get(ASSETS + "/availability?category=DRESS&size=" + code.toLowerCase() + "&startDate=" + TODAY.plusDays(1) + "&endDate=" + TODAY.plusDays(1)), admin);
        assertThat(read(availability, "$.data[0].available")).isEqualTo("false");
        assertThat(read(availability, "$.data[0].busyUntil")).isEqualTo(TODAY.plusDays(2).toString());
        assertThat(JsonPath.<List<String>>read(availability, "$.data[*].code")).containsExactly(code);
        assertThat(JsonPath.<List<String>>read(body(get(ASSETS + "/handover"), admin), "$.data.overdueReturns[*].id")).contains(id);
        assertThat(assetField(code, "status")).isEqualTo("IN_USE");

        // Another customer's rental can't be handed over while the item is still out
        sqlConfirmStart(next);
        act(admin, next, "pickup", "{}").andExpect(status().isConflict());

        act(admin, id, "return", "{'returnDate':'%s','condition':'OK'}".formatted(TODAY)).andExpect(status().isOk());
        assertThat(inbox(admin, code)).anyMatch(n -> n.startsWith("Ảnh hưởng lịch thuê kế tiếp"));
    }

    /** Moves a reservation's start to today, so it can be picked up */
    private void sqlConfirmStart(String reservationId) {
        sql.update("update asset_reservations set start_date = ? where id = ?", TODAY, java.util.UUID.fromString(reservationId));
    }

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.jdbc.core.JdbcTemplate sql;

    @Test
    void aDamagedItemIsOutOfServiceUntilMarkedRepaired() throws Exception {
        String code = dress(0);
        String later = reserved(admin, code, TODAY.plusDays(20), TODAY.plusDays(20), null);
        String id = reserved(admin, code, TODAY, TODAY, null);
        act(staff, id, "pickup", "{}").andExpect(status().isOk());
        act(staff, id, "return", "{'returnDate':'%s','condition':'NEEDS_REPAIR','note':'Rách đuôi'}".formatted(TODAY)).andExpect(status().isOk());
        assertThat(assetField(code, "outOfService")).isEqualTo(true);
        assertThat(assetField(code, "status")).isEqualTo("MAINTENANCE");
        assertThat(inbox(admin, code)).anyMatch(n -> n.startsWith("Ảnh hưởng lịch thuê kế tiếp"));

        LocalDate day = TODAY.plusDays(30);
        reserve(admin, code, day, day, null).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ASSET_NOT_AVAILABLE"));
        String availability = body(get(ASSETS + "/availability?category=DRESS&size=" + code + "&startDate=" + day + "&endDate=" + day), admin);
        assertThat(read(availability, "$.data[0].available")).isEqualTo("false");
        assertThat(read(availability, "$.data[0].busyUntil")).isEqualTo("null");
        sqlConfirmStart(later);
        act(admin, later, "pickup", "{}").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ASSET_NOT_AVAILABLE"));

        String url = ASSETS + "/" + assetId(code) + "/status";
        mvc.perform(authed(patch(url), staff).content(json("{'status':'AVAILABLE'}"))).andExpect(status().isForbidden());
        mvc.perform(authed(patch(url), admin).content(json("{'status':'IN_USE'}"))).andExpect(status().isBadRequest());
        mvc.perform(authed(patch(url), admin).content(json("{'status':'AVAILABLE'}")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.outOfService").value(false));
        reserved(admin, code, day, day, null);
    }
}
