package com.pathfinder.backend.it;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What the database itself allows after the migrations. The queries cover every table in the
 * public schema, so a later migration that forgets to protect a new table fails here.
 */
class DatabaseAccessPostgresIT extends PostgresIT {

    private static final String TABLES = "from pg_class c join pg_namespace n on n.oid = c.relnamespace "
            + "where n.nspname = 'public' and c.relkind in ('r','p','v','m')";

    private List<String> names(String condition) {
        return jdbc.queryForList("select c.relname " + TABLES + " and " + condition, String.class);
    }

    @Test
    void everyTableHasRowLevelSecurity() {
        assertEquals(List.of(), names("not c.relrowsecurity"));
    }

    @Test
    void supabaseApiRolesHaveNoPrivilegesOnAnyTable() {
        for (String role : List.of("anon", "authenticated", "service_role")) {
            assertEquals(List.of(), names("has_table_privilege('" + role
                    + "', c.oid, 'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER')"), role);
        }
    }

    @Test
    void runtimeRoleReadsAndWritesApplicationTablesButNotMigrationHistory() {
        assertEquals(List.of("flyway_schema_history"),
                names("not has_table_privilege('pathfinder_runtime', c.oid, 'SELECT')"));
        assertEquals(List.of(), names("c.relname <> 'flyway_schema_history' and not exists "
                + "(select 1 from pg_policy p where p.polrelid = c.oid)"));
        assertEquals(Boolean.FALSE, jdbc.queryForObject(
                "select rolsuper or rolcreatedb or rolcreaterole or rolbypassrls from pg_roles "
                        + "where rolname = 'pathfinder_runtime'", Boolean.class));
    }
}
