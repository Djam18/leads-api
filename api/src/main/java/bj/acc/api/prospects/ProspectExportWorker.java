package bj.acc.api.prospects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class ProspectExportWorker {
    private static final Logger LOG = LoggerFactory.getLogger(ProspectExportWorker.class);
    private final ProspectExportQueue queue;
    private final ProspectCsv csv;
    private final boolean enabled;

    ProspectExportWorker(ProspectExportQueue queue, ProspectCsv csv,
            @Value("${app.prospects.export-worker-enabled:true}") boolean enabled) {
        this.queue = queue;
        this.csv = csv;
        this.enabled = enabled;
    }

    @Scheduled(fixedDelayString = "${app.prospects.export-worker-delay:2000}")
    void poll() {
        if (enabled) {
            queue.reap();
            processNext();
        }
    }

    boolean processNext() {
        var pending = queue.claim();
        if (pending.isEmpty()) return false;
        var job = pending.get();
        byte[] output;
        try {
            output = csv.generate(job.requester());
        } catch (ProspectCsv.ExportRejected rejection) {
            queue.failed(job, rejection.code(), false);
            return true;
        } catch (RuntimeException failure) {
            LOG.warn("Prospect export {} failed on attempt {} ({})", job.id(), job.attempts(), failure.getClass().getSimpleName());
            queue.failed(job, "generation_failed", true);
            return true;
        }
        queue.ready(job, output);
        return true;
    }
}
