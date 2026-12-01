package com.insider.referral.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

/**
 * V18 replaced the tech-only role_category with field → specialization. Existing jobs and job alerts must keep
 * their meaning: run the migrations to V17 in a separate schema, add old-style rows, then run V18.
 */
class TaxonomyMigrationTest {

    @Test
    void oldCategoriesMapOntoTheNewProfessions() throws Exception {
        DataSource ds = TestDatabase.get();
        String schema = "mig_v18_" + System.nanoTime();
        Flyway.configure().dataSource(ds).schemas(schema).target("17").load().migrate();

        try (Connection c = ds.getConnection(); Statement st = c.createStatement()) {
            st.execute("set search_path to " + schema);
            st.execute("insert into users (id, role, email, linkedin_url, created_at) values (1, 'CANDIDATE', 'a@m.test', 'linkedin.com/in/a', now())");
            st.execute("insert into companies (id, name, name_key) values (1, 'Old Co', 'old co')");
            String[] roles = {"BACKEND", "DEVOPS", "DATA", "MARKETING", "HR", "OTHER", "SOMETHING_ODD"};
            for (int i = 0; i < roles.length; i++) {
                st.execute("insert into opportunities (id, company_id, created_by, title, role_category) values ("
                        + (i + 1) + ", 1, 1, 'Job " + i + "', '" + roles[i] + "')");
            }
            st.execute("insert into candidate_interests (id, user_id, role_category) values (1, 1, 'BACKEND'), (2, 1, 'DATA'), (3, 1, 'FINANCE')");
        }

        Flyway.configure().dataSource(ds).schemas(schema).load().migrate();

        try (Connection c = ds.getConnection(); Statement st = c.createStatement()) {
            st.execute("set search_path to " + schema);
            Map<String, String> jobs = new HashMap<>();
            try (ResultSet r = st.executeQuery("""
                    select o.title, f.code || '/' || s.code from opportunities o
                    join job_specializations s on s.id = o.specialization_id join job_fields f on f.id = o.field_id""")) {
                while (r.next()) jobs.put(r.getString(1), r.getString(2));
            }
            assertThat(jobs).containsEntry("Job 0", "software-and-it/backend-development")
                    .containsEntry("Job 1", "software-and-it/devops-and-cloud")
                    .containsEntry("Job 2", "data-and-ai/data-analysis")
                    .containsEntry("Job 3", "marketing-and-communications/other-marketing-and-communications")
                    .containsEntry("Job 4", "human-resources/other-human-resources")
                    .containsEntry("Job 5", "other/other")
                    .containsEntry("Job 6", "other/other");                                    // unknown values still get a home

            Map<Long, String> alerts = new HashMap<>();
            try (ResultSet r = st.executeQuery("""
                    select i.id, coalesce(f.code, '-') || '/' || coalesce(s.code, '-') from candidate_interests i
                    left join job_fields f on f.id = i.field_id left join job_specializations s on s.id = i.specialization_id""")) {
                while (r.next()) alerts.put(r.getLong(1), r.getString(2));
            }
            assertThat(alerts).containsEntry(1L, "software-and-it/backend-development")      // a tech sub-role: that specialization
                    .containsEntry(2L, "data-and-ai/-")                                          // a broad one: the whole field
                    .containsEntry(3L, "finance-and-accounting/-");
            try (ResultSet r = st.executeQuery("select count(*) from information_schema.columns where table_schema = '" + schema
                    + "' and column_name = 'role_category'")) {
                r.next();
                assertThat(r.getInt(1)).isZero();
            }
        }
    }
}
