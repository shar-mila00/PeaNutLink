<?php

// Database configuration

$host = "localhost";
$dbname = "peanut_supply_chain";
$username = "root";
$password = ""; // Default XAMPP password

try {

    $pdo = new PDO(
        "mysql:host=$host;dbname=$dbname;charset=utf8mb4",
        $username,
        $password,
        [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false
        ]
    );

    // Auto-verify and patch Phase 2 database schema automatically if needed
    function ensurePhase2DatabaseSchema($pdo) {
        static $checked = false;
        if ($checked) return;
        $checked = true;

        try {
            $colCheck = $pdo->query("SHOW COLUMNS FROM deliveries LIKE 'driver_id'");
            if (!$colCheck->fetch()) {
                $pdo->exec("CREATE TABLE IF NOT EXISTS `vehicles` (
                  `id` INT AUTO_INCREMENT PRIMARY KEY,
                  `vehicle_number` VARCHAR(50) NOT NULL UNIQUE,
                  `model` VARCHAR(100) NOT NULL,
                  `capacity_kg` DECIMAL(10,2) NOT NULL,
                  `driver_id` INT DEFAULT NULL,
                  `status` ENUM('active', 'inactive', 'maintenance') NOT NULL DEFAULT 'active',
                  `notes` TEXT DEFAULT NULL,
                  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
                  FOREIGN KEY (`driver_id`) REFERENCES `users`(`id`) ON DELETE SET NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

                $pdo->exec("CREATE TABLE IF NOT EXISTS `driver_details` (
                  `id` INT AUTO_INCREMENT PRIMARY KEY,
                  `user_id` INT NOT NULL UNIQUE,
                  `license_number` VARCHAR(50) NOT NULL,
                  `vehicle_id` INT DEFAULT NULL,
                  `status` ENUM('active', 'inactive', 'on_trip') NOT NULL DEFAULT 'active',
                  `notes` TEXT DEFAULT NULL,
                  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
                  FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
                  FOREIGN KEY (`vehicle_id`) REFERENCES `vehicles`(`id`) ON DELETE SET NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

                @$pdo->exec("ALTER TABLE `transport_requests` MODIFY COLUMN `status` ENUM('pending', 'approved', 'rejected', 'assigned', 'picked_up', 'in_transit', 'delivered', 'cancelled') NOT NULL DEFAULT 'pending'");
                @$pdo->exec("ALTER TABLE `transport_requests` ADD COLUMN `farmer_id` INT DEFAULT NULL AFTER `harvest_order_id`");
                @$pdo->exec("ALTER TABLE `transport_requests` ADD COLUMN `vehicle_id` INT DEFAULT NULL AFTER `driver_id`");
                @$pdo->exec("ALTER TABLE `transport_requests` ADD COLUMN `expected_quantity_kg` DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER `delivery_location`");
                @$pdo->exec("ALTER TABLE `transport_requests` ADD COLUMN `requested_pickup_date` DATE DEFAULT NULL AFTER `expected_quantity_kg`");
                @$pdo->exec("ALTER TABLE `transport_requests` ADD COLUMN `additional_instructions` TEXT DEFAULT NULL AFTER `requested_pickup_date`");
                @$pdo->exec("ALTER TABLE `transport_requests` ADD COLUMN `rejection_reason` TEXT DEFAULT NULL AFTER `additional_instructions`");
                @$pdo->exec("ALTER TABLE `transport_requests` ADD COLUMN `driver_notes` TEXT DEFAULT NULL AFTER `rejection_reason`");

                @$pdo->exec("ALTER TABLE `deliveries` ADD COLUMN `driver_id` INT DEFAULT NULL AFTER `farmer_id`");
                @$pdo->exec("ALTER TABLE `deliveries` ADD COLUMN `vehicle_id` INT DEFAULT NULL AFTER `driver_id`");
                @$pdo->exec("ALTER TABLE `deliveries` ADD COLUMN `measurement_unit` VARCHAR(20) NOT NULL DEFAULT 'kg' AFTER `net_weight_kg`");
                @$pdo->exec("ALTER TABLE `deliveries` ADD COLUMN `delivery_status` ENUM('received', 'inspected', 'completed', 'cancelled') NOT NULL DEFAULT 'received' AFTER `measurement_unit`");
                @$pdo->exec("ALTER TABLE `deliveries` ADD COLUMN `notes` TEXT DEFAULT NULL AFTER `delivery_status`");

                @$pdo->exec("ALTER TABLE `delivery_fields` ADD COLUMN `notes` TEXT DEFAULT NULL AFTER `quantity_kg`");

                @$pdo->exec("ALTER TABLE `quality_records` ADD COLUMN `quality_status` ENUM('pending', 'inspected', 'accepted', 'partially_accepted', 'rejected') NOT NULL DEFAULT 'accepted' AFTER `quality_grade`");
                @$pdo->exec("ALTER TABLE `quality_records` ADD COLUMN `rejection_reasons` TEXT DEFAULT NULL AFTER `quality_status`");

                @$pdo->exec("ALTER TABLE `payments` MODIFY COLUMN `payment_status` ENUM('pending', 'approved', 'partially_paid', 'paid', 'completed', 'cancelled') NOT NULL DEFAULT 'pending'");
                @$pdo->exec("ALTER TABLE `payments` ADD COLUMN `gross_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER `payment_code`");
                @$pdo->exec("ALTER TABLE `payments` ADD COLUMN `deductions` DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER `gross_amount`");
                @$pdo->exec("ALTER TABLE `payments` ADD COLUMN `final_payable_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER `deductions`");
                @$pdo->exec("ALTER TABLE `payments` ADD COLUMN `payment_method` VARCHAR(50) DEFAULT 'Bank Transfer' AFTER `payment_status`");
                @$pdo->exec("ALTER TABLE `payments` ADD COLUMN `notes` TEXT DEFAULT NULL AFTER `reference_no`");

                $pdo->exec("CREATE TABLE IF NOT EXISTS `driver_assignments` (
                  `id` INT AUTO_INCREMENT PRIMARY KEY,
                  `transport_request_id` INT NOT NULL,
                  `driver_id` INT NOT NULL,
                  `vehicle_id` INT DEFAULT NULL,
                  `assigned_by` INT NOT NULL,
                  `assigned_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
                  `unassigned_at` DATETIME DEFAULT NULL,
                  `status` ENUM('active', 'completed', 'reassigned', 'cancelled') NOT NULL DEFAULT 'active',
                  `notes` TEXT DEFAULT NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

                $pdo->exec("CREATE TABLE IF NOT EXISTS `payment_transactions` (
                  `id` INT AUTO_INCREMENT PRIMARY KEY,
                  `payment_id` INT NOT NULL,
                  `transaction_code` VARCHAR(50) NOT NULL UNIQUE,
                  `amount_paid` DECIMAL(10,2) NOT NULL,
                  `payment_method` VARCHAR(50) NOT NULL DEFAULT 'Bank Transfer',
                  `reference_no` VARCHAR(100) DEFAULT NULL,
                  `notes` TEXT DEFAULT NULL,
                  `recorded_by` INT NOT NULL,
                  `transaction_date` DATETIME DEFAULT CURRENT_TIMESTAMP
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

                @$pdo->exec("ALTER TABLE `sap_sync_logs` ADD COLUMN `sap_reference_id` VARCHAR(100) DEFAULT NULL AFTER `action`");
                @$pdo->exec("ALTER TABLE `sap_sync_logs` ADD COLUMN `request_payload` LONGTEXT DEFAULT NULL AFTER `error_message`");
                @$pdo->exec("ALTER TABLE `sap_sync_logs` ADD COLUMN `response_payload` LONGTEXT DEFAULT NULL AFTER `request_payload`");
            }
        } catch (\Throwable $e) {
            error_log("Auto-migration notice: " . $e->getMessage());
        }
    }
    ensurePhase2DatabaseSchema($pdo);

} catch (PDOException $e) {

    error_log("Database connection error: " . $e->getMessage());

    http_response_code(500);

    header("Content-Type: application/json");

    echo json_encode([
        "success" => false,
        "message" => "Database connection failed"
    ]);

    exit;
}
