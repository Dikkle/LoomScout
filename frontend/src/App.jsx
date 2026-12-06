import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { GlobalOutlined } from "@ant-design/icons";
import { App as AntApp, ConfigProvider, Layout, Select } from "antd";
import zhCN from "antd/locale/zh_CN";
import enUS from "antd/locale/en_US";
import { useI18n } from "./i18n/I18nContext";
import ProspectsPage from "./pages/ProspectsPage";
import "./App.css";

function LanguageSelect() {
  const { locale, setLocale, t } = useI18n();
  return <Select aria-label={t("common.language")} value={locale} onChange={setLocale}
    suffixIcon={<GlobalOutlined />} options={[{ value: "zh", label: "中文" }, { value: "en", label: "English" }]} />;
}

function Workspace() {
  return <Layout className="workspace-layout">
    <Layout.Header className="workspace-header">
      <div className="header-content">
        <a className="workspace-brand" href="/prospects"><span aria-hidden="true" className="brand-mark">LS</span>LoomScout</a>
        <LanguageSelect />
      </div>
    </Layout.Header>
    <Layout.Content className="workspace-content"><ProspectsPage /></Layout.Content>
  </Layout>;
}

function AppRoutes() {
  const redirect = <Navigate to="/prospects" replace />;
  return <Routes>
    <Route path="/login" element={redirect} />
    <Route path="/change-password" element={redirect} />
    <Route path="/prospects" element={<Workspace />} />
    <Route path="/" element={redirect} />
    <Route path="*" element={<div className="not-found"><h1>404</h1><a href="/">LoomScout</a></div>} />
  </Routes>;
}

export default function App() {
  const { locale } = useI18n();
  return <ConfigProvider locale={locale === "zh" ? zhCN : enUS} theme={{
    token: { colorPrimary: "#2156d9", borderRadius: 10, colorBgLayout: "#f3f6fb", colorText: "#17233c" },
    components: { Layout: { headerBg: "#ffffff" } },
  }}>
    <AntApp><BrowserRouter><AppRoutes /></BrowserRouter></AntApp>
  </ConfigProvider>;
}
