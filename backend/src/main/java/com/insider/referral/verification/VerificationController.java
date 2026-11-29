package com.insider.referral.verification;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.insider.referral.common.AuditService;
import com.insider.referral.security.AuthPrincipal;
import com.insider.referral.settings.SettingsService;
import com.insider.referral.verification.VerificationService.*;

@RestController
@RequestMapping("/api/v1")
public class VerificationController {
    private final VerificationService verifications;
    private final SettingsService settings;
    private final AuditService audit;

    public VerificationController(VerificationService verifications, SettingsService settings, AuditService audit) {
        this.verifications = verifications;
        this.settings = settings;
        this.audit = audit;
    }

    @PostMapping("/referrer/verification")
    @PreAuthorize("hasRole('REFERRER')")
    @ResponseStatus(HttpStatus.CREATED)
    public VerificationDto start(@AuthenticationPrincipal AuthPrincipal me, @RequestBody StartVerification body) {
        return verifications.start(me.id(), body);
    }

    @GetMapping("/referrer/verification")
    @PreAuthorize("hasRole('REFERRER')")
    public VerificationDto current(@AuthenticationPrincipal AuthPrincipal me) {
        return verifications.current(me.id());
    }

    // ---- admin ----

    public record RejectBody(String reason) {}

    @GetMapping("/admin/verifications")
    public List<AdminVerificationDto> queue(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return verifications.queue(page, size);
    }

    @PostMapping("/admin/verifications/{id}/approve")
    public AdminVerificationDto approve(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return verifications.approve(me.id(), id);
    }

    @PostMapping("/admin/verifications/{id}/reject")
    public AdminVerificationDto reject(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id, @RequestBody RejectBody body) {
        return verifications.reject(me.id(), id, body.reason());
    }

    @GetMapping("/admin/settings")
    public Map<String, String> settings() {
        return settings.all();
    }

    @PutMapping("/admin/settings")
    public Map<String, String> updateSettings(@AuthenticationPrincipal AuthPrincipal me, @RequestBody Map<String, String> body) {
        Map<String, String> result = settings.update(body);
        audit.log(me.id(), "SETTINGS_UPDATE", "settings", null, body);
        return result;
    }
}
