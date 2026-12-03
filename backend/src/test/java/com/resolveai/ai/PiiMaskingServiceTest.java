package com.resolveai.ai;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PiiMaskingServiceTest {

    private final PiiMaskingService service = new PiiMaskingService();

    @Test
    void masksEmailAndIndianMobileFormats() {
        String original = "My email is customer@example.com and my phone is 9876543210.";
        String masked = service.mask(original);

        assertThat(masked).isEqualTo("My email is [EMAIL] and my phone is [PHONE].");
        // Original input string remains untouched
        assertThat(original).contains("customer@example.com").contains("9876543210");
    }

    @Test
    void masksPlus91SpacesDashesAndZeroPrefixedPhones() {
        assertThat(service.mask("Call +91 98765 43210 or +91-9123456789")).isEqualTo("Call [PHONE] or [PHONE]");
        assertThat(service.mask("Alt number: 09876543210")).isEqualTo("Alt number: [PHONE]");
        assertThat(service.mask("US support: (555) 234-5678")).isEqualTo("US support: [PHONE]");
    }

    @Test
    void masksPaymentCardsWithoutConfusingOrderIds() {
        String text = "Order #123456 failed with card 4111-2222-3333-4444 and backup 4111 2222 3333 4444.";
        String masked = service.mask(text);

        assertThat(masked).isEqualTo("Order #123456 failed with card [CARD] and backup [CARD].");
    }

    @Test
    void masksMultiplePiiTypesInOneMessage() {
        String text = "Contact ankit.raj+vip@company.co.in, +91-98765-43210, card 4111111111111111 for ticket 998877.";
        String masked = service.mask(text);

        assertThat(masked).isEqualTo("Contact [EMAIL], [PHONE], card [CARD] for ticket 998877.");
    }

    @Test
    void handlesNullAndBlankGracefully() {
        assertThat(service.mask(null)).isNull();
        assertThat(service.mask("")).isEmpty();
        assertThat(service.mask("   ")).isEqualTo("   ");
    }
}
