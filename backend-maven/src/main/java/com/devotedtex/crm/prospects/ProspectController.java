package com.devotedtex.crm.prospects;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/prospects")
public class ProspectController {
    private static final String LOCAL_OPERATOR = "local";
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    private final ProspectService service;
    private final ProspectDiscoveryService discovery;
    private final ProspectMailService mail;
    private final ProspectLlmService llm;

    public ProspectController(org.springframework.jdbc.core.JdbcTemplate jdbc,ProspectService service,ProspectDiscoveryService discovery,ProspectMailService mail,ProspectLlmService llm){this.jdbc=jdbc;this.service=service;this.discovery=discovery;this.mail=mail;this.llm=llm;}

    @PostMapping("/textile-directory")
    @org.springframework.transaction.annotation.Transactional
    public Map<String, Integer> importDirectory() throws java.io.IOException {
        var resource = new org.springframework.core.io.ClassPathResource("textile-directory.sql");
        String sql = resource.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return Map.of("added", jdbc.update(sql));
    }

    @GetMapping public Page<SalesProspect> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,
        @RequestParam(required=false) String keyword,@RequestParam(required=false) String country,@RequestParam(required=false) ProspectStatus status){return service.list(page,size,keyword,country,status);}
    @PostMapping("/target-fit")
    public Page<ProspectTargetFit.RankedProspect> targetFit(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size, @RequestParam(required=false) String keyword,
            @RequestParam(required=false) String country, @RequestParam(required=false) ProspectStatus status,
            @RequestParam(defaultValue="false") boolean allCriteria,
            @RequestParam(defaultValue="false") boolean matchesOnly, @Valid @RequestBody ProspectTargetFit.Criteria criteria) {
        return service.targetFit(page, size, keyword, country, status, allCriteria, matchesOnly, criteria);
    }

    @PostMapping("/{id}/target-fit/explain")
    public Map<String,String> explainTargetFit(@PathVariable Long id, @Valid @RequestBody ProspectTargetFit.Criteria criteria,
            @RequestParam(defaultValue="ENGLISH") ProspectLlmService.Language language) {
        return Map.of("summary", llm.explainTargetFit(id, criteria, language));
    }
    @GetMapping("/stats") public Map<String,Long> stats(){return service.stats();}
    @GetMapping("/provider-status") public Map<String,Object> providerStatus(){
        ProspectDiscoveryService.ProviderStatus providers=discovery.providers();ProspectMailService.MailStatus email=mail.status();
        return Map.of("braveConfigured",providers.braveConfigured(),"apolloConfigured",providers.apolloConfigured(),"llmConfigured",llm.configured(),"smtpConfigured",email.smtpConfigured(),"imapConfigured",email.imapConfigured(),"inboxPollingEnabled",email.inboxPollingEnabled(),"dailyLimit",email.dailyLimit(),"sentToday",email.sentToday());
    }

    @PutMapping("/{id}") public SalesProspect update(@PathVariable Long id,@Valid @RequestBody SalesProspect body){return service.update(id,body,LOCAL_OPERATOR);}
    @PatchMapping("/{id}/status") public SalesProspect status(@PathVariable Long id,@RequestBody StatusRequest request){return service.setStatus(id,request.status(),LOCAL_OPERATOR);}
    @PostMapping("/{id}/suppress") public SalesProspect suppress(@PathVariable Long id,@RequestBody(required=false) SuppressRequest request){return service.suppress(id,request==null?null:request.reason(),LOCAL_OPERATOR);}

    @PostMapping("/discover") public ProspectDiscoveryService.DiscoveryResult discover(@RequestBody ProspectDiscoveryService.DiscoveryRequest request){return discovery.discover(request,LOCAL_OPERATOR);}
    @PostMapping("/{id}/enrich") public SalesProspect enrich(@PathVariable Long id,@RequestBody(required=false) EnrichRequest request){
        return discovery.enrich(service.require(id),request==null?null:request.jobTitles(),LOCAL_OPERATOR);
    }

    @GetMapping("/emails") public Page<OutreachMessage> emails(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(required=false) OutreachMessage.Direction direction,@RequestParam(required=false) Long prospectId){return mail.list(page,size,direction,prospectId);}
    @PostMapping("/{id}/ai-draft") public ProspectLlmService.DraftResult aiDraft(@PathVariable Long id,@Valid @RequestBody ProspectLlmService.DraftRequest request){return llm.generate(id,request,LOCAL_OPERATOR);}
    @PostMapping("/{id}/emails") public OutreachMessage draft(@PathVariable Long id,@RequestBody DraftRequest request){return mail.draft(id,request.subject(),request.body(),Boolean.TRUE.equals(request.queue()),LOCAL_OPERATOR);}
    @PostMapping("/emails/{id}/queue") public OutreachMessage queue(@PathVariable Long id){return mail.queue(id,LOCAL_OPERATOR);}
    @PostMapping("/inbox/sync") public Map<String,Integer> syncInbox(){return Map.of("imported",mail.syncInbox());}

    public record StatusRequest(ProspectStatus status){}
    public record SuppressRequest(String reason){}
    public record EnrichRequest(List<String> jobTitles){}
    public record DraftRequest(String subject,String body,Boolean queue){}
}

