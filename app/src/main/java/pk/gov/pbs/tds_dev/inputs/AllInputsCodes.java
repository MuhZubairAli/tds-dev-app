package pk.gov.pbs.tds_dev.inputs;

import android.app.Application;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import pk.gov.pbs.formbuilder.database.FormBuilderRepository;
import pk.gov.pbs.formbuilder.models.Annexure;
import pk.gov.pbs.formbuilder.models.pojos.Annex;

/**
 * Code list of the annex questions of the section "Inputs". Annex inputs read their list from
 * the framework's {@code Annexure} table, so the list is copied into it by
 * {@link #ensureLoaded(Application)}.
 */
public final class AllInputsCodes {
    /** Identifier of the colours list. */
    public static final String COLORS = "tds_dev_colors";

    /** {code, colour}. */
    private static final String[][] COLOR_LIST = {
            {"01", "Red"},
            {"02", "Green"},
            {"03", "Blue"},
            {"04", "Yellow"},
            {"05", "Black"},
            {"06", "White"},
    };

    private AllInputsCodes() {
    }

    /** Copies the entries that are not yet stored into the {@code Annexure} table. */
    public static void ensureLoaded(@NonNull Application application) {
        FormBuilderRepository repository = FormBuilderRepository.getInstance(application);
        Set<String> storedCodes = new HashSet<>();
        for (Annex stored : repository.getAnnexDao().getAnnexuresByIdentifier(COLORS)) {
            storedCodes.add(stored.code);
        }

        List<Annexure> missing = new ArrayList<>();
        for (String[] entry : COLOR_LIST) {
            if (!storedCodes.contains(entry[0])) {
                missing.add(new Annexure(COLORS, entry[1], entry[0]));
            }
        }
        if (!missing.isEmpty()) {
            repository.getDatabase().insertOrThrow(missing.toArray());
        }
    }
}
