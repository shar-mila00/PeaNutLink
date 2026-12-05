CREATE DATABASE IF NOT EXISTS `peanut_supply_chain` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `peanut_supply_chain`;

-- Users Table
CREATE TABLE IF NOT EXISTS `users` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `full_name` VARCHAR(150) NOT NULL,
  `email` VARCHAR(150) NOT NULL UNIQUE,
  `password_hash` VARCHAR(255) NOT NULL,
  `role` ENUM('admin', 'farmer', 'factory_staff', 'driver') NOT NULL DEFAULT 'farmer',
  `phone` VARCHAR(30) DEFAULT NULL,
  `status` ENUM('active', 'inactive') NOT NULL DEFAULT 'active',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- API Tokens Table
CREATE TABLE IF NOT EXISTS `api_tokens` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `user_id` INT NOT NULL,
  `token_hash` VARCHAR(255) NOT NULL,
  `expires_at` DATETIME NOT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Vehicles Table
CREATE TABLE IF NOT EXISTS `vehicles` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `vehicle_number` VARCHAR(50) NOT NULL UNIQUE,
  `model` VARCHAR(100) NOT NULL,
  `capacity_kg` DECIMAL(10,2) NOT NULL,
  `driver_id` INT DEFAULT NULL,
  `status` ENUM('active', 'inactive', 'maintenance') NOT NULL DEFAULT 'active',
  `notes` TEXT DEFAULT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`driver_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Driver Details Table
CREATE TABLE IF NOT EXISTS `driver_details` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `user_id` INT NOT NULL UNIQUE,
  `license_number` VARCHAR(50) NOT NULL,
  `vehicle_id` INT DEFAULT NULL,
  `status` ENUM('active', 'inactive', 'on_trip') NOT NULL DEFAULT 'active',
  `notes` TEXT DEFAULT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`vehicle_id`) REFERENCES `vehicles`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Contracts Table
CREATE TABLE IF NOT EXISTS `contracts` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `contract_code` VARCHAR(50) NOT NULL UNIQUE,
  `farmer_id` INT NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `agreed_quantity` DECIMAL(10,2) NOT NULL,
  `start_date` DATE NOT NULL,
  `end_date` DATE NOT NULL,
  `price_per_kg` DECIMAL(10,2) NOT NULL,
  `status` ENUM('active', 'completed', 'cancelled') NOT NULL DEFAULT 'active',
  `notes` TEXT DEFAULT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`farmer_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- MRLI Records Table
CREATE TABLE IF NOT EXISTS `mrli_records` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `contract_id` INT NOT NULL,
  `mrli_code` VARCHAR(50) NOT NULL UNIQUE,
  `chemical_test_passed` TINYINT(1) NOT NULL DEFAULT 1,
  `test_date` DATE NOT NULL,
  `max_residue_limit_ppm` DECIMAL(8,4) NOT NULL DEFAULT 0.0100,
  `notes` TEXT DEFAULT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`contract_id`) REFERENCES `contracts`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Fields Table
CREATE TABLE IF NOT EXISTS `fields` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `farmer_id` INT NOT NULL,
  `name` VARCHAR(150) NOT NULL,
  `location_name` VARCHAR(200) NOT NULL,
  `latitude` DECIMAL(10,8) DEFAULT NULL,
  `longitude` DECIMAL(11,8) DEFAULT NULL,
  `area_hectares` DECIMAL(8,2) NOT NULL DEFAULT 1.00,
  `status` ENUM('active', 'fallow', 'harvested') NOT NULL DEFAULT 'active',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`farmer_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Farming Activities Table
CREATE TABLE IF NOT EXISTS `farming_activities` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `field_id` INT NOT NULL,
  `activity_type` VARCHAR(50) NOT NULL,
  `description` TEXT NOT NULL,
  `activity_date` DATE NOT NULL,
  `notes` TEXT DEFAULT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`field_id`) REFERENCES `fields`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Advances Table
CREATE TABLE IF NOT EXISTS `advances` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `farmer_id` INT NOT NULL,
  `contract_id` INT DEFAULT NULL,
  `amount` DECIMAL(10,2) NOT NULL,
  `advance_date` DATE NOT NULL,
  `status` ENUM('paid', 'repaid', 'pending') NOT NULL DEFAULT 'paid',
  `notes` TEXT DEFAULT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`farmer_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`contract_id`) REFERENCES `contracts`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Harvest Orders Table
CREATE TABLE IF NOT EXISTS `harvest_orders` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `farmer_id` INT NOT NULL,
  `field_id` INT NOT NULL,
  `contract_id` INT DEFAULT NULL,
  `order_code` VARCHAR(50) NOT NULL UNIQUE,
  `expected_quantity_kg` DECIMAL(10,2) NOT NULL,
  `harvest_date` DATE NOT NULL,
  `status` ENUM('pending', 'in_progress', 'completed', 'cancelled') NOT NULL DEFAULT 'pending',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`farmer_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`field_id`) REFERENCES `fields`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`contract_id`) REFERENCES `contracts`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Transport Requests Table
CREATE TABLE IF NOT EXISTS `transport_requests` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `harvest_order_id` INT DEFAULT NULL,
  `farmer_id` INT DEFAULT NULL,
  `driver_id` INT DEFAULT NULL,
  `vehicle_id` INT DEFAULT NULL,
  `factory_user_id` INT DEFAULT NULL,
  `transport_code` VARCHAR(50) NOT NULL UNIQUE,
  `pickup_location` VARCHAR(255) NOT NULL,
  `delivery_location` VARCHAR(255) NOT NULL,
  `expected_quantity_kg` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `requested_pickup_date` DATE DEFAULT NULL,
  `additional_instructions` TEXT DEFAULT NULL,
  `status` ENUM('pending', 'approved', 'rejected', 'assigned', 'picked_up', 'in_transit', 'delivered', 'cancelled') NOT NULL DEFAULT 'pending',
  `rejection_reason` TEXT DEFAULT NULL,
  `driver_notes` TEXT DEFAULT NULL,
  `pickup_time` DATETIME DEFAULT NULL,
  `delivery_time` DATETIME DEFAULT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`harvest_order_id`) REFERENCES `harvest_orders`(`id`) ON DELETE SET NULL,
  FOREIGN KEY (`farmer_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
  FOREIGN KEY (`driver_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
  FOREIGN KEY (`vehicle_id`) REFERENCES `vehicles`(`id`) ON DELETE SET NULL,
  FOREIGN KEY (`factory_user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Driver Assignments Table
CREATE TABLE IF NOT EXISTS `driver_assignments` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `transport_request_id` INT NOT NULL,
  `driver_id` INT NOT NULL,
  `vehicle_id` INT DEFAULT NULL,
  `assigned_by` INT NOT NULL,
  `assigned_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `unassigned_at` DATETIME DEFAULT NULL,
  `status` ENUM('active', 'completed', 'reassigned', 'cancelled') NOT NULL DEFAULT 'active',
  `notes` TEXT DEFAULT NULL,
  FOREIGN KEY (`transport_request_id`) REFERENCES `transport_requests`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`driver_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`vehicle_id`) REFERENCES `vehicles`(`id`) ON DELETE SET NULL,
  FOREIGN KEY (`assigned_by`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Deliveries Table
CREATE TABLE IF NOT EXISTS `deliveries` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `transport_request_id` INT NOT NULL UNIQUE,
  `factory_user_id` INT NOT NULL,
  `farmer_id` INT NOT NULL,
  `driver_id` INT DEFAULT NULL,
  `vehicle_id` INT DEFAULT NULL,
  `delivery_code` VARCHAR(50) NOT NULL UNIQUE,
  `gross_weight_kg` DECIMAL(10,2) NOT NULL,
  `tare_weight_kg` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `net_weight_kg` DECIMAL(10,2) NOT NULL,
  `measurement_unit` VARCHAR(20) NOT NULL DEFAULT 'kg',
  `delivery_status` ENUM('received', 'inspected', 'completed', 'cancelled') NOT NULL DEFAULT 'received',
  `notes` TEXT DEFAULT NULL,
  `delivery_date` DATETIME NOT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`transport_request_id`) REFERENCES `transport_requests`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`factory_user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`farmer_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`driver_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
  FOREIGN KEY (`vehicle_id`) REFERENCES `vehicles`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Delivery Fields Junction Table
CREATE TABLE IF NOT EXISTS `delivery_fields` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `delivery_id` INT NOT NULL,
  `field_id` INT NOT NULL,
  `quantity_kg` DECIMAL(10,2) NOT NULL,
  `notes` TEXT DEFAULT NULL,
  FOREIGN KEY (`delivery_id`) REFERENCES `deliveries`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`field_id`) REFERENCES `fields`(`id`) ON DELETE CASCADE,
  UNIQUE KEY `idx_delivery_field_unique` (`delivery_id`, `field_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Quality Records Table
CREATE TABLE IF NOT EXISTS `quality_records` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `delivery_id` INT NOT NULL UNIQUE,
  `inspector_user_id` INT NOT NULL,
  `moisture_content_pct` DECIMAL(5,2) NOT NULL,
  `aflatoxin_ppb` DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  `defect_rate_pct` DECIMAL(5,2) NOT NULL DEFAULT 0.00,
  `accepted_quantity_kg` DECIMAL(10,2) NOT NULL,
  `rejected_quantity_kg` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `quality_grade` ENUM('A', 'B', 'C', 'REJECTED') NOT NULL DEFAULT 'A',
  `quality_status` ENUM('pending', 'inspected', 'accepted', 'partially_accepted', 'rejected') NOT NULL DEFAULT 'accepted',
  `rejection_reasons` TEXT DEFAULT NULL,
  `inspection_notes` TEXT DEFAULT NULL,
  `inspected_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`delivery_id`) REFERENCES `deliveries`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`inspector_user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Payments Table
CREATE TABLE IF NOT EXISTS `payments` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `delivery_id` INT NOT NULL,
  `farmer_id` INT NOT NULL,
  `payment_code` VARCHAR(50) NOT NULL UNIQUE,
  `gross_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `deductions` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `final_payable_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `amount` DECIMAL(10,2) NOT NULL,
  `bonus_penalty` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `net_amount` DECIMAL(10,2) NOT NULL,
  `payment_status` ENUM('pending', 'approved', 'partially_paid', 'paid', 'completed', 'cancelled') NOT NULL DEFAULT 'pending',
  `payment_method` VARCHAR(50) DEFAULT 'Bank Transfer',
  `payment_date` DATETIME NOT NULL,
  `reference_no` VARCHAR(100) DEFAULT NULL,
  `notes` TEXT DEFAULT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`delivery_id`) REFERENCES `deliveries`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`farmer_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Payment Transactions Table
CREATE TABLE IF NOT EXISTS `payment_transactions` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `payment_id` INT NOT NULL,
  `transaction_code` VARCHAR(50) NOT NULL UNIQUE,
  `amount_paid` DECIMAL(10,2) NOT NULL,
  `payment_method` VARCHAR(50) NOT NULL DEFAULT 'Bank Transfer',
  `reference_no` VARCHAR(100) DEFAULT NULL,
  `notes` TEXT DEFAULT NULL,
  `recorded_by` INT NOT NULL,
  `transaction_date` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`payment_id`) REFERENCES `payments`(`id`) ON DELETE CASCADE,
  FOREIGN KEY (`recorded_by`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Notifications Table
CREATE TABLE IF NOT EXISTS `notifications` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `user_id` INT NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `message` TEXT NOT NULL,
  `is_read` TINYINT(1) NOT NULL DEFAULT 0,
  `type` VARCHAR(50) DEFAULT 'info',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- SAP Sync Logs Table
CREATE TABLE IF NOT EXISTS `sap_sync_logs` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `entity_type` VARCHAR(50) NOT NULL,
  `entity_id` INT NOT NULL,
  `action` VARCHAR(50) NOT NULL,
  `sap_reference_id` VARCHAR(100) DEFAULT NULL,
  `sync_status` ENUM('pending', 'synced', 'failed') NOT NULL DEFAULT 'pending',
  `error_message` TEXT DEFAULT NULL,
  `request_payload` LONGTEXT DEFAULT NULL,
  `response_payload` LONGTEXT DEFAULT NULL,
  `synced_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- SEED USERS (Password for all seed users is: Password123)
-- Password hash: $2y$10$eKhQUlCcrW4849KyYRqH.upoZoCChjlQTVQ6Zv4PRIAjUm.aPbhMm
INSERT INTO `users` (`id`, `full_name`, `email`, `password_hash`, `role`, `phone`, `status`) VALUES
(1, 'System Administrator', 'admin@peanut.com', '$2y$10$eKhQUlCcrW4849KyYRqH.upoZoCChjlQTVQ6Zv4PRIAjUm.aPbhMm', 'admin', '+18005550100', 'active'),
(2, 'John Farmer', 'farmer@peanut.com', '$2y$10$eKhQUlCcrW4849KyYRqH.upoZoCChjlQTVQ6Zv4PRIAjUm.aPbhMm', 'farmer', '+18005550101', 'active'),
(3, 'Factory Quality Manager', 'factory@peanut.com', '$2y$10$eKhQUlCcrW4849KyYRqH.upoZoCChjlQTVQ6Zv4PRIAjUm.aPbhMm', 'factory_staff', '+18005550102', 'active'),
(4, 'David Transport Driver', 'driver@peanut.com', '$2y$10$eKhQUlCcrW4849KyYRqH.upoZoCChjlQTVQ6Zv4PRIAjUm.aPbhMm', 'driver', '+18005550103', 'active')
ON DUPLICATE KEY UPDATE `full_name` = VALUES(`full_name`);

-- SEED VEHICLES & DRIVER DETAILS
INSERT INTO `vehicles` (`id`, `vehicle_number`, `model`, `capacity_kg`, `driver_id`, `status`, `notes`) VALUES
(1, 'TRK-2025-01', 'Isuzu 5-Ton Cargo Truck', 5000.00, 4, 'active', 'Primary peanut transport vehicle')
ON DUPLICATE KEY UPDATE `model` = VALUES(`model`);

INSERT INTO `driver_details` (`id`, `user_id`, `license_number`, `vehicle_id`, `status`, `notes`) VALUES
(1, 4, 'DL-98765-XYZ', 1, 'active', 'Senior transport driver')
ON DUPLICATE KEY UPDATE `license_number` = VALUES(`license_number`);

-- SEED CONTRACTS
INSERT INTO `contracts` (`id`, `contract_code`, `farmer_id`, `title`, `agreed_quantity`, `start_date`, `end_date`, `price_per_kg`, `status`, `notes`) VALUES
(1, 'CTR-2025-001', 2, 'Spring Peanut Supply Contract', 5000.00, '2025-01-01', '2025-12-31', 2.50, 'active', 'High grade Virginia peanuts contract')
ON DUPLICATE KEY UPDATE `title` = VALUES(`title`);

-- SEED MRLI RECORD
INSERT INTO `mrli_records` (`id`, `contract_id`, `mrli_code`, `chemical_test_passed`, `test_date`, `max_residue_limit_ppm`, `notes`) VALUES
(1, 1, 'MRLI-2025-A1', 1, '2025-01-15', 0.0050, 'Passed EU standard residue inspection')
ON DUPLICATE KEY UPDATE `mrli_code` = VALUES(`mrli_code`);

-- SEED FIELDS
INSERT INTO `fields` (`id`, `farmer_id`, `name`, `location_name`, `latitude`, `longitude`, `area_hectares`, `status`) VALUES
(1, 2, 'Green Valley Sector A', 'District 4 North Farm', 12.97159870, 77.59456270, 4.50, 'active'),
(2, 2, 'Sunny Ridge Field B', 'District 4 South Farm', 12.98000000, 77.60000000, 3.20, 'active')
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- SEED FARMING ACTIVITIES
INSERT INTO `farming_activities` (`id`, `field_id`, `activity_type`, `description`, `activity_date`, `notes`) VALUES
(1, 1, 'land_preparation', 'Plugging and soil aeration completed', '2025-01-20', 'Soil pH tested optimal at 6.5'),
(2, 1, 'planting', 'Planted high yield Runner peanuts', '2025-02-01', 'Seeding rate 90kg per hectare')
ON DUPLICATE KEY UPDATE `description` = VALUES(`description`);

-- SEED ADVANCE
INSERT INTO `advances` (`id`, `farmer_id`, `contract_id`, `amount`, `advance_date`, `status`, `notes`) VALUES
(1, 2, 1, 1200.00, '2025-01-10', 'paid', 'Pre-season seed advance')
ON DUPLICATE KEY UPDATE `amount` = VALUES(`amount`);

-- SEED HARVEST ORDER
INSERT INTO `harvest_orders` (`id`, `farmer_id`, `field_id`, `contract_id`, `order_code`, `expected_quantity_kg`, `harvest_date`, `status`) VALUES
(1, 2, 1, 1, 'HVR-2025-001', 2500.00, '2025-05-10', 'in_progress')
ON DUPLICATE KEY UPDATE `order_code` = VALUES(`order_code`);

-- SEED TRANSPORT REQUEST
INSERT INTO `transport_requests` (`id`, `harvest_order_id`, `farmer_id`, `driver_id`, `vehicle_id`, `factory_user_id`, `transport_code`, `pickup_location`, `delivery_location`, `expected_quantity_kg`, `status`) VALUES
(1, 1, 2, 4, 1, 3, 'TRP-2025-001', 'Green Valley Sector A', 'Main Processing Plant #1', 2500.00, 'in_transit')
ON DUPLICATE KEY UPDATE `transport_code` = VALUES(`transport_code`);
