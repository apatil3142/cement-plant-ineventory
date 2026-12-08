-- ============================================================================
-- V6: Seed Hariom Cement Products Plant Details, Categories & Product Catalog
-- ============================================================================

-- Update default plant details to Hariom Cement Products
UPDATE plants
SET name = 'Hariom Cement Products',
    location = 'Lakadi, Bhavaninagar Road, Tal. Indapur, Dist. Pune',
    updated_at = NOW()
WHERE code = 'PLANT-01';

-- Insert Hariom Precast Product Categories
INSERT INTO product_categories (name, description, active) VALUES
    ('Precast Compound Walls', 'Readymade RCC compound wall panels and H-columns (रेडीमेड वॉल कंपाउंड)', TRUE),
    ('Cement Poles & Agricultural', 'Marking, compound, poultry/goat shed press poles, and dragon fruit poles (सिमेंट पोल)', TRUE),
    ('Cement Pipes & Chambers', 'RCC cement pipes, conical chambers, IC chambers, and manhole rings (सिमेंट पाइप्स व चेंबर)', TRUE),
    ('Water Tanks & Sanitation', 'Readymade RCC toilets, water tanks, and garbage bins (टॉयलेट, वॉटर टैंक, कचरा कुंडी)', TRUE),
    ('Door Frames & Furniture', 'Decorative/plain cement chowkat frames and RCC garden benches (चौकट व सिमेंट बेंच)', TRUE),
    ('Cattle & Farm Products', 'Precast RCC cattle feeding troughs and stands (गुरांच्या गव्हाणी व स्टॅड)', TRUE),
    ('Covers & Readymade Thali', 'Earth pit covers, round solid and perforated manhole covers/thali (सर्व प्रकारची रेडीमेड थाळी)', TRUE)
ON CONFLICT (name) DO NOTHING;

-- Insert Complete Product Catalog from Hariom Cement Products Brochure
-- Note: selling_price starts at 0.00 (editable in Products & BOM screen) and curing_days defaults to 0 (configurable per SKU)

-- 1. Readymade Toilet (Page 3)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-TOILET-STD', 'Readymade RCC Toilet Cabin (रेडिमेड टॉयलेट)', 'Standard Precast Cabin', 'SET', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Water Tanks & Sanitation'
ON CONFLICT (sku) DO NOTHING;

-- 2. Cement Pipes (Page 4)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-PIPE-STD', 'RCC Cement Pipe (सिमेंट पाइप)', 'Various Lengths & Diameters', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cement Pipes & Chambers'
ON CONFLICT (sku) DO NOTHING;

-- 3. Cement Poles (Page 5)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-POLE-MARK', 'Cement Marking Pole (मार्किंग पोल)', 'Standard Marking Size', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cement Poles & Agricultural'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-POLE-COMP', 'Cement Compound Fencing Pole (कंपाऊंड पोल)', 'Standard Fencing Pole', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cement Poles & Agricultural'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-POLE-PRESS-8FT', 'Press Pole - 8 Ft (प्रेस पोल - पोल्ट्री / शेळी शेड)', '8 Feet', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cement Poles & Agricultural'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-POLE-PRESS-10FT', 'Press Pole - 10 Ft (प्रेस पोल - पोल्ट्री / शेळी शेड)', '10 Feet', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cement Poles & Agricultural'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-POLE-PRESS-12FT', 'Press Pole - 12 Ft (प्रेस पोल - पोल्ट्री / शेळी शेड)', '12 Feet', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cement Poles & Agricultural'
ON CONFLICT (sku) DO NOTHING;

-- 4. RCC Garbage Bin (Page 6)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-BIN-RCC', 'RCC Garbage Bin (RCC कचरा कुंडी)', 'Standard Circular RCC', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Water Tanks & Sanitation'
ON CONFLICT (sku) DO NOTHING;

-- 5. Readymade Compound Wall (Page 7)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-WALL-PANEL', 'Readymade Compound Wall Panel (रेडीमेड वॉल कंपाउंड पॅनेल)', '6 ft x 1 ft x 2 inch', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Precast Compound Walls'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-WALL-POST', 'Readymade Compound Wall Column / Post (वॉल कंपाउंड पोल)', '8 ft (6 ft Above + 2 ft Ground) x 6 inch', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Precast Compound Walls'
ON CONFLICT (sku) DO NOTHING;

-- 6. Cement Chowkat / Door Frame (Page 8)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-CHOWKAT-DES', 'Designer Cement Door Frame (डिझायनर चौकट)', 'Standard Door Frame', 'SET', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Door Frames & Furniture'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-CHOWKAT-PLN', 'Plain Cement Door / Window Frame (प्लेन चौकट)', 'Standard Frame', 'SET', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Door Frames & Furniture'
ON CONFLICT (sku) DO NOTHING;

-- 7. Cement Bench (Page 9)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-BENCH-CURVED', 'Cement Garden Bench - Curved Arm (सिमेंट बेंच - कर्व्ह)', 'Standard 3-Seater RCC', 'SET', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Door Frames & Furniture'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-BENCH-STRAIGHT', 'Cement Garden Bench - Straight Leg (सिमेंट बेंच - साधा)', 'Standard 3-Seater RCC', 'SET', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Door Frames & Furniture'
ON CONFLICT (sku) DO NOTHING;

-- 8. Dragon Fruit Cement Pole & Ring (Page 10)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-DF-POLE', 'Dragon Fruit Cement Pole (ड्रॅगनफ्रुट सिमेंट पोल)', 'Standard 7 ft RCC Pole', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cement Poles & Agricultural'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-DF-RING', 'Dragon Fruit Cement Support Ring (ड्रॅगनफ्रुट रिंग)', 'Standard 4-Spoke RCC Ring', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cement Poles & Agricultural'
ON CONFLICT (sku) DO NOTHING;

-- 9. Water Tanks (Page 11)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-TANK-200L', 'RCC Round Water Tank - 200 Litre (वॉटर टैंक 200 लिटर)', '200 Litre Cylindrical', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Water Tanks & Sanitation'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-TANK-300L', 'RCC Round Water Tank - 300 Litre (वॉटर टैंक 300 लिटर)', '300 Litre Cylindrical', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Water Tanks & Sanitation'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-TANK-RECT', 'RCC Rectangular Water Tank (चौकोनी वॉटर टैंक)', 'Standard Rectangular RCC', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Water Tanks & Sanitation'
ON CONFLICT (sku) DO NOTHING;

-- 10. Chambers (Page 12)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-CHM-CONICAL', 'Conical Readymade Chamber (कोनिकल रेडीमेड चेंबर)', 'Standard Conical RCC', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cement Pipes & Chambers'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-CHM-IC', 'IC Readymade Chamber (IC चेंबर)', 'Standard Inspection Chamber', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cement Pipes & Chambers'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-CHM-MANHOLE', 'RCC Manhole Chamber Ring & Sealed Cover Slab (मॅनहोल चेंबर)', '1200 x 750 mm', 'SET', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cement Pipes & Chambers'
ON CONFLICT (sku) DO NOTHING;

-- 11. Cattle Feeding Troughs & Stand (Page 13)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-CATTLE-TROUGH', 'RCC Cattle Feeding Trough (गुरांची गव्हाण)', 'Standard U-Shape Precast Trough', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cattle & Farm Products'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-CATTLE-STAND', 'Cattle Trough Stand (गव्हाण स्टॅड)', 'Standard Heavy-Duty Stand', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Cattle & Farm Products'
ON CONFLICT (sku) DO NOTHING;

-- 12. Readymade Thali / Covers (Page 14)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-THALI-EARTHPIT', 'Earth Pit Chamber & Cover (अर्थ पिट चेंबर व थाळी)', 'Square Earth Pit Set', 'SET', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Covers & Readymade Thali'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-THALI-ROUND', 'Round Solid Manhole Cover & Frame (गोल रेडीमेड थाळी)', 'Standard Circular Cover + Ring', 'SET', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Covers & Readymade Thali'
ON CONFLICT (sku) DO NOTHING;

INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-THALI-PERF', 'Round Perforated Drainage Cover (जाळीदार रेडीमेड थाळी)', 'Standard Circular Perforated', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Covers & Readymade Thali'
ON CONFLICT (sku) DO NOTHING;

-- 13. Kerbing Stone (Page 15)
INSERT INTO products (category_id, sku, name, dimensions, unit, selling_price, curing_days, hsn_code, active)
SELECT id, 'HCP-KERB-STD', 'Precast Road Kerbing Stone (कॅरबिंग स्टोन)', 'Standard Chamfered / Bullnose', 'PCS', 0.00, 0, '6810', TRUE
FROM product_categories WHERE name = 'Kerb Stones & Slabs'
ON CONFLICT (sku) DO NOTHING;
