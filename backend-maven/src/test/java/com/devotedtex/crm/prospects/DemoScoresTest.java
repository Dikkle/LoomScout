package com.devotedtex.crm.prospects;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class DemoScoresTest {
 @Test void birch(){
    var p=new SalesProspect();
    String base="Birch is an apparel brand in the United States buying linen. ";
    p.setEvidence(base);
    assertEquals(100,p.getDefaultFit().score());
    for(String s:new String[]{"It stopped buying the fabric.","It no longer orders linen.","It stopped ordering linen."}){
        p.setEvidence(base+s);
        assertEquals(67,p.getDefaultFit().score());
        assertTrue(p.getDefaultFit().checks().get(2).stopped());
    }
    p.setEvidence("Birch stopped buying cotton but still orders linen.");
    assertEquals(33,p.getDefaultFit().score());
    p.setEvidence(null);assertEquals(0,p.getDefaultFit().score());
 }
 @Test void missingData(){
    var p=new SalesProspect();
    p.setDomain("buyer.example");p.setCountry("UK");p.setCustomerType("apparel");
    p.setEvidence("apparel");p.setContactName("Alex");p.setContactTitle("Buyer");
    assertEquals(90,p.getReadiness());assertFalse(p.isOutreachReady());
    p.setEmail("a@buyer.example");assertTrue(p.isOutreachReady());
    p.setStatus(ProspectStatus.UNSUBSCRIBED);assertFalse(p.isOutreachReady());
    p.setStatus(ProspectStatus.NEW);p.setEvidence(null);p.setDomain(null);
    assertEquals(65,p.getReadiness());assertFalse(p.isOutreachReady());
 }
}
