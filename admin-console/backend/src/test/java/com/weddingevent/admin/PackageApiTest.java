package com.weddingevent.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FN-ADM-PKG-01 edit and delete (CR-20) */
class PackageApiTest extends IntegrationTest {

    private String newPackage(String admin) throws Exception {
        String created = body(post("/api/v1/admin/packages").content(json("""
                {'name':'Gói %s','type':'Pre-wedding','price':10000000,'features':['Album 20x30']}
                """.formatted(UUID.randomUUID()))), admin);
        return read(created, "$.data.id");
    }

    private static String edit(String name, long price) {
        return json("{'name':'%s','type':'Pre-wedding','price':%d,'features':['Album 30x30','Ảnh cổng']}".formatted(name, price));
    }

    @Test
    void managerEditsAPackage() throws Exception {
        String admin = adminToken();
        String id = newPackage(admin);
        mvc.perform(authed(put("/api/v1/admin/packages/" + id), admin).content(edit("Gói Sửa", 12_000_000)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Gói Sửa"))
                .andExpect(jsonPath("$.data.price").value(12_000_000))
                .andExpect(jsonPath("$.data.features[1]").value("Ảnh cổng"));
        String list = body(get("/api/v1/admin/packages"), admin);
        assertThat(first(list, "$.data[?(@.id=='%s')].features.length()".formatted(id))).isEqualTo(2);
    }

    @Test
    void editingAPackageLeavesSignedContractsUnchanged() throws Exception {
        String admin = adminToken();
        String id = newPackage(admin);
        String contract = read(body(post("/api/v1/admin/contracts").content(json("""
                {'customerName':'Khách Giữ Giá','phone':'%s','servicePackageId':'%s','totalAmount':10000000,'depositAmount':0}
                """.formatted(uniquePhone(), id))), admin), "$.data.id");
        Object oldName = contractField(admin, contract, "packageName");

        mvc.perform(authed(put("/api/v1/admin/packages/" + id), admin).content(edit("Gói Đổi Tên", 15_000_000)))
                .andExpect(status().isOk());

        assertThat(contractField(admin, contract, "packageName")).isEqualTo(oldName);
        assertThat(String.valueOf(contractField(admin, contract, "totalAmount"))).isEqualTo("10000000");
        // The deliverables agreed in clause 3 stay too
        assertThat(body(get("/api/v1/admin/contracts/" + contract + "/preview-html"), admin))
                .contains("Album 20x30").doesNotContain("Album 30x30");
    }

    @Test
    void packageEditIsValidated() throws Exception {
        String admin = adminToken();
        String id = newPackage(admin);
        mvc.perform(authed(put("/api/v1/admin/packages/" + id), admin).content(edit("Gói Sai", 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("price")));
        mvc.perform(authed(put("/api/v1/admin/packages/" + UUID.randomUUID()), admin).content(edit("Không Có", 1)))
                .andExpect(status().isNotFound());
    }

    @Test
    void staffCannotEditOrDeletePackages() throws Exception {
        String id = newPackage(adminToken());
        String staff = staffToken();
        mvc.perform(authed(put("/api/v1/admin/packages/" + id), staff).content(edit("Nhân Viên Sửa", 1)))
                .andExpect(status().isForbidden());
        mvc.perform(authed(delete("/api/v1/admin/packages/" + id), staff)).andExpect(status().isForbidden());
    }

    @Test
    void unusedPackageCanBeDeleted() throws Exception {
        String admin = adminToken();
        String id = newPackage(admin);
        mvc.perform(authed(delete("/api/v1/admin/packages/" + id), admin)).andExpect(status().isOk());
        assertThat(first(body(get("/api/v1/admin/packages"), admin), "$.data[?(@.id=='%s')].id".formatted(id))).isNull();
    }

    @Test
    void usedPackageCannotBeDeleted() throws Exception {
        String admin = adminToken();
        String byContract = newPackage(admin);
        body(post("/api/v1/admin/contracts").content(json("""
                {'customerName':'Khách Dùng Gói','phone':'%s','servicePackageId':'%s','totalAmount':10000000,'depositAmount':0}
                """.formatted(uniquePhone(), byContract))), admin);
        mvc.perform(authed(delete("/api/v1/admin/packages/" + byContract), admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PACKAGE_IN_USE"));

        String byBooking = newPackage(admin);
        body(post("/api/v1/admin/bookings").content(json("""
                {'clientName':'Khách Lịch Gói','type':'Thử váy','servicePackageId':'%s','eventDate':'%s','eventTime':'09:00','staffIds':[]}
                """.formatted(byBooking, uniqueFutureDate()))), admin);
        mvc.perform(authed(delete("/api/v1/admin/packages/" + byBooking), admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PACKAGE_IN_USE"));
    }
}
