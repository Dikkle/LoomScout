-- Classroom example only. Never queue or send on import.
INSERT INTO outreach_messages (prospect_id, direction, status, recipient_email, subject, body, created_by)
SELECT p.id, 'OUTBOUND', 'DRAFT', p.email, 'Linen swatches for The Cloth Shop on Portobello Road', 'Hello The Cloth Shop team,

I noticed that your Portobello Road shop carries linen, cotton and furnishing fabrics. Would it be useful to compare two linen options for curtains, one with a light, airy drape and one with a denser weave for more privacy?

I can put together a small swatch selection with the width, weight and price per metre for each fabric. That way, your team can compare how the fabrics hang and estimate the cost for the same window.

Would you prefer to see natural shades or a mix of colours?

Best regards,
Group 7 | LoomScout classroom demonstration', 'demo'
FROM sales_prospects p
WHERE p.domain = 'theclothshop.net' AND p.source_type = 'PUBLIC_DIRECTORY'
AND p.email = 'info@theclothshop.net' AND p.status = 'NEW'
AND NOT EXISTS (SELECT 1 FROM outreach_messages m WHERE m.prospect_id = p.id)
AND NOT EXISTS (SELECT 1 FROM outreach_suppressions s WHERE lower(s.email) = lower(p.email));
