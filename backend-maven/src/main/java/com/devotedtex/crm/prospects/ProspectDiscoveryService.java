package com.devotedtex.crm.prospects;

import com.devotedtex.crm.audit.AuditService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class ProspectDiscoveryService {
    private static final List<String> DEFAULT_TITLES=List.of("Fabric Sourcing Manager","Textile Buyer","Procurement Manager","Purchasing Manager","Material Sourcing Manager","Supply Chain Manager","Product Development Manager","Founder","Owner","Managing Director");
    private static final Set<String> EXCLUDED_HOSTS=Set.of("linkedin.com","facebook.com","instagram.com","youtube.com","wikipedia.org","amazon.com","alibaba.com","made-in-china.com","globalsources.com","europages.com","yelp.com","bloomberg.com","reuters.com","crunchbase.com","pinterest.com","tiktok.com");
    private final SalesProspectRepository prospects;
    private final ProspectDiscoveryRunRepository runs;
    private final ObjectMapper json;
    private final AuditService audit;
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private final String braveKey;
    private final String apolloKey;

    public ProspectDiscoveryService(SalesProspectRepository prospects,ProspectDiscoveryRunRepository runs,ObjectMapper json,AuditService audit,
                                    @Value("${BRAVE_SEARCH_API_KEY:}") String braveKey,
                                    @Value("${APOLLO_API_KEY:}") String apolloKey){
        this.prospects=prospects;this.runs=runs;this.json=json;this.audit=audit;this.braveKey=trim(braveKey);this.apolloKey=trim(apolloKey);
    }

    public ProviderStatus providers(){return new ProviderStatus(!braveKey.isBlank(),!apolloKey.isBlank());}

    public DiscoveryResult discover(DiscoveryRequest request,String username){
        if(braveKey.isBlank())throw new ResponseStatusException(HttpStatus.CONFLICT,"请先在 .env 配置 BRAVE_SEARCH_API_KEY");
        int limit=Math.max(1,Math.min(request.resultLimit()==null?10:request.resultLimit(),20));
        String country=required(request.country(),"国家不能为空");
        String keywords=required(request.keywords(),"搜索关键词不能为空");
        List<String> titles=cleanTitles(request.jobTitles());
        ProspectDiscoveryRun run=new ProspectDiscoveryRun();run.setCountry(country);run.setKeywords(keywords);run.setCustomerType(trim(request.customerType()));
        run.setJobTitles(String.join(", ",titles));run.setRequestedCount(limit);run.setCreatedBy(username);run=runs.save(run);
        int created=0,updated=0,enriched=0;
        try{
            String query=String.join(" ",List.of(keywords,trim(request.customerType()),country,"company official website -site:linkedin.com -site:facebook.com -site:instagram.com")).replaceAll("\\s+"," ").trim();
            URI uri=URI.create("https://api.search.brave.com/res/v1/web/search?q="+encode(query)+"&count="+limit+"&search_lang=en&text_decorations=false&result_filter=web");
            HttpRequest webRequest=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30)).header("Accept","application/json").header("X-Subscription-Token",braveKey).GET().build();
            JsonNode root=sendJson(webRequest,"Brave 搜索");
            JsonNode results=root.path("web").path("results");
            Set<String> seen=new HashSet<>();
            if(results.isArray())for(JsonNode result:results){
                String sourceUrl=trim(result.path("url").asText());String domain=domain(sourceUrl);
                if(domain==null||excluded(domain)||!seen.add(domain))continue;
                Optional<SalesProspect> existing=prospects.findFirstByDomainIgnoreCase(domain);
                SalesProspect p=existing.orElseGet(SalesProspect::new);
                if(existing.isEmpty()){
                    p.setCompanyName(companyName(result.path("title").asText(),domain));p.setDomain(domain);p.setWebsite(origin(sourceUrl));
                    p.setCountry(country);p.setCustomerType(blankTo(request.customerType(),"Other"));p.setSourceType("WEBSITE");p.setCreatedBy(username);created++;
                }else updated++;
                p.setSourceUrl(sourceUrl);p.setEvidence(limit(result.path("description").asText(),4000));
                p.setScore(ProspectScoring.score(p));if(p.getStatus()==ProspectStatus.NEW&&p.getScore()>=70)p.setStatus(ProspectStatus.QUALIFIED);
                p=prospects.save(p);
                if(Boolean.TRUE.equals(request.autoEnrich())&&!apolloKey.isBlank()&&enriched<10){
                    try{enrich(p,titles,username);enriched++;}catch(ResponseStatusException ignored){/* Keep discovered company; enrichment can be retried. */}
                }
            }
            run.setCreatedCount(created);run.setUpdatedCount(updated);run.setStatus(ProspectDiscoveryRun.Status.DONE);run.setCompletedAt(Instant.now());
            run.setMessage(enriched+" contacts enriched");runs.save(run);
            audit.record("PROSPECT","DISCOVERY_COMPLETED","DISCOVERY_RUN",run.getId(),Map.of("created",created,"updated",updated,"enriched",enriched),username);
            return new DiscoveryResult(run.getId(),created,updated,enriched);
        }catch(RuntimeException exception){
            run.setStatus(ProspectDiscoveryRun.Status.FAILED);run.setMessage(limit(exception.getMessage(),1000));run.setCompletedAt(Instant.now());runs.save(run);throw exception;
        }
    }

    public SalesProspect enrich(SalesProspect prospect,List<String> requestedTitles,String username){
        if(apolloKey.isBlank())throw new ResponseStatusException(HttpStatus.CONFLICT,"请先在 .env 配置 APOLLO_API_KEY");
        String domain=trim(prospect.getDomain());if(domain.isBlank())domain=domain(prospect.getWebsite());
        if(domain==null||domain.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"该潜客缺少有效企业域名");
        List<String> titles=cleanTitles(requestedTitles);
        Map<String,Object> body=new LinkedHashMap<>();body.put("q_organization_domains_list",List.of(domain));body.put("person_titles",titles);
        body.put("person_seniorities",List.of("owner","founder","c_suite","vp","head","director","manager"));body.put("per_page",5);body.put("page",1);
        JsonNode search=sendJson(postJson("https://api.apollo.io/api/v1/mixed_people/api_search",body),"Apollo 联系人搜索");
        JsonNode people=search.path("people");if(!people.isArray()||people.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Apollo 未找到匹配联系人");
        JsonNode candidate=people.get(0);for(JsonNode person:people)if(person.path("has_email").asBoolean(false)){candidate=person;break;}
        String id=trim(candidate.path("id").asText());if(id.isBlank())throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Apollo 返回的联系人缺少ID");
        URI matchUri=URI.create("https://api.apollo.io/api/v1/people/match?id="+encode(id)+"&reveal_personal_emails=false&reveal_phone_number=false");
        HttpRequest match=HttpRequest.newBuilder(matchUri).timeout(Duration.ofSeconds(35)).header("Accept","application/json").header("Content-Type","application/json").header("Cache-Control","no-cache").header("x-api-key",apolloKey).POST(HttpRequest.BodyPublishers.noBody()).build();
        JsonNode person=sendJson(match,"Apollo 联系人补充").path("person");
        if(person.isMissingNode()||person.isNull())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Apollo 未能补充该联系人");
        prospect.setApolloPersonId(id);prospect.setContactName(first(person.path("name").asText(),joinName(person)));
        prospect.setContactTitle(first(person.path("title").asText(),candidate.path("title").asText()));
        String email=nullIfBlank(person.path("email").asText());
        if(email!=null&&prospects.findFirstByEmailIgnoreCase(email).filter(row->!row.getId().equals(prospect.getId())).isPresent()){
            prospect.setEmail(null);prospect.setEmailStatus("duplicate");
        }else{prospect.setEmail(email);prospect.setEmailStatus(nullIfBlank(person.path("email_status").asText()));}
        prospect.setLinkedinUrl(nullIfBlank(person.path("linkedin_url").asText()));
        JsonNode organization=person.path("organization");
        String address = nullIfBlank(limit(organization.path("raw_address").asText(""), 600));
        String country = nullIfBlank(limit(organization.path("country").asText(""), 120));
        if (address != null || country != null) {
            prospect.recordLocation(address, country, "Apollo organization");
        }
        if(isBlank(prospect.getCompanyName()))prospect.setCompanyName(first(organization.path("name").asText(),prospect.getCompanyName()));
        prospect.setScore(ProspectScoring.score(prospect));
        prospect.setStatus(ProspectScoring.isReady(prospect)?ProspectStatus.READY:ProspectStatus.QUALIFIED);
        SalesProspect saved=prospects.save(prospect);audit.record("PROSPECT","CONTACT_ENRICHED","SALES_PROSPECT",saved.getId(),Map.of("provider","Apollo","emailFound",saved.getEmail()!=null),username);return saved;
    }

    private HttpRequest postJson(String url,Object body){
        try{return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(35)).header("Accept","application/json").header("Content-Type","application/json").header("Cache-Control","no-cache").header("x-api-key",apolloKey).POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();}
        catch(Exception e){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"无法创建外部接口请求",e);}
    }
    private JsonNode sendJson(HttpRequest request,String provider){
        try{
            HttpResponse<String> response=http.send(request,HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if(response.statusCode()<200||response.statusCode()>=300){String detail=limit(response.body(),300);throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,provider+"失败（HTTP "+response.statusCode()+"）"+(detail.isBlank()?"":"："+detail));}
            return json.readTree(response.body());
        }catch(ResponseStatusException e){throw e;}catch(InterruptedException e){Thread.currentThread().interrupt();throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,provider+"被中断",e);}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,provider+"连接失败："+e.getMessage(),e);}
    }

    static String domain(String value){
        if(isBlank(value))return null;try{String url=value.trim();if(!url.matches("(?i)^https?://.*"))url="https://"+url;String host=URI.create(url).getHost();if(host==null)return null;host=host.toLowerCase(Locale.ROOT);return host.startsWith("www.")?host.substring(4):host;}catch(Exception ignored){return null;}
    }
    private static String origin(String url){try{URI u=URI.create(url);return u.getScheme()+"://"+u.getHost();}catch(Exception ignored){return url;}}
    private static boolean excluded(String domain){return EXCLUDED_HOSTS.stream().anyMatch(x->domain.equals(x)||domain.endsWith("."+x));}
    private static String companyName(String title,String domain){String value=trim(title);if(!value.isBlank())value=value.split("[|–—:]",2)[0].trim();return value.isBlank()?domain.split("\\.")[0]:limit(value,255);}
    private static List<String> cleanTitles(List<String> input){if(input==null||input.isEmpty())return DEFAULT_TITLES;List<String> out=input.stream().map(ProspectDiscoveryService::trim).filter(v->!v.isBlank()).distinct().limit(20).toList();return out.isEmpty()?DEFAULT_TITLES:out;}
    private static String joinName(JsonNode p){return (trim(p.path("first_name").asText())+" "+trim(p.path("last_name").asText())).trim();}
    private static String first(String one,String two){return isBlank(one)?trim(two):trim(one);}
    private static String required(String value,String message){String v=trim(value);if(v.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);return v;}
    private static String blankTo(String value,String fallback){return isBlank(value)?fallback:trim(value);}
    private static String nullIfBlank(String value){String v=trim(value);return v.isBlank()?null:v;}
    private static boolean isBlank(String value){return value==null||value.isBlank();}
    private static String trim(String value){return value==null?"":value.trim();}
    private static String encode(String value){return URLEncoder.encode(value,StandardCharsets.UTF_8);}
    private static String limit(String value,int max){String v=trim(value);return v.length()<=max?v:v.substring(0,max);}

    public record ProviderStatus(boolean braveConfigured,boolean apolloConfigured){}
    public record DiscoveryRequest(String country,String keywords,String customerType,List<String> jobTitles,Integer resultLimit,Boolean autoEnrich){}
    public record DiscoveryResult(Long runId,int createdCount,int updatedCount,int enrichedCount){}
}
