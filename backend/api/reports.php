<?php

require_once __DIR__ . "/helper.php";

$user = authenticateToken($pdo);
$action = $_GET["action"] ?? "summary";

try {
    if ($action === "summary") {
        $totalFarmers = (int)$pdo->query("SELECT COUNT(*) FROM users WHERE role = 'farmer'")->fetchColumn();
        $totalFields = (int)$pdo->query("SELECT COUNT(*) FROM fields")->fetchColumn();
        $totalHarvestedKg = (float)$pdo->query("SELECT COALESCE(SUM(expected_quantity_kg), 0) FROM harvest_orders WHERE status = 'completed'")->fetchColumn();
        $totalDeliveredKg = (float)$pdo->query("SELECT COALESCE(SUM(net_weight_kg), 0) FROM deliveries")->fetchColumn();
        $totalAcceptedKg = (float)$pdo->query("SELECT COALESCE(SUM(accepted_quantity_kg), 0) FROM quality_records")->fetchColumn();
        $totalRejectedKg = (float)$pdo->query("SELECT COALESCE(SUM(rejected_quantity_kg), 0) FROM quality_records")->fetchColumn();
        $totalContracts = (int)$pdo->query("SELECT COUNT(*) FROM contracts WHERE status = 'active'")->fetchColumn();
        $totalPaid = (float)$pdo->query("SELECT COALESCE(SUM(net_amount), 0) FROM payments WHERE payment_status = 'completed'")->fetchColumn();

        sendJson([
            "success" => true,
            "reports" => [
                "total_farmers" => $totalFarmers,
                "total_fields" => $totalFields,
                "total_harvested_kg" => $totalHarvestedKg,
                "total_delivered_kg" => $totalDeliveredKg,
                "total_accepted_kg" => $totalAcceptedKg,
                "total_rejected_kg" => $totalRejectedKg,
                "active_contracts" => $totalContracts,
                "total_payments_amount" => $totalPaid
            ]
        ]);
    }
    elseif ($action === "farmer_production") {
        $stmt = $pdo->query("
            SELECT u.id as farmer_id, u.full_name,
                   (SELECT COUNT(*) FROM fields WHERE farmer_id = u.id) as field_count,
                   (SELECT COALESCE(SUM(d.net_weight_kg), 0) FROM deliveries d WHERE d.farmer_id = u.id) as total_delivered_kg,
                   (SELECT COALESCE(SUM(q.accepted_quantity_kg), 0) FROM quality_records q JOIN deliveries d2 ON q.delivery_id = d2.id WHERE d2.farmer_id = u.id) as total_accepted_kg
            FROM users u
            WHERE u.role = 'farmer'
            ORDER BY total_delivered_kg DESC
        ");
        sendJson(["success" => true, "farmer_production" => $stmt->fetchAll()]);
    }
    elseif ($action === "quality_stats") {
        $stmt = $pdo->query("
            SELECT quality_grade, COUNT(*) as count, SUM(accepted_quantity_kg) as total_accepted, SUM(rejected_quantity_kg) as total_rejected
            FROM quality_records
            GROUP BY quality_grade
        ");
        sendJson(["success" => true, "quality_breakdown" => $stmt->fetchAll()]);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid action"], 400);
    }
} catch (Throwable $e) {
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
