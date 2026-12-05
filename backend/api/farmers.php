<?php

require_once __DIR__ . "/helper.php";

$user = authenticateToken($pdo);
$data = getJsonInput();
$action = $_GET["action"] ?? $data["action"] ?? "list";

try {
    if ($action === "list") {
        $stmt = $pdo->query("
            SELECT u.id, u.full_name, u.email, u.phone, u.status,
                   (SELECT COUNT(*) FROM fields WHERE farmer_id = u.id) as field_count,
                   (SELECT COUNT(*) FROM contracts WHERE farmer_id = u.id) as contract_count
            FROM users u
            WHERE u.role = 'farmer'
            ORDER BY u.full_name ASC
        ");
        sendJson(["success" => true, "farmers" => $stmt->fetchAll()]);
    }
    elseif ($action === "summary") {
        $farmerId = ($user["role"] === "farmer") ? $user["id"] : (int)($_GET["farmer_id"] ?? $data["farmer_id"] ?? 0);

        if ($farmerId <= 0) {
            sendJson(["success" => false, "message" => "Farmer ID required"], 422);
        }

        // Get count of fields, active contracts, total advances, total delivered kg
        $fStmt = $pdo->prepare("SELECT COUNT(*) as fields FROM fields WHERE farmer_id = ?");
        $fStmt->execute([$farmerId]);
        $fieldsCount = (int)$fStmt->fetch()["fields"];

        $cStmt = $pdo->prepare("SELECT COUNT(*) as contracts FROM contracts WHERE farmer_id = ? AND status = 'active'");
        $cStmt->execute([$farmerId]);
        $contractsCount = (int)$cStmt->fetch()["contracts"];

        $aStmt = $pdo->prepare("SELECT COALESCE(SUM(amount), 0) as total_advances FROM advances WHERE farmer_id = ? AND status = 'paid'");
        $aStmt->execute([$farmerId]);
        $totalAdvances = (float)$aStmt->fetch()["total_advances"];

        $dStmt = $pdo->prepare("SELECT COALESCE(SUM(net_weight_kg), 0) as total_delivered FROM deliveries WHERE farmer_id = ?");
        $dStmt->execute([$farmerId]);
        $totalDelivered = (float)$dStmt->fetch()["total_delivered"];

        $pStmt = $pdo->prepare("SELECT COALESCE(SUM(net_amount), 0) as total_paid FROM payments WHERE farmer_id = ? AND payment_status = 'completed'");
        $pStmt->execute([$farmerId]);
        $totalPaid = (float)$pStmt->fetch()["total_paid"];

        sendJson([
            "success" => true,
            "summary" => [
                "farmer_id" => $farmerId,
                "total_fields" => $fieldsCount,
                "active_contracts" => $contractsCount,
                "total_advances" => $totalAdvances,
                "total_delivered_kg" => $totalDelivered,
                "total_paid" => $totalPaid
            ]
        ]);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid action"], 400);
    }
} catch (Throwable $e) {
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
