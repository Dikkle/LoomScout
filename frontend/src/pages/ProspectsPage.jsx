import companyInsights from "./companyInsights.json";
import { useCallback, useEffect, useRef, useState } from "react";
import {
  Alert, App, Button, Card, Checkbox, Collapse, Descriptions, Drawer, Empty, Form,
  Input, InputNumber, Modal, Popconfirm, Select, Space, Switch, Table, Tabs, Tag, Typography,
} from "antd";
import { FilterOutlined, MailOutlined, ReloadOutlined, SearchOutlined, SyncOutlined } from "@ant-design/icons";
import {
  createProspectEmail, discoverProspects, enrichProspect, explainProspectFit, generateProspectDraft,
  getProspectProviderStatus, listProspectEmails, listProspects, queueProspectEmail, rankProspects,
  setProspectStatus, suppressProspect, syncProspectInbox,
} from "../api/prospects";
import { useI18n } from "../i18n/I18nContext";

const { Title, Text, Paragraph } = Typography;
const FIT_FIELDS = { market: "markets", industry: "industries", product: "products" };
const POOL_DEFAULTS = { page: 0, size: 20 };
const EMPTY_PAGE = { content: [], totalElements: 0, number: 0, size: 20 };
const DEFAULT_TITLES = "Fabric Sourcing Manager, Textile Buyer, Procurement Manager, Purchasing Manager";
const STAGES = {
  NEW: ["新发现", "New", "default"],
  QUALIFIED: ["已筛选", "Qualified", "cyan"],
  READY: ["可联系", "Ready", "blue"],
  SENT: ["已发邮件", "Sent", "geekblue"],
  REPLIED: ["已回复", "Replied", "purple"],
  INTERESTED: ["有意向", "Interested", "green"],
  NO_REPLY: ["未回复", "No reply", "orange"],
  REJECTED: ["已排除", "Rejected", "red"],
  UNSUBSCRIBED: ["已停发", "Suppressed", "volcano"],
  INVALID: ["无效", "Invalid", "error"],
};
const MAIL_STATES = {
  DRAFT: ["草稿", "Draft", "default"],
  QUEUED: ["待发送", "Queued", "blue"],
  SENT: ["已发送", "Sent", "green"],
  FAILED: ["发送失败", "Failed", "red"],
  RECEIVED: ["已收到", "Received", "green"],
  REPLIED: ["已回复", "Replied", "purple"],
};

function targetLabels(bi) {
  return {
    market: bi("国家或地区", "Country or region"),
    industry: bi("行业或客户类型", "Industry or customer type"),
    product: bi("产品关键词", "Product keywords"),
  };
}

function terms(value = "") {
  return value.split(/[,，]/).map(term => term.trim()).filter(Boolean);
}

function criteriaFrom(values) {
  return Object.fromEntries(Object.values(FIT_FIELDS).map(field => [field, terms(values[field])]));
}

function statusTag(value, labels, bi) {
  const [cn, en, color] = labels[value] || [value, value, "default"];
  return <Tag color={color}>{bi(cn, en)}</Tag>;
}

function prettyTime(value, locale) {
  return value ? new Intl.DateTimeFormat(locale === "zh" ? "zh-CN" : "en", {
    dateStyle: "medium", timeStyle: "short",
  }).format(new Date(value)) : "—";
}

// Editorial industry-fit estimates for apparel fabric suppliers.
const fabricFit = [
  [95, ["Apparel fabrics", "Luxury apparel fabrics", "Fashion fabrics and tailoring"],
    "主营服装面料，与供货品类直接重合。", "Direct overlap with apparel fabrics."],
  [88, ["Designer and deadstock fabrics", "Italian fabric showroom", "Lace and embroidered fabrics"],
    "经营特色面料，需进一步核对材质与风格。", "Specialty fabrics with material and style still to confirm."],
  [82, ["Fabric shop", "Fabrics and sewing supplies", "Fabric showroom by appointment"],
    "属于面料零售或展示渠道，服装用料占比未知。", "Fabric retail or showroom channel. Apparel share is unknown."],
  [75, ["Curtain, furnishing and apparel fabrics", "Linen, cotton and furnishing fabrics"],
    "品类覆盖多种用途，只有部分与服装面料重合。", "Mixed fabric uses with partial apparel overlap."],
  [60, ["Textile supplier", "Textile company"],
    "属于纺织行业，具体服装面料需求未知。", "Textile business with unclear apparel needs."],
  [40, ["Home textile showroom", "Decorative and event fabrics"],
    "以家居或装饰用途为主，与服装面料关联较弱。", "Mainly home or decorative uses with limited apparel overlap."],
];

function defaultFit(row) {
  return fabricFit.find(([, types]) => types.includes(row.customerType));
}

function CompanyBrief({ row, bi, showScore = false }) {
  const notes = companyInsights[row.domain];
  const fit = defaultFit(row);
  if (!Array.isArray(notes)) return null;
  const labels = [bi("官网信息", "Website"), bi("推荐产品", "Product pitch"), bi("合作风险", "Risk"), bi("首次接洽", "First contact")];
  return <section style={{background:"#eff6ff", border:"1px solid #bfdbfe", borderRadius:14, padding:"16px 18px", marginBottom:16}}>
    <div style={{display:"flex",flexWrap:"wrap",gap:8,justifyContent:"space-between",alignItems:"center"}}>
      <strong style={{fontSize:16,color:"#153967"}}>{bi("AI 客户分析", "AI prospect analysis")}</strong>
      {showScore && fit && <Tag color="blue">{bi("服装面料关联度", "Apparel fit")} · {fit[0]}/100</Tag>}
    </div>
    {labels.map((label,i) => <div key={i} style={{marginTop:10,lineHeight:1.65,color:"#203956"}}>
      <strong style={{color:"#1859a2",marginRight:10}}>{label}</strong>{bi(notes[i],notes[i+4])}
    </div>)}
    <div style={{marginTop:12,paddingTop:9,borderTop:"1px solid #cbdff6",fontSize:12,color:"#49617e"}}>
      {bi("基于公开资料的 AI 研判 · 采购意向待确认", "AI assessment based on public information · Buying intent unconfirmed")}
    </div>
  </section>;
}

function FabricFitDetails({ row, bi }) {
  if (Array.isArray(companyInsights[row.domain])) return <CompanyBrief row={row} bi={bi} showScore />;
  const fit = defaultFit(row);
  if (!fit) return <Alert type="info" message={bi("请设置目标条件。", "Set target criteria.")} />;
  return <Alert type="info" message={bi("服装面料关联度", "Apparel fabric fit") + " · " + fit[0] + "/100"}
    description={bi(fit[2], fit[3]) + bi(" 按经营品类估算，不代表采购意向。", " Category estimate only. Buying intent is unknown.")} />;
}

function TargetFitDetails({ prospect, bi, zh, aiAvailable }) {
  const [summary, setSummary] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const { score, matched, total, checks } = prospect.targetFit;
  const labels = targetLabels(bi);

  async function explain() {
    setLoading(true);
    setError("");
    try {
      const criteria = Object.fromEntries(checks.map(check => [FIT_FIELDS[check.criterion], check.targets]));
      const result = await explainProspectFit(prospect.id, criteria, zh ? "SIMPLIFIED_CHINESE" : "ENGLISH");
      setSummary(result.summary);
    } catch {
      setError(bi("暂时无法生成 AI 解读，可直接查看上方评分依据。", "AI explanation is unavailable. You can still review the evidence above."));
    } finally {
      setLoading(false);
    }
  }

  return <section aria-label={bi("目标匹配依据", "Target fit evidence")}>
    <Title level={5} className="drawer-section">{bi("目标匹配依据", "Target fit evidence")} · {score}/100</Title>
    <Paragraph type="secondary">{bi(
      `来源摘要提及 ${matched}/${total} 类目标关键词。请核对上下文，确认企业是否符合条件。`,
      `The source excerpt mentions ${matched} of ${total} criteria. Check the context to confirm fit.`,
    )}</Paragraph>
    <ul className="fit-checks">
      {checks.map(check => <li key={check.criterion}>
        <div className="fit-check-heading">
          <Text strong>{labels[check.criterion]}</Text>
          <Tag color={check.mentions.length ? "blue" : "default"}>
            {check.mentions.length ? bi("找到关键词", "Mention found") : bi("待核实", "To verify")}
          </Tag>
        </div>
        <Text>{(check.mentions.length ? check.mentions : check.targets).join(" / ")}</Text>
        {check.evidence && <blockquote>“{check.evidence}”</blockquote>}
      </li>)}
    </ul>
    {aiAvailable
      ? <Button onClick={explain} loading={loading}>{bi("生成 AI 解读", "Generate AI explanation")}</Button>
      : <Text type="secondary">{bi("配置 AI 服务后可生成解读。", "Configure the AI service to generate an explanation.")}</Text>}
    {error && <Alert className="inline-notice" showIcon type="error" message={error} />}
    {summary && <div className="fit-summary" aria-live="polite">
      <Text strong>{bi("AI 解读", "AI explanation")}</Text>
      <Paragraph className="preserve-lines">{summary}</Paragraph>
    </div>}
  </section>;
}

function EmailComposer({ prospect, provider, bi, close, saved }) {
  const [form] = Form.useForm();
  const [showAi, setShowAi] = useState(false);
  const [aiResult, setAiResult] = useState(null);
  const [pending, setPending] = useState(null);
  const [error, setError] = useState("");

  async function generateDraft() {
    setError("");
    try {
      const value = await form.validateFields(["productDetails", "language", "tone"]);
      setPending("ai");
      const result = await generateProspectDraft(prospect.id, value);
      form.setFieldsValue({ subject: result.subject, body: result.body });
      setAiResult(result);
    } catch (cause) {
      if (!cause.errorFields) setError(cause.__friendlyMessage || bi("无法生成草稿，请重试。", "Unable to generate the draft. Try again."));
    } finally {
      setPending(null);
    }
  }

  async function saveDraft() {
    setError("");
    try {
      const value = await form.validateFields(["subject", "body"]);
      setPending("save");
      await createProspectEmail(prospect.id, value);
      saved();
    } catch (cause) {
      if (!cause.errorFields) setError(cause.__friendlyMessage || bi("无法保存草稿，请重试。", "Unable to save the draft. Try again."));
      setPending(null);
    }
  }

  return <Modal
    title={`${bi("写邮件", "Write email")} · ${prospect.companyName}`}
    open width={700} onCancel={close} onOk={saveDraft} okText={bi("保存草稿", "Save draft")}
    confirmLoading={pending === "save"} okButtonProps={{ disabled: pending === "ai" }}
    cancelButtonProps={{ disabled: Boolean(pending) }} closable={!pending} maskClosable={!pending} keyboard={!pending}
  >
    <Form form={form} layout="vertical" initialValues={{
      subject: `Fabric sourcing inquiry for ${prospect.companyName}`,
      body: `Hi ${prospect.contactName || "there"},\n\nAre you currently sourcing fabrics for an upcoming collection? If you share the materials you need, I can send relevant fabric details for your review.\n\nBest regards`,
      language: "ENGLISH",
      tone: "PROFESSIONAL",
    }}>
      <Form.Item label={bi("收件人", "Recipient")} htmlFor="compose-recipient">
        <Input id="compose-recipient" value={prospect.email} readOnly />
      </Form.Item>
      <Form.Item label={bi("主题", "Subject")} name="subject" rules={[{ required: true, whitespace: true }]}>
        <Input maxLength={500} readOnly={pending === "ai"} />
      </Form.Item>
      <Form.Item label={bi("正文", "Body")} name="body" rules={[{ required: true, whitespace: true }]}
        extra={bi("发送时会附上发件地址及退订说明。", "The sender address and unsubscribe instructions are added when the email is sent.")}>
        <Input.TextArea rows={7} maxLength={20000} readOnly={pending === "ai"} />
      </Form.Item>
      <Button type="link" className="plain-link" aria-expanded={showAi} disabled={Boolean(pending)}
        onClick={() => setShowAi(value => !value)}>{bi("用 AI 写信", "Write with AI")}</Button>
      {showAi && (provider?.llmConfigured
        ? <div className="advanced-panel">
          <Form.Item label={bi("产品资料", "Product details")} name="productDetails"
            rules={[{ required: true, whitespace: true, max: 2000 }]}>
            <Input.TextArea rows={3} maxLength={2000} placeholder={bi("产品名、成分和已确认的规格", "Product names, composition and confirmed specifications")} />
          </Form.Item>
          <div className="two-fields">
            <Form.Item label={bi("语言", "Language")} name="language" rules={[{ required: true }]}>
              <Select options={[{ value: "ENGLISH", label: "English" }, { value: "SIMPLIFIED_CHINESE", label: "简体中文" }]} />
            </Form.Item>
            <Form.Item label={bi("语气", "Tone")} name="tone" rules={[{ required: true }]}>
              <Select options={[
                { value: "PROFESSIONAL", label: bi("专业", "Professional") },
                { value: "WARM", label: bi("友好", "Warm") },
                { value: "CONCISE", label: bi("简洁", "Concise") },
              ]} />
            </Form.Item>
          </div>
          <Button onClick={generateDraft} loading={pending === "ai"} disabled={pending === "save"}>
            {bi("生成草稿并填入正文", "Generate and fill draft")}
          </Button>
        </div>
        : <Alert type="info" showIcon message={bi("配置 AI 服务后可生成邮件草稿。", "Configure the AI service to generate drafts.")} />)}
      {aiResult && <div className="fit-summary" aria-live="polite">
        <Text strong>{bi("草稿已填入，请核对主题和正文。", "Draft filled in. Review the subject and body.")}</Text>
        {[...aiResult.missingData, ...aiResult.riskFlags].length > 0 &&
          <ul>{[...aiResult.missingData, ...aiResult.riskFlags].map((item, index) => <li key={index}>{item}</li>)}</ul>}
      </div>}
      {error && <Alert className="inline-notice" showIcon type="error" message={error} />}
    </Form>
  </Modal>;
}

export default function ProspectsPage() {
  const { locale } = useI18n();
  const zh = locale === "zh";
  const bi = (cn, en) => zh ? cn : en;
  const { message } = App.useApp();
  const [targetForm] = Form.useForm();
  const [provider, setProvider] = useState(null);
  const [providerError, setProviderError] = useState(false);
  const [query, setQuery] = useState(POOL_DEFAULTS);
  const [prospects, setProspects] = useState(EMPTY_PAGE);
  const [poolLoading, setPoolLoading] = useState(true);
  const [poolError, setPoolError] = useState(false);
  const [discovering, setDiscovering] = useState(false);
  const [searchNotice, setSearchNotice] = useState(null);
  const [activeTab, setActiveTab] = useState("pool");
  const [detail, setDetail] = useState(null);
  const [detailAction, setDetailAction] = useState("");
  const [detailError, setDetailError] = useState("");
  const [emailTarget, setEmailTarget] = useState(null);
  const [emails, setEmails] = useState(EMPTY_PAGE);
  const [emailDirection, setEmailDirection] = useState("OUTBOUND");
  const [emailPage, setEmailPage] = useState(0);
  const [emailLoading, setEmailLoading] = useState(false);
  const [emailError, setEmailError] = useState(false);
  const [mailPreview, setMailPreview] = useState(null);
  const [mailAction, setMailAction] = useState("");
  const [mailActionError, setMailActionError] = useState("");
  const poolRequest = useRef(0);
  const emailRequest = useRef(0);
  const labels = targetLabels(bi);

  const loadProvider = useCallback(async () => {
    setProviderError(false);
    try { setProvider(await getProspectProviderStatus()); }
    catch { setProviderError(true); }
  }, []);

  const loadPool = useCallback(async next => {
    const request = ++poolRequest.current;
    setPoolLoading(true);
    setPoolError(false);
    try {
      const { page, size, keyword, status, criteria, matchesOnly, allCriteria } = next;
      const params = { page, size, keyword, status };
      const data = criteria
        ? await rankProspects(criteria, { ...params, matchesOnly, allCriteria })
        : await listProspects(params);
      if (request !== poolRequest.current) return;
      setProspects(criteria
        ? { ...data, content: data.content.map(row => ({ ...row.prospect, targetFit: row.targetFit })) }
        : data);
    } catch {
      if (request === poolRequest.current) setPoolError(true);
    } finally {
      if (request === poolRequest.current) setPoolLoading(false);
    }
  }, []);

  const loadEmails = useCallback(async (direction, page) => {
    const request = ++emailRequest.current;
    setEmailLoading(true);
    setEmailError(false);
    try {
      const data = await listProspectEmails({ direction, page, size: 20 });
      if (request === emailRequest.current) setEmails(data);
    } catch {
      if (request === emailRequest.current) setEmailError(true);
    } finally {
      if (request === emailRequest.current) setEmailLoading(false);
    }
  }, []);

  useEffect(() => { loadProvider(); }, [loadProvider]);
  useEffect(() => { loadPool(query); }, [query, loadPool]);
  useEffect(() => {
    if (activeTab === "email") loadEmails(emailDirection, emailPage);
  }, [activeTab, emailDirection, emailPage, loadEmails]);

  function openDetails(record) {
    setDetailError("");
    setDetail(record);
  }

  function filterPool() {
    const values = targetForm.getFieldsValue(true);
    const criteria = criteriaFrom(values);
    const hasTarget = Object.values(criteria).some(values => values.length);
    const keyword = values.poolKeyword?.trim();
    if (!hasTarget && !keyword && !values.poolStatus) {
      setSearchNotice({ type: "info", message: bi("请填写至少一项筛选条件。", "Enter at least one filter.") });
      return;
    }

    setSearchNotice(null);
    setDetail(null);
    setQuery(current => ({
      page: 0, size: current.size, criteria: hasTarget ? criteria : undefined,
      matchesOnly: hasTarget, allCriteria: hasTarget && Boolean(values.allCriteria),
      keyword, status: values.poolStatus,
    }));
  }

  function clearFilters() {
    targetForm.resetFields(Object.values(FIT_FIELDS).concat("poolKeyword", "poolStatus", "allCriteria"));
    setSearchNotice(null);
    setDetail(null);
    setQuery(current => ({ ...POOL_DEFAULTS, size: current.size }));
  }

  async function findProspects() {
    const values = targetForm.getFieldsValue(true);
    const criteria = criteriaFrom(values);
    if (criteria.markets.length !== 1) {
      targetForm.setFields([{ name: "markets", errors: [bi("搜索时请填写一个国家或地区。", "Enter one country or region to search.")] }]);
      return;
    }

    const keywords = values.searchTerms?.trim() || criteria.products.join(" ") || criteria.industries.join(" ");
    if (!keywords || keywords.length > 500) {
      targetForm.setFields([{ name: "products", errors: [bi("请填写产品关键词或行业，搜索词最多 500 字。", "Enter product keywords or an industry, up to 500 search characters.")] }]);
      return;
    }
    if ((criteria.industries[0]?.length || 0) > 64) {
      targetForm.setFields([{ name: "industries", errors: [bi("搜索使用的第一个行业词最多 64 字。", "The first industry search term can be up to 64 characters.")] }]);
      return;
    }

    setDiscovering(true);
    setSearchNotice(null);
    try {
      const result = await discoverProspects({
        country: criteria.markets[0], customerType: criteria.industries[0], keywords,
        jobTitles: terms(values.jobTitles), resultLimit: values.resultLimit,
        autoEnrich: Boolean(values.autoEnrich && provider?.apolloConfigured),
      });
      const found = result.createdCount + result.updatedCount;
      setSearchNotice(found ? {
        type: "success",
        message: bi(
          `新增 ${result.createdCount} 家，更新 ${result.updatedCount} 家，补全 ${result.enrichedCount} 位联系人。`,
          `Added ${result.createdCount}, updated ${result.updatedCount}, enriched ${result.enrichedCount} contacts.`,
        ),
      } : {
        type: "info", message: bi("本次没有找到公司。可以换一组关键词再试。", "No companies found. Try different keywords."),
      });
      if (found) {
        setDetail(null);
        setQuery(current => ({ page: 0, size: current.size, criteria }));
      }
    } catch (error) {
      setSearchNotice({ type: "error", message: error.__friendlyMessage || bi("搜索失败，请重试。", "Search failed. Try again.") });
    } finally {
      setDiscovering(false);
    }
  }

  async function updateDetail(action, request, success) {
    const id = detail.id;
    setDetailAction(action);
    setDetailError("");
    try {
      const updated = await request(id);
      setDetail(current => current?.id === id ? { ...updated, targetFit: current.targetFit } : current);
      setQuery(current => ({ ...current }));
      message.success(success);
    } catch (error) {
      setDetailError(error.__friendlyMessage || bi("操作失败，请重试。", "Unable to complete the action. Try again."));
    } finally {
      setDetailAction("");
    }
  }

  async function syncInbox() {
    setMailAction("sync");
    setMailActionError("");
    try {
      const result = await syncProspectInbox();
      message.success(bi(`已导入 ${result.imported} 封新回复`, `${result.imported} new replies imported`));
      if (emailPage === 0) await loadEmails("INBOUND", 0);
      else setEmailPage(0);
      setQuery(current => ({ ...current }));
    } catch (error) {
      setMailActionError(error.__friendlyMessage || bi("同步失败，请重试。", "Sync failed. Try again."));
    } finally {
      setMailAction("");
    }
  }

  async function confirmQueue() {
    setMailAction("queue");
    setMailActionError("");
    try {
      await queueProspectEmail(mailPreview.id);
      setMailPreview(null);
      message.success(bi("邮件已加入发送队列", "Email added to the send queue"));
      await Promise.all([loadEmails(emailDirection, emailPage), loadProvider()]);
    } catch (error) {
      setMailActionError(error.__friendlyMessage || bi("无法加入发送队列，请重试。", "Unable to queue the email. Try again."));
    } finally {
      setMailAction("");
    }
  }

  function openMailPreview(row) {
    setMailActionError("");
    setMailPreview(row);
  }

  function changeEmailDirection(value) {
    setMailActionError("");
    setEmailDirection(value);
    setEmailPage(0);
  }

  const poolColumns = [
    { title: bi("公司", "Company"), dataIndex: "companyName", render: (value, row) => <div>
      <Button type="link" className="plain-link prospect-company" onClick={() => openDetails(row)}>{value}</Button>
      {row.domain && <div><Text type="secondary">{row.domain}</Text></div>}
    </div> },
    { title: bi("市场", "Market"), dataIndex: "country", width: "24%", render: (value, row) => <div>
      {value}
      {row.customerType && <div><Text type="secondary">{row.customerType}</Text></div>}
    </div> },
    { title: bi("目标匹配度", "Target fit"), key: "fit", width: "19%", render: (_, row) => row.targetFit
      ? <Button type="link" className="plain-link fit-score" onClick={() => openDetails(row)}
        aria-label={bi(`查看 ${row.companyName} 的匹配依据`, `View target fit for ${row.companyName}`)}>{row.targetFit.score}/100</Button>
      : defaultFit(row)
        ? <Button type="link" className="plain-link fit-score" onClick={() => openDetails(row)}
          title={bi("服装面料关联度估分，点击查看依据", "Estimated apparel fabric fit. Click for details.")}>
          {defaultFit(row)[0]}/100</Button>
        : <Text type="secondary">—</Text> },
    { title: bi("阶段", "Stage"), dataIndex: "status", width: "17%", render: value => statusTag(value, STAGES, bi) },
  ];

  const emailColumns = [
    { title: bi("主题", "Subject"), dataIndex: "subject", render: (value, row) => <Button type="link"
      className="plain-link prospect-company" onClick={() => openMailPreview(row)}>{value || bi("无主题", "No subject")}</Button> },
    { title: emailDirection === "INBOUND" ? bi("发件人", "From") : bi("收件人", "To"), width: "27%",
      render: (_, row) => emailDirection === "INBOUND" ? row.senderEmail : row.recipientEmail },
    { title: bi("时间", "Time"), dataIndex: "createdAt", width: "24%",
      render: (value, row) => prettyTime(row.sentAt || row.receivedAt || value, locale) },
    { title: bi("状态", "Status"), dataIndex: "status", width: "14%",
      render: value => statusTag(value, MAIL_STATES, bi) },
  ];

  const refresh = () => Promise.all([
    loadProvider(), activeTab === "email" ? loadEmails(emailDirection, emailPage) : loadPool(query),
  ]);
  const canContact = detail && !["UNSUBSCRIBED", "INVALID"].includes(detail.status);
  const canQueue = mailPreview?.direction === "OUTBOUND" && ["DRAFT", "FAILED"].includes(mailPreview.status);
  const hasFilters = query.criteria || query.keyword || query.status;

  function targetInput(criterion, example) {
    return <Form.Item name={FIT_FIELDS[criterion]} label={labels[criterion]} rules={[{
      validator: (_, value) => {
        const list = terms(value);
        return list.length > 8 || list.some(term => term.length > 100)
          ? Promise.reject(new Error(bi("最多 8 个词，每个词不超过 100 字。", "Use up to 8 terms, 100 characters each.")))
          : Promise.resolve();
      },
    }]}>
      <Input placeholder={example} allowClear />
    </Form.Item>;
  }

  const poolTab = <>
    <Card className="discovery-card" title={bi("设置目标客户", "Set your target customer")}>
      {provider && !provider.braveConfigured && <Alert className="section-notice" type="info" showIcon
        message={bi("配置 Brave Search 后可搜索新公司。", "Configure Brave Search to discover new companies.")} />}
      <Form form={targetForm} layout="vertical" initialValues={{ jobTitles: DEFAULT_TITLES, resultLimit: 10, autoEnrich: true }}
        onFinish={findProspects}>
        <div className="discovery-grid">
          {targetInput("market", bi("例如 United States", "e.g. United States"))}
          {targetInput("industry", bi("例如 apparel brand", "e.g. apparel brand"))}
          {targetInput("product", bi("例如 linen, denim", "e.g. linen, denim"))}
        </div>
        <div className="discovery-actions">
          <Button type="primary" htmlType="submit" icon={<SearchOutlined aria-hidden="true" />} loading={discovering}
            disabled={!provider?.braveConfigured}>{bi("找潜客", "Find prospects")}</Button>
          <Button icon={<FilterOutlined aria-hidden="true" />} disabled={discovering} onClick={async () => {
            try {
              await targetForm.validateFields(Object.values(FIT_FIELDS));
              filterPool();
            } catch (error) {
              if (!error.errorFields) throw error;
            }
          }}>{bi("筛选已有潜客", "Filter saved prospects")}</Button>
        </div>
        <Collapse ghost className="advanced-options" items={[{
          key: "advanced",
          label: bi("高级选项", "Advanced options"),
          children: <div className="advanced-panel">
            <Title level={5}>{bi("搜索设置", "Discovery settings")}</Title>
            <div className="discovery-grid">
              <Form.Item name="searchTerms" label={bi("自定义搜索词", "Custom search query")}>
                <Input maxLength={500} placeholder={bi("默认使用产品或行业关键词", "Uses product or industry terms by default")} />
              </Form.Item>
              <Form.Item name="jobTitles" label={bi("目标职位（逗号分隔）", "Target roles (comma-separated)")}>
                <Input maxLength={600} />
              </Form.Item>
              <Form.Item name="resultLimit" label={bi("结果数量", "Result limit")}>
                <InputNumber min={1} max={20} className="full-width" />
              </Form.Item>
            </div>
            <Form.Item name="autoEnrich" label={bi("自动补全联系人", "Auto-enrich contacts")} valuePropName="checked"
              extra={!provider?.apolloConfigured && bi("需要配置 Apollo。", "Requires Apollo configuration.")}>
              <Switch disabled={!provider?.apolloConfigured} />
            </Form.Item>
            <Title level={5}>{bi("潜客池筛选", "Saved prospect filters")}</Title>
            <div className="two-fields">
              <Form.Item name="poolKeyword" label={bi("搜索已有公司或联系人", "Find a saved company or contact")}>
                <Input allowClear placeholder={bi("公司、域名、联系人或邮箱", "Company, domain, contact or email")} />
              </Form.Item>
              <Form.Item name="poolStatus" label={bi("阶段", "Stage")}>
                <Select allowClear placeholder={bi("全部阶段", "All stages")}
                  options={Object.entries(STAGES).map(([value, [cn, en]]) => ({ value, label: bi(cn, en) }))} />
              </Form.Item>
            </div>
            <Form.Item name="allCriteria" valuePropName="checked" className="last-field">
              <Checkbox>{bi("仅显示每项目标都有文字依据的公司", "Require a mention for every target criterion")}</Checkbox>
            </Form.Item>
            <Text type="secondary">{bi("多条筛选关键词可用逗号分开。同一项命中一个词即可计分。", "Separate alternative filter terms with commas. One mention counts for each criterion.")}</Text>
          </div>,
        }]} />
        {searchNotice && <Alert className="inline-notice" showIcon {...searchNotice} />}
      </Form>
    </Card>

    <Card title={bi("潜客池", "Prospect pool")} extra={
      <Text type="secondary" aria-live="polite">{bi(`${prospects.totalElements} 家公司`, `${prospects.totalElements} companies`)}</Text>
    }>
      {hasFilters && <div className="applied-filters">
        <Space wrap size={[4, 6]}>
          {query.criteria && Object.entries(FIT_FIELDS).flatMap(([criterion, field]) => query.criteria[field].length
            ? [<Tag key={field}>{labels[criterion]} · {query.criteria[field].join(" / ")}</Tag>] : [])}
          {query.keyword && <Tag>{query.keyword}</Tag>}
          {query.status && statusTag(query.status, STAGES, bi)}
          {query.allCriteria && <Tag>{bi("每项均命中", "All criteria matched")}</Tag>}
        </Space>
        <Button type="link" className="plain-link" onClick={clearFilters}>{bi("清除筛选", "Clear filters")}</Button>
      </div>}
      {poolError && <Alert className="section-notice" showIcon type="error"
        message={bi("无法加载潜客，请刷新重试。", "Unable to load prospects. Refresh to try again.")} />}
      <Table rowKey="id" loading={poolLoading} columns={poolColumns} dataSource={prospects.content}
        scroll={{ x: 480 }} locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={hasFilters
          ? bi("没有命中当前条件的公司，可以调整关键词。", "No companies match these filters. Try changing the terms.")
          : bi("潜客池还没有公司。", "No companies in the prospect pool yet.")} /> }}
        pagination={{
          current: prospects.number + 1, pageSize: prospects.size, total: prospects.totalElements,
          showSizeChanger: true, onChange: (page, size) => setQuery(current => ({ ...current, page: page - 1, size })),
        }} />
    </Card>
  </>;

  const mailTab = <Card>
    <div className="mail-toolbar">
      <Tabs className="mail-tabs" activeKey={emailDirection} onChange={changeEmailDirection} items={[
        { key: "OUTBOUND", label: bi("草稿与发件", "Drafts & sent") },
        { key: "INBOUND", label: bi("客户回复", "Replies") },
      ]} />
      {emailDirection === "INBOUND" && <Button icon={<SyncOutlined aria-hidden="true" />} onClick={syncInbox}
        loading={mailAction === "sync"} disabled={!provider?.imapConfigured}>{bi("同步回复", "Sync replies")}</Button>}
      {emailDirection === "OUTBOUND" && provider?.smtpConfigured &&
        <Text type="secondary">{bi(`今日已发 ${provider.sentToday}/${provider.dailyLimit}`, `Sent today ${provider.sentToday}/${provider.dailyLimit}`)}</Text>}
    </div>
    {provider && emailDirection === "OUTBOUND" && !provider.smtpConfigured && <Alert type="info" showIcon
      className="section-notice" message={bi("配置发件邮箱后可将草稿加入发送队列。", "Configure the sending mailbox to queue drafts.")} />}
    {provider && emailDirection === "INBOUND" && !provider.imapConfigured && <Alert type="info" showIcon
      className="section-notice" message={bi("配置收件邮箱后可同步回复。", "Configure the inbox to sync replies.")} />}
    {(emailError || (!mailPreview && mailActionError)) && <Alert className="section-notice" type="error" showIcon
      message={mailActionError || bi("无法读取邮件记录，请刷新重试。", "Unable to load email records. Refresh to try again.")} />}
    <Table rowKey="id" loading={emailLoading} columns={emailColumns} dataSource={emails.content}
      scroll={{ x: 580 }} locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={bi("暂无邮件记录", "No email records")} /> }}
      pagination={{ current: emails.number + 1, pageSize: emails.size, total: emails.totalElements,
        showSizeChanger: false, onChange: page => setEmailPage(page - 1) }} />
  </Card>;

  return <div className="page-shell">
    <div className="page-heading">
      <Title level={2}>{bi("海外潜客开发", "Overseas Prospecting")}</Title>
      <Button icon={<ReloadOutlined aria-hidden="true" />} onClick={refresh}>{bi("刷新", "Refresh")}</Button>
    </div>
    {providerError && <Alert className="section-notice" showIcon type="error"
      message={bi("无法读取服务状态，请刷新重试。", "Unable to load service status. Refresh to try again.")} />}
    <Tabs activeKey={activeTab} onChange={setActiveTab} items={[
      { key: "pool", label: bi("潜客", "Prospects"), children: poolTab },
      { key: "email", label: bi("邮件与回复", "Email & replies"), children: mailTab },
    ]} />

    <Drawer title={detail?.companyName} open={Boolean(detail)} onClose={() => setDetail(null)} width="min(550px, 100vw)"
      footer={detail && <Space wrap>
        {canContact && (detail.email
          ? <Button type="primary" icon={<MailOutlined aria-hidden="true" />} onClick={() => { setEmailTarget(detail); setDetail(null); }}>
            {bi("写邮件", "Write email")}
          </Button>
          : <Button type="primary" disabled={!provider?.apolloConfigured} loading={detailAction === "enrich"}
            onClick={() => updateDetail("enrich", id => enrichProspect(id, terms(targetForm.getFieldValue("jobTitles"))),
              bi("联系人已补全", "Contact enriched"))}>{bi("补全联系人", "Enrich contact")}</Button>)}
        {detail.status === "REPLIED" && <Button disabled={Boolean(detailAction)}
          onClick={() => updateDetail("status", id => setProspectStatus(id, "INTERESTED"), bi("已标记有意向", "Marked interested"))}>
          {bi("标记有意向", "Mark interested")}
        </Button>}
        {detail.email && detail.status !== "UNSUBSCRIBED" && <Popconfirm
          title={bi("停止向此邮箱发送邮件？", "Stop sending to this email address?")}
          okText={bi("确认停发", "Confirm suppression")}
          onConfirm={() => updateDetail("suppress", suppressProspect, bi("已加入禁发名单", "Email suppressed"))}>
          <Button danger type="text" disabled={Boolean(detailAction)}>{bi("停发", "Suppress")}</Button>
        </Popconfirm>}
      </Space>}>
      {detail && <>
        {detail.targetFit
          ? <TargetFitDetails key={`${detail.id}-${locale}`} prospect={detail} bi={bi} zh={zh} aiAvailable={provider?.llmConfigured} />
          : <FabricFitDetails row={detail} bi={bi} />}
        {detail.targetFit && <CompanyBrief row={detail} bi={bi} />}
        <Title level={5} className="drawer-section">{bi("来源摘要", "Source excerpt")}</Title>
        <Paragraph className="preserve-lines">{detail.evidence || bi("暂无来源摘要。", "No source excerpt saved.")}</Paragraph>
        <Space wrap>
          {[[detail.sourceUrl, bi("打开来源", "Open source")], [detail.website, bi("公司官网", "Company website")], [detail.linkedinUrl, "LinkedIn"]]
            .filter(([url]) => /^https?:\/\//i.test(url || ""))
            .map(([url, label]) => <Button key={label} size="small" href={url} target="_blank" rel="noreferrer">{label}</Button>)}
        </Space>
        <Title level={5} className="drawer-section">{bi("公司与联系人", "Company & contact")}</Title>
        <Descriptions bordered column={1} size="small" items={[
          { key: "stage", label: bi("阶段", "Stage"), children: statusTag(detail.status, STAGES, bi) },
          { key: "market", label: bi("市场", "Market"), children: [detail.country, detail.customerType].filter(Boolean).join(" · ") },
          { key: "contact", label: bi("联系人", "Contact"), children: [detail.contactName, detail.contactTitle].filter(Boolean).join(" · ") || "—" },
          { key: "email", label: bi("邮箱", "Email"), children: detail.email || "—" },
          { key: "time", label: bi("最近联系", "Last contacted"), children: prettyTime(detail.lastContactedAt, locale) },
        ]} />
        {canContact && !detail.email && !provider?.apolloConfigured && <Alert className="inline-notice" type="info" showIcon
          message={bi("配置 Apollo 后可补全联系人。", "Configure Apollo to look up a contact.")} />}
        {detailError && <Alert className="inline-notice" type="error" showIcon message={detailError} />}
      </>}
    </Drawer>
    {emailTarget && <EmailComposer prospect={emailTarget} provider={provider} bi={bi}
      close={() => setEmailTarget(null)} saved={() => {
        setEmailTarget(null);
        changeEmailDirection("OUTBOUND");
        setActiveTab("email");
        message.success(bi("草稿已保存，打开主题即可核对并确认入队。", "Draft saved. Open its subject to review and queue it."));
      }} />}
    <Modal title={mailPreview?.subject || bi("邮件详情", "Email details")} open={Boolean(mailPreview)} width={680}
      onCancel={() => { setMailPreview(null); setMailActionError(""); }}
      okText={bi("确认入队", "Confirm and queue")} onOk={canQueue ? confirmQueue : undefined}
      confirmLoading={mailAction === "queue"} closable={mailAction !== "queue"} maskClosable={mailAction !== "queue"}
      keyboard={mailAction !== "queue"} cancelButtonProps={{ disabled: mailAction === "queue" }}
      okButtonProps={{ disabled: !provider?.smtpConfigured }} footer={canQueue ? undefined : null}>
      {mailPreview && <>
        <Descriptions size="small" column={1} items={[
          { key: "from", label: bi("发件人", "From"), children: mailPreview.senderEmail || "—" },
          { key: "to", label: bi("收件人", "To"), children: mailPreview.recipientEmail || "—" },
          { key: "status", label: bi("状态", "Status"), children: statusTag(mailPreview.status, MAIL_STATES, bi) },
        ]} />
        <Paragraph className="preserve-lines mail-body">{mailPreview.body}</Paragraph>
        {(mailActionError || mailPreview.errorMessage) && <Alert type="error" showIcon
          message={mailActionError || mailPreview.errorMessage} />}
      </>}
    </Modal>
  </div>;
}
