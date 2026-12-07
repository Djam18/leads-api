package com.djam.leadsapi.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
class DatabaseSchemaAndInvariantsIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void verifiesFlywaySeedsAndAllPrecisionIndexesExist() {
        Integer marketCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM markets WHERE active = TRUE", Integer.class);
        Integer tariffCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tariff_plans WHERE active = TRUE", Integer.class);
        Integer advisorCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM advisors WHERE active = TRUE", Integer.class);

        assertThat(marketCount).isEqualTo(5);
        assertThat(tariffCount).isEqualTo(15);
        assertThat(advisorCount).isGreaterThanOrEqualTo(3);

        List<String> indexNames = jdbcTemplate.queryForList(
                "SELECT indexname FROM pg_indexes WHERE schemaname = current_schema()", String.class);
        assertThat(indexNames).contains(
                "uq_tariff_plans_active_market_tier",
                "idx_leads_country_status_cursor",
                "idx_leads_status_cursor",
                "idx_leads_all_cursor",
                "idx_leads_advisor_status_cursor",
                "idx_leads_country_phone_recent",
                "idx_lead_events_lead_occurred",
                "idx_outbox_pending_due",
                "idx_idempotency_expires_at");
    }

    @Test
    void enforcesZeroDecimalXofAndCompositeMarketTariffForeignKeysInPostgres() {
        UUID leadId = UUID.randomUUID();

        // 1. Fractional XOF (15000.50 XOF) must be rejected by chk_leads_zero_decimal_currencies
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO leads (
                    id, country_code, tariff_plan_id, coverage_tier, currency,
                    full_name, phone_e164, preferred_channel, birth_year, dependents_count,
                    estimated_monthly_premium, status, version
                ) VALUES (
                    ?, 'BJ', '11111111-0001-4000-8000-000000000002', 'BALANCED', 'XOF',
                    'Koffi Mensah', '+2290166421890', 'WHATSAPP', 1990, 1,
                    15000.50, 'NEW', 0
                )
                """, leadId))
                .isInstanceOf(DataIntegrityViolationException.class);

        // 2. Pairing Benin ('BJ') with Ghanaian tariff plan ('GH') must be rejected by composite FK
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO leads (
                    id, country_code, tariff_plan_id, coverage_tier, currency,
                    full_name, phone_e164, preferred_channel, birth_year, dependents_count,
                    estimated_monthly_premium, status, version
                ) VALUES (
                    ?, 'BJ', '11111111-0005-4000-8000-000000000002', 'BALANCED', 'XOF',
                    'Koffi Mensah', '+2290166421890', 'WHATSAPP', 1990, 1,
                    15000.00, 'NEW', 0
                )
                """, leadId))
                .isInstanceOf(DataIntegrityViolationException.class);

        // 3. NEW lead with non-null assigned_advisor_id must be rejected by chk_leads_assignment_consistency
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO leads (
                    id, country_code, tariff_plan_id, coverage_tier, currency,
                    full_name, phone_e164, preferred_channel, birth_year, dependents_count,
                    estimated_monthly_premium, status, assigned_advisor_id, assigned_at, version
                ) VALUES (
                    ?, 'BJ', '11111111-0001-4000-8000-000000000002', 'BALANCED', 'XOF',
                    'Koffi Mensah', '+2290166421890', 'WHATSAPP', 1990, 1,
                    15000.00, 'NEW', '22222222-0000-4000-8000-000000000001', NOW(), 0
                )
                """, leadId))
                .isInstanceOf(DataIntegrityViolationException.class);

        // 4. Duplicate active tariff plan for ('BJ', 'BALANCED') must be rejected by partial unique index
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO tariff_plans (
                    id, country_code, coverage_tier, plan_version,
                    base_monthly_amount, dependent_monthly_amount,
                    age_band_30_54_factor, age_band_55_plus_factor, family_discount_pct, active
                ) VALUES (
                    ?, 'BJ', 'BALANCED', 99, 16000, 6500, 1.2000, 1.6500, 10.00, TRUE
                )
                """, UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);

        // 5. Deleting a market referenced by tariff_plans must be blocked by ON DELETE RESTRICT
        assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM markets WHERE country_code = 'BJ'"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional
    void confirmsKeysetIndexUsageViaExplainPlan() {
        jdbcTemplate.execute("SET LOCAL enable_seqscan = off");
        List<String> planLines = jdbcTemplate.queryForList("""
                EXPLAIN SELECT id, created_at FROM leads
                WHERE country_code = 'BJ' AND status = 'NEW'
                  AND (created_at, id) < (NOW(), 'ffffffff-ffff-ffff-ffff-ffffffffffff'::uuid)
                ORDER BY created_at DESC, id DESC
                LIMIT 21
                """, String.class);
        String fullPlan = String.join("\n", planLines);
        assertThat(fullPlan).contains("Index Scan");
        assertThat(fullPlan).containsAnyOf("idx_leads_country_status_cursor", "idx_leads_status_cursor");
        assertThat(fullPlan).doesNotContain("Sort ");
    }
}
