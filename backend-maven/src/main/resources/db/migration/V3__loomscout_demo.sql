-- Fictional LoomScout workbook. Never enqueue demo messages.
DO $$
DECLARE pid bigint;
BEGIN

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Cedar Loom Studio', 'cedarloom.example', 'https://cedarloom.example', 'United States', 'apparel brand', 'Maya Chen', 'Head of Sourcing', 'maya@cedarloom.example', 'DEMO', 'https://example.com/directory/cedar-loom-studio', 'Fictional demo entry: an apparel brand in the United States offering 100% linen shirts and linen trousers.', 'NEW', 'demo:LS-001', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  IF pid IS NOT NULL THEN
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'OUTBOUND', 'DRAFT', NULL, 'maya@cedarloom.example', 'Linen swatch options for Cedar Loom Studio', 'Hello Maya,

Following up on our 100% linen swatches for your linen shirt line. I can send a 12-colour swatch box at 180 gsm, with weights and composition details included.

Would you like me to prepare the set?

Best regards,
LoomScout Sales', NULL, NULL, NULL, NULL, 'demo:LS-001',COALESCE(NULL::timestamptz,NOW()));
  END IF;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Northweave Textiles', 'northweave.example', 'https://northweave.example', 'United Kingdom', 'fabric wholesaler', 'Oliver Bennett', 'Purchasing Manager', 'oliver@northweave.example', 'DEMO', 'https://example.com/directory/northweave-textiles', 'Fictional demo entry: a fabric wholesaler in the United Kingdom supplying organic cotton poplin and linen blends.', 'REPLIED', 'demo:LS-002', '2026-11-14T00:00:00Z', '2026-11-16T00:00:00Z')
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  IF pid IS NOT NULL THEN
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'OUTBOUND', 'SENT', NULL, 'oliver@northweave.example', 'Organic cotton poplin samples', 'Hi Oliver,

We can supply organic cotton poplin and linen blends for your wholesale range. Sample rolls are available in 10 colours.

Kind regards,
LoomScout Sales', '<LS-002@loomscout.example>', NULL, '2026-11-14T00:00:00Z', NULL, 'demo:LS-002',COALESCE('2026-11-14T00:00:00Z'::timestamptz,NOW()));
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'INBOUND', 'RECEIVED', 'oliver@northweave.example', NULL, 'Re: Organic cotton poplin samples', 'Thanks, please send 5 swatches of the poplin and 5 of the linen blend.', '<reply-LS-002@loomscout.example>', '<LS-002@loomscout.example>', NULL, '2026-11-16T00:00:00Z', 'demo:LS-002',COALESCE('2026-11-16T00:00:00Z'::timestamptz,NOW()));
  END IF;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Atelier Tissage', 'ateliertissage.example', 'https://ateliertissage.example', 'France', 'knitwear manufacturer', 'Camille Dubois', 'Sales Director', 'camille@ateliertissage.example', 'DEMO', 'https://example.com/directory/atelier-tissage', 'Fictional demo entry: a knitwear manufacturer in France producing wool cardigans and cotton knit fabric.', 'SENT', 'demo:LS-003', '2026-11-10T00:00:00Z', NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  IF pid IS NOT NULL THEN
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'OUTBOUND', 'SENT', NULL, 'camille@ateliertissage.example', 'Knitwear yarn options', 'Bonjour Camille,

Sharing our wool and cotton knit yarn range for your cardigan production. Prices are available on request.

Cordialement,
LoomScout Sales', '<LS-003@loomscout.example>', NULL, '2026-11-10T00:00:00Z', NULL, 'demo:LS-003',COALESCE('2026-11-10T00:00:00Z'::timestamptz,NOW()));
  END IF;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Ruhr Denim Works', 'ruhrdenim.example', 'https://ruhrdenim.example', 'Germany', 'denim manufacturer', 'Jonas Weber', 'Key Account Manager', 'jonas@ruhrdenim.example', 'DEMO', 'https://example.com/directory/ruhr-denim-works', 'Fictional demo entry: a denim manufacturer in Germany offering recycled denim and selvedge denim fabric.', 'REPLIED', 'demo:LS-004', '2026-11-05T00:00:00Z', '2026-11-07T00:00:00Z')
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  IF pid IS NOT NULL THEN
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'OUTBOUND', 'SENT', NULL, 'jonas@ruhrdenim.example', 'Recycled denim fabric offer', 'Hello Jonas,

Our recycled denim and selvedge denim range is now available in 12 oz and 14 oz weights. Sample cuts can be shipped this week.

Best regards,
LoomScout Sales', '<LS-004@loomscout.example>', NULL, '2026-11-05T00:00:00Z', NULL, 'demo:LS-004',COALESCE('2026-11-05T00:00:00Z'::timestamptz,NOW()));
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'INBOUND', 'RECEIVED', 'jonas@ruhrdenim.example', NULL, 'Re: Recycled denim fabric offer', 'Please quote 500 m of the 12 oz recycled denim.', '<reply-LS-004@loomscout.example>', '<LS-004@loomscout.example>', NULL, '2026-11-07T00:00:00Z', 'demo:LS-004',COALESCE('2026-11-07T00:00:00Z'::timestamptz,NOW()));
  END IF;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Casa Filati', 'casafilati.example', 'https://casafilati.example', 'Italy', 'yarn supplier', 'Giulia Rossi', 'Export Manager', 'giulia@casafilati.example', 'DEMO', 'https://example.com/directory/casa-filati', 'Fictional demo entry: an Italian yarn supplier selling merino wool yarn and cotton blend yarns.', 'SENT', 'demo:LS-005', '2026-10-28T00:00:00Z', NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  IF pid IS NOT NULL THEN
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'OUTBOUND', 'SENT', NULL, 'giulia@casafilati.example', 'Merino wool yarn quote', 'Hello Giulia,

Please find attached indicative pricing for our merino wool yarn and cotton blend yarns. Minimum order is 50 kg per colour.

Best regards,
LoomScout Sales', '<LS-005@loomscout.example>', NULL, '2026-10-28T00:00:00Z', NULL, 'demo:LS-005',COALESCE('2026-10-28T00:00:00Z'::timestamptz,NOW()));
  END IF;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Indigo Mills Ltd', 'indigomills.example', 'https://indigomills.example', 'India', 'textile manufacturer', 'Ananya Sharma', 'Sourcing Lead', 'ananya@indigomills.example', 'DEMO', 'https://example.com/directory/indigo-mills', 'Fictional demo entry: a textile manufacturer in India offering cotton shirting and woven fabric for apparel.', 'NEW', 'demo:LS-006', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Dhaka Knit Hub', 'dhakaknit.example', 'https://dhakaknit.example', 'Bangladesh', 'knitwear factory', 'Rahim Ahmed', 'Merchandise Manager', 'rahim@dhakaknit.example', 'DEMO', 'https://example.com/directory/dhaka-knit-hub', 'Fictional demo entry: a knitwear factory in Bangladesh producing sweaters and cotton knit fabric.', 'NEW', 'demo:LS-007', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Anatolia Textile Export', 'anatoliatex.example', 'https://anatoliatex.example', 'Turkey', 'textile exporter', 'Elif Yilmaz', 'Sales Manager', 'elif@anatoliatex.example', 'DEMO', 'https://example.com/directory/anatolia-textile-export', 'Fictional demo entry: a textile exporter in Turkey supplying cotton terry towels and home textiles.', 'REPLIED', 'demo:LS-008', '2026-10-22T00:00:00Z', '2026-10-24T00:00:00Z')
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  IF pid IS NOT NULL THEN
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'OUTBOUND', 'SENT', NULL, 'elif@anatoliatex.example', 'Cotton terry towel sourcing', 'Merhaba Elif,

We offer cotton terry towels and home textiles in 400-600 gsm. Custom woven labels are possible.

Kind regards,
LoomScout Sales', '<LS-008@loomscout.example>', NULL, '2026-10-22T00:00:00Z', NULL, 'demo:LS-008',COALESCE('2026-10-22T00:00:00Z'::timestamptz,NOW()));
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'INBOUND', 'RECEIVED', 'elif@anatoliatex.example', NULL, 'Re: Cotton terry towel sourcing', 'Interested in 500 gsm. Please send a quotation for 2,000 pieces.', '<reply-LS-008@loomscout.example>', '<LS-008@loomscout.example>', NULL, '2026-10-24T00:00:00Z', 'demo:LS-008',COALESCE('2026-10-24T00:00:00Z'::timestamptz,NOW()));
  END IF;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Shanghai Silk House', 'shanghaisilk.example', 'https://shanghaisilk.example', 'China', 'silk fabric supplier', 'Wei Lin', 'International Sales Manager', 'wei@shanghaisilk.example', 'DEMO', 'https://example.com/directory/shanghai-silk-house', 'Fictional demo entry: a silk fabric supplier in China offering silk charmeuse and satin fabric.', 'NEW', 'demo:LS-009', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Verde Moda', 'verdemoda.example', 'https://verdemoda.example', 'Brazil', 'apparel brand', 'Lucas Almeida', 'Founder & Sales', 'lucas@verdemoda.example', 'DEMO', 'https://example.com/directory/verde-moda', 'Fictional demo entry: an apparel brand in Brazil selling organic cotton basics and linen shirts.', 'SENT', 'demo:LS-010', '2026-10-15T00:00:00Z', NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  IF pid IS NOT NULL THEN
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'OUTBOUND', 'SENT', NULL, 'lucas@verdemoda.example', 'Organic cotton basics range', 'Olá Lucas,

Our organic cotton jersey and linen shirts are available for private label. Swatch sets ship within two days.

Best regards,
LoomScout Sales', '<LS-010@loomscout.example>', NULL, '2026-10-15T00:00:00Z', NULL, 'demo:LS-010',COALESCE('2026-10-15T00:00:00Z'::timestamptz,NOW()));
  END IF;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Maple & Loom', 'mapleloom.example', 'https://mapleloom.example', 'Canada', 'home textiles brand', 'Sophie Martin', 'Buyer', 'sophie@mapleloom.example', 'DEMO', 'https://example.com/directory/maple-and-loom', 'Fictional demo entry: a home textiles brand in Canada offering linen bedding and cotton throws.', 'NEW', 'demo:LS-011', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Southern Cross Wool', 'southernwool.example', 'https://southernwool.example', 'Australia', 'wool supplier', 'Jack Thompson', 'Export Sales Manager', 'jack@southernwool.example', 'DEMO', 'https://example.com/directory/southern-cross-wool', 'Fictional demo entry: an Australian wool supplier offering merino wool fabric and wool blends.', 'NEW', 'demo:LS-012', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Dune Linen Co.', 'dunelinen.example', 'https://dunelinen.example', 'United Arab Emirates', 'textile trading company', 'Nadia Hassan', 'Trading Manager', 'nadia@dunelinen.example', 'DEMO', 'https://example.com/directory/dune-linen', 'Fictional demo entry: a textile trading company in the UAE dealing in linen fabric and cotton jersey.', 'NEW', 'demo:LS-013', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Polska Dzianina', 'polskadzianina.example', 'https://polskadzianina.example', 'Poland', 'knitwear manufacturer', 'Piotr Nowak', 'Sales Director', 'piotr@polskadzianina.example', 'DEMO', 'https://example.com/directory/polska-dzianina', 'Fictional demo entry: a Polish knitwear manufacturer producing knitted fabrics and wool knitwear.', 'UNSUBSCRIBED', 'demo:LS-014', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  INSERT INTO outreach_suppressions (email,reason,created_by) VALUES ('piotr@polskadzianina.example', 'Unsubscribed', 'demo:LS-014') ON CONFLICT DO NOTHING;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Nord Tricot', 'nordtricot.example', 'https://nordtricot.example', 'Sweden', 'knitwear brand', 'Elin Lindberg', 'Head of Purchasing', 'elin@nordtricot.example', 'DEMO', 'https://example.com/directory/nord-tricot', 'Fictional demo entry: a Swedish knitwear brand using wool knitwear and organic cotton yarn.', 'NEW', 'demo:LS-015', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Casa Textil Mexicana', 'casatextil.example', 'https://casatextil.example', 'Mexico', 'fabric distributor', 'Carlos Herrera', 'Key Account Manager', 'carlos@casatextil.example', 'DEMO', 'https://example.com/directory/casa-textil-mexicana', 'Fictional demo entry: a fabric distributor in Mexico supplying cotton canvas and denim fabric.', 'SENT', 'demo:LS-016', '2026-10-08T00:00:00Z', NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  IF pid IS NOT NULL THEN
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'OUTBOUND', 'SENT', NULL, 'carlos@casatextil.example', 'Cotton canvas and denim supply', 'Hola Carlos,

We can supply cotton canvas and denim fabric for your distribution network, with rolls of 50 m.

Kind regards,
LoomScout Sales', '<LS-016@loomscout.example>', NULL, '2026-10-08T00:00:00Z', NULL, 'demo:LS-016',COALESCE('2026-10-08T00:00:00Z'::timestamptz,NOW()));
  END IF;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Cape Weavers', 'capeweavers.example', 'https://capeweavers.example', 'South Africa', 'woven fabric supplier', 'Thandi Nkosi', 'Sales Lead', 'thandi@capeweavers.example', 'DEMO', 'https://example.com/directory/cape-weavers', 'Fictional demo entry: a woven fabric supplier in South Africa offering cotton linen blends and shirting.', 'NEW', 'demo:LS-017', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Bali Fabric Studio', 'balifabric.example', 'https://balifabric.example', 'Indonesia', 'textile supplier', 'Putra Wijaya', 'Export Manager', 'putra@balifabric.example', 'DEMO', 'https://example.com/directory/bali-fabric-studio', 'Fictional demo entry: an Indonesian textile supplier offering rayon fabric and linen blends.', 'NEW', 'demo:LS-018', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Colombo Linen Works', 'colomblinen.example', 'https://colomblinen.example', 'Sri Lanka', 'linen garment manufacturer', 'Nimal Perera', 'Sourcing Manager', 'nimal@colombolinen.example', 'DEMO', 'https://example.com/directory/colombo-linen-works', 'Fictional demo entry: a linen garment manufacturer in Sri Lanka producing linen shirts and linen dresses.', 'NEW', 'demo:LS-019', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Pampa Textiles', 'pampatextiles.example', 'https://pampatextiles.example', 'Argentina', 'textile wholesaler', 'Sofia Gonzalez', 'Sales Manager', 'sofia@pampatextiles.example', 'DEMO', 'https://example.com/directory/pampa-textiles', 'Fictional demo entry: a textile wholesaler in Argentina selling cotton jersey and fleece fabric.', 'NEW', 'demo:LS-020', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Lagos Pattern House', 'lagospattern.example', 'https://lagospattern.example', 'Nigeria', 'apparel manufacturer', 'Ada Okafor', 'Founder & Sales', 'ada@lagospattern.example', 'DEMO', 'https://example.com/directory/lagos-pattern-house', 'Fictional demo entry: an apparel manufacturer in Nigeria using wax prints and cotton fabric.', 'SENT', 'demo:LS-021', '2026-09-30T00:00:00Z', NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  IF pid IS NOT NULL THEN
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'OUTBOUND', 'SENT', NULL, 'ada@lagospattern.example', 'Wax print fabric enquiry', 'Hello Ada,

Our wax prints and cotton fabric are available in standard and custom patterns. Sample swatches are free.

Best regards,
LoomScout Sales', '<LS-021@loomscout.example>', NULL, '2026-09-30T00:00:00Z', NULL, 'demo:LS-021',COALESCE('2026-09-30T00:00:00Z'::timestamptz,NOW()));
  END IF;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Hanoi Silk & Lace', 'hanoisilk.example', 'https://hanoisilk.example', 'Vietnam', 'lace and silk supplier', 'Minh Tran', 'International Sales', 'minh@hanoisilk.example', 'DEMO', 'https://example.com/directory/hanoi-silk-lace', 'Fictional demo entry: a lace and silk supplier in Vietnam offering lace trim and silk fabric.', 'UNSUBSCRIBED', 'demo:LS-022', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  INSERT INTO outreach_suppressions (email,reason,created_by) VALUES ('minh@hanoisilk.example', 'No longer sourcing textiles', 'demo:LS-022') ON CONFLICT DO NOTHING;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Lahore Cotton Exchange', 'lahorecotton.example', 'https://lahorecotton.example', 'Pakistan', 'cotton trading company', 'Omar Farooq', 'Trading Lead', 'omar@lahorecotton.example', 'DEMO', 'https://example.com/directory/lahore-cotton-exchange', 'Fictional demo entry: a cotton trading company in Pakistan trading raw cotton and cotton yarn.', 'NEW', 'demo:LS-023', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Porto Knit Studio', 'portoknit.example', 'https://portoknit.example', 'Portugal', 'knitwear manufacturer', 'Ana Costa', 'Sales Director', 'ana@portoknit.example', 'DEMO', 'https://example.com/directory/porto-knit-studio', 'Fictional demo entry: a Portuguese knitwear manufacturer making flat knit panels and wool sweaters.', 'NEW', 'demo:LS-024', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Sakura Fabric Lab', 'sakurafabric.example', 'https://sakurafabric.example', 'Japan', 'technical textile supplier', 'Haruto Sato', 'Key Account Manager', 'haruto@sakurafabric.example', 'DEMO', 'https://example.com/directory/sakura-fabric-lab', 'Fictional demo entry: a Japanese technical textile supplier offering recycled polyester and performance knit.', 'NEW', 'demo:LS-025', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Seoul Textile Partner', 'seoultextile.example', 'https://seoultextile.example', 'South Korea', 'textile sourcing agent', 'Ji-woo Kim', 'Sourcing Partner', 'jiwoo@seoultextile.example', 'DEMO', 'https://example.com/directory/seoul-textile-partner', 'Fictional demo entry: a sourcing agent in South Korea for functional fabrics and technical knitwear.', 'NEW', 'demo:LS-026', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Barcelona Loom Lab', 'barcelonaloom.example', 'https://barcelonaloom.example', 'Spain', 'home textiles brand', 'Pablo Ruiz', 'Purchasing Manager', 'pablo@barcelonaloom.example', 'DEMO', 'https://example.com/directory/barcelona-loom-lab', 'Fictional demo entry: a home textiles brand in Spain offering linen bedding and woven cotton cushions.', 'REPLIED', 'demo:LS-027', '2026-09-24T00:00:00Z', '2026-09-27T00:00:00Z')
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
  IF pid IS NOT NULL THEN
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'OUTBOUND', 'SENT', NULL, 'pablo@barcelonaloom.example', 'Linen bedding sample set', 'Hola Pablo,

Following your interest in linen bedding, I can prepare a sample set with woven cotton cushions and linen sheets.

Kind regards,
LoomScout Sales', '<LS-027@loomscout.example>', NULL, '2026-09-24T00:00:00Z', NULL, 'demo:LS-027',COALESCE('2026-09-24T00:00:00Z'::timestamptz,NOW()));
    INSERT INTO outreach_messages
      (prospect_id,direction,status,sender_email,recipient_email,subject,body,message_id,in_reply_to,sent_at,received_at,created_by,created_at)
    VALUES (pid,'INBOUND', 'RECEIVED', 'pablo@barcelonaloom.example', NULL, 'Re: Linen bedding sample set', 'Please send the set to our Barcelona office.', '<reply-LS-027@loomscout.example>', '<LS-027@loomscout.example>', NULL, '2026-09-27T00:00:00Z', 'demo:LS-027',COALESCE('2026-09-27T00:00:00Z'::timestamptz,NOW()));
  END IF;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Dutch Fabric Exchange', 'dutchfabric.example', 'https://dutchfabric.example', 'Netherlands', 'textile distributor', 'Fenna de Vries', 'Sales Manager', 'fenna@dutchfabric.example', 'DEMO', 'https://example.com/directory/dutch-fabric-exchange', 'Fictional demo entry: a textile distributor in the Netherlands supplying linen fabric and recycled cotton.', 'NEW', 'demo:LS-028', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Aegean Cotton Mills', 'aegeancotton.example', 'https://aegeancotton.example', 'Egypt', 'cotton fabric manufacturer', 'Youssef Nabil', 'Export Sales Manager', 'youssef@aegeancotton.example', 'DEMO', 'https://example.com/directory/aegean-cotton-mills', 'Fictional demo entry: an Egyptian cotton fabric manufacturer offering cotton shirting and percale fabric.', 'NEW', 'demo:LS-029', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;

  INSERT INTO sales_prospects
    (company_name, domain, website, country, customer_type, contact_name, contact_title, email, source_type, source_url, evidence, status, created_by, last_contacted_at, replied_at)
  VALUES ('Baltic Linen Supply', 'balticlinen.example', 'https://balticlinen.example', 'Lithuania', 'linen supplier', 'Ruta Kazlauskaite', 'Account Manager', 'ruta@balticlinen.example', 'DEMO', 'https://example.com/directory/baltic-linen-supply', 'Fictional demo entry: a linen supplier in Lithuania offering flax linen fabric and linen blends.', 'NEW', 'demo:LS-030', NULL, NULL)
  ON CONFLICT DO NOTHING RETURNING id INTO pid;
END $$;
