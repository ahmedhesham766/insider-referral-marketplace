package com.insider.referral.payment;

import org.springframework.stereotype.Component;

import com.insider.referral.profile.ReferrerProfile;
import com.insider.referral.profile.ReferrerProfile.PayoutMode;
import com.insider.referral.settings.SettingKey;
import com.insider.referral.settings.SettingsService;

/**
 * How the candidate pays (spec 8). MVP: manual InstaPay transfer + screenshot.
 * A gateway (e.g. Paymob) implements this to return a checkout URL and confirm payments by webhook.
 */
public interface PaymentProvider {
    String name();

    /** Instructions shown to the candidate (payer) only. */
    PaymentInstructions instructionsFor(Payment payment, ReferrerProfile referrer);

    record PaymentInstructions(String method, String payTo, String checkoutUrl) {}

    @Component
    class ManualInstapay implements PaymentProvider {
        private final SettingsService settings;

        public ManualInstapay(SettingsService settings) { this.settings = settings; }

        @Override
        public String name() { return "MANUAL_INSTAPAY"; }

        @Override
        public PaymentInstructions instructionsFor(Payment payment, ReferrerProfile referrer) {
            String to = payment.getMode() == PayoutMode.DIRECT
                    ? referrer.getInstapayNumber()                 // shown only at payment time (spec 13)
                    : settings.get(SettingKey.PLATFORM_INSTAPAY);
            return new PaymentInstructions("INSTAPAY", to, null);
        }
    }
}
