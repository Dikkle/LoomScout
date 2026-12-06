package com.devotedtex.crm.prospects;

import com.devotedtex.crm.audit.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

@Service
public class ProspectService {
    private final SalesProspectRepository prospects;
    private final OutreachSuppressionRepository suppressions;
    private final AuditService audit;

    public ProspectService(SalesProspectRepository prospects,OutreachSuppressionRepository suppressions,AuditService audit){
        this.prospects=prospects;this.suppressions=suppressions;this.audit=audit;
    }

    public Page<SalesProspect> list(int page,int size,String keyword,String country,ProspectStatus status){
        int safeSize=Math.max(1,Math.min(size,100));return prospects.search(status,blankTo(country,""),blankTo(keyword,""),PageRequest.of(Math.max(0,page),safeSize,Sort.by(Sort.Direction.DESC,"score","id")));
    }

    Page<ProspectTargetFit.RankedProspect> targetFit(int page, int size, String keyword, String country,
                                                     ProspectStatus status, boolean allCriteria, boolean matchesOnly,
                                                     ProspectTargetFit.Criteria criteria) {
        ProspectTargetFit fit = new ProspectTargetFit(criteria);
        if (fit.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter at least one target criterion");
        var candidates = prospects.search(status, blankTo(country,""), blankTo(keyword,""), Pageable.unpaged());
        var ranked = candidates.stream()
            .map(prospect -> new ProspectTargetFit.RankedProspect(prospect, fit.assess(prospect)))
            .filter(row -> !matchesOnly || row.targetFit().matched() > 0)
            .filter(row -> !allCriteria || row.targetFit().matched() == row.targetFit().total())
            .sorted(Comparator.comparingInt((ProspectTargetFit.RankedProspect row) -> row.targetFit().score())
                .thenComparingInt(row -> row.prospect().getScore())
                .thenComparingLong(row -> row.prospect().getId()).reversed())
            .toList();
        var request = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)));
        int start = (int) Math.min(ranked.size(), request.getOffset());
        int end = start + Math.min(request.getPageSize(), ranked.size() - start);
        return new PageImpl<>(ranked.subList(start, end), request, ranked.size());
    }
    public SalesProspect require(Long id){return prospects.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"潜客不存在"));}

    public SalesProspect update(Long id,SalesProspect input,String username){
        SalesProspect p=require(id);Map<String,Object> before=snapshot(p);copy(input,p);normalize(p);checkDuplicate(p,id);p.setScore(ProspectScoring.score(p));
        if(!terminal(p.getStatus()))p.setStatus(ProspectScoring.isReady(p)?ProspectStatus.READY:(p.getScore()>=70?ProspectStatus.QUALIFIED:ProspectStatus.NEW));
        p=prospects.save(p);audit.record("PROSPECT","PROSPECT_UPDATED","SALES_PROSPECT",id,before,snapshot(p),null,username);return p;
    }
    public SalesProspect setStatus(Long id,ProspectStatus status,String username){if(status==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"状态不能为空");SalesProspect p=require(id);p.setStatus(status);if(status==ProspectStatus.REPLIED||status==ProspectStatus.INTERESTED)p.setRepliedAt(Instant.now());p=prospects.save(p);audit.record("PROSPECT","STATUS_CHANGED","SALES_PROSPECT",id,Map.of("status",status),username);return p;}

    public SalesProspect suppress(Long id,String reason,String username){
        SalesProspect p=require(id);if(isBlank(p.getEmail()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"该潜客没有邮箱");
        if(!suppressions.existsByEmailIgnoreCase(p.getEmail())){OutreachSuppression row=new OutreachSuppression();row.setEmail(p.getEmail().toLowerCase(Locale.ROOT));row.setReason(isBlank(reason)?"Manual suppression":reason.trim());row.setCreatedBy(username);suppressions.save(row);}
        p.setStatus(ProspectStatus.UNSUBSCRIBED);p=prospects.save(p);audit.record("PROSPECT","EMAIL_SUPPRESSED","SALES_PROSPECT",id,Map.of("email",p.getEmail(),"reason",reason==null?"":reason),username);return p;
    }

    public Map<String,Long> stats(){Map<String,Long> out=new LinkedHashMap<>();out.put("total",prospects.count());for(ProspectStatus status:ProspectStatus.values())out.put(status.name(),prospects.countByStatus(status));return out;}

    private void copy(SalesProspect from,SalesProspect to){
        to.setCompanyName(from.getCompanyName());to.setDomain(from.getDomain());to.setWebsite(from.getWebsite());to.setCountry(from.getCountry());to.setCustomerType(from.getCustomerType());
        to.setContactName(from.getContactName());to.setContactTitle(from.getContactTitle());to.setEmail(from.getEmail());to.setEmailStatus(from.getEmailStatus());to.setLinkedinUrl(from.getLinkedinUrl());
        to.setSourceType(blankTo(from.getSourceType(),"MANUAL"));to.setSourceUrl(from.getSourceUrl());to.setEvidence(from.getEvidence());
    }
    private void normalize(SalesProspect p){
        p.setCompanyName(required(p.getCompanyName(),"公司名称不能为空"));p.setCountry(required(p.getCountry(),"国家不能为空"));
        String domain=ProspectDiscoveryService.domain(p.getDomain());if(domain==null)domain=ProspectDiscoveryService.domain(p.getWebsite());p.setDomain(domain);
        p.setEmail(lowerOrNull(p.getEmail()));p.setWebsite(nullIfBlank(p.getWebsite()));p.setSourceUrl(nullIfBlank(p.getSourceUrl()));p.setLinkedinUrl(nullIfBlank(p.getLinkedinUrl()));
    }
    private void checkDuplicate(SalesProspect p,Long ownId){
        if(p.getDomain()!=null&&prospects.findFirstByDomainIgnoreCase(p.getDomain()).filter(x->!x.getId().equals(ownId)).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"该企业域名已存在于潜客池");
        if(p.getEmail()!=null&&prospects.findFirstByEmailIgnoreCase(p.getEmail()).filter(x->!x.getId().equals(ownId)).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"该邮箱已存在于潜客池");
    }
    private boolean terminal(ProspectStatus status){return status==ProspectStatus.UNSUBSCRIBED||status==ProspectStatus.REJECTED||status==ProspectStatus.INVALID;}
    private Map<String,Object> snapshot(SalesProspect p){Map<String,Object> v=new LinkedHashMap<>();v.put("company",p.getCompanyName());v.put("domain",p.getDomain());v.put("email",p.getEmail());v.put("score",p.getScore());v.put("status",p.getStatus());return v;}
    private static String required(String v,String message){if(isBlank(v))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);return v.trim();}
    private static String lowerOrNull(String v){String value=nullIfBlank(v);return value==null?null:value.toLowerCase(Locale.ROOT);}
    private static String nullIfBlank(String v){return isBlank(v)?null:v.trim();}
    private static String blankTo(String v,String fallback){return isBlank(v)?fallback:v.trim();}
    private static boolean isBlank(String v){return v==null||v.isBlank();}
}
