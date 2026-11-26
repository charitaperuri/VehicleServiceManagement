-- Apply this to an EXISTING vehicle_service_db database.
-- It preserves existing customers, vehicles, bookings and payments.
USE vehicle_service_db;

UPDATE CenterService cs
JOIN ServiceCenter sc ON sc.center_id = cs.center_id
JOIN ServiceType st ON st.service_id = cs.service_id
SET
    cs.price = CASE
        WHEN st.service_name = 'Battery Test' AND sc.center_name = 'City Multi-brand Auto Care' THEN 350.00
        WHEN st.service_name = 'Battery Test' AND sc.center_name = 'QuickFix Vehicle Works' THEN 425.00
        WHEN st.service_name = 'Battery Test' AND sc.center_type = 'AUTHORIZED' THEN 600.00
        WHEN sc.center_name = 'City Multi-brand Auto Care' THEN ROUND(st.base_price * 0.78, 2)
        WHEN sc.center_name = 'QuickFix Vehicle Works' THEN ROUND(st.base_price * 0.88, 2)
        WHEN sc.center_type = 'AUTHORIZED' THEN ROUND(st.base_price * 1.18, 2)
        ELSE ROUND(st.base_price, 2)
    END,
    cs.parts_type = CASE
        WHEN st.service_name = 'Battery Test' THEN 'Inspection only; battery replacement extra'
        WHEN sc.center_type = 'AUTHORIZED' THEN 'Genuine OEM / manufacturer-specified parts'
        ELSE 'Aftermarket / compatible parts; OEM option may cost extra'
    END,
    cs.estimated_life_months = CASE
        WHEN st.service_name = 'Battery Test' THEN 0
        WHEN sc.center_name = 'City Multi-brand Auto Care' THEN 18
        WHEN sc.center_name = 'QuickFix Vehicle Works' THEN 18
        WHEN sc.center_type = 'AUTHORIZED' THEN 30
        ELSE 18
    END,
    cs.warranty_months = CASE
        WHEN st.service_name = 'Battery Test' THEN 0
        WHEN sc.center_name = 'City Multi-brand Auto Care' THEN 1
        WHEN sc.center_name = 'QuickFix Vehicle Works' THEN 3
        WHEN sc.center_type = 'AUTHORIZED' THEN 6
        ELSE 1
    END;

-- Make the Honda match key explicit for Activa variants such as "Activa 6G".
UPDATE ServiceCenter
SET brand_name = 'Activa', center_name = 'Honda Two-Wheeler Authorised Service'
WHERE center_type = 'AUTHORIZED'
  AND (LOWER(brand_name) LIKE '%activa%' OR LOWER(center_name) LIKE '%honda%');

-- Quick verification: private and Honda-authorized quotations should exist for Battery Test.
SELECT sc.center_name, sc.center_type, sc.brand_name, st.service_name,
       cs.price, cs.parts_type, cs.estimated_life_months, cs.warranty_months
FROM ServiceCenter sc
JOIN CenterService cs ON cs.center_id = sc.center_id
JOIN ServiceType st ON st.service_id = cs.service_id
WHERE st.service_name = 'Battery Test'
  AND (sc.center_type = 'PRIVATE' OR sc.brand_name = 'Activa')
ORDER BY sc.center_type, cs.price;
