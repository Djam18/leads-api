package bj.acc.api.prospects;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.ClassPathResource;

final class ProspectQueries {
    private ProspectQueries() {}

    static String read(String name) {
        return readResource("sql/prospects/" + name);
    }

    static String seed(String name) {
        return readResource("db/seed/prospects/" + name);
    }

    private static String readResource(String path) {
        var resource = new ClassPathResource(path + ".sql");
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot load " + resource.getPath(), exception);
        }
    }
}
