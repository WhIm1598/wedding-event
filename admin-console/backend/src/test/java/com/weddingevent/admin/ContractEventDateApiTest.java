package com.weddingevent.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.weddingevent.common.domain.Contract;
import com.weddingevent.common.repository.ContractRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

/** CR-01: the wedding date and the customer's address on a contract (FN-ADM-CONTR-02) */
class ContractEventDateApiTest extends IntegrationTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));

    @Autowired
    ContractRepository contracts;

    private ResultActions create(String phone, String extraFields) throws Exception {
        String pkg = read(body(get("/api/v1/admin/packages"), adminToken()), "$.data[0].id");
        return mvc.perform(authed(post("/api/v1/admin/contracts"), adminToken()).content(json("""
                {'customerName':'Khách Có Ngày','phone':'%s','items':[{'servicePackageId':'%s','unitPrice':5000000}],'depositAmount':0%s}
                """.formatted(phone, pkg, extraFields))));
    }

    private void setEventDate(String contractId, LocalDate date) {
        inDemoStudio(() -> {
            Contract c = contracts.findById(UUID.fromString(contractId)).orElseThrow();
            c.setEventDate(date);
            return contracts.save(c);
        });
    }

    @Test
    void aContractKeepsItsDateAndAddress() throws Exception {
        create(uniquePhone(), ",'customerAddress':' 45 Lê Lợi, Q1 ','eventDate':'%s'".formatted(TODAY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.eventDate").value(TODAY.toString()))
                .andExpect(jsonPath("$.data.customerAddress").value("45 Lê Lợi, Q1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        ",'customerAddress':'45 Lê Lợi'",
        ",'eventDate':'2099-11-15'",
        ",'customerAddress':'  ','eventDate':'2099-11-15'",
    })
    void bothAreRequired(String fields) throws Exception {
        create(uniquePhone(), fields).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void theDateCannotBeInThePast() throws Exception {
        create(uniquePhone(), ",'customerAddress':'45 Lê Lợi','eventDate':'%s'".formatted(TODAY.minusDays(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ngày cưới không được trước ngày hôm nay"));
    }

    @Test
    void theCustomerCardShowsTheNextWeddingElseTheLastOne() throws Exception {
        String phone = uniquePhone();
        String lead = createLead(adminToken(), phone);
        assertThat(cardDate(lead)).isNull();

        String far = createContract(adminToken(), phone, 1_000_000, 0);
        String near = createContract(adminToken(), phone, 1_000_000, 0);
        setEventDate(near, TODAY.plusDays(10));
        assertThat(cardDate(lead)).isEqualTo(TODAY.plusDays(10).toString());

        setEventDate(near, TODAY.minusDays(10));
        assertThat(cardDate(lead)).isEqualTo("2099-11-15");

        setEventDate(far, TODAY.minusDays(3));
        assertThat(cardDate(lead)).isEqualTo(TODAY.minusDays(3).toString());
    }

    private Object cardDate(String lead) throws Exception {
        return first(body(get("/api/v1/admin/crm/pipeline"), adminToken()), "$.data[?(@.id=='%s')].eventDate".formatted(lead));
    }
}
