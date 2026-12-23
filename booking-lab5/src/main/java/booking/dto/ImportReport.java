package booking.dto;

import java.util.ArrayList;
import java.util.List;

// Итог импорта: сколько записей принято и какие пропущены с причинами
public record ImportReport(int imported, List<ImportIssue> skipped) {

    public ImportReport withSkipped(List<ImportIssue> extra) {
        List<ImportIssue> all = new ArrayList<>(skipped);
        all.addAll(extra);
        return new ImportReport(imported, List.copyOf(all));
    }
}
