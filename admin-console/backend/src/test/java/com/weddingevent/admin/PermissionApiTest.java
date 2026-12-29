package com.weddingevent.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.weddingevent.common.domain.enums.Permission;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.EnumSource.Mode;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** CR-22: what a ROLE_STAFF account may do is its own list of permissions, checked on every request */
class PermissionApiTest extends IntegrationTest {

    private static final String PASSWORD = "MatKhauMoi1";

    private record Account(String id, String staffId, String token) {}

    private static String list(Collection<Permission> permissions) {
        return permissions.stream().map(p -> "'" + p + "'").collect(Collectors.joining(",", "[", "]"));
    }

    /** {@code permissions} is the JSON field with its comma, or empty to leave it out */
    private String created(String role, String permissions) throws Exception {
        return mvc.perform(authed(post("/api/v1/admin/users"), adminToken()).content(json(
                        "{'email':'q-%s@lumiere.vn','name':'Trần Quyền','role':'%s','phone':'%s'%s}"
                                .formatted(UUID.randomUUID(), role, uniquePhone(), permissions))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private Account account(Collection<Permission> permissions) throws Exception {
        String created = created("ROLE_STAFF", ",'permissions':" + list(permissions));
        String temporary = read(created, "$.data.temporaryPassword");
        String changed = body(post("/api/v1/admin/auth/change-password").content(json(
                "{'currentPassword':'%s','newPassword':'%s'}".formatted(temporary, PASSWORD))),
                login(read(created, "$.data.user.email"), temporary));
        return new Account(read(created, "$.data.user.id"), read(created, "$.data.user.staffId"), read(changed, "$.data.accessToken"));
    }

    private String update(Account a, String role, String permissions) throws Exception {
        return mvc.perform(authed(patch("/api/v1/admin/users/" + a.id()), adminToken()).content(json(
                        "{'name':'Trần Quyền','role':'%s','isActive':true,'staffId':'%s'%s}".formatted(role, a.staffId(), permissions))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static List<String> permissions(String body, String path) {
        return JsonPath.read(body, path);
    }

    private static String[] names(Collection<Permission> permissions) {
        return permissions.stream().map(Enum::name).toArray(String[]::new);
    }

    /** Requests each permission opens; empty bodies and unknown ids, so an allowed call changes nothing */
    private static List<MockHttpServletRequestBuilder> guarded(Permission permission) {
        String id = UUID.randomUUID().toString();
        String api = "/api/v1/admin";
        return switch (permission) {
            case DASHBOARD_VIEW -> List.of(get(api + "/dashboard/stats"), get(api + "/dashboard/revenue-chart"));
            case PACKAGE_CREATE -> List.of(post(api + "/packages"));
            case PACKAGE_UPDATE -> List.of(put(api + "/packages/" + id));
            case PACKAGE_TOGGLE -> List.of(patch(api + "/packages/" + id + "/active"));
            case PACKAGE_DELETE -> List.of(delete(api + "/packages/" + id));
            case CONTRACT_CREATE -> List.of(post(api + "/contracts"));
            case CONTRACT_DELIVER -> List.of(post(api + "/contracts/" + id + "/deliver"), post(api + "/contracts/" + id + "/revoke-link"));
            case CONTRACT_UPDATE -> List.of(put(api + "/contracts/" + id));
            case CONTRACT_PAYMENT -> List.of(post(api + "/contracts/" + id + "/payments"));
            case CONTRACT_CANCEL -> List.of(post(api + "/contracts/" + id + "/cancel"));
            case FINANCE_VIEW -> List.of(get(api + "/financials/transactions"), get(api + "/financials/summary"));
            case FINANCE_CREATE -> List.of(post(api + "/financials/transactions"));
            case BOOKING_CREATE -> List.of(post(api + "/bookings"));
            case ASSET_CREATE -> List.of(post(api + "/assets"), patch(api + "/assets/" + id + "/status"), post(api + "/assets/import"));
            case ASSET_RESERVE -> List.of(post(api + "/assets/booking"), post(api + "/assets/reservations/" + id + "/pickup"),
                    post(api + "/assets/reservations/" + id + "/return"));
            case ASSET_APPROVE -> List.of(post(api + "/assets/reservations/" + id + "/approve"));
            case STAFF_CREATE -> List.of(post(api + "/staff"));
            case TASK_MANAGE -> List.of(get(api + "/staff/" + id + "/tasks"), post(api + "/staff/" + id + "/tasks"),
                    patch(api + "/staff/tasks/" + id), delete(api + "/staff/tasks/" + id));
            case CUSTOMER_MANAGE -> List.of(post(api + "/crm/customers"), patch(api + "/crm/customers/" + id + "/stage"),
                    put(api + "/crm/customers/" + id), post(api + "/crm/customers/" + id + "/activities"));
            case CUSTOMER_ASSIGN -> List.of(patch(api + "/crm/customers/" + id + "/assignee"));
            case SUPPLIER_MANAGE -> List.of(post(api + "/suppliers"), put(api + "/suppliers/" + id), delete(api + "/suppliers/" + id));
            case BOOKING_APPROVE -> List.of(post(api + "/bookings/" + id + "/reject"));
            // Changes what a call returns, not whether it is allowed
            case BOOKING_VIEW_ALL -> List.of();
        };
    }

    @ParameterizedTest
    @EnumSource(value = Permission.class, names = "BOOKING_VIEW_ALL", mode = Mode.EXCLUDE)
    void eachPermissionOpensExactlyItsOwnCalls(Permission permission) throws Exception {
        String everythingElse = account(EnumSet.complementOf(EnumSet.of(permission))).token();
        String onlyThis = account(Set.of(permission)).token();

        for (MockHttpServletRequestBuilder call : guarded(permission)) {
            mvc.perform(authed(call, everythingElse).content("{}"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
        for (MockHttpServletRequestBuilder call : guarded(permission)) {
            assertThat(mvc.perform(authed(call, onlyThis).content("{}")).andReturn().getResponse().getStatus())
                    .isIn(200, 400, 404);
        }
    }

    /** CR-27: whoever only approves can still reject someone else's reservation, and nothing more on items */
    @Test
    void anApproverWithoutReservingCanRejectButNotReserve() throws Exception {
        String approver = account(Set.of(Permission.ASSET_APPROVE)).token();
        String admin = adminToken();
        String code = "APR-" + String.format("%06d", new java.util.Random().nextInt(1_000_000));
        mvc.perform(authed(post("/api/v1/admin/assets"), admin).content(json(
                "{'code':'%s','name':'Váy Duyệt','category':'DRESS','size':'M','maintenanceBufferDays':0}".formatted(code)))).andExpect(status().isCreated());
        String reserve = json("{'assetId':'%s','rentalStartDate':'%s','rentalEndDate':'%s'}".formatted(code, uniqueFutureDate(), uniqueFutureDate()));
        String id = read(body(post("/api/v1/admin/assets/booking").content(reserve), admin), "$.data.id");

        mvc.perform(authed(post("/api/v1/admin/assets/booking"), approver).content(reserve)).andExpect(status().isForbidden());
        mvc.perform(authed(post("/api/v1/admin/assets/reservations/" + id + "/pickup"), approver)).andExpect(status().isForbidden());
        mvc.perform(authed(post("/api/v1/admin/assets/reservations/" + id + "/cancel"), approver).content(json("{'reason':'Trùng lookbook'}")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    @Test
    void accountsAndSettingsStayWithTheManagerWhateverIsGranted() throws Exception {
        String all = account(EnumSet.allOf(Permission.class)).token();
        mvc.perform(authed(get("/api/v1/admin/users"), all)).andExpect(status().isForbidden());
        mvc.perform(authed(post("/api/v1/admin/users"), all).content("{}")).andExpect(status().isForbidden());
        mvc.perform(authed(put("/api/v1/admin/settings/studio"), all).content("{}")).andExpect(status().isForbidden());
        mvc.perform(authed(get("/api/v1/admin/settings/zalo-oa"), all)).andExpect(status().isForbidden());
    }

    @Test
    void aChangeAppliesToTheNextRequestOfTheSameSession() throws Exception {
        Account a = account(Set.of(Permission.PACKAGE_CREATE));
        mvc.perform(authed(post("/api/v1/admin/packages"), a.token()).content("{}")).andExpect(status().isBadRequest());

        String updated = update(a, "ROLE_STAFF", ",'permissions':['FINANCE_VIEW']");
        assertThat(permissions(updated, "$.data.permissions")).containsExactly("FINANCE_VIEW");

        mvc.perform(authed(post("/api/v1/admin/packages"), a.token()).content("{}")).andExpect(status().isForbidden());
        mvc.perform(authed(get("/api/v1/admin/financials/summary"), a.token())).andExpect(status().isOk());
        assertThat(permissions(body(get("/api/v1/admin/auth/me"), a.token()), "$.data.permissions")).containsExactly("FINANCE_VIEW");
    }

    @Test
    void aStaffAccountStartsWithTheStaffTemplate() throws Exception {
        assertThat(permissions(created("ROLE_STAFF", ""), "$.data.user.permissions"))
                .containsExactly("BOOKING_CREATE", "ASSET_RESERVE", "CUSTOMER_MANAGE");
        assertThat(permissions(body(get("/api/v1/admin/auth/me"), staffToken()), "$.data.permissions"))
                .containsExactly("BOOKING_CREATE", "ASSET_RESERVE", "CUSTOMER_MANAGE");
    }

    @Test
    void aManagerAlwaysHasEveryPermission() throws Exception {
        String[] all = names(EnumSet.allOf(Permission.class));
        assertThat(permissions(created("ROLE_ADMIN", ",'permissions':[]"), "$.data.user.permissions")).containsExactly(all);
        assertThat(permissions(body(get("/api/v1/admin/auth/me"), adminToken()), "$.data.permissions")).containsExactly(all);
    }

    /** Web tabs opened before this version don't send the field */
    @Test
    void leavingPermissionsOutKeepsThem() throws Exception {
        Account a = account(Set.of(Permission.ASSET_CREATE));
        assertThat(permissions(update(a, "ROLE_STAFF", ""), "$.data.permissions")).containsExactly("ASSET_CREATE");
    }

    /** Nothing of the manager's, or of the time before, comes back silently */
    @Test
    void aDemotedManagerGetsTheStaffTemplate() throws Exception {
        Account a = account(Set.of(Permission.FINANCE_VIEW));
        update(a, "ROLE_ADMIN", "");
        assertThat(permissions(update(a, "ROLE_STAFF", ""), "$.data.permissions"))
                .containsExactly("BOOKING_CREATE", "ASSET_RESERVE", "CUSTOMER_MANAGE");
    }

    @Test
    void unknownPermissionsAreRejected() throws Exception {
        for (String bad : List.of("['ACCOUNT_MANAGE']", "[null]")) {
            mvc.perform(authed(post("/api/v1/admin/users"), adminToken()).content(json(
                            "{'email':'q-%s@lumiere.vn','name':'X','role':'ROLE_STAFF','phone':'%s','permissions':%s}"
                                    .formatted(UUID.randomUUID(), uniquePhone(), bad))))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void viewAllShowsTheWholeStudiosCalendar() throws Exception {
        LocalDate date = uniqueFutureDate();
        String booking = booking(date);
        MockHttpServletRequestBuilder day = get("/api/v1/admin/bookings/calendar").param("view", "day").param("date", date.toString());

        String all = body(day, account(Set.of(Permission.BOOKING_VIEW_ALL)).token());
        assertThat(first(all, "$.data[?(@.id=='%s')].id".formatted(booking))).isEqualTo(booking);

        String own = body(get("/api/v1/admin/bookings/calendar").param("view", "day").param("date", date.toString()),
                account(EnumSet.complementOf(EnumSet.of(Permission.BOOKING_VIEW_ALL))).token());
        assertThat(permissions(own, "$.data[*].id")).isEmpty();
    }

    @Test
    void approvingIsItsOwnPermission() throws Exception {
        Account sale = account(SALE);
        String booking = read(bookingBy(sale, "Cần Duyệt", uniqueFutureDate(), sale.staffId()), "$.data.id");
        String withoutApproval = account(EnumSet.complementOf(EnumSet.of(Permission.BOOKING_APPROVE))).token();
        mvc.perform(authed(patch("/api/v1/admin/bookings/" + booking + "/status"), withoutApproval).content(json("{'status':'CONFIRMED'}")))
                .andExpect(status().isForbidden());

        moveBooking(account(Set.of(Permission.BOOKING_APPROVE)).token(), booking, "CONFIRMED");
    }

    @Test
    void theLeaderTemplateCreatesContractsButCannotTouchPackages() throws Exception {
        String leader = account(Arrays.asList(Permission.CONTRACT_CREATE, Permission.CONTRACT_UPDATE, Permission.CONTRACT_PAYMENT,
                Permission.CONTRACT_DELIVER, Permission.BOOKING_VIEW_ALL,
                Permission.BOOKING_CREATE, Permission.BOOKING_APPROVE, Permission.ASSET_CREATE, Permission.ASSET_RESERVE,
                Permission.TASK_MANAGE, Permission.CUSTOMER_MANAGE)).token();
        String contract = createContract(leader, uniquePhone(), 10_000_000, 3_000_000);
        assertThat(contractField(leader, contract, "id")).isEqualTo(contract);

        String pkg = read(body(get("/api/v1/admin/packages"), leader), "$.data[0].id");
        mvc.perform(authed(patch("/api/v1/admin/packages/" + pkg + "/active"), leader).content(json("{'isActive':false}")))
                .andExpect(status().isForbidden());
    }

    /** CR-31: "staff Bùi A created a contract but the history didn't say so" */
    @Test
    void aContractCreatedByStaffIsInItsHistoryUnderTheirName() throws Exception {
        String staff = account(Set.of(Permission.CONTRACT_CREATE)).token();
        for (long deposit : new long[] {0, 3_000_000}) {
            String contract = createContract(staff, uniquePhone(), 10_000_000, deposit);
            for (String viewer : List.of(staff, adminToken())) {
                String detail = body(get("/api/v1/admin/contracts/" + contract), viewer);
                List<String> actors = JsonPath.read(detail, "$.data.history[?(@.description =~ /Tạo hợp đồng.*/)].actorName");
                assertThat(actors).as("deposit %d", deposit).containsExactly("Trần Quyền");
            }
        }
    }

    /** An unassigned booking made by the manager: only "view all" shows it to someone else */
    private String booking(LocalDate date) throws Exception {
        String created = mvc.perform(authed(post("/api/v1/admin/bookings"), adminToken()).content(json(
                        "{'clientName':'Khách Quyền','type':'Tư vấn','eventDate':'%s','eventTime':'10:00','staffIds':[]}".formatted(date))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return read(created, "$.data.id");
    }

    private static final Set<Permission> SALE = Permission.STAFF_TEMPLATE;

    /** A booking for the given staff profile at 10:00; returns the response body */
    private String bookingBy(Account creator, String client, LocalDate date, String staffId) throws Exception {
        return mvc.perform(authed(post("/api/v1/admin/bookings"), creator.token()).content(json(
                        "{'clientName':'%s','type':'Thử váy','eventDate':'%s','eventTime':'10:00','staffIds':['%s']}".formatted(client, date, staffId))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    /** "title | description | read" of the caller's notifications that mention the text */
    private List<String> inbox(String token, String mention) throws Exception {
        List<java.util.Map<String, Object>> all = JsonPath.read(body(get("/api/v1/admin/notifications"), token), "$.data");
        return all.stream().map(n -> n.get("title") + " | " + n.get("description") + " | " + n.get("read"))
                .filter(n -> n.contains(mention)).toList();
    }

    @Test
    void aBookingMadeByAnApproverNeedsNoApproval() throws Exception {
        Account approver = account(Set.of(Permission.BOOKING_CREATE, Permission.BOOKING_APPROVE));
        Account sale = account(SALE);
        assertThat(read(bookingBy(approver, "Duyệt Sẵn", uniqueFutureDate(), sale.staffId()), "$.data.status")).isEqualTo("CONFIRMED");
        assertThat(inbox(sale.token(), "Duyệt Sẵn")).singleElement().asString().startsWith("Lịch hẹn mới");
        assertThat(read(bookingBy(sale, "Chờ Người Duyệt", uniqueFutureDate(), sale.staffId()), "$.data.status")).isEqualTo("UPCOMING");
    }

    @Test
    void approversHearAboutAPendingBookingAndItsPeopleAboutTheAnswer() throws Exception {
        Account sale = account(SALE);
        Account assigned = account(SALE);
        Account bystander = account(SALE);
        Account approver = account(Set.of(Permission.BOOKING_APPROVE));
        String booking = read(bookingBy(sale, "Khách Riêng Tư", uniqueFutureDate(), assigned.staffId()), "$.data.id");

        for (String token : List.of(approver.token(), adminToken())) {
            assertThat(inbox(token, "Khách Riêng Tư")).singleElement().asString().startsWith("Lịch hẹn chờ duyệt");
        }
        for (Account other : List.of(sale, assigned, bystander)) {
            assertThat(inbox(other.token(), "Khách Riêng Tư")).isEmpty();
        }

        moveBooking(approver.token(), booking, "CONFIRMED");
        for (Account told : List.of(sale, assigned)) {
            assertThat(inbox(told.token(), "Khách Riêng Tư")).singleElement().asString().startsWith("Lịch hẹn đã duyệt");
        }
        assertThat(inbox(bystander.token(), "Khách Riêng Tư")).isEmpty();
        assertThat(inbox(approver.token(), "Khách Riêng Tư")).hasSize(1);
    }

    @Test
    void readingAPersonalNotificationLeavesTheOthersUnread() throws Exception {
        Account sale = account(SALE);
        Account assigned = account(SALE);
        String booking = read(bookingBy(sale, "Đọc Riêng", uniqueFutureDate(), assigned.staffId()), "$.data.id");
        moveBooking(adminToken(), booking, "CONFIRMED");
        String notification = JsonPath.<List<String>>read(body(get("/api/v1/admin/notifications"), sale.token()),
                "$.data[?(@.description =~ /Đọc Riêng.*/)].id").getFirst();

        mvc.perform(authed(patch("/api/v1/admin/notifications/" + notification + "/read"), assigned.token())).andExpect(status().isNotFound());
        mvc.perform(authed(patch("/api/v1/admin/notifications/read-all"), assigned.token())).andExpect(status().isOk());
        assertThat(inbox(assigned.token(), "Đọc Riêng")).singleElement().asString().endsWith("true");
        assertThat(inbox(sale.token(), "Đọc Riêng")).singleElement().asString().endsWith("false");
        mvc.perform(authed(patch("/api/v1/admin/notifications/" + notification + "/read"), sale.token())).andExpect(status().isOk());
        assertThat(inbox(sale.token(), "Đọc Riêng")).singleElement().asString().endsWith("true");
    }

    @Test
    void aRejectedBookingIsCancelledWithItsReasonAndFreesStaffAndAssets() throws Exception {
        Account sale = account(SALE);
        Account assigned = account(SALE);
        String admin = adminToken();
        LocalDate date = uniqueFutureDate();
        String booking = read(bookingBy(sale, "Bị Từ Chối", date, assigned.staffId()), "$.data.id");
        String code = "TCL-" + String.format("%03d", new java.util.Random().nextInt(100_000));
        mvc.perform(authed(post("/api/v1/admin/assets"), admin).content(json(
                "{'code':'%s','name':'Váy Từ Chối','category':'DRESS','size':'M','maintenanceBufferDays':0}".formatted(code)))).andExpect(status().isCreated());
        String reserve = json("{'assetId':'%s','rentalStartDate':'%s','rentalEndDate':'%s','bookingId':'%s'}".formatted(code, date, date, booking));
        mvc.perform(authed(post("/api/v1/admin/assets/booking"), sale.token()).content(reserve)).andExpect(status().is2xxSuccessful());

        String url = "/api/v1/admin/bookings/" + booking + "/reject";
        mvc.perform(authed(post(url), admin).content(json("{'reason':' '}"))).andExpect(status().isBadRequest());
        mvc.perform(authed(post(url), admin).content(json("{'reason':'%s'}".formatted("x".repeat(201))))).andExpect(status().isBadRequest());
        mvc.perform(authed(post(url), admin).content(json("{'reason':'Team kín lịch'}")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CANCELLED"));
        mvc.perform(authed(post(url), admin).content(json("{'reason':'Lần hai'}")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));

        for (Account told : List.of(sale, assigned)) {
            assertThat(inbox(told.token(), "Bị Từ Chối")).singleElement().asString().startsWith("Lịch hẹn bị từ chối").contains("Team kín lịch");
        }
        // The same person and the same dress are free again
        bookingBy(sale, "Đặt Lại", date, assigned.staffId());
        mvc.perform(authed(post("/api/v1/admin/assets/booking"), sale.token()).content(
                json("{'assetId':'%s','rentalStartDate':'%s','rentalEndDate':'%s'}".formatted(code, date, date)))).andExpect(status().is2xxSuccessful());
    }

    @Test
    void anApprovedBookingCannotBeRejected() throws Exception {
        mvc.perform(authed(post("/api/v1/admin/bookings/" + booking(uniqueFutureDate()) + "/reject"), adminToken())
                        .content(json("{'reason':'Muộn rồi'}")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
    }

    @Test
    void approvingAndRejectingAtOnceLetsOnlyOneThrough() throws Exception {
        Account sale = account(SALE);
        String admin = adminToken();
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            for (int round = 0; round < 5; round++) {
                String url = "/api/v1/admin/bookings/" + read(bookingBy(sale, "Bấm Cùng Lúc", uniqueFutureDate(), sale.staffId()), "$.data.id");
                var start = new java.util.concurrent.CountDownLatch(1);
                var approve = pool.submit(() -> {
                    start.await();
                    return mvc.perform(authed(patch(url + "/status"), admin).content(json("{'status':'CONFIRMED'}"))).andReturn().getResponse().getStatus();
                });
                var reject = pool.submit(() -> {
                    start.await();
                    return mvc.perform(authed(post(url + "/reject"), admin).content(json("{'reason':'Trùng'}"))).andReturn().getResponse().getStatus();
                });
                start.countDown();
                assertThat(List.of(approve.get(), reject.get())).containsExactlyInAnyOrder(200, 409);
            }
        }
    }

    @Test
    void anAssignedTaskIsAnnouncedToItsPersonOnly() throws Exception {
        Account worker = account(SALE);
        Account bystander = account(SALE);
        mvc.perform(authed(post("/api/v1/admin/staff/" + worker.staffId() + "/tasks"), adminToken()).content(json(
                "{'title':'Ủi Váy Cho Khách','dueDate':'%s'}".formatted(uniqueFutureDate())))).andExpect(status().isCreated());
        assertThat(inbox(worker.token(), "Ủi Váy Cho Khách")).singleElement().asString().startsWith("Việc mới được giao");
        assertThat(inbox(bystander.token(), "Ủi Váy Cho Khách")).isEmpty();
    }
}
