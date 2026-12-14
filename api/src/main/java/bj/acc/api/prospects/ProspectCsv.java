package bj.acc.api.prospects;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Types;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Component
class ProspectCsv {
    private static final int ROW_BATCH_SIZE = 500;
    static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final String ROWS = ProspectQueries.read("export-jobs/rows");
    private static final String ACTIVE_REQUESTER = ProspectQueries.read("export-jobs/active-requester");

    private final JdbcClient sql;

    ProspectCsv(JdbcClient sql) {
        this.sql = sql;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, timeout = 30)
    byte[] generate(UUID requester) {
        if (!sql.sql(ACTIVE_REQUESTER).param("actor", requester).query(Boolean.class).single()) {
            throw new ExportRejected("access_revoked");
        }
        var csv = new ByteArrayOutputStream();
        append(csv, "\uFEFFNom;Téléphone;Courriel;Entreprise;Branche;Statut;Gestionnaire\r\n");
        UUID cursor = null;
        while (true) {
            var rows = sql.sql(ROWS).param("after", cursor, Types.OTHER).param("size", ROW_BATCH_SIZE)
                    .query((row, index) -> new CsvRow(row.getObject("id", UUID.class), String.join(";",
                            cell(row.getString("full_name")), cell(row.getString("phone")), cell(row.getString("email")),
                            cell(row.getString("company")), cell(Prospect.Line.valueOf(row.getString("line_of_interest")).label()),
                            cell(row.getString("status")), cell(row.getString("owner_name"))) + "\r\n")).list();
            for (var row : rows) append(csv, row.csv());
            if (rows.size() < ROW_BATCH_SIZE) return csv.toByteArray();
            cursor = rows.getLast().id();
        }
    }

    private static void append(ByteArrayOutputStream csv, String row) {
        byte[] bytes = row.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_BYTES - csv.size()) throw new ExportRejected("too_large");
        csv.writeBytes(bytes);
    }

    private static String cell(String value) {
        if (value == null) return "\"\"";
        String text = value.stripLeading();
        if (!text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private record CsvRow(UUID id, String csv) {}

    static class ExportRejected extends RuntimeException {
        private final String code;

        ExportRejected(String code) {
            super(code);
            this.code = code;
        }

        String code() { return code; }
    }
}
