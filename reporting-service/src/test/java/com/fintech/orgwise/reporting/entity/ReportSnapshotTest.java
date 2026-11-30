package com.fintech.orgwise.reporting.entity;

import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.model.naming.Identifier;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.dialect.MySQLDialect;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReportSnapshotTest {

    @Test
    void mysqlSnapshotPayloadColumnHoldsLargeReports() {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting(JdbcSettings.DIALECT, MySQLDialect.class)
                .applySetting(JdbcSettings.ALLOW_METADATA_ON_BOOT, false)
                .build();

        try {
            Metadata metadata = new MetadataSources(registry)
                    .addAnnotatedClass(ReportSnapshot.class)
                    .buildMetadata();
            String payloadType = metadata.getEntityBinding(ReportSnapshot.class.getName()).getTable()
                    .getColumn(Identifier.toIdentifier("payload")).getSqlType(metadata);

            assertThat(payloadType).isEqualToIgnoringCase("longtext");
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
