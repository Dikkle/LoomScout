package com.devotedtex.crm.prospects;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProspectTargetFitTest {
    @Test
    void countsEachCriterionOnceAndIgnoresBlankCriteria() {
        var fit = new ProspectTargetFit(new ProspectTargetFit.Criteria(
            List.of("Apparel brand", "retailer"), List.of("Canada", "United States"), List.of("  ")));
        var prospect = new SalesProspect();
        prospect.setEvidence("This APPAREL BRAND is a retailer based in Canada.");

        var result = fit.assess(prospect);
        assertThat(result.score()).isEqualTo(100);
        assertThat(result.total()).isEqualTo(2);
        assertThat(result.checks().get(0).mentions()).containsExactly("Apparel brand", "retailer");
        assertThat(result.checks().get(1).evidence()).contains("based in Canada");
    }

    @Test
    void searchInputsAndSubstringsAreNotEvidence() {
        var fit = new ProspectTargetFit(new ProspectTargetFit.Criteria(
            List.of("apparel"), List.of("US"), List.of("wool")));
        var prospect = new SalesProspect();
        prospect.setCountry("US");
        prospect.setCustomerType("apparel");
        prospect.setEvidence("Our Australian office sells woollen goods.");

        assertThat(fit.assess(prospect).score()).isZero();
        assertThat(fit.assess(prospect).checks()).allSatisfy(check -> assertThat(check.mentions()).isEmpty());
    }

    @Test
    void scoresPartialEvidenceAndRecognizesChineseTerms() {
        var fit = new ProspectTargetFit(new ProspectTargetFit.Criteria(
            List.of("家纺"), null, List.of("针织面料")));
        var prospect = new SalesProspect();
        prospect.setEvidence("这家公司经营家纺用品。");

        var result = fit.assess(prospect);
        assertThat(result.score()).isEqualTo(50);
        assertThat(result.checks().get(1).mentions()).isEmpty();
    }
}
