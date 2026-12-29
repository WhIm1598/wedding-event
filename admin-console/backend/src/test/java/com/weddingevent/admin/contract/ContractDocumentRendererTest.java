package com.weddingevent.admin.contract;

import static org.assertj.core.api.Assertions.assertThat;

import com.weddingevent.common.domain.Contract;
import com.weddingevent.common.domain.ContractItem;
import com.weddingevent.common.domain.ServicePackage;
import com.weddingevent.common.domain.StudioSettings;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class ContractDocumentRendererTest {

    private final ContractDocumentRenderer renderer = new ContractDocumentRenderer();

    private static Contract contract() {
        Contract c = new Contract();
        c.setContractNumber("HD-001");
        c.setCustomerName("Khách A");
        c.setPhone("0901234567");
        ServicePackage pkg = new ServicePackage();
        pkg.setName("Gói cưới");
        c.useItems(List.of(new ContractItem(pkg, BigDecimal.valueOf(1_000_000))));
        c.setContractDate(LocalDate.of(2026, 11, 26));
        return c;
    }

    private static StudioSettings studio(boolean withLogo) throws Exception {
        StudioSettings s = new StudioSettings();
        s.setName("Studio A");
        s.setAddress("Q1");
        s.setTaxCode("0101");
        s.setLegalRepresentative("Anh A");
        s.setBankInfo("VCB");
        if (withLogo) {
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), "png", png);
            s.setLogo(png.toByteArray());
            s.setLogoContentType("image/png");
        }
        return s;
    }

    @Test
    void theLogoIsInTheContractWhenTheStudioHasOne() throws Exception {
        assertThat(renderer.html(contract(), studio(true))).contains("src=\"data:image/png;base64,");
    }

    @Test
    void noLogoNoImage() throws Exception {
        assertThat(renderer.html(contract(), studio(false))).doesNotContain("<img");
    }

    @Test
    void thePdfRendersWithTheLogo() throws Exception {
        byte[] pdf = renderer.pdf(contract(), studio(true));
        assertThat(new String(Arrays.copyOf(pdf, 4), StandardCharsets.US_ASCII)).isEqualTo("%PDF");
    }

    @Test
    void theCustomersAddressIsPrintedEscapedWhenThereIsOne() throws Exception {
        Contract c = contract();
        assertThat(renderer.html(c, studio(false))).containsOnlyOnce("Địa chỉ:"); // the studio's
        c.setCustomerAddress("45 Lê Lợi <Q1>");
        assertThat(renderer.html(c, studio(false))).contains("Địa chỉ: 45 Lê Lợi &lt;Q1&gt;");
    }

    @Test
    void aDiscountedLineShowsThePriceTheDiscountAndWhatIsPaid() throws Exception {
        Contract c = contract();
        ServicePackage pkg = new ServicePackage();
        pkg.setName("Combo B");
        c.useItems(List.of(c.getItems().getFirst(), new ContractItem(pkg, BigDecimal.valueOf(10_000_000), 15)));
        String html = renderer.html(c, studio(false));
        // CR-29: 1.000.000 + 8.500.000
        assertThat(html).contains("10.000.000đ −15% = 8.500.000đ", "9.500.000đ");
        assertThat(html).doesNotContain("1.000.000đ −0%");
    }
}
