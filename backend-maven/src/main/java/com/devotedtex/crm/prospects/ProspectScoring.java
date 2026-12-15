package com.devotedtex.crm.prospects;

import java.util.Locale;

final class ProspectScoring {
    private static final String[] FIT = {"apparel","garment","clothing","fashion","textile","fabric","home textile","sportswear","footwear","bag","upholstery"};
    private static final String[] BUYERS = {"sourcing","buyer","procurement","purchasing","supply chain","product development","founder","owner","director"};
    private ProspectScoring() {}

    static int score(SalesProspect p) {
        int score=0;
        String evidence=text(p.getCustomerType(),p.getEvidence(),p.getCompanyName());
        if(notBlank(p.getDomain())||notBlank(p.getWebsite()))score+=10;
        if(containsAny(evidence,FIT))score+=30; else if(notBlank(p.getCustomerType()))score+=15;
        if(notBlank(p.getEvidence()))score+=25;
        if(notBlank(p.getCountry()))score+=10;
        String contact=text(p.getContactTitle(),p.getContactName());
        if(containsAny(contact,BUYERS))score+=15; else if(notBlank(p.getContactName()))score+=8;
        if(notBlank(p.getEmail()))score+=10;
        if (!notBlank(p.getContactName()) && containsAny(contact,BUYERS)) score-=5;
        if (!notBlank(p.getCustomerType()) && containsAny(evidence,FIT)) score-=15;
        return Math.min(100,score);
    }

    static boolean isReady(SalesProspect p){return p.getStatus()!=ProspectStatus.UNSUBSCRIBED && p.getStatus()!=ProspectStatus.INVALID && p.getStatus()!=ProspectStatus.REJECTED && score(p)>=70&&notBlank(p.getEmail());}
    private static boolean containsAny(String text,String[] values){for(String value:values)if(text.contains(value))return true;return false;}
    private static String text(String...values){StringBuilder out=new StringBuilder();for(String value:values)if(value!=null)out.append(' ').append(value.toLowerCase(Locale.ROOT));return out.toString();}
    private static boolean notBlank(String value){return value!=null&&!value.isBlank();}
}
