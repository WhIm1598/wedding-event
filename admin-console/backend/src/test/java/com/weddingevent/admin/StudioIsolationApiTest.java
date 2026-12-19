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
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/**
 * ADR-0001: studios share one database but never see each other's data (FN-PLT-01..03). Studio A is the demo
 * studio; each test creates its own studio B through the platform API.
 */
class StudioIsolationApiTest extends IntegrationTest {

    private static final String PLATFORM_EMAIL = "platform@lumiere.vn";
    private static final String PLATFORM_PASSWORD = "Platform@123";
    private static final String NEW_PASSWORD = "Matkhaumoi123";

    private record StudioB(String id, String adminEmail, String token) {}

    private String platformToken() throws Exception {
        return login(PLATFORM_EMAIL, PLATFORM_PASSWORD);
    }

    private ResultActions createStudio(String token, String name, String adminEmail) throws Exception {
        return mvc.perform(authed(post("/api/v1/platform/studios"), token)
                .content(json("{'name':'%s','admins':[{'email':'%s','name':'Chủ Studio B'}]}".formatted(name, adminEmail))));
    }

    /** A new studio with its first admin signed in (temporary password already changed) */
    private StudioB studioB() throws Exception {
        String email = "owner-" + UUID.randomUUID() + "@studio-b.vn";
        String created = createStudio(platformToken(), "Studio B " + email.substring(6, 12), email)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String temporary = read(created, "$.data.admins[0].temporaryPassword");
        String first = login(email, temporary);
        String changed = body(post("/api/v1/admin/auth/change-password")
                .content(json("{'currentPassword':'%s','newPassword':'%s'}".formatted(temporary, NEW_PASSWORD))), first);
        return new StudioB(read(created, "$.data.studio.id"), email, read(changed, "$.data.accessToken"));
    }

    private ResultActions loginAttempt(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json("{'email':'%s','password':'%s'}".formatted(email, password))));
    }

    private ResultActions setStatus(String studioId, String status, LocalDate expires) throws Exception {
        String exp = expires == null ? "null" : "'" + expires + "'";
        return mvc.perform(authed(patch("/api/v1/platform/studios/" + studioId), platformToken())
                .content(json("{'status':'%s','subscriptionExpiresAt':%s}".formatted(status, exp))));
    }

    @SuppressWarnings("unchecked")
    private static List<String> ids(String body, String path) {
        return (List<String>) (List<?>) JsonPath.read(body, path);
    }

    @Test
    void onlyThePlatformAdminManagesStudiosAndTheyDontUseStudioRoutes() throws Exception {
        mvc.perform(authed(get("/api/v1/platform/studios"), adminToken())).andExpect(status().isForbidden());
        mvc.perform(authed(get("/api/v1/platform/studios"), staffToken())).andExpect(status().isForbidden());
        mvc.perform(authed(get("/api/v1/admin/contracts"), platformToken())).andExpect(status().isForbidden());
        mvc.perform(authed(get("/api/v1/admin/auth/me"), platformToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ROLE_PLATFORM_ADMIN"));
    }

    @Test
    void aNewStudioStartsEmptyWithItsOwnSettingsAndNumbering() throws Exception {
        StudioB b = studioB();

        mvc.perform(authed(get("/api/v1/admin/settings/studio"), b.token()))
                .andExpect(jsonPath("$.data.name").value(org.hamcrest.Matchers.startsWith("Studio B")));
        mvc.perform(authed(get("/api/v1/admin/packages"), b.token())).andExpect(jsonPath("$.data.length()").value(0));
        mvc.perform(authed(get("/api/v1/admin/staff"), b.token())).andExpect(jsonPath("$.data.length()").value(0));
        mvc.perform(authed(get("/api/v1/admin/contracts"), b.token())).andExpect(jsonPath("$.data.length()").value(0));
        mvc.perform(authed(get("/api/v1/admin/crm/pipeline"), b.token())).andExpect(jsonPath("$.data.length()").value(0));
        mvc.perform(authed(get("/api/v1/admin/assets"), b.token())).andExpect(jsonPath("$.data.length()").value(0));
        mvc.perform(authed(get("/api/v1/admin/financials/transactions"), b.token())).andExpect(jsonPath("$.data.length()").value(0));
        mvc.perform(authed(get("/api/v1/admin/notifications"), b.token())).andExpect(jsonPath("$.data.length()").value(0));
        mvc.perform(authed(get("/api/v1/admin/search?q="), b.token())).andExpect(jsonPath("$.data.length()").value(0));
        String accounts = body(get("/api/v1/admin/users"), b.token());
        assertThat(ids(accounts, "$.data.items[*].email")).containsExactly(b.adminEmail());

        // Codes start over in every studio
        String staff = body(post("/api/v1/admin/staff")
                .content(json("{'name':'Thợ B','phone':'%s','position':'Nhiếp ảnh'}".formatted(uniquePhone()))), b.token());
        assertThat(read(staff, "$.data.code")).isEqualTo("NV-001");
        String pkg = body(post("/api/v1/admin/packages")
                .content(json("{'name':'Gói B','type':'Trọn gói','price':5000000,'features':[]}")), b.token());
        String contract = body(post("/api/v1/admin/contracts").content(json("""
                {'customerName':'Khách B','phone':'%s','customerAddress':'45 Lê Lợi, Q1','eventDate':'2099-11-15','items':[{'servicePackageId':'%s','unitPrice':5000000}],'depositAmount':1000000}
                """.formatted(uniquePhone(), read(pkg, "$.data.id")))), b.token());
        assertThat(read(contract, "$.data.contractNumber")).isEqualTo("HD-001");
        String cashBook = body(get("/api/v1/admin/financials/transactions"), b.token());
        assertThat(ids(cashBook, "$.data[*].code")).containsExactly("TRX-001");
    }

    private static String png(int bytes) {
        return TestImages.png(bytes);
    }

    private static final String B_SETTINGS =
            "'name':'Studio B Logo','address':'1 Đường B','taxCode':'0101','legalRepresentative':'Bê','bankInfo':'STK B','zaloPhone':''";

    /** FN-ADM-SET-01: the form always sends the current logo back; null removes it */
    @Test
    void settingsLogoIsSavedReadAndKeptWhenSentBack() throws Exception {
        StudioB b = studioB();
        String logo = png(10);
        mvc.perform(authed(put("/api/v1/admin/settings/studio"), b.token()).content(json("{" + B_SETTINGS + ",'logo':'" + logo + "'}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logo").value(logo));
        mvc.perform(authed(get("/api/v1/admin/settings/studio"), b.token())).andExpect(jsonPath("$.data.logo").value(logo));
        mvc.perform(authed(put("/api/v1/admin/settings/studio"), b.token())
                        .content(json("{" + B_SETTINGS.replace("1 Đường B", "2 Đường B") + ",'logo':'" + logo + "'}")))
                .andExpect(jsonPath("$.data.address").value("2 Đường B"))
                .andExpect(jsonPath("$.data.logo").value(logo));
        mvc.perform(authed(put("/api/v1/admin/settings/studio"), b.token()).content(json("{" + B_SETTINGS + ",'logo':null}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logo").doesNotExist());
    }

    @Test
    void settingsLogoOfTheWrongTypeIs400() throws Exception {
        StudioB b = studioB();
        mvc.perform(authed(put("/api/v1/admin/settings/studio"), b.token())
                        .content(json("{" + B_SETTINGS + ",'logo':'data:image/webp;base64,AAAA'}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("logo"));
    }

    @Test
    void aStudiosLogoIsItsOwn() throws Exception {
        StudioB b = studioB();
        mvc.perform(authed(put("/api/v1/admin/settings/studio"), b.token()).content(json("{" + B_SETTINGS + ",'logo':'" + png(8) + "'}")))
                .andExpect(status().isOk());
        mvc.perform(authed(get("/api/v1/admin/settings/studio"), adminToken())).andExpect(jsonPath("$.data.logo").doesNotExist());
    }

    private int studioCount() throws Exception {
        return JsonPath.read(body(get("/api/v1/platform/studios"), platformToken()), "$.data.length()");
    }

    private ResultActions postStudio(String jsonBody) throws Exception {
        return mvc.perform(authed(post("/api/v1/platform/studios"), platformToken()).content(json(jsonBody)));
    }

    /** FN-PLT-01: several managers, contract details and the logo in one step */
    @Test
    void aStudioIsCreatedWithTwoManagersDetailsAndLogo() throws Exception {
        String one = "m1-" + UUID.randomUUID() + "@studio-c.vn";
        String two = "m2-" + UUID.randomUUID() + "@studio-c.vn";
        String logo = png(10);
        String created = postStudio("""
                {'name':'Studio C','logo':'%s','address':'12 Lê Lợi',
                 'admins':[{'email':'%s','name':'Quản Lý Một'},{'email':'%s','name':'Quản Lý Hai'}]}
                """.formatted(logo, one, two))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.admins.length()").value(2))
                .andExpect(jsonPath("$.data.admins[0].user.role").value("ROLE_ADMIN"))
                .andExpect(jsonPath("$.data.admins[1].user.role").value("ROLE_ADMIN"))
                .andExpect(jsonPath("$.data.studio.adminCount").value(2))
                .andExpect(jsonPath("$.data.studio.logo").value(logo))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        for (int i = 0; i < 2; i++) {
            String token = login(i == 0 ? one : two, read(created, "$.data.admins[" + i + "].temporaryPassword"));
            String changed = body(post("/api/v1/admin/auth/change-password")
                    .content(json("{'currentPassword':'%s','newPassword':'%s'}".formatted(
                            read(created, "$.data.admins[" + i + "].temporaryPassword"), NEW_PASSWORD))), token);
            mvc.perform(authed(get("/api/v1/admin/settings/studio"), read(changed, "$.data.accessToken")))
                    .andExpect(jsonPath("$.data.address").value("12 Lê Lợi"))
                    .andExpect(jsonPath("$.data.taxCode").value("Chưa cập nhật"))
                    .andExpect(jsonPath("$.data.logo").value(logo));
        }
        String list = body(get("/api/v1/platform/studios"), platformToken());
        assertThat(first(list, "$.data[?(@.id=='%s')].logo".formatted(read(created, "$.data.studio.id")))).isEqualTo(logo);
    }

    @Test
    void anExistingEmailCreatesNothing() throws Exception {
        int before = studioCount();
        String fresh = "new-" + UUID.randomUUID() + "@studio-d.vn";
        postStudio("{'name':'Studio D','admins':[{'email':'%s','name':'Mới'},{'email':'%s','name':'Cũ'}]}".formatted(fresh, ADMIN_EMAIL))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_EXISTS"));
        assertThat(studioCount()).isEqualTo(before);
        loginAttempt(fresh, "anything1").andExpect(status().isUnauthorized());
    }

    @Test
    void badManagerListsAre400() throws Exception {
        int before = studioCount();
        postStudio("{'name':'Studio E','admins':[]}").andExpect(status().isBadRequest());
        postStudio("{'name':'Studio E','admins':[null]}").andExpect(status().isBadRequest());
        String eleven = java.util.stream.IntStream.range(0, 11)
                .mapToObj(i -> "{'email':'e%d-%s@x.vn','name':'N'}".formatted(i, UUID.randomUUID())).collect(java.util.stream.Collectors.joining(","));
        postStudio("{'name':'Studio E','admins':[" + eleven + "]}").andExpect(status().isBadRequest());
        String dup = UUID.randomUUID() + "@x.vn";
        postStudio("{'name':'Studio E','admins':[{'email':'A%s','name':'A'},{'email':'a%s','name':'B'}]}".formatted(dup, dup))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("admins"));
        assertThat(studioCount()).isEqualTo(before);
    }

    @Test
    void badLogoOnCreateIs400() throws Exception {
        int before = studioCount();
        postStudio("{'name':'Studio F','logo':'data:image/webp;base64,AAAA','admins':[{'email':'%s@x.vn','name':'F'}]}"
                        .formatted(UUID.randomUUID()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("logo"));
        assertThat(studioCount()).isEqualTo(before);
    }

    /** FN-PLT-02: name and logo are optional; null keeps them, "" removes the logo */
    @Test
    void platformEditsNameAndLogo() throws Exception {
        StudioB b = studioB();
        String url = "/api/v1/platform/studios/" + b.id();
        String logo = png(4);
        mvc.perform(authed(patch(url), platformToken())
                        .content(json("{'status':'ACTIVE','subscriptionExpiresAt':null,'name':'Tên Mới','logo':'%s'}".formatted(logo))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Tên Mới"))
                .andExpect(jsonPath("$.data.logo").value(logo));
        setStatus(b.id(), "ACTIVE", null)
                .andExpect(jsonPath("$.data.name").value("Tên Mới"))
                .andExpect(jsonPath("$.data.logo").value(logo));
        mvc.perform(authed(patch(url), platformToken()).content(json("{'status':'ACTIVE','subscriptionExpiresAt':null,'logo':''}")))
                .andExpect(jsonPath("$.data.logo").doesNotExist());
        mvc.perform(authed(patch(url), platformToken()).content(json("{'status':'ACTIVE','subscriptionExpiresAt':null,'name':'  '}")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aStudioCannotReadOrTouchAnotherStudiosRows() throws Exception {
        String a = adminToken();
        String phone = uniquePhone();
        String leadA = createLead(a, phone);
        String contractA = createContract(a, phone, 8_000_000, 0);
        String bookingA = createContractBooking(a, contractA);
        String pkgA = read(body(get("/api/v1/admin/packages"), a), "$.data[0].id");
        String staffA = read(body(get("/api/v1/admin/staff"), a), "$.data[0].id");
        String settingsA = read(body(get("/api/v1/admin/settings/studio"), a), "$.data.name");
        StudioB b = studioB();

        mvc.perform(authed(get("/api/v1/admin/contracts/" + contractA + "/preview-html"), b.token())).andExpect(status().isNotFound());
        mvc.perform(authed(get("/api/v1/admin/contracts/" + contractA + "/export-pdf"), b.token())).andExpect(status().isNotFound());
        mvc.perform(authed(post("/api/v1/admin/contracts/" + contractA + "/deliver"), b.token())).andExpect(status().isNotFound());
        mvc.perform(authed(get("/api/v1/admin/contracts/" + contractA), b.token())).andExpect(status().isNotFound());
        mvc.perform(authed(put("/api/v1/admin/contracts/" + contractA), b.token()).content(json("""
                {'version':0,'customerName':'X','phone':'%s','customerAddress':'Y','eventDate':'2099-11-15','items':[{'unitPrice':1000}]}
                """.formatted(phone)))).andExpect(status().isNotFound());
        mvc.perform(authed(post("/api/v1/admin/contracts/" + contractA + "/payments"), b.token())
                .content(json("{'amount':1000,'transactionDate':'2026-01-01','description':'X'}"))).andExpect(status().isNotFound());
        mvc.perform(authed(post("/api/v1/admin/contracts/" + contractA + "/cancel"), b.token())
                .content(json("{'version':0,'reason':'X','refundAmount':0}"))).andExpect(status().isNotFound());
        mvc.perform(authed(patch("/api/v1/admin/bookings/" + bookingA + "/status"), b.token())
                .content(json("{'status':'CONFIRMED'}"))).andExpect(status().isNotFound());
        mvc.perform(authed(patch("/api/v1/admin/crm/customers/" + leadA + "/stage"), b.token())
                .content(json("{'stage':'IN_CONSULTATION'}"))).andExpect(status().isNotFound());
        mvc.perform(authed(patch("/api/v1/admin/packages/" + pkgA + "/active"), b.token())
                .content(json("{'isActive':false}"))).andExpect(status().isNotFound());
        mvc.perform(authed(get("/api/v1/admin/staff/" + staffA + "/tasks"), b.token())).andExpect(status().isNotFound());
        mvc.perform(authed(put("/api/v1/admin/packages/" + pkgA), b.token())
                .content(json("{'name':'Gói Của B','type':'Pre-wedding','price':1000000,'features':[]}"))).andExpect(status().isNotFound());
        mvc.perform(authed(delete("/api/v1/admin/packages/" + pkgA), b.token())).andExpect(status().isNotFound());
        mvc.perform(authed(post("/api/v1/admin/contracts"), b.token()).content(json("""
                {'customerName':'Khách B','phone':'%s','customerAddress':'45 Lê Lợi, Q1','eventDate':'2099-11-15','items':[{'servicePackageId':'%s','unitPrice':1000000}],'depositAmount':0}
                """.formatted(uniquePhone(), pkgA)))).andExpect(status().isNotFound());
        mvc.perform(authed(post("/api/v1/admin/bookings"), b.token()).content(json("""
                {'clientName':'Khách B','type':'Thử váy','eventDate':'%s','eventTime':'09:00','staffIds':['%s']}
                """.formatted(uniqueFutureDate(), staffA)))).andExpect(status().is4xxClientError());
        mvc.perform(authed(post("/api/v1/admin/bookings/" + bookingA + "/reject"), b.token())
                .content(json("{'reason':'Không phải lịch của B'}"))).andExpect(status().isNotFound());
        mvc.perform(authed(get("/api/v1/admin/search?q=" + phone), b.token())).andExpect(jsonPath("$.data.length()").value(0));
        mvc.perform(authed(get("/api/v1/admin/bookings/calendar?view=month&date=" + LocalDate.now()), b.token()))
                .andExpect(jsonPath("$.data[?(@.id=='%s')]".formatted(bookingA)).isEmpty());

        // B's changes stay in B
        mvc.perform(authed(put("/api/v1/admin/settings/studio"), b.token()).content(json("""
                {'name':'Studio B Đổi Tên','address':'1 Đường B','taxCode':'0101','legalRepresentative':'Bê','bankInfo':'STK B','zaloPhone':''}
                """))).andExpect(status().isOk());
        assertThat(read(body(get("/api/v1/admin/settings/studio"), a), "$.data.name")).isEqualTo(settingsA);
        // A staff account made in B gets its profile in B only (CR-24)
        String staffEmailB = "nv-" + UUID.randomUUID() + "@studio-b.vn";
        mvc.perform(authed(post("/api/v1/admin/users"), b.token()).content(json(
                "{'email':'%s','name':'Nhân Viên B','role':'ROLE_STAFF','staffId':null,'phone':'%s'}".formatted(staffEmailB, uniquePhone()))))
                .andExpect(status().isCreated());
        assertThat(ids(body(get("/api/v1/admin/staff"), b.token()), "$.data[*].accountEmail")).containsExactly(staffEmailB);
        assertThat(ids(body(get("/api/v1/admin/staff"), a), "$.data[*].accountEmail")).doesNotContain(staffEmailB);
        // A still owns its rows
        mvc.perform(authed(get("/api/v1/admin/contracts/" + contractA + "/preview-html"), a)).andExpect(status().isOk());
    }

    @Test
    void dashboardTotalsCountOnlyTheCallersStudio() throws Exception {
        String a = adminToken();
        createContract(a, uniquePhone(), 8_000_000, 2_000_000);
        StudioB b = studioB();

        String chartA = body(get("/api/v1/admin/dashboard/revenue-chart"), a);
        assertThat(JsonPath.<List<Number>>read(chartA, "$.data[*].amount")).anyMatch(n -> n.longValue() > 0);
        mvc.perform(authed(get("/api/v1/admin/dashboard/stats"), b.token()))
                .andExpect(jsonPath("$.data.monthlyRevenue.amount").value(0))
                .andExpect(jsonPath("$.data.activeContractsCount.value").value(0))
                .andExpect(jsonPath("$.data.pendingLeadsCount.value").value(0));
        String chartB = body(get("/api/v1/admin/dashboard/revenue-chart"), b.token());
        assertThat(JsonPath.<List<Number>>read(chartB, "$.data[*].amount")).allMatch(n -> n.longValue() == 0);
    }

    @Test
    void anEmailBelongsToOneAccountAcrossStudios() throws Exception {
        createStudio(platformToken(), "Studio Trùng Email", ADMIN_EMAIL)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_EXISTS"));
        StudioB b = studioB();
        mvc.perform(authed(post("/api/v1/admin/users"), b.token())
                        .content(json("{'email':'%s','name':'X','role':'ROLE_STAFF','staffId':null}".formatted(STAFF_EMAIL))))
                .andExpect(status().isConflict());
    }

    @Test
    void aSuspendedOrExpiredStudioIsLockedOut() throws Exception {
        StudioB b = studioB();

        setStatus(b.id(), "SUSPENDED", null).andExpect(status().isOk()).andExpect(jsonPath("$.data.usable").value(false));
        mvc.perform(authed(get("/api/v1/admin/packages"), b.token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("STUDIO_SUSPENDED"));
        loginAttempt(b.adminEmail(), NEW_PASSWORD).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("STUDIO_SUSPENDED"));

        setStatus(b.id(), "ACTIVE", LocalDate.now().minusDays(1)).andExpect(jsonPath("$.data.usable").value(false));
        loginAttempt(b.adminEmail(), NEW_PASSWORD).andExpect(status().isForbidden());

        setStatus(b.id(), "ACTIVE", LocalDate.now()).andExpect(jsonPath("$.data.usable").value(true));
        loginAttempt(b.adminEmail(), NEW_PASSWORD).andExpect(status().isOk());
        // Other studios are not affected
        mvc.perform(authed(get("/api/v1/admin/packages"), adminToken())).andExpect(status().isOk());
    }

    @Test
    void thePlatformListsStudiosAndCanAddAnAdmin() throws Exception {
        StudioB b = studioB();
        String list = body(get("/api/v1/platform/studios"), platformToken());
        assertThat(first(list, "$.data[?(@.id=='%s')].adminCount".formatted(b.id()))).isEqualTo(1);
        assertThat(first(list, "$.data[?(@.id=='%s')].name".formatted(demoStudioId()))).isNotNull();

        String email = "second-" + UUID.randomUUID() + "@studio-b.vn";
        String created = mvc.perform(authed(post("/api/v1/platform/studios/" + b.id() + "/admins"), platformToken())
                        .content(json("{'email':'%s','name':'Quản Lý Hai'}".formatted(email))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String token = login(email, read(created, "$.data.temporaryPassword"));
        mvc.perform(authed(get("/api/v1/admin/auth/me"), token)).andExpect(jsonPath("$.data.mustChangePassword").value(true));
        mvc.perform(authed(post("/api/v1/platform/studios/" + UUID.randomUUID() + "/admins"), platformToken())
                .content(json("{'email':'x-%s@b.vn','name':'X'}".formatted(UUID.randomUUID())))).andExpect(status().isNotFound());
        createStudio(platformToken(), "", "y@b.vn").andExpect(status().isBadRequest());
    }

    /** CR-25: another studio's customer can't be read, edited, noted or handed over, nor given to its staff */
    @Test
    void aStudiosCustomerProfilesAreItsOwn() throws Exception {
        StudioB b = studioB();
        String lead = createLead(adminToken(), uniquePhone());
        String base = "/api/v1/admin/crm/customers/" + lead;

        mvc.perform(authed(get(base), b.token())).andExpect(status().isNotFound());
        mvc.perform(authed(put(base), b.token()).content(json("{'name':'X','phone':'0901234567'}"))).andExpect(status().isNotFound());
        mvc.perform(authed(post(base + "/activities"), b.token()).content(json("{'channel':'NOTE','content':'x'}"))).andExpect(status().isNotFound());
        mvc.perform(authed(patch(base + "/assignee"), b.token()).content(json("{'assigneeId':null}"))).andExpect(status().isNotFound());

        String bLead = createLead(b.token(), uniquePhone());
        String ourStaff = read(body(get("/api/v1/admin/staff"), adminToken()), "$.data[0].id");
        mvc.perform(authed(patch("/api/v1/admin/crm/customers/" + bLead + "/assignee"), b.token())
                .content(json("{'assigneeId':'%s'}".formatted(ourStaff)))).andExpect(status().isNotFound());
    }

    /** CR-19: an import only sees the importing studio's items, so another studio's code is new here */
    @Test
    void anImportOnlyMatchesTheStudiosOwnItems() throws Exception {
        StudioB b = studioB();
        String code = "ISI-" + String.format("%06d", new java.util.Random().nextInt(1_000_000));
        mvc.perform(authed(post("/api/v1/admin/assets"), adminToken()).content(json(
                "{'code':'%s','name':'Váy A','category':'DRESS','size':'M','maintenanceBufferDays':0}".formatted(code)))).andExpect(status().isCreated());
        String file = java.util.Base64.getEncoder().encodeToString(("Mã,Tên,Loại,Size,Ngày\n" + code + ",Váy B,Váy,S,1\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mvc.perform(authed(post("/api/v1/admin/assets/import"), b.token())
                        .content(json("{'fileName':'k.csv','content':'%s','apply':false,'updateExisting':true}".formatted(file))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.rows[0].status").value("NEW"));
    }

    /** CR-17: another studio's supplier book can't be read, changed or used on an expense */
    @Test
    void aStudiosSuppliersAreItsOwn() throws Exception {
        StudioB b = studioB();
        String body = json("{'name':'Địa điểm A','category':'VENUE'}");
        String id = read(body(post("/api/v1/admin/suppliers").content(body), adminToken()), "$.data.id");

        mvc.perform(authed(get("/api/v1/admin/suppliers"), b.token()))
                .andExpect(jsonPath("$.data[?(@.id=='%s')]".formatted(id)).isEmpty());
        mvc.perform(authed(put("/api/v1/admin/suppliers/" + id), b.token()).content(body)).andExpect(status().isNotFound());
        mvc.perform(authed(delete("/api/v1/admin/suppliers/" + id), b.token())).andExpect(status().isNotFound());
        mvc.perform(authed(post("/api/v1/admin/financials/transactions"), b.token()).content(json(
                "{'type':'EXPENSE','amount':1000,'category':'C','description':'D','transactionDate':'2026-01-02','supplierId':'%s'}".formatted(id))))
                .andExpect(status().isNotFound());
    }

    /** CR-27: another studio's reservations and items can't be read, approved or handed over */
    @Test
    void aStudiosReservationsAreItsOwn() throws Exception {
        StudioB b = studioB();
        String admin = adminToken();
        String code = "ISO-" + String.format("%06d", new java.util.Random().nextInt(1_000_000));
        String asset = read(body(post("/api/v1/admin/assets").content(json(
                "{'code':'%s','name':'Váy A','category':'DRESS','size':'M','maintenanceBufferDays':0}".formatted(code))), admin), "$.data.id");
        LocalDate day = uniqueFutureDate();
        String id = read(body(post("/api/v1/admin/assets/booking").content(json(
                "{'assetId':'%s','rentalStartDate':'%s','rentalEndDate':'%s'}".formatted(code, day, day))), admin), "$.data.id");
        String contract = read(body(get("/api/v1/admin/contracts"), admin), "$.data[0].id");

        mvc.perform(authed(get("/api/v1/admin/assets/" + asset + "/reservations"), b.token())).andExpect(status().isNotFound());
        mvc.perform(authed(get("/api/v1/admin/assets/reservations?contractId=" + contract), b.token())).andExpect(jsonPath("$.data.length()").value(0));
        mvc.perform(authed(get("/api/v1/admin/assets/handover"), b.token())).andExpect(jsonPath("$.data.toPickup.length()").value(0));
        for (String action : List.of("approve", "cancel", "pickup")) {
            mvc.perform(authed(post("/api/v1/admin/assets/reservations/" + id + "/" + action), b.token()).content("{}")).andExpect(status().isNotFound());
        }
        mvc.perform(authed(patch("/api/v1/admin/assets/" + asset + "/status"), b.token()).content(json("{'status':'MAINTENANCE'}")))
                .andExpect(status().isNotFound());
        mvc.perform(authed(post("/api/v1/admin/assets/booking"), b.token()).content(json(
                "{'assetId':'%s','rentalStartDate':'%s','rentalEndDate':'%s'}".formatted(code, day, day)))).andExpect(status().isNotFound());
    }
}
