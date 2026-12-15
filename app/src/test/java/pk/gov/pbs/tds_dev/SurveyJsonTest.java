package pk.gov.pbs.tds_dev;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import pk.gov.pbs.tds.survey.JsonSection;
import pk.gov.pbs.tds.survey.JsonSurvey;
import pk.gov.pbs.tds_dev.extra.Agriculture;
import pk.gov.pbs.tds_dev.extra.Energy;
import pk.gov.pbs.tds_dev.extra.FoodSecurity;
import pk.gov.pbs.tds_dev.extra.HouseholdAssets;
import pk.gov.pbs.tds_dev.extra.HouseholdIncome;
import pk.gov.pbs.tds_dev.extra.Migration;
import pk.gov.pbs.tds_dev.extra.Remarks;
import pk.gov.pbs.tds_dev.extra.Sanitation;
import pk.gov.pbs.tds_dev.inputs.AllInputs;
import pk.gov.pbs.tds_dev.models.HouseholdRoster;
import pk.gov.pbs.tds_dev.models.HousingCondition;
import pk.gov.pbs.tds_dev.models.MemberHealth;
import pk.gov.pbs.tds_dev.models.MemberTrip;

public class SurveyJsonTest {
    private static final String SURVEY_PATH = "src/main/assets/survey.json";

    private static final String[] EXPECTED_IDS = {
            "Inputs", "Roster", "Housing", "Health", "Trips",
            "Assets", "Agriculture", "Income", "Energy",
            "Water & Sanitation", "Food Security", "Migration", "Remarks"
    };

    private static final Class<?>[] EXPECTED_MODELS = {
            AllInputs.class, HouseholdRoster.class, HousingCondition.class, MemberHealth.class, MemberTrip.class,
            HouseholdAssets.class, Agriculture.class, HouseholdIncome.class, Energy.class,
            Sanitation.class, FoodSecurity.class, Migration.class, Remarks.class
    };

    @Test
    public void surveyJson_hasNoProblems() throws Exception {
        String json = new String(Files.readAllBytes(Paths.get(SURVEY_PATH)), StandardCharsets.UTF_8);
        List<String> problems = JsonSurvey.problems(json);
        assertTrue("Unexpected survey.json problems:\n" + String.join("\n", problems), problems.isEmpty());
    }

    @Test
    public void surveyJson_matchesMetaManifestOrderAndModels() throws Exception {
        String json = new String(Files.readAllBytes(Paths.get(SURVEY_PATH)), StandardCharsets.UTF_8);
        JsonSurvey survey = JsonSurvey.fromJson(json);
        List<JsonSection> sections = survey.getSections();

        assertEquals(EXPECTED_IDS.length, sections.size());
        for (int i = 0; i < EXPECTED_IDS.length; i++) {
            assertEquals("Section " + i + " id", EXPECTED_IDS[i], sections.get(i).getId());
            assertEquals("Section " + i + " model", EXPECTED_MODELS[i], sections.get(i).getModelClass());
        }
    }
}
