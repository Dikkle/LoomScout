-- country is the requested market. Organization location is independent.
ALTER TABLE sales_prospects
    ADD COLUMN company_address VARCHAR(600),
    ADD COLUMN company_country VARCHAR(120),
    ADD COLUMN location_source VARCHAR(100),
    ADD COLUMN location_checked_at TIMESTAMPTZ;

CREATE INDEX idx_prospect_market_score ON sales_prospects (LOWER(country), score DESC);
CREATE INDEX idx_prospect_company_country ON sales_prospects (LOWER(company_country))
    WHERE company_country IS NOT NULL;
