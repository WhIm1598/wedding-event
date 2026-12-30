package com.weddingevent.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.weddingevent.common.domain.Booking;
import com.weddingevent.common.domain.User;
import com.weddingevent.common.domain.enums.Permission;
import com.weddingevent.common.domain.enums.Role;
import com.weddingevent.common.domain.enums.BookingStatus;
import com.weddingevent.common.repository.BookingRepository;
import com.weddingevent.common.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

class BookingApiTest extends IntegrationTest {

    @Autowired
    private BookingRepository bookings;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void doubleBookingTheSameStaffSlotIsRejected() throws Exception {
        String admin = adminToken();
        String staffJson = mvc.perform(authed(get("/api/v1/admin/staff"), admin))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String tuanId = read(staffJson, "$.data[0].id");
        LocalDate date = uniqueFutureDate();
        String body = json("""
                {'clientName':'An & Bình','phone':'','type':'Chụp Pre-wedding','eventDate':'%s','eventTime':'09:30','staffIds':['%s']}
                """.formatted(date, tuanId));

        mvc.perform(authed(post("/api/v1/admin/bookings"), admin).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.time").value("09:30"))
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.assignedStaff[0].id").value(tuanId));

        mvc.perform(authed(post("/api/v1/admin/bookings"), admin).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STAFF_SCHEDULE_CONFLICT"));

        mvc.perform(authed(get("/api/v1/admin/bookings/calendar?view=week&date=" + date), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].clientName", hasItem("An & Bình")));
    }

    @Test
    void concurrentBookingsOfTheSameStaffSlotLetOnlyOneThrough() throws Exception {
        String admin = adminToken();
        String staffJson = mvc.perform(authed(get("/api/v1/admin/staff"), admin))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String staffId = read(staffJson, "$.data[1].id");
        String body = json("""
                {'clientName':'Đua & Lịch','type':'Chụp Pre-wedding','eventDate':'%s','eventTime':'14:00','staffIds':['%s']}
                """.formatted(uniqueFutureDate(), staffId));

        int requests = 6;
        java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(requests)) {
            java.util.List<java.util.concurrent.Future<Integer>> results = new java.util.ArrayList<>();
            for (int i = 0; i < requests; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return mvc.perform(authed(post("/api/v1/admin/bookings"), admin).content(body)).andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
            java.util.List<Integer> statuses = new java.util.ArrayList<>();
            for (var r : results) {
                statuses.add(r.get());
            }
            assertThat(statuses).containsOnlyOnce(201);
            assertThat(statuses.stream().filter(s -> s == 409)).hasSize(requests - 1);
        }
    }

    @Test
    void invalidBookingReturnsFieldErrors() throws Exception {
        mvc.perform(authed(post("/api/v1/admin/bookings"), adminToken())
                        .content(json("{'clientName':'','type':'X','eventDate':'2030-01-01','eventTime':'25:00'}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("clientName")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("eventTime")));
    }

    @Test
    void staffOnlySeeTheirOwnSchedule() throws Exception {
        // The demo staff account is linked to "Hương Sale"
        mvc.perform(authed(get("/api/v1/admin/bookings/calendar?view=month"), staffToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].assignedStaff[*].name", everyItem(org.hamcrest.Matchers.is("Hương Sale"))));
    }

    @Test
    void bookingInThePastIsRejected() throws Exception {
        LocalDate yesterday = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusDays(1);
        mvc.perform(authed(post("/api/v1/admin/bookings"), adminToken()).content(json("""
                        {'clientName':'Quá Khứ','type':'Chụp Pre-wedding','eventDate':'%s','eventTime':'10:00','staffIds':[]}
                        """.formatted(yesterday))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void cancelledBookingsAreHiddenUnlessRequested() throws Exception {
        LocalDate date = uniqueFutureDate();
        Booking b = new Booking();
        b.setCustomerName("Đã Hủy & Lịch");
        b.setType("Thử váy cưới");
        b.setEventDate(date);
        b.setEventTime(LocalTime.of(15, 0));
        b.setStatus(BookingStatus.CANCELLED);
        inDemoStudio(() -> bookings.save(b));
        String admin = adminToken();

        mvc.perform(authed(get("/api/v1/admin/bookings/calendar?view=day&date=" + date), admin))
                .andExpect(jsonPath("$.data[*].clientName", not(hasItem("Đã Hủy & Lịch"))));
        mvc.perform(authed(get("/api/v1/admin/bookings/calendar?view=day&includeCancelled=true&date=" + date), admin))
                .andExpect(jsonPath("$.data[*].clientName", hasItem("Đã Hủy & Lịch")));
    }

    @Test
    void contractBookingsBelongToTheContractAndItsCustomer() throws Exception {
        String admin = adminToken();
        String phone = uniquePhone();
        String leadId = createLead(admin, phone);
        String contractId = createContract(admin, phone, 10_000_000, 3_000_000);
        LocalDate date = uniqueFutureDate();

        // Phone and package come from the contract when left empty
        String created = body(post("/api/v1/admin/bookings").content(json("""
                {'clientName':'Phạm Thu Hà','type':'Thử váy cưới','contractId':'%s','eventDate':'%s','eventTime':'10:00','staffIds':[]}
                """.formatted(contractId, date))), admin);
        assertThat(read(created, "$.data.contractId")).isEqualTo(contractId);
        assertThat(read(created, "$.data.phone")).isEqualTo(phone);
        assertThat(read(created, "$.data.packageName")).isNotEqualTo("—");
        Booking saved = inDemoStudio(() -> bookings.findById(UUID.fromString(read(created, "$.data.id")))).orElseThrow();
        assertThat(saved.getLead().getId()).hasToString(leadId);

        // A contract has many bookings
        createContractBooking(admin, contractId);
        mvc.perform(authed(get("/api/v1/admin/bookings/calendar?view=day&date=" + date), admin))
                .andExpect(jsonPath("$.data[*].contractId", hasItem(contractId)));
    }

    @Test
    void consultationBookingBelongsToACustomerWithoutAContract() throws Exception {
        String admin = adminToken();
        String leadId = createLead(admin, uniquePhone());
        String created = body(post("/api/v1/admin/bookings").content(json("""
                {'clientName':'Khách Tư Vấn','type':'Tư vấn hợp đồng','leadId':'%s','eventDate':'%s','eventTime':'15:00','staffIds':[]}
                """.formatted(leadId, uniqueFutureDate()))), admin);
        assertThat(JsonPath.<Object>read(created, "$.data.contractId")).isNull();
        Booking saved = inDemoStudio(() -> bookings.findById(UUID.fromString(read(created, "$.data.id")))).orElseThrow();
        assertThat(saved.getLead().getId()).hasToString(leadId);
    }

    @Test
    void bookingLinksAreValidated() throws Exception {
        String admin = adminToken();
        String phone = uniquePhone();
        createLead(admin, phone);
        String contractId = createContract(admin, phone, 1_000_000, 0);
        String otherLead = createLead(admin, uniquePhone());
        String bookingFor = """
                {'clientName':'X','type':'Chụp Pre-wedding','%s':'%s','eventDate':'%s','eventTime':'09:00','staffIds':[]}""";

        mvc.perform(authed(post("/api/v1/admin/bookings"), admin)
                        .content(json(bookingFor.formatted("contractId", UUID.randomUUID(), uniqueFutureDate()))))
                .andExpect(status().isNotFound());
        mvc.perform(authed(post("/api/v1/admin/bookings"), admin)
                        .content(json(bookingFor.formatted("leadId", UUID.randomUUID(), uniqueFutureDate()))))
                .andExpect(status().isNotFound());
        // A customer that isn't the contract's customer
        mvc.perform(authed(post("/api/v1/admin/bookings"), admin).content(json("""
                        {'clientName':'X','type':'Chụp Pre-wedding','contractId':'%s','leadId':'%s','eventDate':'%s','eventTime':'09:00','staffIds':[]}
                        """.formatted(contractId, otherLead, uniqueFutureDate()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("leadId")));
    }

    @Test
    void bookingStatusFollowsTheStateMachine() throws Exception {
        String admin = adminToken();
        String id = createContractBooking(admin, createContract(admin, uniquePhone(), 1_000_000, 0));
        String url = "/api/v1/admin/bookings/" + id + "/status";

        // Made by an approver, so it starts as CONFIRMED (CR-22)
        mvc.perform(authed(patch(url), admin).content(json("{'status':'COMPLETED'}")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
        moveBooking(admin, id, "IN_PROGRESS");
        moveBooking(admin, id, "COMPLETED");
        // A completed booking can't change any more
        mvc.perform(authed(patch(url), admin).content(json("{'status':'IN_PROGRESS'}")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
    }

    @Test
    void bookingStatusRequestIsValidated() throws Exception {
        String admin = adminToken();
        String id = createContractBooking(admin, createContract(admin, uniquePhone(), 1_000_000, 0));
        // Cancelling has its own endpoint (FN-ADM-CAL-03)
        mvc.perform(authed(patch("/api/v1/admin/bookings/" + id + "/status"), admin).content(json("{'status':'CANCELLED'}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("status")));
        mvc.perform(authed(patch("/api/v1/admin/bookings/" + id + "/status"), admin).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(authed(patch("/api/v1/admin/bookings/" + UUID.randomUUID() + "/status"), admin).content(json("{'status':'CONFIRMED'}")))
                .andExpect(status().isNotFound());
    }

    @Test
    void staffOnlyUpdateTheirOwnBookings() throws Exception {
        String admin = adminToken();
        String staffJson = body(get("/api/v1/admin/staff"), admin);
        Object huongId = first(staffJson, "$.data[?(@.name=='Hương Sale')].id");
        Object tuanId = first(staffJson, "$.data[?(@.name=='Tuấn Photo')].id");
        String booking = """
                {'clientName':'Lịch Nhân Sự','type':'Chụp Pre-wedding','eventDate':'%s','eventTime':'13:00','staffIds':['%s']}""";
        String mine = read(body(post("/api/v1/admin/bookings").content(json(booking.formatted(uniqueFutureDate(), huongId))), admin), "$.data.id");
        String theirs = read(body(post("/api/v1/admin/bookings").content(json(booking.formatted(uniqueFutureDate(), tuanId))), admin), "$.data.id");

        String staff = staffToken();
        moveBooking(staff, mine, "IN_PROGRESS");
        mvc.perform(authed(patch("/api/v1/admin/bookings/" + theirs + "/status"), staff).content(json("{'status':'IN_PROGRESS'}")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void firstBookingInProgressStartsTheContract() throws Exception {
        String admin = adminToken();
        String deposited = createContract(admin, uniquePhone(), 10_000_000, 3_000_000);
        moveBooking(admin, createContractBooking(admin, deposited), "IN_PROGRESS");
        assertThat(contractField(admin, deposited, "status")).isEqualTo("IN_PROGRESS");

        // A draft contract is not effective yet, so a shoot doesn't start it
        String draft = createContract(admin, uniquePhone(), 10_000_000, 0);
        moveBooking(admin, createContractBooking(admin, draft), "IN_PROGRESS");
        assertThat(contractField(admin, draft, "status")).isEqualTo("DRAFT");
    }

    @Test
    void staffSeeBookingsTheyCreate() throws Exception {
        String staff = staffToken();
        Object tuanId = first(body(get("/api/v1/admin/staff"), staff), "$.data[?(@.name=='Tuấn Photo')].id");
        LocalDate date = uniqueFutureDate();
        String created = body(post("/api/v1/admin/bookings").content(json("""
                {'clientName':'Khách Do Sale Tạo','type':'Thử váy','eventDate':'%s','eventTime':'10:00','staffIds':['%s']}
                """.formatted(date, tuanId))), staff);
        String me = read(body(get("/api/v1/admin/auth/me"), staff), "$.data.id");
        assertThat(read(created, "$.data.createdById")).isEqualTo(me);

        mvc.perform(authed(get("/api/v1/admin/bookings/calendar?view=month&date=" + date), staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].clientName", hasItem("Khách Do Sale Tạo")));
    }

    @Test
    void theWorkDescriptionReachesTheAssignedStaff() throws Exception {
        String admin = adminToken();
        String staff = staffToken();
        String profile = read(body(get("/api/v1/admin/auth/me"), staff), "$.data.staffId");
        LocalDate date = uniqueFutureDate();
        String work = "Chụp gia tiên nhà gái, mang thêm đèn flash " + UUID.randomUUID();
        String created = body(post("/api/v1/admin/bookings").content(json(
                "{'clientName':'Khách Có Mô Tả','type':'Ngày cưới','eventDate':'%s','eventTime':'07:30','staffIds':['%s'],'description':'  %s  '}"
                        .formatted(date, profile, work))), admin);
        assertThat(read(created, "$.data.description")).isEqualTo(work);

        // CR-33: the person given the session sees what to do on their own calendar, and in the notice
        mvc.perform(authed(get("/api/v1/admin/bookings/calendar?view=month&date=" + date), staff))
                .andExpect(jsonPath("$.data[?(@.clientName=='Khách Có Mô Tả')].description", hasItem(work)));
        assertThat(body(get("/api/v1/admin/notifications"), staff)).contains(work);

        mvc.perform(authed(post("/api/v1/admin/bookings"), admin).content(json(
                        "{'clientName':'Quá Dài','type':'Thử váy','eventDate':'%s','eventTime':'08:00','description':'%s'}"
                                .formatted(date, "x".repeat(1001)))))
                .andExpect(status().isBadRequest());
        // the longest description still fits the 500-character notice: it is cut there, not refused
        String longest = "y".repeat(1000);
        mvc.perform(authed(post("/api/v1/admin/bookings"), admin).content(json(
                        "{'clientName':'Mô Tả Dài','type':'Thử váy','eventDate':'%s','eventTime':'08:30','staffIds':['%s'],'description':'%s'}"
                                .formatted(date, profile, longest))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.description").value(longest));
        List<String> notices = JsonPath.read(body(get("/api/v1/admin/notifications"), staff), "$.data[*].description");
        assertThat(notices.stream().filter(n -> n.startsWith("Mô Tả Dài")).findFirst().orElseThrow()).hasSize(500).endsWith("…");
        String blank = body(post("/api/v1/admin/bookings").content(json(
                "{'clientName':'Không Mô Tả','type':'Thử váy','eventDate':'%s','eventTime':'09:00','description':'   '}".formatted(date))), admin);
        assertThat((Object) JsonPath.read(blank, "$.data.description")).isNull();
    }

    /** A long work description must not push the reason for a rejection out of the 500-character notice */
    @Test
    void aRejectionNoticeKeepsItsReasonWhateverTheDescription() throws Exception {
        String staff = staffToken();
        String reason = "Trùng lịch studio " + UUID.randomUUID();
        String id = read(body(post("/api/v1/admin/bookings").content(json(
                "{'clientName':'Bị Từ Chối','type':'Thử váy','eventDate':'%s','eventTime':'10:00','description':'%s'}"
                        .formatted(uniqueFutureDate(), "z".repeat(1000)))), staff), "$.data.id");
        mvc.perform(authed(post("/api/v1/admin/bookings/" + id + "/reject"), adminToken()).content(json("{'reason':'%s'}".formatted(reason))))
                .andExpect(status().isOk());
        assertThat(body(get("/api/v1/admin/notifications"), staff)).contains(reason);
    }

    @Test
    void ownBookingAppearsOnce() throws Exception {
        String staff = staffToken();
        Object huongId = first(body(get("/api/v1/admin/staff"), staff), "$.data[?(@.name=='Hương Sale')].id");
        LocalDate date = uniqueFutureDate();
        mvc.perform(authed(post("/api/v1/admin/bookings"), staff).content(json("""
                        {'clientName':'Khách Một Lần','type':'Thử váy','eventDate':'%s','eventTime':'11:00','staffIds':['%s']}
                        """.formatted(date, huongId))))
                .andExpect(status().isCreated());

        mvc.perform(authed(get("/api/v1/admin/bookings/calendar?view=month&date=" + date), staff))
                .andExpect(jsonPath("$.data[?(@.clientName=='Khách Một Lần')]", hasSize(1)));
    }

    @Test
    void unlinkedStaffSeesBookingsTheyCreated() throws Exception {
        String email = "unlinked-" + UUID.randomUUID() + "@lumiere.vn";
        User u = new User();
        u.setEmail(email);
        u.setFullName("Chưa Gắn Hồ Sơ");
        u.setRole(Role.ROLE_STAFF);
        u.setStudioId(demoStudioId());
        u.setVerified(true);
        u.setPasswordHash(passwordEncoder.encode("Unlinked@123"));
        u.getPermissions().addAll(Permission.STAFF_TEMPLATE);
        users.save(u);
        String token = login(email, "Unlinked@123");
        LocalDate date = uniqueFutureDate();
        mvc.perform(authed(post("/api/v1/admin/bookings"), token).content(json("""
                        {'clientName':'Khách Không Gắn','type':'Tư vấn','eventDate':'%s','eventTime':'15:00','staffIds':[]}
                        """.formatted(date))))
                .andExpect(status().isCreated());

        mvc.perform(authed(get("/api/v1/admin/bookings/calendar?view=month&date=" + date), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].clientName", hasItem("Khách Không Gắn")));
    }

    @Test
    void staffCannotMoveAPendingBooking() throws Exception {
        String admin = adminToken();
        String staff = staffToken();
        Object huongId = first(body(get("/api/v1/admin/staff"), admin), "$.data[?(@.name=='Hương Sale')].id");
        String id = read(body(post("/api/v1/admin/bookings").content(json("""
                {'clientName':'Chờ Duyệt','type':'Chụp Pre-wedding','eventDate':'%s','eventTime':'08:00','staffIds':['%s']}
                """.formatted(uniqueFutureDate(), huongId))), staff), "$.data.id");
        String url = "/api/v1/admin/bookings/" + id + "/status";
        for (String next : new String[] {"CONFIRMED", "IN_PROGRESS"}) {
            mvc.perform(authed(patch(url), staff).content(json("{'status':'%s'}".formatted(next))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }

        moveBooking(admin, id, "CONFIRMED");
        mvc.perform(authed(get("/api/v1/admin/notifications"), staff))
                .andExpect(jsonPath("$.data[?(@.title=='Lịch hẹn đã duyệt ✅')].description", hasItem(containsString("Chờ Duyệt - Chụp Pre-wedding lúc 08:00 ngày"))));
        moveBooking(staff, id, "IN_PROGRESS");
    }

    @Test
    void unknownCalendarViewIsABadRequest() throws Exception {
        mvc.perform(authed(get("/api/v1/admin/bookings/calendar?view=year"), adminToken()))
                .andExpect(status().isBadRequest());
    }
}
