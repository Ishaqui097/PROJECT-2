package com.forza.crm.config;

import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
public class LocalDevelopmentBootstrap implements ApplicationRunner {
    public static final UUID ORGANIZATION_ID = UUID.fromString("5b78a500-9bb7-4cf8-86e3-5f25ad414b10");
    public static final UUID USER_ID = UUID.fromString("f0c3b91a-6339-4337-974b-40413c0a0a10");
    public static final String SUBJECT = "local-owner";
    private final JdbcTemplate jdbc;
    public LocalDevelopmentBootstrap(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.update("insert into organizations (id, name, slug, status) values (?, ?, ?, 'ACTIVE') on conflict (id) do nothing",
            ORGANIZATION_ID, "FORZA-CRM Local Development", "forza-local");
        jdbc.update("insert into app_users (id, identity_subject, email, first_name, last_name, display_name, onboarding_completed, onboarding_completed_at, status) values (?, ?, ?, ?, ?, ?, true, now(), 'ACTIVE') on conflict (identity_subject) do update set onboarding_completed = true",
            USER_ID, SUBJECT, "local-owner@forza.test", "Local", "Owner", "Local Workspace Owner");
        jdbc.update("insert into organization_memberships (id, organization_id, user_id, role, status) values (?, ?, ?, 'OWNER', 'ACTIVE') on conflict (organization_id, user_id) do nothing",
            UUID.fromString("d4ec8d9f-94f8-4927-9edf-26ddb3c90d4f"), ORGANIZATION_ID, USER_ID);
    }
}
