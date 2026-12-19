package com.weddingevent.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** CR-17: the studio's supplier book (FN-ADM-SUP-01) and expenses paid to a supplier (FN-ADM-FIN-01) */
class SupplierApiTest extends IntegrationTest {

    private static final String API = "/api/v1/admin/suppliers";

    private static String supplier(String name) {
        return json("""
                {'name':'%s','category':'VENUE','contactName':'Chị Hoa','phone':'0912345678','hasZalo':true,
                 'address':'Hồ Tây, Hà Nội','links':['https://maps.google.com/?q=ho+tay'],'notes':'Đẹp lúc bình minh','rating':4,
                 'prices':[{'name':'Chụp ngoại cảnh','price':500000,'unit':'/buổi'},{'name':'Phí phông nền','price':200000,'unit':''}]}"""
                .formatted(name));
    }

    private String create(String token, String name) throws Exception {
        return read(body(post(API).content(supplier(name)), token), "$.data.id");
    }

    @Test
    void aSupplierKeepsItsDetailsAndPriceListAndEveryoneCanReadIt() throws Exception {
        String admin = adminToken();
        String name = "Vườn Hoa " + UUID.randomUUID();
        mvc.perform(authed(post(API), admin).content(supplier(name)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value(name))
                .andExpect(jsonPath("$.data.category").value("VENUE"))
                .andExpect(jsonPath("$.data.hasZalo").value(true))
                .andExpect(jsonPath("$.data.rating").value(4))
                .andExpect(jsonPath("$.data.links[0]").value("https://maps.google.com/?q=ho+tay"))
                .andExpect(jsonPath("$.data.prices[0].name").value("Chụp ngoại cảnh"))
                .andExpect(jsonPath("$.data.prices[0].price").value(500000))
                .andExpect(jsonPath("$.data.prices[1].unit").value(""));

        String list = body(get(API), staffToken());
        assertThat(read(list, "$.data[?(@.name=='%s')].prices.length()".formatted(name))).isEqualTo("[2]");
    }

    @Test
    void editingReplacesTheDetailsAndThePriceList() throws Exception {
        String admin = adminToken();
        String id = create(admin, "Nhà hàng " + UUID.randomUUID());
        mvc.perform(authed(put(API + "/" + id), admin).content(json("""
                        {'name':'Nhà hàng Hoa Sen','category':'RESTAURANT','rating':null,
                         'prices':[{'name':'Mâm tiệc','price':3500000,'unit':'/bàn'}]}""")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.category").value("RESTAURANT"))
                .andExpect(jsonPath("$.data.rating").doesNotExist())
                .andExpect(jsonPath("$.data.phone").doesNotExist())
                .andExpect(jsonPath("$.data.hasZalo").value(false))
                .andExpect(jsonPath("$.data.links.length()").value(0))
                .andExpect(jsonPath("$.data.prices.length()").value(1))
                .andExpect(jsonPath("$.data.prices[0].unit").value("/bàn"));
        mvc.perform(authed(put(API + "/" + UUID.randomUUID()), admin).content(supplier("X"))).andExpect(status().isNotFound());
    }

    @Test
    void wrongFieldsAreRejectedOneByOne() throws Exception {
        String admin = adminToken();
        mvc.perform(authed(post(API), admin).content(json("""
                        {'name':'','category':'VENUE','phone':'123','rating':6,'links':['ftp://x'],
                         'prices':[{'name':'','price':-1,'unit':''}]}""")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItems("name", "phone", "rating", "links[0]", "prices[0].name", "prices[0].price")));
        mvc.perform(authed(post(API), admin).content(json("{'name':'A','category':'BAKERY'}"))).andExpect(status().isBadRequest());
    }

    @Test
    void onlyThoseWithThePermissionChangeTheBook() throws Exception {
        String staff = staffToken();
        String id = create(adminToken(), "Makeup " + UUID.randomUUID());
        mvc.perform(authed(post(API), staff).content(supplier("X"))).andExpect(status().isForbidden());
        mvc.perform(authed(put(API + "/" + id), staff).content(supplier("X"))).andExpect(status().isForbidden());
        mvc.perform(authed(delete(API + "/" + id), staff)).andExpect(status().isForbidden());
    }

    @Test
    void anExpenseNamesItsSupplierAndKeepsItsEntryWhenTheSupplierIsDeleted() throws Exception {
        String admin = adminToken();
        String name = "Hoa tươi " + UUID.randomUUID();
        String id = create(admin, name);
        String today = LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).toString();
        String expense = "{'type':'EXPENSE','amount':800000,'category':'Chi phí vận hành','description':'Hoa cổng','transactionDate':'%s','supplierId':'%s'}";

        String trx = read(body(post("/api/v1/admin/financials/transactions").content(json(expense.formatted(today, id))), admin), "$.data.id");
        String book = body(get("/api/v1/admin/financials/transactions"), admin);
        assertThat(read(book, "$.data[?(@.id=='%s')].supplierName".formatted(trx))).isEqualTo("[\"%s\"]".formatted(name));

        mvc.perform(authed(post("/api/v1/admin/financials/transactions"), admin)
                .content(json(expense.formatted(today, UUID.randomUUID())))).andExpect(status().isNotFound());
        mvc.perform(authed(post("/api/v1/admin/financials/transactions"), admin)
                .content(json(expense.replace("EXPENSE", "INCOME").formatted(today, id)))).andExpect(status().isBadRequest());

        mvc.perform(authed(delete(API + "/" + id), admin)).andExpect(status().isOk());
        book = body(get("/api/v1/admin/financials/transactions"), admin);
        assertThat(read(book, "$.data[?(@.id=='%s')].supplierId".formatted(trx))).isEqualTo("[null]");
        mvc.perform(authed(delete(API + "/" + id), admin)).andExpect(status().isNotFound());
    }
}
