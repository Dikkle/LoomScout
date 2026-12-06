package com.devotedtex.crm.prospects;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProspectScoringTest {
    @Test void qualifiedBuyerWithEvidenceAndEmailIsReady(){
        SalesProspect p=new SalesProspect();p.setCompanyName("Northwind Apparel");p.setDomain("northwind.example");
        p.setCountry("United States");p.setCustomerType("Garment Manufacturer");p.setEvidence("New apparel collection and supplier sourcing");
        p.setContactName("Alex Buyer");p.setContactTitle("Fabric Sourcing Manager");p.setEmail("alex@northwind.example");
        assertEquals(100,ProspectScoring.score(p));assertTrue(ProspectScoring.isReady(p));
    }

    @Test void normalizesCompanyDomain(){
        assertEquals("example.co.uk",ProspectDiscoveryService.domain("https://www.example.co.uk/products/fabric"));
        assertNull(ProspectDiscoveryService.domain("not a url"));
    }
}
