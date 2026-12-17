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
            case FINANCE_VIEW -> List.of(get(api + "/financials/transactions"), get(api + "/financials/summary"));
            case FINANCE_CREATE -> List.of(post(api + "/financials/transactions"));
            case BOOKING_CREATE -> List.of(post(api + "/bookings"));
            case ASSET_CREATE -> List.of(post(api + "/assets"));
            case ASSET_RESERVE -> List.of(post(api + "/assets/booking"));
            case STAFF_CREATE -> List.of(post(api + "/staff"));
            case TASK_MANAGE -> List.of(get(api + "/staff/" + id + "/tasks"), post(api + "/staff/" + id + "/tasks"),
                    patch(api + "/staff/tasks/" + id), delete(api + "/staff/tasks/" + id));
            case CUSTOMER_MANAGE -> List.of(post(api + "/crm/customers"), patch(api + "/crm/customers/" + id + "/stage"));
            // These two change what a call does, not whether it is allowed
            case BOOKING_VIEW_ALL, BOOKING_APPROVE -> List.of();
        };
    }

    @ParameterizedTest
    @EnumSource(value = Permission.class, names = {"BOOKING_VIEW_ALL", "BOOKING_APPROVE"}, mode = Mode.EXCLUDE)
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
        String booking = booking(uniqueFutureDate());
        String withoutApproval = account(EnumSet.complementOf(EnumSet.of(Permission.BOOKING_APPROVE))).token();
        mvc.perform(authed(patch("/api/v1/admin/bookings/" + booking + "/status"), withoutApproval).content(json("{'status':'CONFIRMED'}")))
                .andExpect(status().isForbidden());

        moveBooking(account(Set.of(Permission.BOOKING_APPROVE)).token(), booking, "CONFIRMED");
    }

    @Test
    void theLeaderTemplateCreatesContractsButCannotTouchPackages() throws Exception {
        String leader = account(Arrays.asList(Permission.CONTRACT_CREATE, Permission.CONTRACT_DELIVER, Permission.BOOKING_VIEW_ALL,
                Permission.BOOKING_CREATE, Permission.BOOKING_APPROVE, Permission.ASSET_CREATE, Permission.ASSET_RESERVE,
                Permission.TASK_MANAGE, Permission.CUSTOMER_MANAGE)).token();
        String contract = createContract(leader, uniquePhone(), 10_000_000, 3_000_000);
        assertThat(contractField(leader, contract, "id")).isEqualTo(contract);

        String pkg = read(body(get("/api/v1/admin/packages"), leader), "$.data[0].id");
        mvc.perform(authed(patch("/api/v1/admin/packages/" + pkg + "/active"), leader).content(json("{'isActive':false}")))
                .andExpect(status().isForbidden());
    }

    /** An unassigned booking made by the manager: only "view all" shows it to someone else */
    private String booking(LocalDate date) throws Exception {
        String created = mvc.perform(authed(post("/api/v1/admin/bookings"), adminToken()).content(json(
                        "{'clientName':'Khách Quyền','type':'Tư vấn','eventDate':'%s','eventTime':'10:00','staffIds':[]}".formatted(date))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return read(created, "$.data.id");
    }
}
