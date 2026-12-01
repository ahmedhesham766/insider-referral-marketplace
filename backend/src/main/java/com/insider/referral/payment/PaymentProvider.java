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

    /** {@code payToName}: the name InstaPay shows for that account, for the payer to check before sending. */
    record PaymentInstructions(String method, String payTo, String payToName, String checkoutUrl) {}

    @Component
    class ManualInstapay implements PaymentProvider {
        private final SettingsService settings;

        public ManualInstapay(SettingsService settings) { this.settings = settings; }

        @Override
        public String name() { return "MANUAL_INSTAPAY"; }

        @Override
        public PaymentInstructions instructionsFor(Payment payment, ReferrerProfile referrer) {
            boolean direct = payment.getMode() == PayoutMode.DIRECT;
            String to = direct ? referrer.getInstapayNumber()       // shown only at payment time (spec 13)
                    : settings.get(SettingKey.PLATFORM_INSTAPAY);
            String name = direct ? referrer.getInstapayName() : settings.get(SettingKey.PLATFORM_INSTAPAY_NAME);
            return new PaymentInstructions("INSTAPAY", to, name == null || name.isBlank() ? null : name, null);
        }
    }
}
