package com.devotedtex.crm.prospects;

import com.devotedtex.crm.audit.AuditService;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.search.ComparisonTerm;
import jakarta.mail.search.ReceivedDateTerm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

@Service
public class ProspectMailService {
    private final SalesProspectRepository prospects;
    private final OutreachMessageRepository messages;
    private final OutreachSuppressionRepository suppressions;
    private final AuditService audit;
    private final String smtpHost,smtpUsername,smtpPassword,fromEmail,physicalAddress,imapHost,imapUsername,imapPassword;
    private final int smtpPort,imapPort,dailyLimit;
    private final boolean smtpTls,smtpSsl,imapSsl,pollEnabled;

    public ProspectMailService(SalesProspectRepository prospects,OutreachMessageRepository messages,OutreachSuppressionRepository suppressions,AuditService audit,
        @Value("${PROSPECT_SMTP_HOST:}") String smtpHost,@Value("${PROSPECT_SMTP_PORT:587}") int smtpPort,
        @Value("${PROSPECT_SMTP_USERNAME:}") String smtpUsername,@Value("${PROSPECT_SMTP_PASSWORD:}") String smtpPassword,
        @Value("${PROSPECT_SMTP_TLS:true}") boolean smtpTls,@Value("${PROSPECT_SMTP_SSL:false}") boolean smtpSsl,
        @Value("${PROSPECT_FROM_EMAIL:}") String fromEmail,@Value("${PROSPECT_PHYSICAL_ADDRESS:}") String physicalAddress,
        @Value("${PROSPECT_IMAP_HOST:}") String imapHost,@Value("${PROSPECT_IMAP_PORT:993}") int imapPort,
        @Value("${PROSPECT_IMAP_USERNAME:}") String imapUsername,@Value("${PROSPECT_IMAP_PASSWORD:}") String imapPassword,
        @Value("${PROSPECT_IMAP_SSL:true}") boolean imapSsl,@Value("${PROSPECT_INBOX_POLL_ENABLED:false}") boolean pollEnabled,
        @Value("${PROSPECT_DAILY_LIMIT:20}") int dailyLimit){
        this.prospects=prospects;this.messages=messages;this.suppressions=suppressions;this.audit=audit;
        this.smtpHost=trim(smtpHost);this.smtpPort=smtpPort;this.smtpUsername=trim(smtpUsername);this.smtpPassword=smtpPassword;
        this.smtpTls=smtpTls;this.smtpSsl=smtpSsl;this.fromEmail=trim(fromEmail);this.physicalAddress=trim(physicalAddress);
        this.imapHost=trim(imapHost);this.imapPort=imapPort;this.imapUsername=trim(imapUsername);this.imapPassword=imapPassword;
        this.imapSsl=imapSsl;this.pollEnabled=pollEnabled;this.dailyLimit=Math.max(1,Math.min(dailyLimit,500));
    }

    public MailStatus status(){return new MailStatus(smtpConfigured(),imapConfigured(),pollEnabled,dailyLimit,sentToday());}
    public Page<OutreachMessage> list(int page,int size,OutreachMessage.Direction direction,Long prospectId){return messages.search(direction,prospectId,PageRequest.of(Math.max(0,page),Math.max(1,Math.min(size,100)),Sort.by(Sort.Direction.DESC,"createdAt")));}

    public OutreachMessage draft(Long prospectId,String subject,String body,boolean queue,String username){
        SalesProspect p=prospects.findById(prospectId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"潜客不存在"));
        if(isBlank(p.getEmail()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"该潜客没有可用邮箱");
        if(suppressions.existsByEmailIgnoreCase(p.getEmail()))throw new ResponseStatusException(HttpStatus.CONFLICT,"该邮箱已进入禁止发送名单");
        if(queue) checkReady(p);
        if(queue&&!smtpConfigured())throw new ResponseStatusException(HttpStatus.CONFLICT,"请先在 .env 完成发件邮箱和实体地址配置");
        OutreachMessage row=new OutreachMessage();row.setProspectId(prospectId);row.setDirection(OutreachMessage.Direction.OUTBOUND);row.setStatus(queue?OutreachMessage.Status.QUEUED:OutreachMessage.Status.DRAFT);
        row.setSenderEmail(fromEmail);row.setRecipientEmail(p.getEmail());row.setSubject(required(subject,"邮件主题不能为空",500));row.setBody(required(body,"邮件正文不能为空",20000));row.setCreatedBy(username);
        row=messages.save(row);audit.record("PROSPECT",queue?"EMAIL_QUEUED":"EMAIL_DRAFTED","OUTREACH_MESSAGE",row.getId(),Map.of("prospectId",prospectId,"to",p.getEmail()),username);return row;
    }
    private static void checkReady(SalesProspect p) {
        if(!ProspectScoring.isReady(p)) throw new ResponseStatusException(HttpStatus.CONFLICT,"联络准备度须达到70分、有邮箱且未禁止联系");
    }
    public synchronized OutreachMessage queue(Long id,String username){
        if(!smtpConfigured())throw new ResponseStatusException(HttpStatus.CONFLICT,"请先在 .env 完成发件邮箱和实体地址配置");
        OutreachMessage row=require(id);if(row.getDirection()!=OutreachMessage.Direction.OUTBOUND||!(row.getStatus()==OutreachMessage.Status.DRAFT||row.getStatus()==OutreachMessage.Status.FAILED))throw new ResponseStatusException(HttpStatus.CONFLICT,"只有草稿或失败邮件可以重新排队");
        if(suppressions.existsByEmailIgnoreCase(row.getRecipientEmail()))throw new ResponseStatusException(HttpStatus.CONFLICT,"该邮箱已进入禁止发送名单");
        checkReady(prospects.findById(row.getProspectId()).orElseThrow());
        row.setStatus(OutreachMessage.Status.QUEUED);row.setErrorMessage(null);row=messages.save(row);audit.record("PROSPECT","EMAIL_QUEUED","OUTREACH_MESSAGE",id,Map.of("to",row.getRecipientEmail()),username);return row;
    }

    @Scheduled(fixedDelayString="${PROSPECT_SEND_POLL_MS:60000}")
    public synchronized void sendQueued(){
        // ponytail: one local process uses a global lock; use DB row locking only if this becomes multi-instance.
        if(!smtpConfigured())return;int remaining=dailyLimit-sentToday();if(remaining<=0)return;
        for(OutreachMessage row:messages.findTop20ByStatusOrderByCreatedAtAsc(OutreachMessage.Status.QUEUED)){
            if(remaining--<=0)break;send(row);
        }
    }

    @Scheduled(fixedDelayString="${PROSPECT_INBOX_POLL_MS:300000}")
    public void scheduledInboxSync(){if(pollEnabled&&imapConfigured())syncInbox();}

    public synchronized int syncInbox(){
        if(!imapConfigured())throw new ResponseStatusException(HttpStatus.CONFLICT,"请先在 .env 配置收件邮箱 IMAP");
        Properties props=new Properties();String protocol=imapSsl?"imaps":"imap";props.put("mail."+protocol+".connectiontimeout","10000");props.put("mail."+protocol+".timeout","20000");
        try(Store store=Session.getInstance(props).getStore(protocol)){
            store.connect(imapHost,imapPort,imapUsername,imapPassword);
            Folder inbox=store.getFolder("INBOX");inbox.open(Folder.READ_ONLY);int imported=0;
            Message[] found=inbox.search(new ReceivedDateTerm(ComparisonTerm.GE,Date.from(Instant.now().minus(Duration.ofDays(7)))));
            for(int i=Math.max(0,found.length-200);i<found.length;i++)if(importReply(found[i]))imported++;
            inbox.close(false);return imported;
        }catch(MessagingException e){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"IMAP同步失败："+safeMessage(e),e);}
    }

    private void send(OutreachMessage row){
        SalesProspect p=prospects.findById(row.getProspectId()).orElse(null);
        if(p==null||!ProspectScoring.isReady(p)||!row.getRecipientEmail().equalsIgnoreCase(p.getEmail())||suppressions.existsByEmailIgnoreCase(row.getRecipientEmail())){row.setStatus(OutreachMessage.Status.FAILED);row.setErrorMessage("Prospect missing or email suppressed");messages.save(row);return;}
        try{
            JavaMailSenderImpl sender=new JavaMailSenderImpl();sender.setHost(smtpHost);sender.setPort(smtpPort);sender.setUsername(smtpUsername);sender.setPassword(smtpPassword);sender.setDefaultEncoding(StandardCharsets.UTF_8.name());
            Properties props=sender.getJavaMailProperties();props.put("mail.smtp.auth",String.valueOf(!smtpUsername.isBlank()));props.put("mail.smtp.starttls.enable",String.valueOf(smtpTls));props.put("mail.smtp.ssl.enable",String.valueOf(smtpSsl));props.put("mail.smtp.connectiontimeout","10000");props.put("mail.smtp.timeout","20000");props.put("mail.smtp.writetimeout","20000");
            MimeMessage mime=sender.createMimeMessage();MimeMessageHelper helper=new MimeMessageHelper(mime,false,StandardCharsets.UTF_8.name());helper.setFrom(fromEmail);helper.setTo(row.getRecipientEmail());helper.setSubject(row.getSubject());helper.setText(withFooter(row.getBody()),false);
            mime.setHeader("List-Unsubscribe","<mailto:"+fromEmail+"?subject=unsubscribe>");sender.send(mime);
            row.setMessageId(nullIfBlank(mime.getMessageID()));row.setStatus(OutreachMessage.Status.SENT);row.setSentAt(Instant.now());row.setErrorMessage(null);messages.save(row);
            p.setLastContactedAt(row.getSentAt());p.setStatus(ProspectStatus.SENT);prospects.save(p);
            audit.record("PROSPECT","EMAIL_SENT","OUTREACH_MESSAGE",row.getId(),Map.of("prospectId",p.getId(),"to",row.getRecipientEmail()),"system");
        }catch(Exception e){row.setStatus(OutreachMessage.Status.FAILED);row.setErrorMessage(limit(safeMessage(e),1000));messages.save(row);}
    }

    private boolean importReply(Message mail){
        try{
            String messageId=header(mail,"Message-ID");if(isBlank(messageId))messageId="imap:"+Objects.hash(mail.getReceivedDate(),Arrays.toString(mail.getFrom()),mail.getSubject());
            if(messages.existsByMessageId(messageId))return false;
            String inReplyTo=header(mail,"In-Reply-To");String references=header(mail,"References");
            Optional<OutreachMessage> outbound=findOutbound(inReplyTo,references);String sender=from(mail);
            Optional<SalesProspect> prospect=outbound.flatMap(m->prospects.findById(m.getProspectId()));if(prospect.isEmpty()&&!isBlank(sender))prospect=prospects.findFirstByEmailIgnoreCase(sender);
            if(prospect.isEmpty())return false;SalesProspect p=prospect.get();
            OutreachMessage inbound=new OutreachMessage();inbound.setProspectId(p.getId());inbound.setDirection(OutreachMessage.Direction.INBOUND);inbound.setStatus(OutreachMessage.Status.RECEIVED);
            inbound.setSenderEmail(sender);inbound.setRecipientEmail(fromEmail);inbound.setSubject(limit(blankTo(mail.getSubject(),"(no subject)"),500));inbound.setBody(limit(extractText(mail),20000));inbound.setMessageId(messageId);inbound.setInReplyTo(nullIfBlank(inReplyTo));inbound.setReceivedAt(mail.getReceivedDate()==null?Instant.now():mail.getReceivedDate().toInstant());inbound.setCreatedBy("mail-sync");messages.save(inbound);
            outbound.ifPresent(sent->{sent.setStatus(OutreachMessage.Status.REPLIED);messages.save(sent);});p.setRepliedAt(inbound.getReceivedAt());if(p.getStatus()!=ProspectStatus.UNSUBSCRIBED)p.setStatus(ProspectStatus.REPLIED);prospects.save(p);
            audit.record("PROSPECT","EMAIL_REPLY_IMPORTED","OUTREACH_MESSAGE",inbound.getId(),Map.of("prospectId",p.getId(),"from",blankTo(sender,"unknown")),"mail-sync");return true;
        }catch(Exception ignored){return false;}
    }
    private Optional<OutreachMessage> findOutbound(String inReplyTo,String references){
        if(!isBlank(inReplyTo)){Optional<OutreachMessage> found=messages.findFirstByMessageId(inReplyTo.trim());if(found.isPresent())return found;}
        if(!isBlank(references))for(String token:references.trim().split("\\s+")){Optional<OutreachMessage> found=messages.findFirstByMessageId(token);if(found.isPresent())return found;}
        return Optional.empty();
    }
    private String extractText(Part part)throws Exception{
        if(part.isMimeType("text/plain"))return String.valueOf(part.getContent()).trim();
        if(part.isMimeType("text/html"))return String.valueOf(part.getContent()).replaceAll("(?is)<(script|style).*?</\\1>"," ").replaceAll("(?s)<[^>]+>"," ").replace("&nbsp;"," ").replace("&amp;","&").replaceAll("\\s+"," ").trim();
        if(part.isMimeType("multipart/*")){Multipart multi=(Multipart)part.getContent();String html="";for(int i=0;i<multi.getCount();i++){BodyPart child=multi.getBodyPart(i);String value=extractText(child);if(child.isMimeType("text/plain")&&!value.isBlank())return value;if(html.isBlank())html=value;}return html;}
        return "";
    }

    private OutreachMessage require(Long id){return messages.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"邮件记录不存在"));}
    private boolean smtpConfigured(){return !smtpHost.isBlank()&&!fromEmail.isBlank()&&!physicalAddress.isBlank();}
    private boolean imapConfigured(){return !imapHost.isBlank()&&!imapUsername.isBlank()&&!imapPassword.isBlank();}
    private int sentToday(){ZoneId zone=ZoneId.systemDefault();Instant start=LocalDate.now(zone).atStartOfDay(zone).toInstant();return (int)messages.countBySentAtBetween(start,start.plus(Duration.ofDays(1)));}
    private String withFooter(String body){return body.trim()+"\n\n---\n"+physicalAddress+"\nIf you prefer not to receive further emails, reply with “unsubscribe”.";}
    private static String from(Message message)throws MessagingException{Address[] values=message.getFrom();if(values==null||values.length==0)return null;return values[0] instanceof InternetAddress address?address.getAddress():values[0].toString();}
    private static String header(Message message,String name)throws MessagingException{String[] values=message.getHeader(name);return values==null||values.length==0?null:values[0].trim();}
    private static String required(String value,String message,int max){String v=trim(value);if(v.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);return limit(v,max);}
    private static String safeMessage(Exception e){String value=e.getMessage();return isBlank(value)?e.getClass().getSimpleName():value;}
    private static String blankTo(String value,String fallback){return isBlank(value)?fallback:value.trim();}
    private static String nullIfBlank(String value){return isBlank(value)?null:value.trim();}
    private static boolean isBlank(String value){return value==null||value.isBlank();}
    private static String trim(String value){return value==null?"":value.trim();}
    private static String limit(String value,int max){String v=value==null?"":value;return v.length()<=max?v:v.substring(0,max);}

    public record MailStatus(boolean smtpConfigured,boolean imapConfigured,boolean inboxPollingEnabled,int dailyLimit,int sentToday){}
}
