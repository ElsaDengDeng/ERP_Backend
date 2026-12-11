package com.erp.online.workflow.repository;

import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** SQL Server metadata writes on the surrounding JPA transaction's connection. */
@Repository
public class WorkflowMetadataWriter {
    private final JdbcTemplate jdbc;
    public WorkflowMetadataWriter(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void lockBusinessType(String businessType) {
        jdbc.execute((ConnectionCallback<Void>) connection -> {
            try (var call = connection.prepareCall("{? = call sys.sp_getapplock(?, ?, ?, ?)}")) {
                call.registerOutParameter(1, Types.INTEGER);
                call.setString(2, "erp.workflow.metadata:" + businessType);
                call.setString(3, "Exclusive");
                call.setString(4, "Transaction");
                call.setInt(5, 10000);
                call.execute();
                if (call.getInt(1) < 0) {
                    throw new IllegalStateException("Workflow登録用DBロックを取得できません: " + businessType);
                }
            }
            return null;
        });
    }

    public Map<String, String> columns(String table) {
        var result = new LinkedHashMap<String, String>();
        for (String name : jdbc.queryForList(
                "SELECT name FROM sys.columns WHERE object_id = OBJECT_ID(?) ORDER BY column_id",
                String.class, "dbo." + table)) {
            result.put(name.toLowerCase(Locale.ROOT), name);
        }
        if (result.isEmpty()) throw new IllegalStateException("Workflowテーブルが存在しません: " + table);
        return result;
    }

    public void aliases(Map<String, Object> values, Map<String, String> columns,
            Object value, String... aliases) {
        boolean found = false;
        for (String alias : aliases) {
            String actual = columns.get(alias.toLowerCase(Locale.ROOT));
            if (actual != null) { values.put(actual, value); found = true; }
        }
        if (!found) throw new IllegalStateException("Workflow列が存在しません: " + String.join(" / ", aliases));
    }

    public long insert(String table, String idColumn, Map<String, Object> values) {
        String columns = values.keySet().stream().map(WorkflowMetadataWriter::quote)
                .collect(java.util.stream.Collectors.joining(","));
        String parameters = String.join(",", java.util.Collections.nCopies(values.size(), "?"));
        Long id = jdbc.queryForObject("INSERT INTO dbo." + quote(table) + " (" + columns
                + ") OUTPUT INSERTED." + quote(idColumn) + " VALUES (" + parameters + ")",
                Long.class, values.values().toArray());
        if (id == null) throw new IllegalStateException("Workflow登録IDを取得できません: " + table);
        return id;
    }
    private static String quote(String name) { return "[" + name.replace("]", "]]") + "]"; }
}
