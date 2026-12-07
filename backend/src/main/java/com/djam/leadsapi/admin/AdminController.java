package com.djam.leadsapi.admin;

import com.djam.leadsapi.admin.AdminService.AdvisorView;
import com.djam.leadsapi.admin.AdminService.CreateAdvisorCommand;
import com.djam.leadsapi.admin.AdminService.OutboxView;
import com.djam.leadsapi.admin.AdminService.PublishTariffCommand;
import com.djam.leadsapi.admin.AdminService.TariffView;
import com.djam.leadsapi.admin.AdminService.UpdateAdvisorCommand;
import com.djam.leadsapi.advisor.AdvisorRole;
import com.djam.leadsapi.auth.AuthenticatedAdvisor;
import com.djam.leadsapi.lead.Lead;
import com.djam.leadsapi.lead.LeadStatus;
import com.djam.leadsapi.market.CoverageTier;
import com.djam.leadsapi.notification.OutboxMessage.OutboxStatus;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    public record CreateAdvisorRequest(
            @NotBlank @Email @Size(max = 180) String email,
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Size(min = 8, max = 128) String password,
            @NotNull AdvisorRole role,
            @NotBlank @Pattern(regexp = "^[A-Za-z]{2}$") String primaryCountryCode) {
    }

    public record UpdateAdvisorRequest(
            AdvisorRole role,
            @Pattern(regexp = "^[A-Za-z]{2}$") String primaryCountryCode,
            Boolean active) {
    }

    public record PublishTariffRequest(
            @NotBlank @Pattern(regexp = "^[A-Za-z]{2}$") String countryCode,
            @NotNull CoverageTier coverageTier,
            @NotNull @DecimalMin("0.01") BigDecimal baseMonthlyAmount,
            @NotNull @DecimalMin("0.00") BigDecimal dependentMonthlyAmount,
            @NotNull @DecimalMin("1.0000") BigDecimal ageBand3054Factor,
            @NotNull @DecimalMin("1.0000") BigDecimal ageBand55PlusFactor,
            @NotNull @DecimalMin("0.00") @DecimalMax("50.00") BigDecimal familyDiscountPct) {
    }

    private final AdminService adminService;

    @GetMapping("/advisors")
    public ResponseEntity<List<AdvisorView>> advisors() {
        return noStore(HttpStatus.OK, adminService.listAdvisors(AuthenticatedAdvisor.current()));
    }

    @PostMapping("/advisors")
    public ResponseEntity<AdvisorView> createAdvisor(@Valid @RequestBody CreateAdvisorRequest req) {
        return noStore(HttpStatus.CREATED, adminService.createAdvisor(AuthenticatedAdvisor.current(),
                new CreateAdvisorCommand(req.email(), req.fullName(), req.password(), req.role(), req.primaryCountryCode())));
    }

    @PatchMapping("/advisors/{id}")
    public ResponseEntity<AdvisorView> updateAdvisor(@PathVariable UUID id, @Valid @RequestBody UpdateAdvisorRequest req) {
        return noStore(HttpStatus.OK, adminService.updateAdvisor(AuthenticatedAdvisor.current(), id,
                new UpdateAdvisorCommand(req.role(), req.primaryCountryCode(), req.active())));
    }

    @GetMapping("/tariffs")
    public ResponseEntity<List<TariffView>> tariffs() {
        return noStore(HttpStatus.OK, adminService.listTariffs(AuthenticatedAdvisor.current()));
    }

    @PostMapping("/tariffs")
    public ResponseEntity<TariffView> publishTariff(@Valid @RequestBody PublishTariffRequest req) {
        return noStore(HttpStatus.CREATED, adminService.publishTariff(AuthenticatedAdvisor.current(),
                new PublishTariffCommand(req.countryCode(), req.coverageTier(), req.baseMonthlyAmount(),
                        req.dependentMonthlyAmount(), req.ageBand3054Factor(), req.ageBand55PlusFactor(),
                        req.familyDiscountPct())));
    }

    @GetMapping("/outbox")
    public ResponseEntity<List<OutboxView>> outbox(@RequestParam(required = false) OutboxStatus status) {
        return noStore(HttpStatus.OK, adminService.listOutbox(AuthenticatedAdvisor.current(), status));
    }

    @PostMapping("/outbox/{id}/retry")
    public ResponseEntity<OutboxView> retryOutbox(@PathVariable UUID id) {
        return noStore(HttpStatus.OK, adminService.retryOutbox(AuthenticatedAdvisor.current(), id));
    }

    @GetMapping("/leads/export.csv")
    public void exportCsv(
            @RequestParam(required = false) String countryCode,
            @RequestParam(required = false) LeadStatus status,
            HttpServletResponse response) throws IOException {
        AuthenticatedAdvisor caller = AuthenticatedAdvisor.current();
        List<Lead> leads = adminService.leadsForExport(caller, countryCode, status);
        Map<UUID, String> advisorNames = adminService.advisorNameIndex(caller);

        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"leads-export.csv\"");
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");

        try (CSVPrinter printer = new CSVPrinter(
                new OutputStreamWriter(response.getOutputStream(), StandardCharsets.UTF_8),
                CSVFormat.DEFAULT.builder().setHeader(
                        "id", "country", "full_name", "phone", "channel", "tier", "monthly_premium", "currency",
                        "status", "advisor", "first_contacted_at", "next_callback_at", "created_at").get())) {
            for (Lead l : leads) {
                printer.printRecord(
                        l.getId(), l.getCountryCode(), safe(l.getFullName()), l.getPhoneE164(),
                        l.getPreferredChannel(), l.getCoverageTier(), l.getEstimatedMonthlyPremium().toPlainString(),
                        l.getCurrency(), l.getStatus(),
                        l.getAssignedAdvisorId() != null ? safe(advisorNames.get(l.getAssignedAdvisorId())) : "",
                        l.getFirstContactedAt() != null ? l.getFirstContactedAt() : "",
                        l.getNextCallbackAt() != null ? l.getNextCallbackAt() : "",
                        l.getCreatedAt());
            }
        }
    }

    /** Neutralizes spreadsheet formula injection (cells starting with = + - @ tab or CR). */
    private static String safe(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        char first = value.charAt(0);
        return (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r')
                ? "'" + value : value;
    }

    private static <T> ResponseEntity<T> noStore(HttpStatus status, T body) {
        return ResponseEntity.status(status).header(HttpHeaders.CACHE_CONTROL, "no-store").body(body);
    }
}
