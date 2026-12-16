CREATE TABLE inspection_checklist_templates (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category VARCHAR(48) NOT NULL,
    item_name VARCHAR(120) NOT NULL,
    is_critical BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO inspection_checklist_templates (category, item_name, is_critical, sort_order) VALUES
('DOCUMENTS_ODOMETER', 'Chassis number matches vaulted RC', TRUE, 1),
('DOCUMENTS_ODOMETER', 'Engine number matches vaulted RC', TRUE, 2),
('DOCUMENTS_ODOMETER', 'Seller identity / authorization matches RC', TRUE, 3),
('DOCUMENTS_ODOMETER', 'Odometer reading consistent with physical wear', TRUE, 4),
('DOCUMENTS_ODOMETER', 'Hypothecation / NOC & pending challan verification', TRUE, 5),
('ENGINE', 'Cold start cranking & idle stability', TRUE, 6),
('ENGINE', 'Abnormal engine knock / tappet / timing chain noise', TRUE, 7),
('ENGINE', 'Exhaust smoke check (blue/white oil burning)', TRUE, 8),
('ENGINE', 'Engine casing oil leaks or gasket seepage', FALSE, 9),
('ENGINE', 'Clutch slip & smooth gearbox upshift/downshift', TRUE, 10),
('CHASSIS_FRAME', 'Handlebar & triple-tree straightness (accident check)', TRUE, 11),
('CHASSIS_FRAME', 'Main frame welds & swingarm alignment', TRUE, 12),
('CHASSIS_FRAME', 'Steering cone-set play / notching', FALSE, 13),
('SUSPENSION_BRAKES', 'Front fork oil seals & rebound damping', FALSE, 14),
('SUSPENSION_BRAKES', 'Rear monoshock / twin shock leakage', FALSE, 15),
('SUSPENSION_BRAKES', 'Front & rear disc rotor thickness / brake pads', FALSE, 16),
('SUSPENSION_BRAKES', 'ABS warning & sensor actuation during test ride', TRUE, 17),
('TYRES_DRIVE', 'Front & rear tyre tread depth & sidewall cracks', FALSE, 18),
('TYRES_DRIVE', 'Chain & sprocket wear / slackness', FALSE, 19),
('TYRES_DRIVE', 'Wheel rim bends & spoke/alloy trueness', TRUE, 20),
('ELECTRICALS', 'Battery cranking voltage & alternator charging', FALSE, 21),
('ELECTRICALS', 'Headlight, indicators, brake light & horn', FALSE, 22),
('ELECTRICALS', 'Instrument cluster / speedo & warning lights', TRUE, 23),
('ELECTRICALS', 'Wiring harness tampering / aftermarket splice check', FALSE, 24);
