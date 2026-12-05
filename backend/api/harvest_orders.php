<?php

require_once __DIR__ . "/helper.php";

$user = authenticateToken($pdo);
$data = getJsonInput();
$action = $_GET["action"] ?? $data["action"] ?? "list";

try {
    if ($action === "list") {
        if ($user["role"] === "farmer") {
            $stmt = $pdo->prepare("
                SELECT h.*, u.full_name as farmer_name, f.name as field_name, f.location_name, c.contract_code
                FROM harvest_orders h
                JOIN users u ON h.farmer_id = u.id
                JOIN fields f ON h.field_id = f.id
                LEFT JOIN contracts c ON h.contract_id = c.id
                WHERE h.farmer_id = ?
                ORDER BY h.id DESC
            ");
            $stmt->execute([$user["id"]]);
        } else {
            $stmt = $pdo->query("
                SELECT h.*, u.full_name as farmer_name, f.name as field_name, f.location_name, c.contract_code
                FROM harvest_orders h
                JOIN users u ON h.farmer_id = u.id
                JOIN fields f ON h.field_id = f.id
                LEFT JOIN contracts c ON h.contract_id = c.id
                ORDER BY h.id DESC
            ");
        }
        sendJson(["success" => true, "harvest_orders" => $stmt->fetchAll()]);
    }
    elseif ($action === "create") {
        requireRole($user, ["admin", "farmer"]);

        $farmerId = ($user["role"] === "farmer") ? $user["id"] : (int)($data["farmer_id"] ?? 0);
        $fieldId = (int)($data["field_id"] ?? 0);
        $contractId = !empty($data["contract_id"]) ? (int)$data["contract_id"] : null;
        $expQty = (float)($data["expected_quantity_kg"] ?? 0);
        $harvestDate = trim($data["harvest_date"] ?? date("Y-m-d"));

        if ($farmerId <= 0 || $fieldId <= 0 || $expQty <= 0) {
            sendJson(["success" => false, "message" => "Farmer, field and expected quantity are required"], 422);
        }

        $code = "HVR-" . date("Y") . "-" . str_pad(mt_rand(1, 9999), 4, "0", STR_PAD_LEFT);

        $stmt = $pdo->prepare("
            INSERT INTO harvest_orders (farmer_id, field_id, contract_id, order_code, expected_quantity_kg, harvest_date, status)
            VALUES (?, ?, ?, ?, ?, ?, 'pending')
        ");
        $stmt->execute([$farmerId, $fieldId, $contractId, $code, $expQty, $harvestDate]);
        $orderId = (int)$pdo->lastInsertId();

        sendJson(["success" => true, "message" => "Harvest order created", "order_id" => $orderId, "order_code" => $code], 201);
    }
    elseif ($action === "update_status") {
        $id = (int)($data["id"] ?? 0);
        $status = trim($data["status"] ?? "");
        if (!in_array($status, ["pending", "in_progress", "completed", "cancelled"])) {
            sendJson(["success" => false, "message" => "Invalid status"], 422);
        }

        $stmt = $pdo->prepare("UPDATE harvest_orders SET status = ? WHERE id = ?");
        $stmt->execute([$status, $id]);
        sendJson(["success" => true, "message" => "Harvest order status updated"]);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid action"], 400);
    }
} catch (Throwable $e) {
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
