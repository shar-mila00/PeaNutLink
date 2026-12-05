-- PHASE 2 DATABASE MIGRATION SCRIPT
-- Peanut Supply Chain Management System
USE `peanut_supply_chain`;

-- 1. Create Vehicles Table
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

-- 2. Create Driver Details Table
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

-- 3. Extend transport_requests table
ALTER TABLE `transport_requests`
  MODIFY COLUMN `status` ENUM('pending', 'approved', 'rejected', 'assigned', 'picked_up', 'in_transit', 'delivered', 'cancelled') NOT NULL DEFAULT 'pending';

ALTER TABLE `transport_requests`
  ADD COLUMN `farmer_id` INT DEFAULT NULL AFTER `harvest_order_id`,
  ADD COLUMN `vehicle_id` INT DEFAULT NULL AFTER `driver_id`,
  ADD COLUMN `expected_quantity_kg` DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER `delivery_location`,
  ADD COLUMN `requested_pickup_date` DATE DEFAULT NULL AFTER `expected_quantity_kg`,
  ADD COLUMN `additional_instructions` TEXT DEFAULT NULL AFTER `requested_pickup_date`,
  ADD COLUMN `rejection_reason` TEXT DEFAULT NULL AFTER `additional_instructions`,
  ADD COLUMN `driver_notes` TEXT DEFAULT NULL AFTER `rejection_reason`,
  ADD CONSTRAINT `fk_tr_farmer` FOREIGN KEY (`farmer_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_tr_vehicle` FOREIGN KEY (`vehicle_id`) REFERENCES `vehicles`(`id`) ON DELETE SET NULL;

-- 4. Create Driver Assignments History Table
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

-- 5. Extend deliveries table
ALTER TABLE `deliveries`
  ADD COLUMN `driver_id` INT DEFAULT NULL AFTER `farmer_id`,
  ADD COLUMN `vehicle_id` INT DEFAULT NULL AFTER `driver_id`,
  ADD COLUMN `measurement_unit` VARCHAR(20) NOT NULL DEFAULT 'kg' AFTER `net_weight_kg`,
  ADD COLUMN `delivery_status` ENUM('received', 'inspected', 'completed', 'cancelled') NOT NULL DEFAULT 'received' AFTER `measurement_unit`,
  ADD COLUMN `notes` TEXT DEFAULT NULL AFTER `delivery_status`,
  ADD CONSTRAINT `fk_del_driver` FOREIGN KEY (`driver_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_del_vehicle` FOREIGN KEY (`vehicle_id`) REFERENCES `vehicles`(`id`) ON DELETE SET NULL,
  ADD UNIQUE INDEX `idx_tr_delivery_unique` (`transport_request_id`);

-- 6. Extend delivery_fields table
ALTER TABLE `delivery_fields`
  ADD COLUMN `notes` TEXT DEFAULT NULL AFTER `quantity_kg`,
  ADD UNIQUE INDEX `idx_delivery_field_unique` (`delivery_id`, `field_id`);

-- 7. Extend quality_records table
ALTER TABLE `quality_records`
  ADD COLUMN `quality_status` ENUM('pending', 'inspected', 'accepted', 'partially_accepted', 'rejected') NOT NULL DEFAULT 'accepted' AFTER `quality_grade`,
  ADD COLUMN `rejection_reasons` TEXT DEFAULT NULL AFTER `quality_status`;

-- 8. Extend payments table
ALTER TABLE `payments`
  MODIFY COLUMN `payment_status` ENUM('pending', 'approved', 'partially_paid', 'paid', 'completed', 'cancelled') NOT NULL DEFAULT 'pending',
  ADD COLUMN `gross_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER `payment_code`,
  ADD COLUMN `deductions` DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER `gross_amount`,
  ADD COLUMN `final_payable_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER `deductions`,
  ADD COLUMN `payment_method` VARCHAR(50) DEFAULT 'Bank Transfer' AFTER `payment_status`,
  ADD COLUMN `notes` TEXT DEFAULT NULL AFTER `reference_no`;

-- 9. Create Payment Transactions Table (for partial payments & audit trail)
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

-- 10. Extend sap_sync_logs table
ALTER TABLE `sap_sync_logs`
  ADD COLUMN `sap_reference_id` VARCHAR(100) DEFAULT NULL AFTER `action`,
  ADD COLUMN `request_payload` LONGTEXT DEFAULT NULL AFTER `error_message`,
  ADD COLUMN `response_payload` LONGTEXT DEFAULT NULL AFTER `request_payload`;

-- Seed Vehicles and Driver details
INSERT INTO `vehicles` (`id`, `vehicle_number`, `model`, `capacity_kg`, `driver_id`, `status`, `notes`) VALUES
(1, 'TRK-2025-01', 'Isuzu 5-Ton Cargo Truck', 5000.00, 4, 'active', 'Assigned to main route')
ON DUPLICATE KEY UPDATE `model` = VALUES(`model`);

INSERT INTO `driver_details` (`id`, `user_id`, `license_number`, `vehicle_id`, `status`, `notes`) VALUES
(1, 4, 'DL-98765-XYZ', 1, 'active', 'Senior transport driver')
ON DUPLICATE KEY UPDATE `license_number` = VALUES(`license_number`);
